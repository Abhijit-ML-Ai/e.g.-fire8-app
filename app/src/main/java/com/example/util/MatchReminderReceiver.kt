package com.example.util

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat

/**
 * Handles firing scheduled Match Reminders, Snooze 5m notification actions,
 * and Copy Room ID notification actions — even while the app is in background.
 */
class MatchReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_FIRE_REMINDER -> {
                val tournamentId = intent.getStringExtra(EXTRA_TOURNAMENT_ID).orEmpty()
                if (tournamentId.isBlank()) return
                val title = intent.getStringExtra(EXTRA_TOURNAMENT_TITLE).orEmpty()
                val scheduledTime = intent.getStringExtra(EXTRA_SCHEDULED_TIME).orEmpty()
                val slotNumber = intent.getLongExtra(EXTRA_SLOT_NUMBER, 0L)
                val teamType = intent.getStringExtra(EXTRA_TEAM_TYPE).orEmpty()
                val isFullMap = intent.getBooleanExtra(EXTRA_IS_FULL_MAP, true)
                val leadMinutes = intent.getIntExtra(EXTRA_LEAD_MINUTES, 10)

                MatchReminderHelper.removeFiredReminder(context, tournamentId)
                RoomNotificationHelper.showMatchReminderNotification(
                    context = context,
                    tournamentId = tournamentId,
                    tournamentTitle = title,
                    slotNumber = slotNumber,
                    teamType = teamType,
                    isFullMap = isFullMap,
                    scheduledTimeText = scheduledTime,
                    leadLabel = if (leadMinutes > 0) "IN ${leadMinutes}M" else "SOON"
                )
            }

            ACTION_SNOOZE_REMINDER -> {
                val tournamentId = intent.getStringExtra(EXTRA_TOURNAMENT_ID).orEmpty()
                if (tournamentId.isBlank()) return
                val title = intent.getStringExtra(EXTRA_TOURNAMENT_TITLE).orEmpty()
                val scheduledTime = intent.getStringExtra(EXTRA_SCHEDULED_TIME).orEmpty()
                val slotNumber = intent.getLongExtra(EXTRA_SLOT_NUMBER, 0L)
                val teamType = intent.getStringExtra(EXTRA_TEAM_TYPE).orEmpty()
                val isFullMap = intent.getBooleanExtra(EXTRA_IS_FULL_MAP, true)
                val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)

                if (notifId != 0) {
                    runCatching { NotificationManagerCompat.from(context).cancel(notifId) }
                }
                MatchReminderHelper.snoozeReminder(
                    context = context,
                    tournamentId = tournamentId,
                    title = title,
                    slotNumber = slotNumber,
                    teamType = teamType,
                    isFullMap = isFullMap,
                    scheduledTimeText = scheduledTime,
                    snoozeMinutes = 5
                )
                Toast.makeText(context, "Reminder snoozed for 5 minutes!", Toast.LENGTH_SHORT).show()
            }

            ACTION_COPY_ROOM_ID -> {
                val roomId = intent.getStringExtra(EXTRA_ROOM_ID).orEmpty()
                if (roomId.isNotBlank()) {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("Fire8 Room ID", roomId))
                    Toast.makeText(context, "Room ID copied: $roomId", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    companion object {
        const val ACTION_FIRE_REMINDER = "com.example.ACTION_FIRE_MATCH_REMINDER"
        const val ACTION_SNOOZE_REMINDER = "com.example.ACTION_SNOOZE_MATCH_REMINDER"
        const val ACTION_COPY_ROOM_ID = "com.example.ACTION_COPY_ROOM_ID"

        const val EXTRA_TOURNAMENT_ID = "extra_tournament_id"
        const val EXTRA_TOURNAMENT_TITLE = "extra_tournament_title"
        const val EXTRA_SCHEDULED_TIME = "extra_scheduled_time"
        const val EXTRA_SLOT_NUMBER = "extra_slot_number"
        const val EXTRA_TEAM_TYPE = "extra_team_type"
        const val EXTRA_IS_FULL_MAP = "extra_is_full_map"
        const val EXTRA_LEAD_MINUTES = "extra_lead_minutes"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
        const val EXTRA_ROOM_ID = "extra_room_id"
    }
}
