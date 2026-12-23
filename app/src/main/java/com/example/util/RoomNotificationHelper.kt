package com.example.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Local notification helper with LOUD alarm-priority sound & vibration alerts
 * for Room ID & Password reveals, Admin staff action alerts, and APK updates.
 */
object RoomNotificationHelper {
    // New v2 channel IDs so Android applies loud alarm sound, vibration & max importance immediately.
    const val CHANNEL_ID = "fire8_room_alerts_loud_v2"
    const val UPDATE_CHANNEL_ID = "fire8_update_alerts_loud_v2"
    const val ADMIN_CHANNEL_ID = "fire8_admin_alerts_loud_v2"

    private const val LEGACY_CHANNEL_ID = "room_credentials_alerts"
    private const val LEGACY_UPDATE_CHANNEL_ID = "app_update_alerts"
    private const val LEGACY_ADMIN_CHANNEL_ID = "admin_staff_alerts"

    private const val CHANNEL_NAME = "Room ID & Password Alerts (Loud)"
    private const val CHANNEL_DESC = "Loud alerts when your Free Fire custom Room ID, Password, and Slot/Place/Team are ready."
    private const val UPDATE_CHANNEL_NAME = "App Update Alerts (Loud)"
    private const val UPDATE_CHANNEL_DESC = "Loud alerts when a new Fire8 APK version is published to download."
    private const val ADMIN_CHANNEL_NAME = "Admin Staff Alerts (Loud)"
    private const val ADMIN_CHANNEL_DESC = "Loud private Admin-only alerts when Staff approves or rejects a deposit or withdrawal."
    private const val PREFS_NAME = "fire8_room_alerts"
    private const val KEY_ALERTED_IDS = "alerted_tournament_ids"
    private const val KEY_ALERTED_UPDATE_VERSION = "alerted_update_version_key"
    private const val KEY_ALERTED_ADMIN_IDS = "alerted_admin_alert_ids"
    private const val UPDATE_NOTIFICATION_ID = 90081
    private const val BRAND_AMBER_COLOR = 0xFFFFA000.toInt()

    val LOUD_VIBRATION_PATTERN = longArrayOf(0L, 500L, 200L, 500L, 200L, 600L)

    @Volatile
    private var cachedLogoBitmap: Bitmap? = null

    private fun getAppLogoBitmap(context: Context): Bitmap? {
        cachedLogoBitmap?.takeIf { !it.isRecycled }?.let { return it }
        return runCatching {
            val raw = BitmapFactory.decodeResource(
                context.resources,
                R.drawable.app_icon_emblem_1797481281645
            ) ?: return null
            val scaled = Bitmap.createScaledBitmap(raw, 128, 128, true)
            if (scaled !== raw) raw.recycle()
            cachedLogoBitmap = scaled
            scaled
        }.getOrNull()
    }

    private fun getLoudSoundUri(): Uri? =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    private fun loudAudioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    private fun createLoudChannel(
        manager: NotificationManager,
        channelId: String,
        channelName: String,
        channelDesc: String
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (manager.getNotificationChannel(channelId) != null) return
        val soundUri = getLoudSoundUri()
        val channel = NotificationChannel(
            channelId,
            channelName,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = channelDesc
            enableVibration(true)
            vibrationPattern = LOUD_VIBRATION_PATTERN
            enableLights(true)
            lightColor = BRAND_AMBER_COLOR
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            runCatching { setBypassDnd(true) }
            if (soundUri != null) {
                setSound(soundUri, loudAudioAttributes())
            }
        }
        manager.createNotificationChannel(channel)
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            // Clean up old quieter channels so users only see the loud v2 channels.
            runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_ID) }
            runCatching { manager.deleteNotificationChannel(LEGACY_UPDATE_CHANNEL_ID) }
            runCatching { manager.deleteNotificationChannel(LEGACY_ADMIN_CHANNEL_ID) }

            createLoudChannel(manager, CHANNEL_ID, CHANNEL_NAME, CHANNEL_DESC)
            createLoudChannel(manager, UPDATE_CHANNEL_ID, UPDATE_CHANNEL_NAME, UPDATE_CHANNEL_DESC)
            createLoudChannel(manager, ADMIN_CHANNEL_ID, ADMIN_CHANNEL_NAME, ADMIN_CHANNEL_DESC)
        }
    }

    private fun applyLoudAlertDefaults(builder: NotificationCompat.Builder): NotificationCompat.Builder {
        val soundUri = getLoudSoundUri()
        return builder
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(LOUD_VIBRATION_PATTERN)
            .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
            .setOnlyAlertOnce(false)
            .apply {
                if (soundUri != null) {
                    setSound(soundUri)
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

    fun getAlertedUpdateVersionKey(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_ALERTED_UPDATE_VERSION, null)
    }

    fun markUpdateAlerted(context: Context, versionKey: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ALERTED_UPDATE_VERSION, versionKey).apply()
    }

    fun getAlertedAdminAlertIds(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_ALERTED_ADMIN_IDS, emptySet())?.toSet() ?: emptySet()
    }

    fun markAdminAlertNotified(context: Context, alertId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_ALERTED_ADMIN_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        current.add(alertId)
        val trimmed = if (current.size > 150) current.toList().takeLast(100).toSet() else current
        prefs.edit().putStringSet(KEY_ALERTED_ADMIN_IDS, trimmed).apply()
    }

    fun showAdminStaffActionNotification(
        context: Context,
        alertId: String,
        action: String,
        txType: String,
        amount: Long,
        playerName: String,
        staffName: String,
        note: String
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_admin_alerts", true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alertId.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val verb = when (action.uppercase()) {
            "APPROVED" -> "approved"
            "REJECTED" -> "rejected"
            else -> "processed"
        }
        val typeLabel = if (txType.equals("WITHDRAWAL", ignoreCase = true)) "withdrawal" else "deposit"
        val title = "Admin Alert: Staff $verb $typeLabel (₹$amount)"
        val body = buildString {
            append("${staffName.ifBlank { "Staff" }} $verb ₹$amount $typeLabel for ${playerName.ifBlank { "Player" }}.")
            if (note.isNotBlank()) append(" Note: $note")
        }

        val notification = applyLoudAlertDefaults(
            NotificationCompat.Builder(context, ADMIN_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_room)
                .setColor(BRAND_AMBER_COLOR)
                .setLargeIcon(getAppLogoBitmap(context))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
        ).build()

        runCatching {
            NotificationManagerCompat.from(context).notify(alertId.hashCode(), notification)
        }
    }

    fun showAppUpdateNotification(
        context: Context,
        versionName: String,
        versionCode: Long,
        message: String,
        downloadUrl: String,
        isMandatory: Boolean
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isMandatory) {
            "Fire8 Update Required (v$versionName)"
        } else {
            "New Fire8 Update Available (v$versionName)"
        }
        val cleanMsg = message.trim().ifBlank {
            "Build $versionCode is ready to download. Tap Update Now to install the latest version."
        }
        val body = "v$versionName (Build $versionCode) • $cleanMsg"

        val builder = applyLoudAlertDefaults(
            NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_room)
                .setColor(BRAND_AMBER_COLOR)
                .setLargeIcon(getAppLogoBitmap(context))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(openAppPendingIntent)
        )

        val normalizedUrl = downloadUrl.trim()
        if (normalizedUrl.startsWith("https://", ignoreCase = true) ||
            normalizedUrl.startsWith("http://", ignoreCase = true)
        ) {
            val startInAppUpdateIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("start_in_app_update", true)
            }
            val startInAppUpdatePendingIntent = PendingIntent.getActivity(
                context,
                UPDATE_NOTIFICATION_ID + 1,
                startInAppUpdateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_notification_room,
                "Update Now",
                startInAppUpdatePendingIntent
            )
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(UPDATE_NOTIFICATION_ID, builder.build())
        }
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

        val notification = applyLoudAlertDefaults(
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_room)
                .setColor(BRAND_AMBER_COLOR)
                .setLargeIcon(getAppLogoBitmap(context))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
        ).build()

        runCatching {
            NotificationManagerCompat.from(context).notify(tournamentId.hashCode(), notification)
        }
    }
}
