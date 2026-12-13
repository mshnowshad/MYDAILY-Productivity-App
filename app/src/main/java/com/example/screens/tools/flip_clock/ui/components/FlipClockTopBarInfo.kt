package com.example.screens.tools.flip_clock.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.screens.tools.flip_clock.system.BatteryStatus
import com.example.screens.tools.flip_clock.ui.FlipClockLayoutMetrics
import com.example.screens.tools.flip_clock.ui.FlipClockPalette
import com.example.theme.InterFontFamily

/**
 * Minimal top-edge supporting information row:
 * - Top-left: Current Date & Day (e.g., "13 DECEMBER | SUNDAY")
 * - Top-right: Custom battery icon, live percentage, and charging indicator
 *
 * Smoothly fades out while the tap-to-reveal Back & Settings controls are visible
 * so top-left and top-right areas never overlap.
 */
@Composable
fun FlipClockTopBarInfo(
    dateDayLabel: String,
    batteryStatus: BatteryStatus,
    isControlsVisible: Boolean,
    metrics: FlipClockLayoutMetrics,
    palette: FlipClockPalette,
    modifier: Modifier = Modifier
) {
    val infoAlpha by animateFloatAsState(
        targetValue = if (isControlsVisible) 0f else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "flip_clock_info_alpha"
    )

    val density = LocalDensity.current
    val supportingFontSize = remember(metrics.supportingTextDp, density) {
        with(density) { (metrics.supportingTextDp.toPx() / density.fontScale).toSp() }
    }

    val supportingTextStyle = remember(supportingFontSize, palette.supportingText) {
        TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = supportingFontSize,
            lineHeight = supportingFontSize * 1.25f,
            letterSpacing = 1.4.sp,
            color = palette.supportingText,
            fontFeatureSettings = "tnum"
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = infoAlpha },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Top-left: Date and Day
        Text(
            text = dateDayLabel,
            style = supportingTextStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f, fill = false)
                .testTag("flip_clock_date_day_label")
        )

        Spacer(modifier = Modifier.width(16.dp))

        // Top-right: Custom Battery Icon + Percentage + Charging Status
        BatteryStatusIndicator(
            batteryStatus = batteryStatus,
            textStyle = supportingTextStyle,
            palette = palette
        )
    }
}

@Composable
private fun BatteryStatusIndicator(
    batteryStatus: BatteryStatus,
    textStyle: TextStyle,
    palette: FlipClockPalette,
    modifier: Modifier = Modifier
) {
    val batteryCd = if (batteryStatus.isCharging) {
        stringResource(R.string.fc_battery_charging_cd_format, batteryStatus.percentage)
    } else {
        stringResource(R.string.fc_battery_cd_format, batteryStatus.percentage)
    }

    val fillColor = when {
        batteryStatus.isCharging -> palette.batteryCharging
        batteryStatus.percentage <= 15 -> palette.batteryLow
        else -> palette.batteryFill
    }

    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) {
                contentDescription = batteryCd
            }
            .testTag("flip_clock_battery_indicator"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (batteryStatus.isCharging) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = palette.batteryCharging,
                modifier = Modifier
                    .size(16.dp)
                    .testTag("flip_clock_battery_charging_icon")
            )
        }

        CustomBatteryIcon(
            percentage = batteryStatus.percentage,
            frameColor = palette.batteryFrame,
            fillColor = fillColor,
            modifier = Modifier.size(width = 28.dp, height = 14.dp)
        )

        Text(
            text = "${batteryStatus.percentage}%",
            style = textStyle.copy(letterSpacing = 0.5.sp),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.testTag("flip_clock_battery_percent")
        )
    }
}

@Composable
private fun CustomBatteryIcon(
    percentage: Int,
    frameColor: Color,
    fillColor: Color,
    modifier: Modifier = Modifier
) {
    val fraction = (percentage.coerceIn(0, 100)) / 100f

    Canvas(modifier = modifier) {
        val strokeWidth = 1.5.dp.toPx()
        val capWidth = 2.4.dp.toPx()
        val capGap = 1.2.dp.toPx()
        val bodyWidth = (size.width - capWidth - capGap).coerceAtLeast(1f)
        val bodyHeight = size.height
        val outerCorner = 3.dp.toPx()

        // Battery outer body shell
        drawRoundRect(
            color = frameColor,
            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
            size = Size(bodyWidth - strokeWidth, bodyHeight - strokeWidth),
            cornerRadius = CornerRadius(outerCorner, outerCorner),
            style = Stroke(width = strokeWidth)
        )

        // Positive terminal cap on the right
        val capHeight = bodyHeight * 0.44f
        val capTop = (bodyHeight - capHeight) / 2f
        drawRoundRect(
            color = frameColor,
            topLeft = Offset(bodyWidth + capGap, capTop),
            size = Size(capWidth, capHeight),
            cornerRadius = CornerRadius(capWidth / 2f, capWidth / 2f)
        )

        // Dynamic charge fill inside the shell
        val innerInset = strokeWidth + 1.5.dp.toPx()
        val maxFillWidth = (bodyWidth - innerInset * 2f).coerceAtLeast(0f)
        val fillHeight = (bodyHeight - innerInset * 2f).coerceAtLeast(0f)
        val currentFillWidth = maxFillWidth * fraction

        if (currentFillWidth > 0.5f && fillHeight > 0.5f) {
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(innerInset, innerInset),
                size = Size(currentFillWidth, fillHeight),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
        }
    }
}
