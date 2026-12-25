package com.theftap.engine

import java.util.Calendar
import java.util.TimeZone

/**
 * Computes the exact next epoch millisecond for a given (hour, minute) alarm time.
 */
object AlarmTimeCalculator {

    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis + 1_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun formatCountdown(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMin = ((targetMillis - nowMillis).coerceAtLeast(0L) / 60_000L).toInt()
        val hrs = diffMin / 60
        val mins = diffMin % 60
        return when {
            hrs == 0 && mins <= 1 -> "In under a minute"
            hrs == 0 -> "In ${mins}m"
            mins == 0 -> "In ${hrs}h"
            else -> "In ${hrs}h ${mins}m"
        }
    }
}
