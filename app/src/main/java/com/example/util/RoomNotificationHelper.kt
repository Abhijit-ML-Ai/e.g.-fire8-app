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
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Local notification helper with unique Fire8 tactical HUD custom style (collapsed & expanded RemoteViews),
 * loud alarm-priority sound & vibration channels, and action buttons (Copy ID, Snooze 5m, Update Now).
 */
object RoomNotificationHelper {
    // New v2 channel IDs so Android applies loud alarm sound, vibration & max importance immediately.
    const val CHANNEL_ID = "fire8_room_alerts_loud_v2"
    const val REMINDER_CHANNEL_ID = "fire8_match_reminders_loud_v2"
    const val UPDATE_CHANNEL_ID = "fire8_update_alerts_loud_v2"
    const val ADMIN_CHANNEL_ID = "fire8_admin_alerts_loud_v2"

    private const val LEGACY_CHANNEL_ID = "room_credentials_alerts"
    private const val LEGACY_UPDATE_CHANNEL_ID = "app_update_alerts"
    private const val LEGACY_ADMIN_CHANNEL_ID = "admin_staff_alerts"

    private const val CHANNEL_NAME = "Room ID & Password Alerts (Loud)"
    private const val CHANNEL_DESC = "Loud Fire8 HUD alerts when your custom Room ID, Password, and Slot/Place/Team are ready."
    private const val REMINDER_CHANNEL_NAME = "Match Reminders (Loud)"
    private const val REMINDER_CHANNEL_DESC = "Loud pre-match reminders before your joined Free Fire custom room starts."
    private const val UPDATE_CHANNEL_NAME = "App Update Alerts (Loud)"
    private const val UPDATE_CHANNEL_DESC = "Loud alerts when a new Fire8 APK version is published to download."
    private const val ADMIN_CHANNEL_NAME = "Admin Staff Alerts (Loud)"
    private const val ADMIN_CHANNEL_DESC = "Loud private Admin-only alerts when Staff approves or rejects a deposit or withdrawal."

    private const val PREFS_NAME = "fire8_room_alerts"
    private const val KEY_ALERTED_IDS = "alerted_tournament_ids"
    private const val KEY_ALERTED_UPDATE_VERSION = "alerted_update_version_key"
    private const val KEY_ALERTED_ADMIN_IDS = "alerted_admin_alert_ids"
    private const val UPDATE_NOTIFICATION_ID = 90081
    private const val PREVIEW_NOTIFICATION_ID = 90099

    const val COLOR_AMBER = 0xFFFFC107.toInt()
    const val COLOR_CYAN = 0xFF00E5FF.toInt()
    const val COLOR_CRIMSON = 0xFFFF5252.toInt()
    const val COLOR_EMERALD = 0xFF00E676.toInt()

    val LOUD_VIBRATION_PATTERN = longArrayOf(0L, 500L, 200L, 500L, 200L, 600L)

    private enum class HudStyle(
        val accentBarRes: Int,
        val pillBgRes: Int,
        val accentColor: Int
    ) {
        AMBER(R.drawable.bg_notif_accent_amber, R.drawable.bg_notif_pill_amber, COLOR_AMBER),
        CYAN(R.drawable.bg_notif_accent_cyan, R.drawable.bg_notif_pill_cyan, COLOR_CYAN),
        CRIMSON(R.drawable.bg_notif_accent_crimson, R.drawable.bg_notif_pill_crimson, COLOR_CRIMSON),
        EMERALD(R.drawable.bg_notif_accent_emerald, R.drawable.bg_notif_pill_emerald, COLOR_EMERALD)
    }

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
        channelDesc: String,
        lightColorArgb: Int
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
            lightColor = lightColorArgb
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
            runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_ID) }
            runCatching { manager.deleteNotificationChannel(LEGACY_UPDATE_CHANNEL_ID) }
            runCatching { manager.deleteNotificationChannel(LEGACY_ADMIN_CHANNEL_ID) }

            createLoudChannel(manager, CHANNEL_ID, CHANNEL_NAME, CHANNEL_DESC, COLOR_AMBER)
            createLoudChannel(manager, REMINDER_CHANNEL_ID, REMINDER_CHANNEL_NAME, REMINDER_CHANNEL_DESC, COLOR_CYAN)
            createLoudChannel(manager, UPDATE_CHANNEL_ID, UPDATE_CHANNEL_NAME, UPDATE_CHANNEL_DESC, COLOR_EMERALD)
            createLoudChannel(manager, ADMIN_CHANNEL_ID, ADMIN_CHANNEL_NAME, ADMIN_CHANNEL_DESC, COLOR_CRIMSON)
        }
    }

    private fun applyLoudAlertDefaults(
        builder: NotificationCompat.Builder,
        accentColor: Int
    ): NotificationCompat.Builder {
        val soundUri = getLoudSoundUri()
        return builder
            .setSmallIcon(R.drawable.ic_notification_room)
            .setColor(accentColor)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(LOUD_VIBRATION_PATTERN)
            .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .apply {
                if (soundUri != null) {
                    setSound(soundUri)
                }
            }
    }

    private fun applyUniqueHudStyle(
        context: Context,
        builder: NotificationCompat.Builder,
        style: HudStyle,
        badgeText: String,
        subtitleText: String,
        chipText: String,
        title: String,
        body: String,
        box1Label: String,
        box1Value: String,
        box2Label: String,
        box2Value: String,
        footerText: String
    ): NotificationCompat.Builder {
        val logo = getAppLogoBitmap(context)
        val built = runCatching {
            val collapsed = RemoteViews(context.packageName, R.layout.notification_fire8_collapsed).apply {
                setInt(R.id.notif_accent_bar, "setBackgroundResource", style.accentBarRes)
                setInt(R.id.notif_badge, "setBackgroundResource", style.pillBgRes)
                setTextColor(R.id.notif_badge, style.accentColor)
                setTextViewText(R.id.notif_badge, badgeText)
                setTextViewText(R.id.notif_title, title)
                setTextViewText(R.id.notif_body, body)
                setTextViewText(R.id.notif_chip, chipText)
                setTextColor(R.id.notif_chip, style.accentColor)
                if (logo != null) setImageViewBitmap(R.id.notif_logo, logo)
            }

            val expanded = RemoteViews(context.packageName, R.layout.notification_fire8_expanded).apply {
                setInt(R.id.notif_exp_accent_bar, "setBackgroundResource", style.accentBarRes)
                setInt(R.id.notif_exp_badge, "setBackgroundResource", style.pillBgRes)
                setTextColor(R.id.notif_exp_badge, style.accentColor)
                setTextViewText(R.id.notif_exp_badge, badgeText)
                setTextViewText(R.id.notif_exp_subtitle, subtitleText)
                setTextViewText(R.id.notif_exp_chip, chipText)
                setTextColor(R.id.notif_exp_chip, style.accentColor)
                setTextViewText(R.id.notif_exp_title, title)
                setTextViewText(R.id.notif_exp_body, body)
                if (box1Label.isBlank() && box2Label.isBlank()) {
                    setViewVisibility(R.id.notif_exp_meta_row, View.GONE)
                } else {
                    setViewVisibility(R.id.notif_exp_meta_row, View.VISIBLE)
                    setTextViewText(R.id.notif_exp_box1_label, box1Label)
                    setTextViewText(R.id.notif_exp_box1_value, box1Value)
                    setTextViewText(R.id.notif_exp_box2_label, box2Label)
                    setTextViewText(R.id.notif_exp_box2_value, box2Value)
                }
                setTextViewText(R.id.notif_exp_footer, footerText)
                if (logo != null) setImageViewBitmap(R.id.notif_exp_logo, logo)
            }

            builder
                .setCustomContentView(collapsed)
                .setCustomBigContentView(expanded)
                .setCustomHeadsUpContentView(collapsed)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
        }.getOrNull()

        return built ?: builder
            .setLargeIcon(logo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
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
        val trimmed = if (current.size > 150) current.toList().takeLast(100).toSet() else current
        prefs.edit().putStringSet(KEY_ALERTED_IDS, trimmed).apply()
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
        val typeLabel = if (txType.equals("WITHDRAWAL", ignoreCase = true)) "Withdrawal" else "Deposit"
        val title = "Staff $verb $typeLabel"
        val body = buildString {
            append("${staffName.ifBlank { "Staff" }} $verb ₹$amount ${typeLabel.lowercase()} for ${playerName.ifBlank { "Player" }}.")
            if (note.isNotBlank()) append(" Note: $note")
        }

        val builder = applyLoudAlertDefaults(
            NotificationCompat.Builder(context, ADMIN_CHANNEL_ID)
                .setContentTitle("Admin Alert: $title (₹$amount)")
                .setContentText(body)
                .setContentIntent(pendingIntent)
                .addAction(R.drawable.ic_notification_room, "View Alerts", pendingIntent),
            COLOR_CRIMSON
        )

        applyUniqueHudStyle(
            context = context,
            builder = builder,
            style = HudStyle.CRIMSON,
            badgeText = "ADMIN ALERT",
            subtitleText = "STAFF WALLET ACTION",
            chipText = "₹$amount",
            title = title,
            body = body,
            box1Label = "PLAYER",
            box1Value = playerName.ifBlank { "Player" },
            box2Label = "STAFF",
            box2Value = staffName.ifBlank { "Staff" },
            footerText = "PRIVATE ADMIN ONLY • TAP TO REVIEW"
        )

        runCatching {
            NotificationManagerCompat.from(context).notify(alertId.hashCode(), builder.build())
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
            "Fire8 Update Required"
        } else {
            "New Fire8 Update Available"
        }
        val cleanMsg = message.trim().ifBlank {
            "Build $versionCode is ready to install inside Fire8."
        }
        val body = "v$versionName (Build $versionCode) • $cleanMsg"

        val builder = applyLoudAlertDefaults(
            NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
                .setContentTitle("$title (v$versionName)")
                .setContentText(body)
                .setContentIntent(openAppPendingIntent),
            COLOR_EMERALD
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

        applyUniqueHudStyle(
            context = context,
            builder = builder,
            style = HudStyle.EMERALD,
            badgeText = if (isMandatory) "REQUIRED" else "UPDATE LIVE",
            subtitleText = "IN-APP APK INSTALLER",
            chipText = "v$versionName",
            title = title,
            body = cleanMsg,
            box1Label = "VERSION",
            box1Value = "v$versionName",
            box2Label = "BUILD",
            box2Value = "#$versionCode",
            footerText = "NO BROWSER NEEDED • TAP TO UPDATE"
        )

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
        roomPassword: String? = null,
        teamType: String = ""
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

        val unitUpper = when (teamType.trim().uppercase()) {
            "DUO", "2V2" -> "PLACE"
            "TRIO", "3V3", "SQUAD", "4V4" -> if (isFullMap) "TEAM" else "SLOT"
            else -> "SLOT"
        }
        val chipText = if (slotNumber > 0L) "$unitUpper #$slotNumber" else "JOIN NOW"
        val title = "Room ID & Password Ready!"
        val slotText = if (isFullMap && slotNumber > 0L) {
            "Sit in $unitUpper #$slotNumber in Free Fire Custom."
        } else if (slotNumber > 0L) {
            "Join your $unitUpper #$slotNumber inside Free Fire."
        } else {
            "Open Fire8 and join the custom room right now!"
        }
        val body = "$tournamentTitle • $slotText"

        val builder = applyLoudAlertDefaults(
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(pendingIntent)
                .addAction(R.drawable.ic_notification_room, "Open Room", pendingIntent),
            COLOR_AMBER
        )

        if (!roomId.isNullOrBlank()) {
            val copyIntent = Intent(context, MatchReminderReceiver::class.java).apply {
                action = MatchReminderReceiver.ACTION_COPY_ROOM_ID
                putExtra(MatchReminderReceiver.EXTRA_ROOM_ID, roomId)
            }
            val copyPending = PendingIntent.getBroadcast(
                context,
                (tournamentId + "_copy").hashCode(),
                copyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(R.drawable.ic_notification_room, "Copy ID", copyPending)
        }

        applyUniqueHudStyle(
            context = context,
            builder = builder,
            style = HudStyle.AMBER,
            badgeText = "ROOM LIVE",
            subtitleText = if (isFullMap) "FULL MAP CUSTOM MATCH" else "CLASH SQUAD CUSTOM",
            chipText = chipText,
            title = tournamentTitle.ifBlank { title },
            body = slotText,
            box1Label = "ROOM ID",
            box1Value = roomId?.takeIf { it.isNotBlank() } ?: "Tap to view",
            box2Label = "PASSWORD",
            box2Value = roomPassword?.takeIf { it.isNotBlank() } ?: "Secured",
            footerText = "LOUD ALARM • ENTER BEFORE MATCH LOCKS"
        )

        runCatching {
            NotificationManagerCompat.from(context).notify(tournamentId.hashCode(), builder.build())
        }
    }

    fun showMatchReminderNotification(
        context: Context,
        tournamentId: String,
        tournamentTitle: String,
        slotNumber: Long,
        teamType: String,
        isFullMap: Boolean,
        scheduledTimeText: String,
        leadLabel: String
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val notifId = ("rem_$tournamentId").hashCode()
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_tournament_id", tournamentId)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, MatchReminderReceiver::class.java).apply {
            action = MatchReminderReceiver.ACTION_SNOOZE_REMINDER
            putExtra(MatchReminderReceiver.EXTRA_TOURNAMENT_ID, tournamentId)
            putExtra(MatchReminderReceiver.EXTRA_TOURNAMENT_TITLE, tournamentTitle)
            putExtra(MatchReminderReceiver.EXTRA_SLOT_NUMBER, slotNumber)
            putExtra(MatchReminderReceiver.EXTRA_TEAM_TYPE, teamType)
            putExtra(MatchReminderReceiver.EXTRA_IS_FULL_MAP, isFullMap)
            putExtra(MatchReminderReceiver.EXTRA_SCHEDULED_TIME, scheduledTimeText)
            putExtra(MatchReminderReceiver.EXTRA_NOTIF_ID, notifId)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            ("snooze_$tournamentId").hashCode(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val unitUpper = when (teamType.trim().uppercase()) {
            "DUO", "2V2" -> "PLACE"
            "TRIO", "3V3", "SQUAD", "4V4" -> if (isFullMap) "TEAM" else "SLOT"
            else -> "SLOT"
        }
        val slotValue = if (slotNumber > 0L) "$unitUpper #$slotNumber" else "JOINED"
        val title = if (tournamentTitle.isNotBlank()) tournamentTitle else "Match Starting Soon!"
        val body = "Get ready in Free Fire! Room ID & Password drop soon."

        val builder = applyLoudAlertDefaults(
            NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
                .setContentTitle("Match Reminder: $title")
                .setContentText(body)
                .setContentIntent(openPending)
                .addAction(R.drawable.ic_notification_room, "Open Match", openPending)
                .addAction(R.drawable.ic_notification_room, "Snooze 5m", snoozePending),
            COLOR_CYAN
        )

        applyUniqueHudStyle(
            context = context,
            builder = builder,
            style = HudStyle.CYAN,
            badgeText = "REMINDER",
            subtitleText = if (isFullMap) "FULL MAP • $teamType".trimEnd(' ', '•') else "CLASH SQUAD REMINDER",
            chipText = leadLabel.ifBlank { "SOON" }.uppercase(),
            title = title,
            body = body,
            box1Label = "YOUR POSITION",
            box1Value = slotValue,
            box2Label = "MATCH TIME",
            box2Value = scheduledTimeText.ifBlank { "Starting Soon" },
            footerText = "LOUD REMINDER • TAP TO CHECK ROOM"
        )

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        }
    }

    fun showPreviewStyledNotification(context: Context) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val openPending = PendingIntent.getActivity(
            context,
            PREVIEW_NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = applyLoudAlertDefaults(
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setContentTitle("Fire8 Loud HUD Alert Preview")
                .setContentText("Your background notifications & match reminders are active!")
                .setContentIntent(openPending)
                .addAction(R.drawable.ic_notification_room, "Open Fire8", openPending),
            COLOR_AMBER
        )

        applyUniqueHudStyle(
            context = context,
            builder = builder,
            style = HudStyle.AMBER,
            badgeText = "LIVE PREVIEW",
            subtitleText = "BACKGROUND & REMINDERS ON",
            chipText = "PLACE #6",
            title = "Bermuda Duo Custom #1",
            body = "Background alerts & loud match reminders are ready — even on Home screen!",
            box1Label = "ROOM ID",
            box1Value = "482910",
            box2Label = "PASSWORD",
            box2Value = "FIRE8",
            footerText = "FIRE8 UNIQUE HUD • LOUD ALARM ACTIVE"
        )

        runCatching {
            NotificationManagerCompat.from(context).notify(PREVIEW_NOTIFICATION_ID, builder.build())
        }
    }
}
