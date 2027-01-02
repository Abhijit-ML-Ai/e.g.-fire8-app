package com.example

import android.app.Application
import com.example.util.BackgroundAlertJobService
import com.example.util.MatchReminderHelper
import com.example.util.NotificationInboxStore
import com.example.util.RoomNotificationHelper

/**
 * Application entry point ensuring loud HUD notification channels, background Firestore alert
 * monitoring, periodic JobScheduler checks, and scheduled Match Reminders survive Activity exits.
 */
class Fire8Application : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationInboxStore.ensureLoaded(this)
        RoomNotificationHelper.ensureChannel(this)
        MatchReminderHelper.rescheduleAllReminders(this)
        // BackgroundAlertMonitor is started from MainActivity.onCreate() after configureAppCheck(this, intent)
        // so no Firebase call runs before the App Check provider factory is installed.
        BackgroundAlertJobService.schedulePeriodic(this)
    }
}
