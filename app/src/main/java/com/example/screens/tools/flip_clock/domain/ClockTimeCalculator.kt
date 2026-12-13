package com.example.screens.tools.flip_clock.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Pure, side-effect-free time calculation and formatting utility for the Flip Clock.
 * Keeps all date/time math testable without Android framework dependencies.
 */
object ClockTimeCalculator {

    private const val SECOND_MILLIS = 1_000L
    private const val MINUTE_MILLIS = 60_000L
    private const val BOUNDARY_CUSHION_MILLIS = 5L
    private const val MIN_DELAY_MILLIS = 16L

    fun createSnapshot(
        nowMillis: Long,
        timeFormat: ClockTimeFormat,
        showSeconds: Boolean = true,
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault()
    ): ClockTimeSnapshot {
        val calendar = Calendar.getInstance(timeZone, locale).apply {
            timeInMillis = nowMillis
        }

        val hour24 = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)
        val second = calendar.get(Calendar.SECOND)

        val displayHour = when (timeFormat) {
            ClockTimeFormat.HOUR_24 -> hour24
            ClockTimeFormat.HOUR_12 -> {
                val mod12 = hour24 % 12
                if (mod12 == 0) 12 else mod12
            }
        }

        val amPm = when (timeFormat) {
            ClockTimeFormat.HOUR_24 -> null
            ClockTimeFormat.HOUR_12 -> if (hour24 < 12) "AM" else "PM"
        }

        val hourTens = digitChar(displayHour / 10)
        val hourOnes = digitChar(displayHour % 10)
        val minuteTens = digitChar(minute / 10)
        val minuteOnes = digitChar(minute % 10)
        val secondTens = digitChar(second / 10)
        val secondOnes = digitChar(second % 10)

        val dateDayLabel = formatDateAndDay(
            date = calendar.time,
            timeZone = timeZone,
            locale = locale
        )

        val accessibleTime = buildString {
            append(hourTens)
            append(hourOnes)
            append(':')
            append(minuteTens)
            append(minuteOnes)
            if (showSeconds) {
                append(':')
                append(secondTens)
                append(secondOnes)
            }
            if (amPm != null) {
                append(' ')
                append(amPm)
            }
        }

        return ClockTimeSnapshot(
            hourTens = hourTens,
            hourOnes = hourOnes,
            minuteTens = minuteTens,
            minuteOnes = minuteOnes,
            secondTens = secondTens,
            secondOnes = secondOnes,
            amPm = amPm,
            dateDayLabel = dateDayLabel,
            accessibleTimeLabel = accessibleTime,
            epochSecond = Math.floorDiv(nowMillis, SECOND_MILLIS)
        )
    }

    /**
     * Formats the top-left supporting date line, e.g. "13 DECEMBER | SUNDAY".
     */
    fun formatDateAndDay(
        date: Date,
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault()
    ): String {
        val dateFormatter = SimpleDateFormat("d MMMM", locale).apply {
            this.timeZone = timeZone
        }
        val dayFormatter = SimpleDateFormat("EEEE", locale).apply {
            this.timeZone = timeZone
        }
        val dateText = dateFormatter.format(date).uppercase(locale)
        val dayText = dayFormatter.format(date).uppercase(locale)
        return "$dateText | $dayText"
    }

    /**
     * Computes milliseconds remaining until the next exact second boundary (+ small cushion
     * to prevent early wakeups and spin loops).
     */
    fun millisUntilNextSecond(nowMillis: Long): Long {
        val remainder = Math.floorMod(nowMillis, SECOND_MILLIS)
        val remaining = SECOND_MILLIS - remainder + BOUNDARY_CUSHION_MILLIS
        return remaining.coerceIn(MIN_DELAY_MILLIS, SECOND_MILLIS + BOUNDARY_CUSHION_MILLIS)
    }

    /**
     * Computes milliseconds remaining until the next exact minute boundary when seconds are hidden.
     */
    fun millisUntilNextMinute(nowMillis: Long): Long {
        val remainder = Math.floorMod(nowMillis, MINUTE_MILLIS)
        val remaining = MINUTE_MILLIS - remainder + BOUNDARY_CUSHION_MILLIS
        return remaining.coerceIn(MIN_DELAY_MILLIS, MINUTE_MILLIS + BOUNDARY_CUSHION_MILLIS)
    }

    private fun digitChar(value: Int): Char = ('0'.code + value.coerceIn(0, 9)).toChar()
}
