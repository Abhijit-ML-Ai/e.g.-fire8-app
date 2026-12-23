package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Restores scheduled Match Reminders and background alert sync after device restart.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            RoomNotificationHelper.ensureChannel(context)
            MatchReminderHelper.rescheduleAllReminders(context)
            BackgroundAlertJobService.schedulePeriodic(context)
        }
    }
}
