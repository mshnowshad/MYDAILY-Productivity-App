package com.example.screens.tools.flip_clock.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.screens.tools.flip_clock.domain.ClockFontStyle
import com.example.screens.tools.flip_clock.domain.StopwatchPrimaryAction
import com.example.screens.tools.flip_clock.state.StopwatchUiState
import com.example.screens.tools.flip_clock.ui.components.FlipStopwatchDisplay

/**
 * Minimalist Stopwatch page integrated seamlessly inside the Flip Clock module.
 * Reuses [FlipClockPalette], [FlipClockLayoutCalculator], and the split-flap cards
 * with zero extra navigation chrome, tabs, toolbars, or separate theme tokens.
 */
@Composable
internal fun FlipStopwatchContent(
    uiState: StopwatchUiState,
    fontStyle: ClockFontStyle,
    palette: FlipClockPalette,
    onPrimaryActionClick: () -> Unit,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.displayCutout)
            .testTag("flip_stopwatch_root")
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val controlsReserve = (maxHeight * 0.21f).coerceIn(68.dp, 96.dp)
            val displayMaxHeight = (maxHeight - controlsReserve).coerceAtLeast(120.dp)
            val controlsGap = (maxHeight * 0.065f).coerceIn(18.dp, 34.dp)

            val metrics = remember(maxWidth, displayMaxHeight, fontStyle) {
                FlipClockLayoutCalculator.calculate(
                    maxWidth = maxWidth,
                    maxHeight = displayMaxHeight,
                    showSeconds = true,
                    showAmPm = false,
                    fontStyle = fontStyle,
                    zoomScale = FlipClockLayoutCalculator.DEFAULT_ZOOM_SCALE
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = metrics.horizontalSafePadding,
                        vertical = metrics.verticalSafePadding
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                FlipStopwatchDisplay(
                    snapshot = uiState.snapshot,
                    metrics = metrics,
                    palette = palette,
                    fontStyle = fontStyle
                )

                Spacer(modifier = Modifier.height(controlsGap))

                StopwatchControlsRow(
                    primaryAction = uiState.primaryAction,
                    isResetVisible = uiState.isResetVisible,
                    palette = palette,
                    onPrimaryActionClick = onPrimaryActionClick,
                    onResetClick = onResetClick
                )
            }
        }
    }
}

@Composable
private fun StopwatchControlsRow(
    primaryAction: StopwatchPrimaryAction,
    isResetVisible: Boolean,
    palette: FlipClockPalette,
    onPrimaryActionClick: () -> Unit,
    onResetClick: () -> Unit
) {
    val primaryLabelRes = when (primaryAction) {
        StopwatchPrimaryAction.START -> R.string.fc_stopwatch_start
        StopwatchPrimaryAction.PAUSE -> R.string.fc_stopwatch_pause
        StopwatchPrimaryAction.RESUME -> R.string.fc_stopwatch_resume
    }
    val primaryCdRes = when (primaryAction) {
        StopwatchPrimaryAction.START -> R.string.fc_stopwatch_start_cd
        StopwatchPrimaryAction.PAUSE -> R.string.fc_stopwatch_pause_cd
        StopwatchPrimaryAction.RESUME -> R.string.fc_stopwatch_resume_cd
    }
    val primaryIcon = when (primaryAction) {
        StopwatchPrimaryAction.START,
        StopwatchPrimaryAction.RESUME -> Icons.Rounded.PlayArrow
        StopwatchPrimaryAction.PAUSE -> Icons.Rounded.Pause
    }

    val primaryLabel = stringResource(primaryLabelRes)
    val primaryCd = stringResource(primaryCdRes)
    val resetLabel = stringResource(R.string.fc_stopwatch_reset)
    val resetCd = stringResource(R.string.fc_stopwatch_reset_cd)

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.testTag("stopwatch_controls_row")
    ) {
        if (primaryAction == StopwatchPrimaryAction.PAUSE) {
            FilledTonalButton(
                onClick = onPrimaryActionClick,
                shape = CircleShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = palette.controlSurface,
                    contentColor = palette.digitText
                ),
                border = BorderStroke(1.dp, palette.controlBorder),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .widthIn(min = 128.dp)
                    .semantics { contentDescription = primaryCd }
                    .testTag("stopwatch_primary_button")
            ) {
                Icon(
                    imageVector = primaryIcon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = primaryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Button(
                onClick = onPrimaryActionClick,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .widthIn(min = 128.dp)
                    .semantics { contentDescription = primaryCd }
                    .testTag("stopwatch_primary_button")
            ) {
                Icon(
                    imageVector = primaryIcon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = primaryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        AnimatedVisibility(
            visible = isResetVisible,
            enter = fadeIn(animationSpec = tween(durationMillis = 160)) +
                scaleIn(initialScale = 0.9f, animationSpec = tween(durationMillis = 160)),
            exit = fadeOut(animationSpec = tween(durationMillis = 120)) +
                scaleOut(targetScale = 0.9f, animationSpec = tween(durationMillis = 120))
        ) {
            OutlinedButton(
                onClick = onResetClick,
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = palette.controlSurface,
                    contentColor = palette.digitText
                ),
                border = BorderStroke(1.dp, palette.controlBorder),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = resetCd }
                    .testTag("stopwatch_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = resetLabel,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
