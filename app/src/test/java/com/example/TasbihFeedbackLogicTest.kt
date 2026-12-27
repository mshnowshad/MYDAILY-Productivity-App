package com.example

import android.media.AudioManager
import com.example.core.data.preferences.UserPreferencesState
import com.example.screens.tools.tasbih.TasbihHaptics
import com.example.screens.tools.tasbih.TasbihSoundPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Pure JVM unit tests for Tasbih haptic routing, sound gating, synthesized tone waveforms,
 * and default feedback preferences.
 */
class TasbihFeedbackLogicTest {

    @Test
    fun preferences_defaultSoundAndHapticToTrue() {
        val defaults = UserPreferencesState()
        assertTrue(defaults.tasbihHapticEnabled)
        assertTrue(defaults.tasbihSoundEnabled)
    }

    @Test
    fun haptics_selectFeedbackPath_handlesDisabledVibratorAndViewFallback() {
        assertEquals(
            TasbihHaptics.FeedbackPath.NONE,
            TasbihHaptics.selectFeedbackPath(
                enabled = false,
                hasWorkingVibrator = true,
                hasViewFallback = true
            )
        )
        assertEquals(
            TasbihHaptics.FeedbackPath.VIBRATOR,
            TasbihHaptics.selectFeedbackPath(
                enabled = true,
                hasWorkingVibrator = true,
                hasViewFallback = true
            )
        )
        assertEquals(
            TasbihHaptics.FeedbackPath.VIEW_FALLBACK,
            TasbihHaptics.selectFeedbackPath(
                enabled = true,
                hasWorkingVibrator = false,
                hasViewFallback = true
            )
        )
        assertEquals(
            TasbihHaptics.FeedbackPath.NONE,
            TasbihHaptics.selectFeedbackPath(
                enabled = true,
                hasWorkingVibrator = false,
                hasViewFallback = false
            )
        )
    }

    @Test
    fun haptics_durationsAreClearlyPerceptibleAndShort() {
        assertTrue(TasbihHaptics.tapDurationMs() in 20L..40L)
        val pattern = TasbihHaptics.completePatternMs()
        assertTrue(pattern.size >= 4)
        assertEquals(0L, pattern[0])
    }

    @Test
    fun sound_shouldPlaySound_respectsToggleSilentVibrateAndMediaVolume() {
        assertTrue(
            TasbihSoundPlayer.shouldPlaySound(
                enabled = true,
                ringerMode = AudioManager.RINGER_MODE_NORMAL,
                mediaVolume = 5
            )
        )
        assertFalse(
            TasbihSoundPlayer.shouldPlaySound(
                enabled = false,
                ringerMode = AudioManager.RINGER_MODE_NORMAL,
                mediaVolume = 5
            )
        )
        assertFalse(
            TasbihSoundPlayer.shouldPlaySound(
                enabled = true,
                ringerMode = AudioManager.RINGER_MODE_SILENT,
                mediaVolume = 5
            )
        )
        assertFalse(
            TasbihSoundPlayer.shouldPlaySound(
                enabled = true,
                ringerMode = AudioManager.RINGER_MODE_VIBRATE,
                mediaVolume = 5
            )
        )
        assertFalse(
            TasbihSoundPlayer.shouldPlaySound(
                enabled = true,
                ringerMode = AudioManager.RINGER_MODE_NORMAL,
                mediaVolume = 0
            )
        )
    }

    @Test
    fun sound_generatedWaveformsAreSoftNonEmptyAndDoNotClip() {
        val tap = TasbihSoundPlayer.generateTapPcm()
        val complete = TasbihSoundPlayer.generateCompletePcm()

        assertTrue(tap.isNotEmpty())
        assertTrue(complete.size > tap.size)

        val tapPeak = tap.maxOf { abs(it.toInt()) }
        val completePeak = complete.maxOf { abs(it.toInt()) }

        assertTrue("Tap tone must be audible", tapPeak > 1000)
        assertTrue("Tap tone must stay gentle/soft", tapPeak < Short.MAX_VALUE / 2)
        assertTrue("Complete tone must be audible", completePeak > 1000)
        assertTrue("Complete tone must stay gentle/soft", completePeak < Short.MAX_VALUE / 2)
    }
}
