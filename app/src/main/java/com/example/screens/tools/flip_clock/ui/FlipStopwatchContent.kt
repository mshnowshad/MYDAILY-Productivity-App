package com.example.screens.tools.flip_clock.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.screens.tools.flip_clock.system.BatteryStatus
import com.example.screens.tools.flip_clock.ui.components.FlipClockTopBarInfo
import com.example.screens.tools.flip_clock.ui.components.FlipStopwatchDisplay

/**
 * Minimalist Stopwatch page integrated seamlessly inside the Flip Clock module.
 * Reuses [FlipClockPalette], [FlipClockLayoutCalculator], [FlipClockTopBarInfo],
 * [detectClockTapAndPinch], and the split-flap cards with zero extra navigation
 * chrome, tabs, toolbars, or separate theme tokens.
 */
@Composable
internal fun FlipStopwatchContent(
    uiState: StopwatchUiState,
    dateDayLabel: String,
    batteryStatus: BatteryStatus,
    fontStyle: ClockFontStyle,
    palette: FlipClockPalette,
    onScreenTapped: () -> Unit,
    onControlsInteractionChanged: (Boolean) -> Unit,
    onPrimaryActionClick: () -> Unit,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var zoomScale by rememberSaveable {
        mutableFloatStateOf(FlipClockLayoutCalculator.DEFAULT_ZOOM_SCALE)
    }
    val currentOnScreenTapped by rememberUpdatedState(onScreenTapped)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .pointerInput(Unit) {
                detectClockTapAndPinch(
                    onTap = { currentOnScreenTapped() },
                    onZoomChange = { zoomFactor ->
                        zoomScale = (zoomScale * zoomFactor).coerceIn(
                            FlipClockLayoutCalculator.MIN_ZOOM_SCALE,
                            FlipClockLayoutCalculator.MAX_ZOOM_SCALE
                        )
                    }
                )
            }
            .windowInsetsPadding(WindowInsets.displayCutout)
            .testTag("flip_stopwatch_root")
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val metrics = remember(maxWidth, maxHeight, fontStyle, zoomScale) {
                FlipClockLayoutCalculator.calculate(
                    maxWidth = maxWidth,
                    maxHeight = maxHeight,
                    showSeconds = true,
                    showAmPm = false,
                    fontStyle = fontStyle,
                    zoomScale = zoomScale
                )
            }

            // Reused supporting information bar (Top-left Date & Day, Top-right Battery)
            FlipClockTopBarInfo(
                dateDayLabel = dateDayLabel,
                batteryStatus = batteryStatus,
                isControlsVisible = false,
                metrics = metrics,
                palette = palette,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        horizontal = metrics.horizontalSafePadding,
                        vertical = metrics.verticalSafePadding
                    )
            )

            // Centered Mechanical Split-Flap Stopwatch (never shifts when controls slide)
            FlipStopwatchDisplay(
                snapshot = uiState.snapshot,
                metrics = metrics,
                palette = palette,
                fontStyle = fontStyle,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = metrics.horizontalSafePadding)
            )

            // Bottom auto-hiding controls overlay (slides up to appear, slides down to hide)
            AnimatedVisibility(
                visible = uiState.isControlsVisible,
                enter = slideInVertically(
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    initialOffsetY = { fullHeight -> fullHeight }
                ) + fadeIn(animationSpec = tween(durationMillis = 220)),
                exit = slideOutVertically(
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    targetOffsetY = { fullHeight -> fullHeight }
                ) + fadeOut(animationSpec = tween(durationMillis = 200)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        horizontal = metrics.horizontalSafePadding,
                        vertical = metrics.verticalSafePadding
                    )
            ) {
                StopwatchControlsRow(
                    primaryAction = uiState.primaryAction,
                    isResetVisible = uiState.isResetVisible,
                    palette = palette,
                    onInteractionChanged = onControlsInteractionChanged,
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
    onInteractionChanged: (Boolean) -> Unit,
    onPrimaryActionClick: () -> Unit,
    onResetClick: () -> Unit
) {
    val primaryInteractionSource = remember { MutableInteractionSource() }
    val resetInteractionSource = remember { MutableInteractionSource() }
    val isPrimaryPressed by primaryInteractionSource.collectIsPressedAsState()
    val isResetPressed by resetInteractionSource.collectIsPressedAsState()
    val isInteracting = isPrimaryPressed || (isResetVisible && isResetPressed)

    val currentOnInteractionChanged by rememberUpdatedState(onInteractionChanged)
    LaunchedEffect(isInteracting) {
        currentOnInteractionChanged(isInteracting)
    }
    DisposableEffect(Unit) {
        onDispose {
            currentOnInteractionChanged(false)
        }
    }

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
                interactionSource = primaryInteractionSource,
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
                interactionSource = primaryInteractionSource,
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
                interactionSource = resetInteractionSource,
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
