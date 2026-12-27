package com.example.screens.tools.flip_clock.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.R
import com.example.screens.tools.flip_clock.domain.ClockFontStyle
import com.example.screens.tools.flip_clock.domain.ClockTimeSnapshot
import com.example.screens.tools.flip_clock.ui.FlipClockLayoutMetrics
import com.example.screens.tools.flip_clock.ui.FlipClockPalette

/**
 * Displays the horizontally and vertically centered split-flap digit groups:
 * - HH : MM : SS (when [showSeconds] is true)
 * - HH : MM (when [showSeconds] is false)
 * In 12-hour format ([snapshot.amPm] != null), displays AM/PM cleanly inside the
 * top-right corner of the Minute ones digit card; hidden completely in 24-hour format.
 */
@Composable
fun FlipClockDisplay(
    snapshot: ClockTimeSnapshot,
    showSeconds: Boolean,
    metrics: FlipClockLayoutMetrics,
    palette: FlipClockPalette,
    modifier: Modifier = Modifier,
    fontStyle: ClockFontStyle = ClockFontStyle.DEFAULT
) {
    val clockContentDesc = stringResource(
        R.string.fc_clock_display_cd_format,
        snapshot.accessibleTimeLabel
    )

    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) {
                contentDescription = clockContentDesc
            }
            .testTag("flip_clock_digits_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        // Hours pair
        DigitPairGroup(
            tens = snapshot.hourTens,
            ones = snapshot.hourOnes,
            metrics = metrics,
            palette = palette,
            fontStyle = fontStyle,
            tensTag = "flip_digit_hour_tens",
            onesTag = "flip_digit_hour_ones"
        )

        FlipClockColon(metrics = metrics, palette = palette)

        // Minutes pair (with AM/PM anchored cleanly in the top-right corner of minute ones in 12h mode)
        DigitPairGroup(
            tens = snapshot.minuteTens,
            ones = snapshot.minuteOnes,
            metrics = metrics,
            palette = palette,
            fontStyle = fontStyle,
            tensTag = "flip_digit_minute_tens",
            onesTag = "flip_digit_minute_ones",
            onesTopEndBadgeText = snapshot.amPm
        )

        // Optional Seconds pair + second colon
        if (showSeconds) {
            FlipClockColon(metrics = metrics, palette = palette)

            DigitPairGroup(
                tens = snapshot.secondTens,
                ones = snapshot.secondOnes,
                metrics = metrics,
                palette = palette,
                fontStyle = fontStyle,
                tensTag = "flip_digit_second_tens",
                onesTag = "flip_digit_second_ones"
            )
        }
    }
}

@Composable
internal fun DigitPairGroup(
    tens: Char,
    ones: Char,
    metrics: FlipClockLayoutMetrics,
    palette: FlipClockPalette,
    fontStyle: ClockFontStyle,
    tensTag: String,
    onesTag: String,
    onesTopEndBadgeText: String? = null
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(metrics.digitPairGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlipDigitCard(
            digit = tens,
            metrics = metrics,
            palette = palette,
            fontStyle = fontStyle,
            modifier = Modifier.testTag(tensTag)
        )
        FlipDigitCard(
            digit = ones,
            metrics = metrics,
            palette = palette,
            fontStyle = fontStyle,
            topEndBadgeText = onesTopEndBadgeText,
            modifier = Modifier.testTag(onesTag)
        )
    }
}

@Composable
internal fun FlipClockColon(
    metrics: FlipClockLayoutMetrics,
    palette: FlipClockPalette
) {
    Box(
        modifier = Modifier.width(metrics.colonSlotWidth),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(metrics.colonDotSize)
                    .clip(CircleShape)
                    .background(palette.colonColor)
            )
            Spacer(modifier = Modifier.height(metrics.colonDotSpacing))
            Box(
                modifier = Modifier
                    .size(metrics.colonDotSize)
                    .clip(CircleShape)
                    .background(palette.colonColor)
            )
        }
    }
}
