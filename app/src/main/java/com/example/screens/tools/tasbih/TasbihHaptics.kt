package com.example.screens.tools.tasbih

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Reliable wrapper for optional Tasbih haptic feedback.
 *
 * Uses explicit one-shot/waveform durations with touch vibration attributes so real devices
 * that ignore or weaken `EFFECT_CLICK` still give a clear, gentle pulse.
 * Falls back to `View.performHapticFeedback` when a `Vibrator` service is unavailable or fails.
 */
object TasbihHaptics {

    internal const val TAP_DURATION_MS = 28L
    internal val COMPLETE_PATTERN_MS = longArrayOf(0L, 42L, 65L, 70L)

    internal enum class FeedbackPath {
        NONE,
        VIBRATOR,
        VIEW_FALLBACK
    }

    internal fun selectFeedbackPath(
        enabled: Boolean,
        hasWorkingVibrator: Boolean,
        hasViewFallback: Boolean
    ): FeedbackPath = when {
        !enabled -> FeedbackPath.NONE
        hasWorkingVibrator -> FeedbackPath.VIBRATOR
        hasViewFallback -> FeedbackPath.VIEW_FALLBACK
        else -> FeedbackPath.NONE
    }

    internal fun tapDurationMs(): Long = TAP_DURATION_MS

    internal fun completePatternMs(): LongArray = COMPLETE_PATTERN_MS.copyOf()

    fun performTap(context: Context, enabled: Boolean, view: View? = null): Boolean {
        if (!enabled) return false
        val vibrated = vibrateTap(context)
        if (vibrated) return true
        return performViewFallback(view, isComplete = false)
    }

    fun performComplete(context: Context, enabled: Boolean, view: View? = null): Boolean {
        if (!enabled) return false
        val vibrated = vibrateComplete(context)
        if (vibrated) return true
        return performViewFallback(view, isComplete = true)
    }

    private fun vibrateTap(context: Context): Boolean {
        val vibrator = resolveVibrator(context) ?: return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createOneShot(
                    TAP_DURATION_MS,
                    VibrationEffect.DEFAULT_AMPLITUDE
                )
                vibrateWithTouchAttributes(vibrator, effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(TAP_DURATION_MS)
            }
            true
        }.getOrDefault(false)
    }

    private fun vibrateComplete(context: Context): Boolean {
        val vibrator = resolveVibrator(context) ?: return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createWaveform(COMPLETE_PATTERN_MS, -1)
                vibrateWithTouchAttributes(vibrator, effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(COMPLETE_PATTERN_MS, -1)
            }
            true
        }.getOrDefault(false)
    }

    private fun vibrateWithTouchAttributes(vibrator: Vibrator, effect: VibrationEffect) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_TOUCH)
                .build()
            vibrator.vibrate(effect, attrs)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, attrs)
        }
    }

    private fun performViewFallback(view: View?, isComplete: Boolean): Boolean {
        if (view == null) return false
        return runCatching {
            val constant = if (isComplete) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.LONG_PRESS
                }
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
            // Do not pass IGNORE_GLOBAL_SETTING so view fallback respects the system touch feedback setting.
            view.performHapticFeedback(constant)
        }.getOrDefault(false)
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        val primary = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()

        if (primary != null && runCatching { primary.hasVibrator() }.getOrDefault(false)) {
            return primary
        }

        // On a few OEM ROMs VibratorManager.defaultVibrator reports false while the legacy service works.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val legacy = runCatching {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }.getOrNull()
            if (legacy != null && runCatching { legacy.hasVibrator() }.getOrDefault(false)) {
                return legacy
            }
        }
        return null
    }
}
