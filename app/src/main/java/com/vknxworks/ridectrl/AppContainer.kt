package com.vknxworks.ridectrl

import android.content.Context
import com.vknxworks.ridectrl.data.LogRepository
import com.vknxworks.ridectrl.data.PhotoStore
import com.vknxworks.ridectrl.data.crypto.DataKeyStore
import com.vknxworks.ridectrl.data.crypto.KeystoreWrapper
import com.vknxworks.ridectrl.data.lock.LockReset
import com.vknxworks.ridectrl.data.lock.LockVault
import com.vknxworks.ridectrl.reminders.Reminders
import com.vknxworks.ridectrl.data.settings.SettingsRepository
import com.vknxworks.ridectrl.ui.lock.AppLock
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Manual dependency container; one per process. */
class AppContainer(val context: Context) {
    /**
     * Background work that outlives a screen (saving logs and settings). A failure there (for example a full
     * disk) must never close the app, so it's dropped here instead of crashing.
     */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, _ -> })

    val settings = SettingsRepository(context, appScope)
    /** The key that encrypts the logs and photos at rest; itself kept by the Android Keystore. */
    val dataKey = DataKeyStore(context.filesDir, KeystoreWrapper("ridectrl_data_at_rest"))
    val logs = LogRepository(context.filesDir, appScope, dataKey, onNotSaved = {
        android.os.Handler(android.os.Looper.getMainLooper()).post { android.widget.Toast.makeText(context, R.string.not_saved, android.widget.Toast.LENGTH_LONG).show() }
    })
    val photos = PhotoStore(context, dataKey, logsOpen = { logs.ready.value && !logs.unreadable.value })

    /** An action from a launcher shortcut or a reminder, waiting for the UI to open it. */
    val pendingAction = MutableStateFlow<String?>(null)

    private var reminderCheck: Job? = null

    /** The app lock's PIN and fingerprint key (the shared Ctrl series lock). */
    val vault = LockVault(context, "ridectrl")

    init {
        // Reminders follow every change to the logs.
        logs.onChanged = {
            appScope.launch { Reminders.schedule(context) }
            // A new odometer value (a fill, a reading, a trip) can reach a service's km limit: check right away,
            // a few seconds after the last change, instead of waiting for the daily check.
            reminderCheck?.cancel()
            reminderCheck = appScope.launch {
                delay(REMINDER_CHECK_DELAY_MS)
                runCatching { Reminders.check(context, logs.data.value) }
            }
        }
        appScope.launch {
            // Photos that nothing refers to any more (a deleted record, an editor closed without saving).
            logs.ready.first { it }
            logs.unreadable.first { !it }
            Reminders.readable(context)
            // Never with an empty store: if the data file couldn't be read, the photos must survive for a restore.
            val data = logs.data.value
            if (data.vehicles.isNotEmpty()) withContext(Dispatchers.IO) { photos.sweep(data.photoNames()) }
            // Photos from before encryption at rest are sealed now, one by one.
            withContext(Dispatchers.IO) { runCatching { photos.sealAll() } }
        }
    }

    /** Turns the app lock on with [pin]. */
    suspend fun enableLock(pin: String) {
        // Unlocked first, so the lock screen doesn't flash up while the PIN is being saved.
        AppLock.markUnlocked()
        withContext(Dispatchers.Default) { vault.setUp(pin) }
        // Reminders posted before the lock still show what's due: post them again without the details.
        runCatching { Reminders.hideDetails(context) }
    }

    /** After the PIN was confirmed. Nothing is sealed with the lock here. Throws, still on, when it can't or the app locked. */
    fun disableLock() = vault.turnOff()

    /**
     * The key behind the PIN can't be used any more and the fingerprint doesn't open the lock either. Unlike "Forgot
     * PIN?" everything stays: nothing is encrypted with that key. The old lock stays until [pin] is saved, so cut off
     * before that, this can be done again.
     */
    suspend fun replaceLostLock(pin: String): Unit = withContext(Dispatchers.Default) { vault.setUp(pin) }

    /**
     * "Forgot PIN?": the PIN can't be recovered, and skipping it would make the lock pointless, so every log, photo and
     * setting on the phone is deleted and the lock turned off.
     * Started here, finished by the next start of the app ([LockReset]).
     */
    fun forgetEverything() = LockReset.start(appScope, context, vault)

    fun onLocked() {
        vault.close()
    }

    fun onUnlocked() {
        AppLock.markUnlocked()
    }

    init {
        AppLock.onLocked = { onLocked() }
    }
}

private const val REMINDER_CHECK_DELAY_MS = 3_000L

val Context.container: AppContainer
    get() = (applicationContext as RideCtrlApp).container
