package com.vknxworks.ridectrl

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.vknxworks.ridectrl.reminders.Reminders
import com.vknxworks.ridectrl.ui.lock.AppLock
import kotlinx.coroutines.launch

class RideCtrlApp : Application() {
    lateinit var container: AppContainer
        private set

    /** "Forgot PIN?" is finished here, before Android starts anything else of the app. */
    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(base)
        com.vknxworks.ridectrl.data.lock.LockReset.finish(this)
    }

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        com.vknxworks.ridectrl.data.lock.LockReset.tellIfFailed(this)
        // Reminders: the notification channel, and the next daily check (also after an update).
        Reminders.createChannel(this)
        container.appScope.launch { runCatching { Reminders.schedule(this@RideCtrlApp) } }
        container.appScope.launch { runCatching { com.vknxworks.ridectrl.backup.AutoBackup.schedule(this@RideCtrlApp) } }
        // A camera photo left in the cache by a capture that was cut off a while ago: the original isn't sealed, so it goes.
        container.appScope.launch(kotlinx.coroutines.Dispatchers.IO) { runCatching { container.photos.clearStaleCaptures() } }
        // Remembers that automatic backups are encrypted, from before that was remembered.
        container.appScope.launch(kotlinx.coroutines.Dispatchers.IO) { runCatching { com.vknxworks.ridectrl.backup.AutoBackup.hasPassword(this@RideCtrlApp) } }
        // The app lock: locks after the chosen time away ("Lock again").
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                AppLock.onForeground(container.vault.enabled, container.settings.settings.value.lockTimeout.millis)
            }

            override fun onStop(owner: LifecycleOwner) {
                AppLock.onBackground(container.vault.enabled, container.settings.settings.value.lockTimeout.millis)
            }
        })
    }
}
