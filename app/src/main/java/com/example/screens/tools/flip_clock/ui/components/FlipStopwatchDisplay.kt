package com.example.screens.tools.flip_clock.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.R
import com.example.screens.tools.flip_clock.domain.ClockFontStyle
import com.example.screens.tools.flip_clock.domain.StopwatchSnapshot
import com.example.screens.tools.flip_clock.ui.FlipClockLayoutMetrics
import com.example.screens.tools.flip_clock.ui.FlipClockPalette

/**
 * Displays the Stopwatch in HH : MM : SS format by directly reusing the Flip Clock's
 * [DigitPairGroup], [FlipDigitCard], and [FlipClockColon] components.
 */
@Composable
fun FlipStopwatchDisplay(
    snapshot: StopwatchSnapshot,
    metrics: FlipClockLayoutMetrics,
    palette: FlipClockPalette,
    modifier: Modifier = Modifier,
    fontStyle: ClockFontStyle = ClockFontStyle.DEFAULT
) {
    val stopwatchContentDesc = stringResource(
        R.string.fc_stopwatch_display_cd_format,
        snapshot.accessibleTimeLabel
    )

    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) {
                contentDescription = stopwatchContentDesc
            }
            .testTag("flip_stopwatch_digits_row"),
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
            tensTag = "stopwatch_digit_hour_tens",
            onesTag = "stopwatch_digit_hour_ones"
        )

        FlipClockColon(metrics = metrics, palette = palette)

        // Minutes pair
        DigitPairGroup(
            tens = snapshot.minuteTens,
            ones = snapshot.minuteOnes,
            metrics = metrics,
            palette = palette,
            fontStyle = fontStyle,
            tensTag = "stopwatch_digit_minute_tens",
            onesTag = "stopwatch_digit_minute_ones"
        )

        FlipClockColon(metrics = metrics, palette = palette)

        // Seconds pair
        DigitPairGroup(
            tens = snapshot.secondTens,
            ones = snapshot.secondOnes,
            metrics = metrics,
            palette = palette,
            fontStyle = fontStyle,
            tensTag = "stopwatch_digit_second_tens",
            onesTag = "stopwatch_digit_second_ones"
        )
    }
}
