package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Formats timestamps in Nepal Standard Time (Asia/Kathmandu, UTC+5:45, no DST).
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
}
