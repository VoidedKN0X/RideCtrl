package com.vknxworks.ridectrl.data

import com.vknxworks.ridectrl.data.crypto.DataKeyStore
import com.vknxworks.ridectrl.data.crypto.SealedFile
import com.vknxworks.ridectrl.data.crypto.finishSave
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

val dataJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
}

fun newId(): String = UUID.randomUUID().toString()

/**
 * Every vehicle and log, kept in one JSON file in the app's private storage. Changes show at once and are
 * written in the background; the file is replaced in one step, so a crash mid-save keeps the last good copy.
 *
 * The file is encrypted at rest with the app's data key ([DataKeyStore], [SealedFile]) and never written unencrypted.
 * An ordinary file (from before encryption, or from up to 0.15.2 without a key) is still read, and sealed then.
 *
 * When the logs can't be opened (the phone's secure storage doesn't answer, or lost the key in a system update)
 * nothing changes: [unreadable] says so, and it is tried again. Only [startEmpty], your own choice, keeps the file aside
 * and starts an empty garage; the old logs join the new ones if they ever open again.
 */
class LogRepository(
    private val dir: File,
    private val scope: CoroutineScope,
    private val keys: DataKeyStore,
    /** Told once when changes can't be saved for now; they are kept in memory and tried again. */
    private val onNotSaved: () -> Unit = {},
    private val retries: List<Long> = listOf(300L, 1_000L, 4_000L, 15_000L, 60_000L, 300_000L),
) {
    private val file = File(dir, FILE)
    private val tmp = File(dir, TMP)
    private val writeLock = Mutex()

    private val _data = MutableStateFlow(AppData())
    val data: StateFlow<AppData> = _data

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready

    private val _unreadable = MutableStateFlow(false)
    /**
     * The saved logs can't be opened (the key in the phone's secure storage is gone or doesn't answer, or the file is
     * damaged). The file is left exactly as it is, nothing is written while this is true, and the app shows what
     * happened instead of an empty garage.
     */
    val unreadable: StateFlow<Boolean> = _unreadable

    private val _mayStartEmpty = MutableStateFlow(false)
    /** [unreadable], and not only because the phone's secure storage is busy; or it still was after "Try again". */
    val mayStartEmpty: StateFlow<Boolean> = _mayStartEmpty

    /** Changes that aren't in the file yet are being tried again. */
    private var savingAgain = false

    /** Called after every change (reminders refresh from here). */
    var onChanged: (AppData) -> Unit = {}

    init {
        scope.launch(Dispatchers.IO) {
            open()
            // The phone's secure storage can be busy for a moment: tried again by itself, further and further apart.
            for (pause in retries) {
                if (!_unreadable.value) break
                delay(pause)
                keys.reset()
                open()
            }
        }
    }

    private suspend fun open() = writeLock.withLock {
        // Opened, or started empty, in the meantime.
        if (_ready.value && !_unreadable.value) return@withLock
        val own = readOwn()
        if (own == null) {
            if (keys.state != DataKeyStore.State.BUSY) _mayStartEmpty.value = true
            _unreadable.value = true
            _ready.value = true
            return@withLock
        }
        // What was kept aside and opens again joins what was logged since.
        val back = asides(dir).mapNotNull { f -> read(f, older = true)?.let { f to it } }
        val all = back.fold(own) { now, (_, more) -> now.with(more) }
        _data.value = all
        if (back.isNotEmpty() || file.exists() && !isCurrent()) {
            if (save(all) && back.isNotEmpty() && read(file) == all) back.forEach { (f, _) -> f.delete() }
        }
        _unreadable.value = false
        _mayStartEmpty.value = false
        _ready.value = true
    }

    /** The logs from the file, an empty garage when there never were any, or null when they can't be opened. */
    private fun readOwn(): AppData? {
        // Also with an earlier key: the app can have ended between making a new one and keeping this file aside.
        if (file.exists()) return read(file, older = true)
        if (!tmp.exists()) return AppData()
        // The app died after writing a save and before it took the file's place: it is the newest copy.
        read(tmp, older = true)?.let { if (tmp.renameTo(file)) return it }
        // The key works and this doesn't open: a first save that was cut off halfway. Kept, but nothing to wait for.
        return if (keys.get(create = false) != null && setAside(tmp, CUT_OFF)) AppData() else null
    }

    /** The file is encrypted, with the data key of today. */
    private fun isCurrent(): Boolean = runCatching {
        val bytes = file.readBytes()
        SealedFile.isSealed(bytes) && openSealed(keys, bytes, older = false) != null
    }.getOrDefault(false)

    fun update(transform: (AppData) -> AppData) {
        // Never over logs that couldn't be opened: they stay on disk until they open again or are given up.
        if (_unreadable.value) return
        val next = synchronized(this) {
            val n = transform(_data.value)
            _data.value = n
            n
        }
        persist(next)
        runCatching { onChanged(next) }
    }

    /** Replaces everything (restore from a backup). */
    fun replaceAll(data: AppData) = update { data }

    private fun persist(snapshot: AppData) {
        scope.launch(Dispatchers.IO) {
            val saved = writeLock.withLock {
                // Only the newest state matters; an older snapshot queued behind a newer one is skipped.
                snapshot !== _data.value || _unreadable.value || save(snapshot)
            }
            if (!saved) saveAgain()
        }
    }

    /** The phone's secure storage gave no key (or the disk is full): what you entered is kept in memory and tried again. */
    private suspend fun saveAgain() {
        synchronized(this) {
            if (savingAgain) return
            savingAgain = true
        }
        try {
            onNotSaved()
            for (pause in retries) {
                delay(pause)
                keys.reset()
                if (writeLock.withLock { _unreadable.value || save(_data.value) }) return
            }
        } finally {
            synchronized(this) { savingAgain = false }
        }
    }

    /** Writes [all], sealed, in one step. False: nothing was written. */
    private fun save(all: AppData): Boolean = runCatching {
        val plain = dataJson.encodeToString(AppData.serializer(), all).toByteArray(Charsets.UTF_8)
        val sealed = keyToSave(keys)?.let { SealedFile.sealChecked(it, plain) } ?: return false
        // An earlier save that is still the only copy is never written over.
        if (!finishSave(file, tmp) { read(it, older = true) != null }) return false
        SealedFile.writeAtomic(file, tmp, sealed)
        true
    }.getOrDefault(false)

    /** The logs as they are saved, or null when they can't be opened. Changes nothing. */
    fun readSaved(): AppData? = if (file.exists()) read(file) else if (tmp.exists()) read(tmp) else AppData()

    /** "Try again", after [unreadable]. */
    fun retry() {
        scope.launch(Dispatchers.IO) {
            keys.reset()
            open()
            if (_unreadable.value) _mayStartEmpty.value = true
        }
    }

    /**
     * Your choice when the logs can't be opened: keeps the file aside (with its key, [DataKeyStore.startNew]) and starts
     * empty, so a backup can be restored. The photos stay too ([hasAside]). False: it didn't work, and the logs that
     * can't be opened are still there.
     */
    suspend fun startEmpty(): Boolean = withContext(Dispatchers.IO) {
        writeLock.withLock {
            if (!_unreadable.value) return@withLock true
            if (keys.startNew() == null) return@withLock false
            // A save that was cut off may be the newest copy there is: kept as well.
            if (tmp.exists() && !setAside(tmp)) return@withLock false
            if (file.exists() && !setAside(file)) return@withLock false
            _data.value = AppData()
            _unreadable.value = false
            _mayStartEmpty.value = false
            true
        }
    }

    /** Moves [from] out of the way under a name of its own, never over an earlier one. */
    private fun setAside(from: File, name: String = ASIDE): Boolean {
        var time = System.currentTimeMillis()
        while (File(dir, "$name-$time").exists()) time++
        return from.renameTo(File(dir, "$name-$time"))
    }

    /** The logs in [from], or null when it can't be opened or doesn't read as logs. With [older] earlier data keys are tried too. */
    private fun read(from: File, older: Boolean = false): AppData? {
        val bytes = runCatching { from.readBytes() }.getOrNull() ?: return null
        val plain = if (SealedFile.isSealed(bytes)) openSealed(keys, bytes, older) ?: return null else bytes
        return runCatching { dataJson.decodeFromString(AppData.serializer(), String(plain, Charsets.UTF_8)) }.getOrNull()
    }

    companion object {
        private const val FILE = "data.json"
        private const val TMP = "data.json.tmp"
        private const val ASIDE = "data.json.unreadable"
        /** A first save that was cut off halfway. Tried again at each start, but there was never more of it. */
        private const val CUT_OFF = "data.json.cutoff"

        /** Logs that were kept aside, under every name RideCtrl has given them. */
        private fun asides(dir: File): List<File> = dir.listFiles().orEmpty().filter { it.name.startsWith(ASIDE) || it.name.startsWith(CUT_OFF) }.sortedByDescending { it.name }

        /** Logs that couldn't be opened are kept aside in [dir]. When that can't be told: yes. */
        internal fun hasAside(dir: File?): Boolean = dir?.list()?.any { it.startsWith(ASIDE) } ?: true

        /** Opens [bytes] with the data key, or ([older]) with one from before an empty start. Null: none of them does. */
        internal fun openSealed(keys: DataKeyStore, bytes: ByteArray, older: Boolean): ByteArray? {
            keys.get(create = false)?.let { key -> runCatching { SealedFile.open(key, bytes) }.onSuccess { return it } }
            if (older) keys.older().forEach { key -> runCatching { SealedFile.open(key, bytes) }.onSuccess { return it } }
            return null
        }

        /**
         * A data key to save with, only for when the logs are open. A key that is really lost makes way for a new one:
         * the logs were read without it, so an earlier version started empty and went on unencrypted. The lost one is
         * kept, for the photos and logs from before.
         */
        internal fun keyToSave(keys: DataKeyStore): ByteArray? =
            keys.get(create = true) ?: if (keys.state == DataKeyStore.State.LOST) keys.startNew() else null
    }
}
