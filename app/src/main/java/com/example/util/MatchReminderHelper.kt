package com.example.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.model.Registration
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class MatchReminder(
    val tournamentId: String,
    val title: String,
    val scheduledTimeText: String,
    val triggerAtMillis: Long,
    val slotNumber: Long,
    val teamType: String,
    val isFullMap: Boolean,
    val leadMinutes: Int
)

/**
 * Schedules, stores, cancels, and snoozes loud pre-match reminders using AlarmManager
 * with setAndAllowWhileIdle (Play-policy friendly; no restricted exact-alarm permission needed).
 */
object MatchReminderHelper {
    private const val PREFS_NAME = "fire8_match_reminders"
    private const val KEY_AUTO_REMIND = "auto_remind_joined"
    private const val KEY_LEAD_MINUTES = "default_lead_minutes"
    private const val KEY_REMINDERS_JSON = "scheduled_reminders_json"
    private const val KEY_DISMISSED_AUTO_IDS = "dismissed_auto_reminder_ids"

    const val DEFAULT_LEAD_MINUTES = 5
    val AVAILABLE_LEAD_MINUTES = listOf(DEFAULT_LEAD_MINUTES)

    private val _remindersFlow = MutableStateFlow<List<MatchReminder>>(emptyList())
    val remindersFlow: StateFlow<List<MatchReminder>> = _remindersFlow.asStateFlow()

    /** Auto-reminders for joined matches are always enabled. */
    @Suppress("UNUSED_PARAMETER")
    fun isAutoRemindEnabled(context: Context): Boolean = true

    @Suppress("UNUSED_PARAMETER")
    fun setAutoRemindEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_REMIND, true)
            .apply()
    }

    /** Match reminder alerts always fire 5 minutes before match start. */
    @Suppress("UNUSED_PARAMETER")
    fun getDefaultLeadMinutes(context: Context): Int = DEFAULT_LEAD_MINUTES

    @Suppress("UNUSED_PARAMETER")
    fun setDefaultLeadMinutes(context: Context, minutes: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_LEAD_MINUTES, DEFAULT_LEAD_MINUTES)
            .apply()
    }

    fun getActiveReminders(context: Context, nowMillis: Long = System.currentTimeMillis()): List<MatchReminder> {
        val list = readReminders(context)
            .filter { it.triggerAtMillis > nowMillis - 60_000L }
            .sortedBy { it.triggerAtMillis }
        _remindersFlow.value = list
        return list
    }

    fun hasReminder(context: Context, tournamentId: String, nowMillis: Long = System.currentTimeMillis()): Boolean =
        getActiveReminders(context, nowMillis).any { it.tournamentId == tournamentId }

    fun getReminderFor(context: Context, tournamentId: String): MatchReminder? =
        getActiveReminders(context).firstOrNull { it.tournamentId == tournamentId }

    fun scheduleReminder(context: Context, reminder: MatchReminder, clearDismissed: Boolean = true) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = readReminders(context).filterNot { it.tournamentId == reminder.tournamentId }.toMutableList()
        current.add(reminder)
        writeReminders(context, current)

        if (clearDismissed) {
            val dismissed = prefs.getStringSet(KEY_DISMISSED_AUTO_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
            if (dismissed.remove(reminder.tournamentId)) {
                prefs.edit().putStringSet(KEY_DISMISSED_AUTO_IDS, dismissed).apply()
            }
        }

        scheduleAlarm(context, reminder)
        _remindersFlow.value = current.sortedBy { it.triggerAtMillis }
    }

    fun cancelReminder(context: Context, tournamentId: String, markDismissedAuto: Boolean = true) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val remaining = readReminders(context).filterNot { it.tournamentId == tournamentId }
        writeReminders(context, remaining)

        if (markDismissedAuto) {
            val dismissed = prefs.getStringSet(KEY_DISMISSED_AUTO_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
            dismissed.add(tournamentId)
            val trimmed = if (dismissed.size > 150) dismissed.toList().takeLast(100).toSet() else dismissed
            prefs.edit().putStringSet(KEY_DISMISSED_AUTO_IDS, trimmed).apply()
        }

        cancelAlarm(context, tournamentId)
        _remindersFlow.value = remaining.sortedBy { it.triggerAtMillis }
    }

    fun removeFiredReminder(context: Context, tournamentId: String) {
        val remaining = readReminders(context).filterNot { it.tournamentId == tournamentId }
        writeReminders(context, remaining)
        _remindersFlow.value = remaining.sortedBy { it.triggerAtMillis }
    }

    fun setQuickReminder(
        context: Context,
        tournament: Tournament,
        slotNumber: Long,
        minutesFromNow: Int
    ): MatchReminder {
        val now = System.currentTimeMillis()
        val safeMinutes = minutesFromNow.coerceIn(1, 180)
        val triggerAt = now + safeMinutes * 60_000L
        val reminder = MatchReminder(
            tournamentId = tournament.id,
            title = tournament.title,
            scheduledTimeText = tournament.scheduledTimeText.ifBlank { NepalTimeHelper.formatReminderClock(triggerAt, now) },
            triggerAtMillis = triggerAt,
            slotNumber = slotNumber,
            teamType = tournament.teamType,
            isFullMap = tournament.parsedMode == TournamentMode.FULL_MAP,
            leadMinutes = safeMinutes
        )
        scheduleReminder(context, reminder, clearDismissed = true)
        return reminder
    }

    fun setBeforeStartReminder(
        context: Context,
        tournament: Tournament,
        slotNumber: Long,
        leadMinutes: Int
    ): MatchReminder? {
        val now = System.currentTimeMillis()
        val startMs = NepalTimeHelper.parseScheduleTimeMillis(tournament.scheduledTimeText, now) ?: return null
        val triggerAt = computeTriggerMillis(startMs, leadMinutes, now) ?: return null
        val reminder = MatchReminder(
            tournamentId = tournament.id,
            title = tournament.title,
            scheduledTimeText = tournament.scheduledTimeText,
            triggerAtMillis = triggerAt,
            slotNumber = slotNumber,
            teamType = tournament.teamType,
            isFullMap = tournament.parsedMode == TournamentMode.FULL_MAP,
            leadMinutes = leadMinutes
        )
        scheduleReminder(context, reminder, clearDismissed = true)
        return reminder
    }

    fun autoScheduleForJoinedMatch(
        context: Context,
        tournament: Tournament,
        registration: Registration
    ): Boolean {
        if (!isAutoRemindEnabled(context)) return false
        if (registration.settled || tournament.parsedStatus != TournamentStatus.UPCOMING) return false
        if (tournament.roomRevealed) return false

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val dismissed = prefs.getStringSet(KEY_DISMISSED_AUTO_IDS, emptySet()) ?: emptySet()
        if (dismissed.contains(tournament.id)) return false
        if (hasReminder(context, tournament.id)) return false

        val lead = getDefaultLeadMinutes(context)
        return setBeforeStartReminder(context, tournament, registration.slotNumber, lead) != null
    }

    fun snoozeReminder(
        context: Context,
        tournamentId: String,
        title: String,
        slotNumber: Long,
        teamType: String,
        isFullMap: Boolean,
        scheduledTimeText: String,
        snoozeMinutes: Int = 5
    ) {
        val now = System.currentTimeMillis()
        val reminder = MatchReminder(
            tournamentId = tournamentId,
            title = title,
            scheduledTimeText = scheduledTimeText,
            triggerAtMillis = now + snoozeMinutes.coerceIn(1, 60) * 60_000L,
            slotNumber = slotNumber,
            teamType = teamType,
            isFullMap = isFullMap,
            leadMinutes = snoozeMinutes
        )
        scheduleReminder(context, reminder, clearDismissed = true)
    }

    fun rescheduleAllReminders(context: Context) {
        val now = System.currentTimeMillis()
        val valid = readReminders(context).filter { it.triggerAtMillis > now - 60_000L }
        writeReminders(context, valid)
        valid.forEach { scheduleAlarm(context, it) }
        _remindersFlow.value = valid.sortedBy { it.triggerAtMillis }
    }

    fun computeTriggerMillis(startMillis: Long, leadMinutes: Int, nowMillis: Long = System.currentTimeMillis()): Long? {
        if (startMillis <= nowMillis + 30_000L) return null
        val desired = startMillis - leadMinutes * 60_000L
        return if (desired > nowMillis + 20_000L) {
            desired
        } else {
            // Match starts very soon: remind in 20 seconds instead of skipping.
            nowMillis + 20_000L
        }
    }

    private fun scheduleAlarm(context: Context, reminder: MatchReminder) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildReminderPendingIntent(context, reminder)
        val triggerAt = reminder.triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 5_000L)

        runCatching {
            val useExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (useExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        }.onFailure {
            runCatching {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        }
    }

    private fun cancelAlarm(context: Context, tournamentId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, MatchReminderReceiver::class.java).apply {
            action = MatchReminderReceiver.ACTION_FIRE_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCodeFor(tournamentId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        runCatching { alarmManager.cancel(pi) }
        runCatching { pi.cancel() }
    }

    private fun buildReminderPendingIntent(context: Context, reminder: MatchReminder): PendingIntent {
        val intent = Intent(context, MatchReminderReceiver::class.java).apply {
            action = MatchReminderReceiver.ACTION_FIRE_REMINDER
            putExtra(MatchReminderReceiver.EXTRA_TOURNAMENT_ID, reminder.tournamentId)
            putExtra(MatchReminderReceiver.EXTRA_TOURNAMENT_TITLE, reminder.title)
            putExtra(MatchReminderReceiver.EXTRA_SCHEDULED_TIME, reminder.scheduledTimeText)
            putExtra(MatchReminderReceiver.EXTRA_SLOT_NUMBER, reminder.slotNumber)
            putExtra(MatchReminderReceiver.EXTRA_TEAM_TYPE, reminder.teamType)
            putExtra(MatchReminderReceiver.EXTRA_IS_FULL_MAP, reminder.isFullMap)
            putExtra(MatchReminderReceiver.EXTRA_LEAD_MINUTES, reminder.leadMinutes)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(reminder.tournamentId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestCodeFor(tournamentId: String): Int =
        ("fire8_rem_$tournamentId").hashCode()

    private fun readReminders(context: Context): List<MatchReminder> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_REMINDERS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("tournamentId")
                    if (id.isBlank()) continue
                    add(
                        MatchReminder(
                            tournamentId = id,
                            title = obj.optString("title"),
                            scheduledTimeText = obj.optString("scheduledTimeText"),
                            triggerAtMillis = obj.optLong("triggerAtMillis", 0L),
                            slotNumber = obj.optLong("slotNumber", 0L),
                            teamType = obj.optString("teamType"),
                            isFullMap = obj.optBoolean("isFullMap", true),
                            leadMinutes = obj.optInt("leadMinutes", DEFAULT_LEAD_MINUTES)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeReminders(context: Context, list: List<MatchReminder>) {
        val arr = JSONArray()
        list.takeLast(40).forEach { r ->
            val obj = JSONObject().apply {
                put("tournamentId", r.tournamentId)
                put("title", r.title)
                put("scheduledTimeText", r.scheduledTimeText)
                put("triggerAtMillis", r.triggerAtMillis)
                put("slotNumber", r.slotNumber)
                put("teamType", r.teamType)
                put("isFullMap", r.isFullMap)
                put("leadMinutes", r.leadMinutes)
            }
            arr.put(obj)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REMINDERS_JSON, arr.toString())
            .apply()
    }
}
