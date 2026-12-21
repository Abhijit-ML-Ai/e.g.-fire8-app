package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Local notification helper for alerting joined players the moment Room ID & Password
 * are revealed, including their assigned Free Fire custom slot number.
 */
object RoomNotificationHelper {
    const val CHANNEL_ID = "room_credentials_alerts"
    private const val CHANNEL_NAME = "Room ID & Password Alerts"
    private const val CHANNEL_DESC = "Alerts when your Free Fire custom Room ID, Password, and Slot # are ready."
    private const val PREFS_NAME = "fire8_room_alerts"
    private const val KEY_ALERTED_IDS = "alerted_tournament_ids"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun getAlertedTournamentIds(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_ALERTED_IDS, emptySet())?.toSet() ?: emptySet()
    }

    fun markTournamentAlerted(context: Context, tournamentId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_ALERTED_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        current.add(tournamentId)
        prefs.edit().putStringSet(KEY_ALERTED_IDS, current).apply()
    }

    fun showRoomReadyNotification(
        context: Context,
        tournamentId: String,
        tournamentTitle: String,
        slotNumber: Long,
        isFullMap: Boolean,
        roomId: String? = null,
        roomPassword: String? = null
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_tournament_id", tournamentId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            tournamentId.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "Room ID & Password Ready!"
        val slotPart = if (isFullMap && slotNumber > 0L) {
            "Your Slot #$slotNumber • Sit in Slot #$slotNumber in Free Fire Custom."
        } else if (slotNumber > 0L) {
            "Your Slot #$slotNumber • Join the custom room now!"
        } else {
            "Join the custom room now!"
        }
        val credsPart = if (!roomId.isNullOrBlank() && !roomPassword.isNullOrBlank()) {
            " ID: $roomId • Pass: $roomPassword"
        } else {
            " Tap to view Room ID & Password."
        }
        val body = "$tournamentTitle — $slotPart$credsPart"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_room)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(tournamentId.hashCode(), notification)
        }
    }
}
