package dev.ikna

import dev.ikna.ui.text.S
import dev.ikna.data.dev.DATA_PROFILE_FILE
import dev.ikna.data.dev.DataProfileStore
import dev.ikna.data.dev.IknaDataProfile
import java.io.File

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentCallbacks2
import dev.ikna.data.prefs.FontStore
import dev.ikna.work.WorkScheduler

class IknaApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // The handoff process must not open Room, DataStore or background work.
        if (Application.getProcessName() == packageName + ":profileRestart") return
        // Before anything can ask the theme for the chosen font.
        FontStore.baseDir = filesDir
        val profile = DataProfileStore(File(filesDir, DATA_PROFILE_FILE)).current()
        container = AppContainer(this, profile)
        createReminderChannel()
        if (profile == IknaDataProfile.REAL) {
            WorkScheduler.schedule(this)
        } else {
            WorkScheduler.cancelAllIknaWork(this)
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (!::container.isInitialized) return
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL
        ) {
            container.speaker.trimMemory()
        }
    }

    /**
     * One quiet channel, importance DEFAULT and no badge: a reminder that shames
     * you is a reminder you turn off, and then the app is gone.
     */
    private fun createReminderChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            REMINDER_CHANNEL_ID,
            S.t("app.001"),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = S.t("app.002")
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val REMINDER_CHANNEL_ID = "ikna-reminder"
    }
}
