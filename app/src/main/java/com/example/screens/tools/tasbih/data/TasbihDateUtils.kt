package com.example.screens.tools.tasbih.data

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Date helper for Tasbih sessions.
 *
 * All timestamps in the database are stored as UTC epoch milliseconds.
 * [toLocalDateKey] consistently derives a local calendar date key ("YYYY-MM-DD")
 * using the device's local timezone and ASCII digits regardless of app language.
 */
object TasbihDateUtils {

    fun toLocalDateKey(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = epochMillis
        }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    fun todayDateKey(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String = toLocalDateKey(nowMillis, timeZone)
}
