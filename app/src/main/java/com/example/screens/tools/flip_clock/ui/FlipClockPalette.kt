package com.example.screens.tools.flip_clock.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.theme.MydailySemanticColors
import com.example.theme.MydailyTheme

@Immutable
data class FlipClockPalette(
    val isDark: Boolean,
    val background: Color,
    val cardBackground: Color,
    val cardUpperTop: Color,
    val cardUpperBottom: Color,
    val cardLowerTop: Color,
    val cardLowerBottom: Color,
    val digitText: Color,
    val supportingText: Color,
    val seamColor: Color,
    val seamHighlight: Color,
    val cardBorder: Color,
    val hingeColor: Color,
    val colonColor: Color,
    val amPmSurface: Color,
    val amPmText: Color,
    val controlSurface: Color,
    val controlBorder: Color,
    val controlIcon: Color,
    val batteryFrame: Color,
    val batteryFill: Color,
    val batteryCharging: Color,
    val batteryLow: Color,
    val flapShadowColor: Color
)

/**
 * Derives all Flip Clock colors directly from the application's active Material 3
 * [ColorScheme] and [MydailySemanticColors] so both Dark and Light modes stay
 * visually consistent with the rest of the app and update dynamically.
 */
internal fun createFlipClockPalette(
    isDarkTheme: Boolean,
    colorScheme: ColorScheme,
    semanticColors: MydailySemanticColors
): FlipClockPalette {
    return if (isDarkTheme) {
        val cardSurface = colorScheme.surfaceVariant
        val cardUpperTop = lerp(cardSurface, colorScheme.outline, 0.20f)
        val cardLowerTop = lerp(colorScheme.surface, cardSurface, 0.50f)
        val borderColor = lerp(colorScheme.outline, colorScheme.onSurfaceVariant, 0.12f)

        FlipClockPalette(
            isDark = true,
            background = colorScheme.background,
            cardBackground = cardSurface,
            cardUpperTop = cardUpperTop,
            cardUpperBottom = cardSurface,
            cardLowerTop = cardLowerTop,
            cardLowerBottom = cardSurface,
            digitText = colorScheme.onSurface,
            supportingText = colorScheme.onSurfaceVariant,
            seamColor = colorScheme.background,
            seamHighlight = colorScheme.outline.copy(alpha = 0.55f),
            cardBorder = borderColor,
            hingeColor = lerp(colorScheme.background, colorScheme.outline, 0.35f),
            colonColor = colorScheme.onSurface.copy(alpha = 0.85f),
            amPmSurface = cardSurface,
            amPmText = lerp(colorScheme.onSurfaceVariant, colorScheme.onSurface, 0.35f),
            controlSurface = cardSurface.copy(alpha = 0.92f),
            controlBorder = borderColor,
            controlIcon = colorScheme.onSurface,
            batteryFrame = colorScheme.onSurfaceVariant,
            batteryFill = colorScheme.onSurface,
            batteryCharging = semanticColors.success,
            batteryLow = colorScheme.error,
            flapShadowColor = colorScheme.scrim
        )
    } else {
        val cardSurface = colorScheme.surface
        val cardLowerTint = lerp(colorScheme.surface, colorScheme.surfaceVariant, 0.60f)
        val cardUpperBottom = lerp(colorScheme.surface, colorScheme.surfaceVariant, 0.25f)
        // Clearly visible, subtle border derived from LightColorScheme outline/onSurfaceVariant
        val borderColor = lerp(colorScheme.outline, colorScheme.onSurfaceVariant, 0.30f)
        val seamColor = lerp(colorScheme.outline, colorScheme.onSurfaceVariant, 0.36f)

        FlipClockPalette(
            isDark = false,
            background = colorScheme.background,
            cardBackground = cardSurface,
            cardUpperTop = cardSurface,
            cardUpperBottom = cardUpperBottom,
            cardLowerTop = cardLowerTint,
            cardLowerBottom = cardSurface,
            digitText = colorScheme.onSurface,
            supportingText = colorScheme.onSurfaceVariant,
            seamColor = seamColor,
            seamHighlight = colorScheme.surface.copy(alpha = 0.85f),
            cardBorder = borderColor,
            hingeColor = lerp(colorScheme.outline, colorScheme.onSurfaceVariant, 0.45f),
            colonColor = colorScheme.onSurface.copy(alpha = 0.85f),
            amPmSurface = cardSurface,
            amPmText = colorScheme.onSurfaceVariant,
            controlSurface = cardSurface.copy(alpha = 0.94f),
            controlBorder = borderColor,
            controlIcon = colorScheme.onSurface,
            batteryFrame = colorScheme.onSurfaceVariant,
            batteryFill = colorScheme.onSurface,
            batteryCharging = semanticColors.success,
            batteryLow = colorScheme.error,
            flapShadowColor = colorScheme.onSurface
        )
    }
}

@Composable
fun rememberFlipClockPalette(isDarkTheme: Boolean): FlipClockPalette {
    val colorScheme = MaterialTheme.colorScheme
    val semanticColors = MydailyTheme.semanticColors
    return remember(isDarkTheme, colorScheme, semanticColors) {
        createFlipClockPalette(
            isDarkTheme = isDarkTheme,
            colorScheme = colorScheme,
            semanticColors = semanticColors
        )
    }
}
