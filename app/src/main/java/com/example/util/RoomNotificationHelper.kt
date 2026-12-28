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
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ui.components.BannerTarget
import com.example.ui.components.BannerTone
import com.example.ui.components.InAppBannerAlert
import com.example.ui.components.InAppNotificationBus

/**
 * Clean, reliable eSewa / YouTube style heads-up notifications that ALWAYS pop down
 * from the upper side of the screen (in background AND via floating top banner when app is open).
 * Uses native NotificationCompat.BigTextStyle so it renders flawlessly across all Android versions,
 * OEM ROMs (Samsung, Xiaomi, Realme, Oppo, Vivo, Pixel), Light mode, and Dark mode.
 */
object RoomNotificationHelper {
    // v3 channel IDs so Android cleanly applies high-priority heads-up banner, sound & vibration.
    const val CHANNEL_ID = "fire8_room_heads_up_v3"
    const val REMINDER_CHANNEL_ID = "fire8_reminder_heads_up_v3"
    const val UPDATE_CHANNEL_ID = "fire8_update_heads_up_v3"
    const val ADMIN_CHANNEL_ID = "fire8_admin_heads_up_v3"
    const val MONITOR_CHANNEL_ID = "fire8_live_monitor_quiet_v1"

    private val OBSOLETE_CHANNELS = listOf(
        "room_credentials_alerts",
        "app_update_alerts",
        "admin_staff_alerts",
        "fire8_room_alerts_loud_v2",
        "fire8_match_reminders_loud_v2",
        "fire8_update_alerts_loud_v2",
        "fire8_admin_alerts_loud_v2"
    )

    private const val CHANNEL_NAME = "Room ID & New Matches"
    private const val CHANNEL_DESC = "Pop-up alerts from the top when Room ID & Password or new matches are published."
    private const val REMINDER_CHANNEL_NAME = "Match Reminders"
    private const val REMINDER_CHANNEL_DESC = "Pop-up loud reminders before your joined Free Fire custom room starts."
    private const val UPDATE_CHANNEL_NAME = "App Updates"
    private const val UPDATE_CHANNEL_DESC = "Pop-up alerts when a new Fire8 update is ready to install."
    private const val ADMIN_CHANNEL_NAME = "Admin Staff Alerts"
    private const val ADMIN_CHANNEL_DESC = "Private Admin pop-up alerts for Staff deposit and withdrawal actions."

    private const val PREFS_NAME = "fire8_room_alerts"
    private const val KEY_ALERTED_IDS = "alerted_tournament_ids"
    private const val KEY_ALERTED_UPDATE_VERSION = "alerted_update_version_key"
    private const val KEY_ALERTED_ADMIN_IDS = "alerted_admin_alert_ids"
    private const val KEY_SEEN_PUBLIC_IDS = "seen_public_tournament_ids"
    private const val KEY_SEEN_PUBLIC_SEEDED = "seen_public_tournaments_seeded"
    private const val UPDATE_NOTIFICATION_ID = 90081
    private const val PREVIEW_NOTIFICATION_ID = 90099
    const val MONITOR_NOTIFICATION_ID = 90077

    const val COLOR_AMBER = 0xFFE5A124.toInt()
    const val COLOR_CYAN = 0xFF4B8EC2.toInt()
    const val COLOR_CRIMSON = 0xFFE64556.toInt()
    const val COLOR_EMERALD = 0xFF2EA87E.toInt()

    val LOUD_VIBRATION_PATTERN = longArrayOf(0L, 450L, 180L, 450L, 180L, 500L)

    @Volatile
    private var cachedLogoBitmap: Bitmap? = null

    /**
     * Circular Fire8 app logo large icon (matches eSewa / YouTube rounded notification avatars).
     */
    private fun getAppLogoBitmap(context: Context): Bitmap? {
        cachedLogoBitmap?.takeIf { !it.isRecycled }?.let { return it }
        return runCatching {
            val raw = BitmapFactory.decodeResource(
                context.resources,
                R.drawable.app_icon_emblem_1797481281645
            ) ?: return null
            val size = 128
            val scaled = Bitmap.createScaledBitmap(raw, size, size, true)
            if (scaled !== raw) raw.recycle()

            val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val rect = RectF(0f, 0f, size.toFloat(), size.toFloat())
            canvas.drawOval(rect, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(scaled, 0f, 0f, paint)
            scaled.recycle()

            cachedLogoBitmap = output
            output
        }.getOrNull()
    }

    private fun getNotificationSoundUri(): Uri? =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

    private fun loudHeadsUpAudioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    private fun createHeadsUpChannel(
        manager: NotificationManager,
        channelId: String,
        channelName: String,
        channelDesc: String,
        lightColorArgb: Int
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (manager.getNotificationChannel(channelId) != null) return
        val soundUri = getNotificationSoundUri()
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
            setShowBadge(true)
            runCatching { setBypassDnd(true) }
            if (soundUri != null) {
                setSound(soundUri, loudHeadsUpAudioAttributes())
            }
        }
        manager.createNotificationChannel(channel)
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            OBSOLETE_CHANNELS.forEach { oldId ->
                runCatching { manager.deleteNotificationChannel(oldId) }
            }

            createHeadsUpChannel(manager, CHANNEL_ID, CHANNEL_NAME, CHANNEL_DESC, COLOR_AMBER)
            createHeadsUpChannel(manager, REMINDER_CHANNEL_ID, REMINDER_CHANNEL_NAME, REMINDER_CHANNEL_DESC, COLOR_CYAN)
            createHeadsUpChannel(manager, UPDATE_CHANNEL_ID, UPDATE_CHANNEL_NAME, UPDATE_CHANNEL_DESC, COLOR_EMERALD)
            createHeadsUpChannel(manager, ADMIN_CHANNEL_ID, ADMIN_CHANNEL_NAME, ADMIN_CHANNEL_DESC, COLOR_CRIMSON)

            if (manager.getNotificationChannel(MONITOR_CHANNEL_ID) == null) {
                val quietChannel = NotificationChannel(
                    MONITOR_CHANNEL_ID,
                    "Live Background Alert Sync",
                    NotificationManager.IMPORTANCE_MIN
                ).apply {
                    description = "Keeps Fire8 alert listener active so Room IDs and new matches notify you immediately even when minimized."
                    setShowBadge(false)
                    enableVibration(false)
                    enableLights(false)
                    setSound(null, null)
                }
                manager.createNotificationChannel(quietChannel)
            }
        }
    }

    fun buildForegroundMonitorNotification(context: Context): Notification {
        ensureChannel(context)
        val openPending = PendingIntent.getActivity(
            context,
            MONITOR_NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, MONITOR_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_room)
            .setColor(COLOR_CRIMSON)
            .setContentTitle("Fire8 Live Alerts Active")
            .setContentText("Watching for Room ID & Password and new matches")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openPending)
            .build()
    }

    private fun buildHeadsUpBase(
        context: Context,
        channelId: String,
        accentColor: Int,
        subText: String,
        title: String,
        shortBody: String,
        expandedBody: String,
        contentIntent: PendingIntent
    ): NotificationCompat.Builder {
        val soundUri = getNotificationSoundUri()
        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_room)
            .setLargeIcon(getAppLogoBitmap(context))
            .setColor(accentColor)
            .setSubText(subText)
            .setContentTitle(title)
            .setContentText(shortBody)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(expandedBody)
                    .setSummaryText("Fire8 • $subText")
            )
            .setTicker("$title — $shortBody")
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(LOUD_VIBRATION_PATTERN)
            .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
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

    fun areSystemNotificationsEnabled(context: Context): Boolean =
        hasNotificationPermission(context) &&
            runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }.getOrDefault(false)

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

    fun isPublicTournamentsSeeded(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SEEN_PUBLIC_SEEDED, false)

    fun getSeenPublicTournamentIds(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_SEEN_PUBLIC_IDS, emptySet())?.toSet() ?: emptySet()

    fun addSeenPublicTournamentIds(context: Context, ids: Collection<String>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_SEEN_PUBLIC_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        current.addAll(ids.filter { it.isNotBlank() })
        val trimmed = if (current.size > 250) current.toList().takeLast(180).toSet() else current
        prefs.edit()
            .putStringSet(KEY_SEEN_PUBLIC_IDS, trimmed)
            .putBoolean(KEY_SEEN_PUBLIC_SEEDED, true)
            .apply()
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
        val verb = when (action.uppercase()) {
            "APPROVED" -> "approved"
            "REJECTED" -> "rejected"
            else -> "processed"
        }
        val typeLabel = if (txType.equals("WITHDRAWAL", ignoreCase = true)) "Withdrawal" else "Deposit"
        val title = "₹$amount $typeLabel $verb"
        val shortBody = "${staffName.ifBlank { "Staff" }} $verb for ${playerName.ifBlank { "Player" }}"
        val expandedBody = buildString {
            append("${staffName.ifBlank { "Staff" }} $verb ₹$amount ${typeLabel.lowercase()} for ${playerName.ifBlank { "Player" }}.")
            if (note.isNotBlank()) append("\nNote: $note")
            append("\nTap to open Admin Alerts.")
        }

        NotificationInboxStore.record(
            context = context,
            id = "admin_$alertId",
            type = InboxNotificationType.ADMIN,
            title = title,
            message = shortBody
        )
        InAppNotificationBus.show(
            InAppBannerAlert(
                id = "admin_$alertId",
                tag = "ADMIN ALERT",
                title = title,
                message = shortBody,
                tone = BannerTone.ADMIN,
                target = BannerTarget.OPEN_ADMIN_ALERTS
            )
        )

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

        val notification = buildHeadsUpBase(
            context = context,
            channelId = ADMIN_CHANNEL_ID,
            accentColor = COLOR_CRIMSON,
            subText = "ADMIN ALERT",
            title = title,
            shortBody = shortBody,
            expandedBody = expandedBody,
            contentIntent = pendingIntent
        )
            .addAction(R.drawable.ic_notification_room, "View Alerts", pendingIntent)
            .build()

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
        val title = if (isMandatory) {
            "Fire8 Update Required (v$versionName)"
        } else {
            "New Fire8 Update (v$versionName)"
        }
        val cleanMsg = message.trim().ifBlank {
            "Build $versionCode is ready to install right inside Fire8."
        }
        val expandedBody = "$cleanMsg\nTap Update Now to download and install automatically."

        NotificationInboxStore.record(
            context = context,
            id = "update_${versionCode}_$versionName",
            type = InboxNotificationType.UPDATE,
            title = title,
            message = cleanMsg
        )
        InAppNotificationBus.show(
            InAppBannerAlert(
                id = "update_${versionCode}_$versionName",
                tag = if (isMandatory) "UPDATE REQUIRED" else "UPDATE LIVE",
                title = title,
                message = cleanMsg,
                tone = BannerTone.UPDATE,
                target = BannerTarget.OPEN_UPDATE
            )
        )

        if (!hasNotificationPermission(context)) return

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("start_in_app_update", true)
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = buildHeadsUpBase(
            context = context,
            channelId = UPDATE_CHANNEL_ID,
            accentColor = COLOR_EMERALD,
            subText = if (isMandatory) "REQUIRED UPDATE" else "APP UPDATE",
            title = title,
            shortBody = cleanMsg,
            expandedBody = expandedBody,
            contentIntent = openAppPendingIntent
        )

        val normalizedUrl = downloadUrl.trim()
        if (normalizedUrl.startsWith("https://", ignoreCase = true) ||
            normalizedUrl.startsWith("http://", ignoreCase = true)
        ) {
            builder.addAction(
                R.drawable.ic_notification_room,
                "Update Now",
                openAppPendingIntent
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
        roomPassword: String? = null,
        teamType: String = ""
    ) {
        ensureChannel(context)
        val unitLabel = when (teamType.trim().uppercase()) {
            "DUO", "2V2" -> "Place"
            "TRIO", "3V3", "SQUAD", "4V4" -> if (isFullMap) "Team" else "Slot"
            else -> "Slot"
        }
        val positionText = if (slotNumber > 0L) "$unitLabel #$slotNumber" else "Joined Match"
        val title = "Room ID Ready • $positionText"
        val shortBody = if (!roomId.isNullOrBlank() && !roomPassword.isNullOrBlank()) {
            "$tournamentTitle — ID: $roomId • Pass: $roomPassword"
        } else {
            "$tournamentTitle — Tap to open Room ID & Password now!"
        }
        val expandedBody = buildString {
            append(tournamentTitle)
            if (isFullMap && slotNumber > 0L) {
                append("\nSit in $unitLabel #$slotNumber inside Free Fire Custom.")
            } else if (slotNumber > 0L) {
                append("\nYour position: $unitLabel #$slotNumber.")
            }
            if (!roomId.isNullOrBlank() && !roomPassword.isNullOrBlank()) {
                append("\nRoom ID: $roomId\nPassword: $roomPassword")
            } else {
                append("\nTap to view Room ID & Password immediately.")
            }
        }

        NotificationInboxStore.record(
            context = context,
            id = "room_$tournamentId",
            type = InboxNotificationType.ROOM,
            title = title,
            message = shortBody,
            tournamentId = tournamentId
        )
        InAppNotificationBus.show(
            InAppBannerAlert(
                id = "room_$tournamentId",
                tag = "ROOM LIVE",
                title = title,
                message = shortBody,
                tone = BannerTone.ROOM,
                target = BannerTarget.OPEN_TOURNAMENT,
                tournamentId = tournamentId
            )
        )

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

        val builder = buildHeadsUpBase(
            context = context,
            channelId = CHANNEL_ID,
            accentColor = COLOR_AMBER,
            subText = "ROOM LIVE",
            title = title,
            shortBody = shortBody,
            expandedBody = expandedBody,
            contentIntent = pendingIntent
        ).addAction(R.drawable.ic_notification_room, "Open Room", pendingIntent)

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

        runCatching {
            NotificationManagerCompat.from(context).notify(tournamentId.hashCode(), builder.build())
        }
    }

    fun showNewMatchPublishedNotification(
        context: Context,
        tournamentId: String,
        tournamentTitle: String,
        teamType: String,
        entryFee: Long,
        winningPrize: Long,
        scheduledTimeText: String
    ) {
        ensureChannel(context)
        val title = "New Match Published!"
        val shortBody = "$tournamentTitle ($teamType) • Win ₹$winningPrize • Entry ₹$entryFee"
        val expandedBody = buildString {
            append("$tournamentTitle • $teamType")
            append("\nWin Prize: ₹$winningPrize  |  Entry Fee: ₹$entryFee")
            if (scheduledTimeText.isNotBlank()) append("\nStarts: $scheduledTimeText")
            append("\nTap to join right now!")
        }

        NotificationInboxStore.record(
            context = context,
            id = "new_match_$tournamentId",
            type = InboxNotificationType.NEW_MATCH,
            title = title,
            message = shortBody,
            tournamentId = tournamentId
        )
        InAppNotificationBus.show(
            InAppBannerAlert(
                id = "new_match_$tournamentId",
                tag = "NEW MATCH",
                title = title,
                message = shortBody,
                tone = BannerTone.ROOM,
                target = BannerTarget.OPEN_TOURNAMENT,
                tournamentId = tournamentId
            )
        )

        if (!hasNotificationPermission(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_tournament_id", tournamentId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("new_$tournamentId").hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = buildHeadsUpBase(
            context = context,
            channelId = CHANNEL_ID,
            accentColor = COLOR_AMBER,
            subText = "NEW MATCH",
            title = title,
            shortBody = shortBody,
            expandedBody = expandedBody,
            contentIntent = pendingIntent
        )
            .addAction(R.drawable.ic_notification_room, "Join Now", pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(("new_$tournamentId").hashCode(), notification)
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
        val unitLabel = when (teamType.trim().uppercase()) {
            "DUO", "2V2" -> "Place"
            "TRIO", "3V3", "SQUAD", "4V4" -> if (isFullMap) "Team" else "Slot"
            else -> "Slot"
        }
        val slotText = if (slotNumber > 0L) "$unitLabel #$slotNumber" else "Joined Match"
        val title = "Match Starting Soon • ${leadLabel.ifBlank { "REMINDER" }}"
        val shortBody = "${tournamentTitle.ifBlank { "Custom Match" }} • $slotText • Tap to open!"
        val expandedBody = buildString {
            append(tournamentTitle.ifBlank { "Fire8 Custom Match" })
            append("\nYour position: $slotText")
            if (scheduledTimeText.isNotBlank()) append("\nMatch Time: $scheduledTimeText")
            append("\nOpen Free Fire and check Fire8 for Room ID & Password!")
        }

        NotificationInboxStore.record(
            context = context,
            id = "rem_$tournamentId",
            type = InboxNotificationType.REMINDER,
            title = title,
            message = shortBody,
            tournamentId = tournamentId
        )
        InAppNotificationBus.show(
            InAppBannerAlert(
                id = "rem_$tournamentId",
                tag = "REMINDER",
                title = title,
                message = shortBody,
                tone = BannerTone.REMINDER,
                target = BannerTarget.OPEN_TOURNAMENT,
                tournamentId = tournamentId
            )
        )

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

        val notification = buildHeadsUpBase(
            context = context,
            channelId = REMINDER_CHANNEL_ID,
            accentColor = COLOR_CYAN,
            subText = "MATCH REMINDER",
            title = title,
            shortBody = shortBody,
            expandedBody = expandedBody,
            contentIntent = openPending
        )
            .addAction(R.drawable.ic_notification_room, "Open Match", openPending)
            .addAction(R.drawable.ic_notification_room, "Snooze 5m", snoozePending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }

    fun showPreviewStyledNotification(context: Context) {
        ensureChannel(context)
        val title = "Room ID Ready • Place #6"
        val shortBody = "Bermuda Duo Custom #1 — ID: 482910 • Pass: FIRE8"
        val expandedBody = "Bermuda Duo Custom #1\nSit in Place #6 inside Free Fire Custom.\nRoom ID: 482910\nPassword: FIRE8\nHeads-up top notifications & in-app alerts are working!"

        val previewId = "preview_${System.currentTimeMillis()}"
        NotificationInboxStore.record(
            context = context,
            id = previewId,
            type = InboxNotificationType.ROOM,
            title = title,
            message = shortBody
        )
        InAppNotificationBus.show(
            InAppBannerAlert(
                id = previewId,
                tag = "LIVE PREVIEW",
                title = title,
                message = shortBody,
                tone = BannerTone.ROOM,
                target = BannerTarget.OPEN_APP
            )
        )

        if (!hasNotificationPermission(context)) return

        val openPending = PendingIntent.getActivity(
            context,
            PREVIEW_NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = buildHeadsUpBase(
            context = context,
            channelId = CHANNEL_ID,
            accentColor = COLOR_AMBER,
            subText = "ROOM LIVE",
            title = title,
            shortBody = shortBody,
            expandedBody = expandedBody,
            contentIntent = openPending
        )
            .addAction(R.drawable.ic_notification_room, "Open Fire8", openPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(PREVIEW_NOTIFICATION_ID, notification)
        }
    }
}
