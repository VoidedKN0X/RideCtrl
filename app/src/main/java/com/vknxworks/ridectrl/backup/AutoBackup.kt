package com.vknxworks.ridectrl.backup

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.vknxworks.ridectrl.container
import com.vknxworks.ridectrl.data.BackupFile
import com.vknxworks.ridectrl.data.crypto.SealedFile
import com.vknxworks.ridectrl.data.crypto.finishSave
import com.vknxworks.ridectrl.data.settings.AutoBackupEvery
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Scheduled local backups: once a day or once a week, RideCtrl writes the same backup file as "Back up to a file"
 * (every log and photo; with a password, the encrypted kind) into a folder you picked with Android's folder
 * picker, and keeps only the newest few of its own automatic backups there. Fully offline: an inexact alarm
 * (no exact-alarm permission) checks once a night whether one is due.
 *
 * The password for encrypted automatic backups is kept on the phone sealed with the app's data key
 * (`backup.pw`, like the logs), never in the settings.
 */
object AutoBackup {
    private const val ACTION_RUN = "com.vknxworks.ridectrl.AUTO_BACKUP"
    private const val PREFS = "auto_backup"
    private const val KEY_LAST = "last_ok"
    private const val KEY_LAST_TRY = "last_try"
    private const val KEY_LAST_ERROR = "last_error"
    /** Encryption was switched on: remembered apart from the password's file, so losing that never means "not encrypted". */
    private const val KEY_ENCRYPTED = "encrypted"
    private const val PASSWORD_FILE = "backup.pw"
    private const val RUN_HOUR = 3
    /** Our own file names: "RideCtrl-auto-2026-11-21-0330.zip" or ".ridectrl". Only these are ever removed. */
    const val PREFIX = "RideCtrl-auto-"
    private val NAME = Regex("""RideCtrl-auto-\d{4}-\d{2}-\d{2}-\d{4}\.(zip|ridectrl)""")
    /** In the name of one that misses photos which couldn't be opened, so it's never taken for a whole one. */
    private const val INCOMPLETE = "-incomplete"
    private val STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm")
    /** A backup still being written (or one that was cut off) has this after its final name. */
    const val PART = ".part"

    /** One of RideCtrl's finished automatic backups: only these count towards "keep the newest". */
    fun isBackupName(name: String): Boolean = NAME.matches(name)

    fun isIncompleteName(name: String): Boolean = INCOMPLETE in name && NAME.matches(name.replaceFirst(INCOMPLETE, ""))

    /**
     * Which of [names] go after a backup that was [whole] or not: of each kind the newest [keep] stay. After one that isn't
     * whole no whole one goes, and the oldest incomplete one stays too: it may have the most in it.
     */
    internal fun surplus(names: List<String>, keep: Int, whole: Boolean): List<String> {
        // The names sort by date and time.
        fun old(some: List<String>) = some.sortedDescending().drop(keep.coerceAtLeast(1))
        val incomplete = names.filter(::isIncompleteName).sorted()
        return if (whole) old(names.filter(::isBackupName)) + old(incomplete) else old(incomplete.drop(1))
    }

    /** A cut-off automatic backup: removed at the next good backup, never counted as one. */
    fun isStalePart(name: String): Boolean = name.endsWith(PART) && NAME.matches(name.removeSuffix(PART))

    private fun supportsRename(context: Context, doc: Uri): Boolean = runCatching {
        context.contentResolver.query(doc, arrayOf(DocumentsContract.Document.COLUMN_FLAGS), null, null, null)?.use { cur ->
            cur.moveToFirst() && (cur.getInt(0) and DocumentsContract.Document.FLAG_SUPPORTS_RENAME) != 0
        } ?: false
    }.getOrDefault(false)

    enum class Problem { NO_FOLDER, FOLDER_GONE, LOGS_UNREADABLE, NO_PASSWORD, WRITE_FAILED,
        /** The backup was made, without photos that couldn't be opened. */
        PHOTOS_MISSING }

    /** When the last automatic backup was made (epoch millis), and what went wrong with the last try, if anything. */
    data class Status(val lastOk: Long?, val lastTry: Long?, val problem: Problem?)

    private val mutex = Mutex()

    fun status(context: Context): Status {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Status(
            p.getLong(KEY_LAST, 0L).takeIf { it > 0 },
            p.getLong(KEY_LAST_TRY, 0L).takeIf { it > 0 },
            p.getString(KEY_LAST_ERROR, null)?.let { n -> Problem.entries.firstOrNull { it.name == n } },
        )
    }

    private fun runIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        2,
        Intent(context, AutoBackupReceiver::class.java).setAction(ACTION_RUN),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Sets the next nightly check (around 03:00), or cancels it when automatic backups are off. */
    suspend fun schedule(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = runIntent(context)
        val s = context.container.settings.known()
        // While the settings can't be read the nightly check goes on, and does nothing until they can.
        if (s != null && (s.autoBackup == AutoBackupEvery.OFF || s.autoBackupFolder == null)) {
            am.cancel(pi)
            return
        }
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(RUN_HOUR, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pi)
    }

    /** Runs a backup if one is due ([force]: now, whatever the schedule). Returns the problem, or null when it worked or wasn't due. */
    suspend fun runIfDue(context: Context, force: Boolean = false): Problem? = mutex.withLock {
        val c = context.container
        val s = c.settings.current()
        if (!force && s.autoBackup == AutoBackupEvery.OFF) return@withLock null
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val last = prefs.getLong(KEY_LAST, 0L)
        // An hour of slack, so a nightly alarm that comes a little early still counts.
        val due = last == 0L || System.currentTimeMillis() - last >= s.autoBackup.days * 86_400_000L - 3_600_000L
        if (!force && !due) return@withLock null
        val problem = write(context, s)
        prefs.edit().apply {
            putLong(KEY_LAST_TRY, System.currentTimeMillis())
            if (problem == null || problem == Problem.PHOTOS_MISSING) putLong(KEY_LAST, System.currentTimeMillis())
            if (problem == null) remove(KEY_LAST_ERROR) else putString(KEY_LAST_ERROR, problem.name)
        }.apply()
        problem
    }

    private fun write(context: Context, settings: com.vknxworks.ridectrl.data.settings.AppSettings): Problem? {
        val c = context.container
        val keep = settings.autoBackupKeep
        val tree = settings.autoBackupFolder?.let { runCatching { Uri.parse(it) }.getOrNull() } ?: return Problem.NO_FOLDER
        // Never back up an empty store in place of logs that couldn't be opened.
        val data = c.logs.readSaved() ?: return Problem.LOGS_UNREADABLE
        val password = if (hasPassword(context)) (readPassword(context) ?: return Problem.NO_PASSWORD) else null
        val resolver = context.contentResolver
        val parent = runCatching {
            DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        }.getOrNull() ?: return Problem.FOLDER_GONE
        val stamp = PREFIX + LocalDateTime.now().format(STAMP)
        val end = if (password != null) ".ridectrl" else ".zip"
        val name = stamp + end
        // Written as "<name>.part" and renamed only once it's complete, so a backup cut off half-way (the phone
        // restarting, the system stopping RideCtrl) never looks like a real one and can't push a good one out.
        fun create(displayName: String): Uri? = try {
            DocumentsContract.createDocument(resolver, parent, "application/octet-stream", displayName)
        } catch (e: Exception) {
            null
        }
        var partial = true
        val partDoc = create(name + PART)?.let { d ->
            if (supportsRename(context, d)) {
                d
            } else {
                // A folder (some cloud apps) that can't rename: write under the final name straight away, as before.
                runCatching { DocumentsContract.deleteDocument(resolver, d) }
                null
            }
        }
        if (partDoc == null) partial = false
        // Without renaming, the name has to be right from the start.
        fun wholeNow() = data.photoNames().all { BackupFile.photoOrNull(it) { n -> c.photos.read(n) } != null }
        val doc: Uri = partDoc ?: create(if (wholeNow()) name else stamp + INCOMPLETE + end) ?: run {
            password?.fill('\u0000')
            return Problem.FOLDER_GONE
        }
        val missing = try {
            resolver.openOutputStream(doc, "wt")?.use { out ->
                BackupFile.write(out, data, settings, { n -> c.photos.read(n) }, password)
            }
        } catch (e: Exception) {
            null
        } finally {
            password?.fill('\u0000')
        }
        val whole = missing == 0
        val done = missing != null && (!partial || runCatching { DocumentsContract.renameDocument(resolver, doc, if (whole) name else stamp + INCOMPLETE + end) }.getOrNull() != null)
        if (!done) {
            // A half-written file is no backup: it goes, so it can't be mistaken for one.
            runCatching { DocumentsContract.deleteDocument(resolver, doc) }
            return Problem.WRITE_FAILED
        }
        // After an empty start the older backups may be the only copy of the logs from before: none goes while those are kept aside.
        if (!com.vknxworks.ridectrl.data.LogRepository.hasAside(context.filesDir)) prune(context, tree, keep, whole)
        return if (whole) null else Problem.PHOTOS_MISSING
    }

    /** Removes RideCtrl's own older automatic backups in the folder beyond the newest [keep] ([surplus]). Nothing else is touched. */
    private fun prune(context: Context, tree: Uri, keep: Int, whole: Boolean) {
        val resolver = context.contentResolver
        val children = runCatching {
            DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        }.getOrNull() ?: return
        val ours = mutableListOf<Pair<String, String>>()
        runCatching {
            resolver.query(
                children,
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cur ->
                while (cur.moveToNext()) {
                    val id = cur.getString(0) ?: continue
                    val n = cur.getString(1) ?: continue
                    if (isBackupName(n) || isIncompleteName(n)) ours += id to n
                    // Left over from a backup that was cut off: never a backup, never counted.
                    else if (isStalePart(n)) runCatching { DocumentsContract.deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, id)) }
                }
            }
        }
        val old = surplus(ours.map { it.second }, keep, whole).toSet()
        ours.filter { it.second in old }.forEach { (id, _) ->
            runCatching { DocumentsContract.deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, id)) }
        }
    }

    // ---------------------------------------------------------------- password

    private fun passwordFile(context: Context) = File(context.filesDir, PASSWORD_FILE)

    private fun passwordTmp(context: Context) = File(context.filesDir, "$PASSWORD_FILE.tmp")

    /**
     * Automatic backups are encrypted: that was switched on, also when the password can't be opened or is gone. Without
     * it no backup is made ([Problem.NO_PASSWORD]), and never an unencrypted one.
     */
    fun hasPassword(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return encrypted(context.filesDir, prefs.getBoolean(KEY_ENCRYPTED, false)) { prefs.edit().putBoolean(KEY_ENCRYPTED, true).commit() }
    }

    /** Encryption is on: [remembered], or a password's file is there (from before it was remembered: [remember] it now). */
    internal fun encrypted(dir: File, remembered: Boolean, remember: () -> Unit): Boolean {
        if (remembered) return true
        val there = File(dir, PASSWORD_FILE).exists() || File(dir, "$PASSWORD_FILE.tmp").exists()
        if (there) remember()
        return there
    }

    /** Puts a password that was saved and never took its place there. False: that didn't work. */
    private fun finishPassword(context: Context): Boolean = finishSave(passwordFile(context), passwordTmp(context)) { f ->
        runCatching { com.vknxworks.ridectrl.data.LogRepository.openSealed(context.container.dataKey, f.readBytes(), older = true) }.getOrNull()?.also { it.fill(0) } != null
    }

    /** Saves the password for encrypted automatic backups, sealed with the data key. False when there's no data key. */
    fun setPassword(context: Context, password: CharArray): Boolean {
        if (context.container.logs.unreadable.value) return false
        val key = com.vknxworks.ridectrl.data.LogRepository.keyToSave(context.container.dataKey) ?: return false
        val plain = String(password).toByteArray(Charsets.UTF_8)
        return try {
            val sealed = SealedFile.sealChecked(key, plain) ?: return false
            if (!finishPassword(context)) return false
            try {
                SealedFile.writeAtomic(passwordFile(context), passwordTmp(context), sealed)
            } catch (e: Exception) {
                // You are told it wasn't saved: the one from before counts, if there was one.
                passwordTmp(context).delete()
                throw e
            }
            hasPassword(context)
            true
        } catch (e: Exception) {
            false
        } finally {
            plain.fill(0)
        }
    }

    fun clearPassword(context: Context) {
        runCatching { passwordFile(context).delete() }
        runCatching { passwordTmp(context).delete() }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENCRYPTED, false).commit()
    }

    private fun readPassword(context: Context): CharArray? = try {
        finishPassword(context)
        val bytes = passwordFile(context).readBytes()
        val plain = if (SealedFile.isSealed(bytes)) com.vknxworks.ridectrl.data.LogRepository.openSealed(context.container.dataKey, bytes, older = true) else null
        plain?.let { p -> String(p, Charsets.UTF_8).toCharArray().also { p.fill(0) } }
    } catch (e: Exception) {
        null
    }
}

/**
 * The nightly alarm: re-arms itself and hands the backup to [AutoBackupJob]. A receiver only gets a few seconds,
 * too little to decrypt every photo, zip them and (with a password) encrypt the lot into a folder that may be slow.
 */
class AutoBackupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        runCatching { AutoBackupJob.enqueue(app) }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                runCatching { AutoBackup.schedule(app) }
            } finally {
                pending.finish()
            }
        }
    }
}

/**
 * Runs the automatic backup as a background job (Android's own JobScheduler, no extra library or permission):
 * it gets up to several minutes instead of a receiver's seconds, and waits until the battery isn't low. If Android
 * stops it part-way, the cut-off file is only a ".part" (see [AutoBackup]) and the job is tried again later.
 */
class AutoBackupJob : JobService() {
    private var job: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        job = CoroutineScope(Dispatchers.IO).launch {
            runCatching { AutoBackup.runIfDue(applicationContext) }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        job?.cancel()
        job = null
        // Stopped before it finished: try again later (runIfDue skips it if a backup was made meanwhile).
        return true
    }

    companion object {
        private const val JOB_ID = 3001

        /** Asks Android to run the backup check soon; a job that is already waiting is replaced, not doubled. */
        fun enqueue(context: Context) {
            val js = context.getSystemService(JobScheduler::class.java) ?: return
            val info = JobInfo.Builder(JOB_ID, ComponentName(context, AutoBackupJob::class.java))
                .setRequiresBatteryNotLow(true)
                .setRequiresStorageNotLow(true)
                .build()
            js.schedule(info)
        }
    }
}
