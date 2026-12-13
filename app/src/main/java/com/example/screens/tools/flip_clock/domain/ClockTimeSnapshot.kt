package com.example.screens.tools.flip_clock.domain

import androidx.compose.runtime.Immutable

/**
 * Immutable snapshot representing a single rendered instant of the Flip Clock.
 * Separating digits into individual characters lets Compose skip recomposition
 * and animation for every digit card whose character did not change.
 */
@Immutable
data class ClockTimeSnapshot(
    val hourTens: Char = '1',
    val hourOnes: Char = '2',
    val minuteTens: Char = '0',
    val minuteOnes: Char = '0',
    val secondTens: Char = '0',
    val secondOnes: Char = '0',
    val amPm: String? = "AM",
    val dateDayLabel: String = "",
    val accessibleTimeLabel: String = "12:00 AM",
    val epochSecond: Long = 0L
)
