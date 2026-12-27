package com.example.screens.tools.flip_clock.domain

import androidx.compose.runtime.Immutable

/**
 * Lifecycle states of the Flip Clock Stopwatch.
 * - [IDLE]: Reset at 00:00:00, ready to start.
 * - [RUNNING]: Actively counting using a monotonic clock reference.
 * - [PAUSED]: Stopped with exact elapsed milliseconds preserved.
 */
enum class StopwatchStatus {
    IDLE,
    RUNNING,
    PAUSED
}

/**
 * Primary action label mapped strictly from [StopwatchStatus].
 */
enum class StopwatchPrimaryAction {
    START,
    PAUSE,
    RESUME
}

/**
 * Immutable snapshot representing a single rendered instant (HH : MM : SS) of the Stopwatch.
 * Separating digits into individual characters lets Compose skip recomposition and
 * flip animations for every card whose digit did not change.
 */
@Immutable
data class StopwatchSnapshot(
    val hourTens: Char = '0',
    val hourOnes: Char = '0',
    val minuteTens: Char = '0',
    val minuteOnes: Char = '0',
    val secondTens: Char = '0',
    val secondOnes: Char = '0',
    val elapsedMillis: Long = 0L,
    val accessibleTimeLabel: String = "00:00:00",
    val isOverflowed: Boolean = false
)

/**
 * Raw persisted stopwatch timing state stored for configuration changes and process recreation.
 * Uses monotonic elapsedRealtime plus an optional boot count so reboot invalidation is detected.
 */
@Immutable
data class StopwatchPersistedState(
    val status: StopwatchStatus = StopwatchStatus.IDLE,
    val accumulatedElapsedMillis: Long = 0L,
    val startElapsedRealtimeMillis: Long? = null,
    val savedBootCount: Int? = null
)

/**
 * Result of restoring a [StopwatchPersistedState] against the current monotonic clock and boot count.
 */
@Immutable
data class RestoredStopwatchState(
    val status: StopwatchStatus,
    val accumulatedElapsedMillis: Long,
    val startElapsedRealtimeMillis: Long?,
    val wasRecoveredFromInvalidClock: Boolean
)

/**
 * Pure, side-effect-free monotonic math and formatting utility for the Stopwatch.
 */
object StopwatchCalculator {

    const val SECOND_MILLIS = 1_000L
    const val MAX_DISPLAY_SECONDS = (99L * 3_600L) + (59L * 60L) + 59L
    const val MAX_DISPLAY_MILLIS = MAX_DISPLAY_SECONDS * SECOND_MILLIS
    private const val BOUNDARY_CUSHION_MILLIS = 5L
    private const val MIN_DELAY_MILLIS = 16L

    /**
     * Computes exact elapsed milliseconds from the current monotonic clock.
     * Returns `null` if a RUNNING state has an invalid/rebooted monotonic reference.
     */
    fun computeElapsedMillis(
        status: StopwatchStatus,
        accumulatedElapsedMillis: Long,
        startElapsedRealtimeMillis: Long?,
        currentElapsedRealtimeMillis: Long
    ): Long? {
        val safeAccumulated = accumulatedElapsedMillis.coerceAtLeast(0L)
        return when (status) {
            StopwatchStatus.IDLE -> 0L
            StopwatchStatus.PAUSED -> safeAccumulated
            StopwatchStatus.RUNNING -> {
                if (startElapsedRealtimeMillis == null ||
                    currentElapsedRealtimeMillis < startElapsedRealtimeMillis
                ) {
                    null
                } else {
                    safeAccumulated + (currentElapsedRealtimeMillis - startElapsedRealtimeMillis)
                }
            }
        }
    }

    /**
     * Safely validates a persisted state against current boot count and elapsedRealtime.
     * If a device reboot or clock invalidation occurred while RUNNING, falls back cleanly
     * to PAUSED (preserving last saved [accumulatedElapsedMillis]) or IDLE when zero.
     */
    fun restoreState(
        persisted: StopwatchPersistedState,
        currentElapsedRealtimeMillis: Long,
        currentBootCount: Int?
    ): RestoredStopwatchState {
        val safeAccumulated = persisted.accumulatedElapsedMillis.coerceAtLeast(0L)
        return when (persisted.status) {
            StopwatchStatus.IDLE -> RestoredStopwatchState(
                status = StopwatchStatus.IDLE,
                accumulatedElapsedMillis = 0L,
                startElapsedRealtimeMillis = null,
                wasRecoveredFromInvalidClock = false
            )
            StopwatchStatus.PAUSED -> {
                if (safeAccumulated == 0L) {
                    RestoredStopwatchState(
                        status = StopwatchStatus.IDLE,
                        accumulatedElapsedMillis = 0L,
                        startElapsedRealtimeMillis = null,
                        wasRecoveredFromInvalidClock = false
                    )
                } else {
                    RestoredStopwatchState(
                        status = StopwatchStatus.PAUSED,
                        accumulatedElapsedMillis = safeAccumulated,
                        startElapsedRealtimeMillis = null,
                        wasRecoveredFromInvalidClock = false
                    )
                }
            }
            StopwatchStatus.RUNNING -> {
                val bootChanged =
                    persisted.savedBootCount != null &&
                        currentBootCount != null &&
                        persisted.savedBootCount != currentBootCount
                val startRef = persisted.startElapsedRealtimeMillis
                val referenceInvalid =
                    startRef == null || currentElapsedRealtimeMillis < startRef

                if (bootChanged || referenceInvalid) {
                    val fallbackStatus = if (safeAccumulated > 0L) {
                        StopwatchStatus.PAUSED
                    } else {
                        StopwatchStatus.IDLE
                    }
                    RestoredStopwatchState(
                        status = fallbackStatus,
                        accumulatedElapsedMillis = if (fallbackStatus == StopwatchStatus.PAUSED) {
                            safeAccumulated
                        } else {
                            0L
                        },
                        startElapsedRealtimeMillis = null,
                        wasRecoveredFromInvalidClock = true
                    )
                } else {
                    RestoredStopwatchState(
                        status = StopwatchStatus.RUNNING,
                        accumulatedElapsedMillis = safeAccumulated,
                        startElapsedRealtimeMillis = startRef,
                        wasRecoveredFromInvalidClock = false
                    )
                }
            }
        }
    }

    /**
     * Converts elapsed milliseconds to an immutable HH : MM : SS digit snapshot.
     * Clamps the rendered display at 99:59:59 rather than rolling back to 00:00:00,
     * while retaining the real [elapsedMillis] value.
     */
    fun createSnapshot(elapsedMillis: Long): StopwatchSnapshot {
        val safeElapsed = elapsedMillis.coerceAtLeast(0L)
        val rawTotalSeconds = Math.floorDiv(safeElapsed, SECOND_MILLIS)
        val isOverflowed = rawTotalSeconds > MAX_DISPLAY_SECONDS
        val clampedSeconds = rawTotalSeconds.coerceAtMost(MAX_DISPLAY_SECONDS)

        val hours = (clampedSeconds / 3_600L).toInt()
        val minutes = ((clampedSeconds % 3_600L) / 60L).toInt()
        val seconds = (clampedSeconds % 60L).toInt()

        val hourTens = digitChar(hours / 10)
        val hourOnes = digitChar(hours % 10)
        val minuteTens = digitChar(minutes / 10)
        val minuteOnes = digitChar(minutes % 10)
        val secondTens = digitChar(seconds / 10)
        val secondOnes = digitChar(seconds % 10)

        val accessibleLabel = buildString(8) {
            append(hourTens)
            append(hourOnes)
            append(':')
            append(minuteTens)
            append(minuteOnes)
            append(':')
            append(secondTens)
            append(secondOnes)
        }

        return StopwatchSnapshot(
            hourTens = hourTens,
            hourOnes = hourOnes,
            minuteTens = minuteTens,
            minuteOnes = minuteOnes,
            secondTens = secondTens,
            secondOnes = secondOnes,
            elapsedMillis = safeElapsed,
            accessibleTimeLabel = accessibleLabel,
            isOverflowed = isOverflowed
        )
    }

    /**
     * Computes milliseconds remaining until the next exact elapsed second boundary
     * (+ small cushion to avoid early wakeups and spin loops).
     */
    fun millisUntilNextSecond(elapsedMillis: Long): Long {
        val safeElapsed = elapsedMillis.coerceAtLeast(0L)
        val remainder = Math.floorMod(safeElapsed, SECOND_MILLIS)
        val remaining = SECOND_MILLIS - remainder + BOUNDARY_CUSHION_MILLIS
        return remaining.coerceIn(MIN_DELAY_MILLIS, SECOND_MILLIS + BOUNDARY_CUSHION_MILLIS)
    }

    private fun digitChar(value: Int): Char = ('0'.code + value.coerceIn(0, 9)).toChar()
}
