package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.regex.Pattern

/**
 * Formats and parses timestamps in Nepal Standard Time (Asia/Kathmandu, UTC+5:45, no DST).
 */
object NepalTimeHelper {
    private const val NEPAL_TIMEZONE_ID = "Asia/Kathmandu"

    val nepalTimeZone: TimeZone
        get() = TimeZone.getTimeZone(NEPAL_TIMEZONE_ID)

    /**
     * Returns a formatted schedule string like "Today, 12:15 PM NPT".
     */
    fun currentNepalTimeFormatted(nowMillis: Long = System.currentTimeMillis()): String {
        return "Today, ${currentNepalClock(nowMillis)}"
    }

    /**
     * Returns a formatted clock string like "12:15 PM NPT".
     */
    fun currentNepalClock(nowMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("h:mm a", Locale.US).apply {
            timeZone = nepalTimeZone
        }
        return "${formatter.format(Date(nowMillis))} NPT"
    }

    /**
     * Best-effort parser for Fire8 tournament schedule strings in Nepal Time.
     * Supports:
     * - "Today, 8:30 PM NPT" / "Today 20:30"
     * - "Tomorrow, 9:00 PM NPT" / "Tomorrow 21:15"
     * - "8:30 PM" / "20:30"
     * - "In 15 min" / "15 mins"
     * - "2026-12-23 20:30" / "2026-12-23 8:30 PM"
     * Returns null if text is non-numeric (e.g. "Starting Soon").
     */
    fun parseScheduleTimeMillis(raw: String, nowMillis: Long = System.currentTimeMillis()): Long? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val lower = text.lowercase(Locale.US)

        // Relative "in X min(s)"
        val relMatcher = Pattern.compile("(?:in\\s+)?(\\d{1,3})\\s*(?:m|min|mins|minute|minutes)\\b").matcher(lower)
        if (relMatcher.find() && !lower.contains("am") && !lower.contains("pm") && !lower.contains(":")) {
            val mins = relMatcher.group(1)?.toLongOrNull() ?: return null
            if (mins in 1L..720L) {
                return nowMillis + mins * 60_000L
            }
        }

        val tz = nepalTimeZone
        val cleaned = text
            .replace("NPT", "", ignoreCase = true)
            .replace("NST", "", ignoreCase = true)
            .replace(",", " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        // Explicit yyyy-MM-dd
        val dateFormats = listOf(
            "yyyy-MM-dd h:mm a",
            "yyyy-MM-dd HH:mm",
            "dd/MM/yyyy h:mm a",
            "dd/MM/yyyy HH:mm"
        )
        for (pattern in dateFormats) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = tz
                    isLenient = false
                }.parse(cleaned)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }

        // Day keyword + time
        val isTomorrow = lower.contains("tomorrow")
        val isToday = lower.contains("today")
        val timeMatcher = Pattern.compile("(\\d{1,2})\\s*:\\s*(\\d{2})(?:\\s*(am|pm))?", Pattern.CASE_INSENSITIVE).matcher(text)
        if (!timeMatcher.find()) return null

        val rawHour = timeMatcher.group(1)?.toIntOrNull() ?: return null
        val minute = timeMatcher.group(2)?.toIntOrNull() ?: return null
        val amPm = timeMatcher.group(3)?.lowercase(Locale.US)
        if (minute !in 0..59) return null

        val hour24 = when {
            amPm == "pm" -> if (rawHour in 1..11) rawHour + 12 else if (rawHour == 12) 12 else return null
            amPm == "am" -> if (rawHour == 12) 0 else if (rawHour in 1..11) rawHour else return null
            rawHour in 0..23 -> rawHour
            else -> return null
        }

        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (isTomorrow) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        // If no day keyword specified and time already passed by >5 mins today, assume tomorrow
        if (!isToday && !isTomorrow && cal.timeInMillis < nowMillis - 5L * 60_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    /**
     * Formats an epoch timestamp as a short Nepal Time label like "8:30 PM NPT".
     */
    fun formatReminderClock(triggerAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val tz = nepalTimeZone
        val targetCal = Calendar.getInstance(tz).apply { timeInMillis = triggerAtMillis }
        val nowCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val clock = currentNepalClock(triggerAtMillis)
        return if (targetCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
            targetCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
        ) {
            "Today, $clock"
        } else {
            val tomorrow = Calendar.getInstance(tz).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, 1)
            }
            if (targetCal.get(Calendar.YEAR) == tomorrow.get(Calendar.YEAR) &&
                targetCal.get(Calendar.DAY_OF_YEAR) == tomorrow.get(Calendar.DAY_OF_YEAR)
            ) {
                "Tomorrow, $clock"
            } else {
                val dateFmt = SimpleDateFormat("dd MMM, h:mm a", Locale.US).apply { timeZone = tz }
                "${dateFmt.format(Date(triggerAtMillis))} NPT"
            }
        }
    }

    /**
     * Returns true when [timestampMillis] falls on the same calendar day as [nowMillis]
     * in Nepal Standard Time (Asia/Kathmandu, UTC+5:45).
     */
    fun isSameNepalDay(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val tz = nepalTimeZone
        val a = Calendar.getInstance(tz).apply { timeInMillis = timestampMillis }
        val b = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }
}
