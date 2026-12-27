package com.example.screens.tools.flip_clock.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.localization.LocalAppLanguage
import com.example.screens.tools.flip_clock.data.FlipClockSettingsRepository
import com.example.screens.tools.flip_clock.data.StopwatchStateRepository
import com.example.screens.tools.flip_clock.data.readDeviceBootCount
import com.example.screens.tools.flip_clock.domain.ClockFontStyle
import com.example.screens.tools.flip_clock.domain.ClockTimeFormat
import com.example.screens.tools.flip_clock.state.FlipClockUiState
import com.example.screens.tools.flip_clock.state.FlipClockViewModel
import com.example.screens.tools.flip_clock.state.StopwatchViewModel
import com.example.screens.tools.flip_clock.system.ObserveBatteryStatusEffect
import com.example.screens.tools.flip_clock.system.ObserveSystemTimeChangesEffect
import com.example.screens.tools.flip_clock.system.rememberFlipClockSystemController
import com.example.screens.tools.flip_clock.ui.components.FlipClockControlsOverlay
import com.example.screens.tools.flip_clock.ui.components.FlipClockDisplay
import com.example.screens.tools.flip_clock.ui.components.FlipClockSettingsSheet
import com.example.screens.tools.flip_clock.ui.components.FlipClockTopBarInfo
import com.example.theme.MydailyTheme
import kotlinx.coroutines.launch

private const val PAGE_STOPWATCH = 0
private const val PAGE_CLOCK = 1
private const val PAGE_COUNT = 2

/**
 * Full-Screen Digital Desk Flip Clock (Phase 1).
 *
 * Manages:
 * - Landscape orientation lock & clean restoration on exit
 * - Immersive full-screen mode (WindowInsetsControllerCompat) with transient gesture support
 * - Screen awake flag (FLAG_KEEP_SCREEN_ON) scoped strictly to this screen
 * - Lifecycle-safe battery and system time/timezone/date observers
 * - Tap-to-reveal minimalist overlay with auto-hide and shared safe exit logic
 */
@Composable
fun FlipClockScreen(
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val settingsRepository = remember(appContext) { FlipClockSettingsRepository(appContext) }
    val stopwatchRepository = remember(appContext) { StopwatchStateRepository(appContext) }
    val appLanguage = LocalAppLanguage.current
    val isDarkTheme = MydailyTheme.isDarkTheme
    val palette = rememberFlipClockPalette(isDarkTheme = isDarkTheme)

    val viewModel: FlipClockViewModel = viewModel(
        factory = FlipClockViewModel.factory(
            settingsRepository = settingsRepository,
            localeProvider = { appLanguage.locale }
        )
    )
    val stopwatchViewModel: StopwatchViewModel = viewModel(
        factory = StopwatchViewModel.factory(
            stateRepository = stopwatchRepository,
            bootCountProvider = { readDeviceBootCount(appContext) }
        )
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val stopwatchUiState by stopwatchViewModel.uiState.collectAsStateWithLifecycle()

    // Page 0 = Stopwatch, Page 1 = Clock (default).
    // Swiping RIGHT on Clock slides smoothly to Stopwatch; swiping LEFT returns to Clock.
    val pagerState = rememberPagerState(
        initialPage = PAGE_CLOCK,
        pageCount = { PAGE_COUNT }
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(appLanguage) {
        viewModel.updateLocale(appLanguage.locale)
    }

    // Android system integration: Landscape + Immersive + Keep Screen Awake (shared by both pages)
    val systemController = rememberFlipClockSystemController(isDarkTheme = isDarkTheme)

    LaunchedEffect(uiState.isSettingsSheetOpen) {
        if (!uiState.isSettingsSheetOpen) {
            systemController.applyImmersiveBars()
        }
    }

    // System observers (lifecycle-safe BroadcastReceivers)
    ObserveBatteryStatusEffect(
        onBatteryStatusChanged = viewModel::onBatteryStatusChanged
    )
    ObserveSystemTimeChangesEffect(
        onTimeOrZoneChanged = {
            viewModel.syncNow()
            stopwatchViewModel.syncNow()
        },
        onActiveStateChanged = { active ->
            viewModel.setClockActive(active)
            stopwatchViewModel.setTickerActive(active)
        }
    )

    // Unified safe exit used by both Back button and Android system Back Gesture
    val performSafeExit = remember(viewModel, systemController, isDarkTheme, onExit) {
        {
            viewModel.onPrepareExit()
            systemController.restorePreviousSystemState(isDarkThemeOnExit = isDarkTheme)
            onExit()
        }
    }

    BackHandler(enabled = true) {
        when {
            uiState.isSettingsSheetOpen -> viewModel.onDismissSettings()
            pagerState.currentPage == PAGE_STOPWATCH -> {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(PAGE_CLOCK)
                }
            }
            else -> performSafeExit()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .testTag("flip_clock_pager_container")
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            userScrollEnabled = !uiState.isSettingsSheetOpen,
            modifier = Modifier
                .fillMaxSize()
                .testTag("flip_clock_pager")
        ) { page ->
            when (page) {
                PAGE_STOPWATCH -> {
                    FlipStopwatchContent(
                        uiState = stopwatchUiState,
                        dateDayLabel = uiState.timeSnapshot.dateDayLabel,
                        batteryStatus = uiState.batteryStatus,
                        fontStyle = uiState.fontStyle,
                        palette = palette,
                        onScreenTapped = stopwatchViewModel::onScreenTapped,
                        onControlsInteractionChanged = stopwatchViewModel::onControlsInteractionChanged,
                        onPrimaryActionClick = stopwatchViewModel::onPrimaryAction,
                        onResetClick = stopwatchViewModel::onReset
                    )
                }
                else -> {
                    FlipClockContent(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
                        onScreenTapped = viewModel::onScreenTapped,
                        onBackClick = performSafeExit,
                        onOpenSettings = viewModel::onOpenSettings,
                        onDismissSettings = viewModel::onDismissSettings,
                        onSelectTimeFormat = viewModel::onSelectTimeFormat,
                        onToggleShowSeconds = viewModel::onToggleShowSeconds,
                        onSelectFontStyle = viewModel::onSelectFontStyle
                    )
                }
            }
        }
    }
}

@Composable
internal fun FlipClockContent(
    uiState: FlipClockUiState,
    isDarkTheme: Boolean,
    onScreenTapped: () -> Unit,
    onBackClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissSettings: () -> Unit,
    onSelectTimeFormat: (ClockTimeFormat) -> Unit,
    onToggleShowSeconds: (Boolean) -> Unit,
    onSelectFontStyle: (ClockFontStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberFlipClockPalette(isDarkTheme = isDarkTheme)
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
            .testTag("flip_clock_root")
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val showAmPm = uiState.timeSnapshot.amPm != null
            val metrics = remember(
                maxWidth,
                maxHeight,
                uiState.showSeconds,
                showAmPm,
                uiState.fontStyle,
                zoomScale
            ) {
                FlipClockLayoutCalculator.calculate(
                    maxWidth = maxWidth,
                    maxHeight = maxHeight,
                    showSeconds = uiState.showSeconds,
                    showAmPm = showAmPm,
                    fontStyle = uiState.fontStyle,
                    zoomScale = zoomScale
                )
            }

            // Supporting information (Top-left Date & Day, Top-right Battery)
            FlipClockTopBarInfo(
                dateDayLabel = uiState.timeSnapshot.dateDayLabel,
                batteryStatus = uiState.batteryStatus,
                isControlsVisible = uiState.isControlsVisible,
                metrics = metrics,
                palette = palette,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        horizontal = metrics.horizontalSafePadding,
                        vertical = metrics.verticalSafePadding
                    )
            )

            // Centered Mechanical Split-Flap Clock
            FlipClockDisplay(
                snapshot = uiState.timeSnapshot,
                showSeconds = uiState.showSeconds,
                metrics = metrics,
                palette = palette,
                fontStyle = uiState.fontStyle,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = metrics.horizontalSafePadding)
            )

            // Tap-to-reveal minimalist overlay (Top-left Back, Top-right Settings)
            FlipClockControlsOverlay(
                visible = uiState.isControlsVisible,
                palette = palette,
                onBackClick = onBackClick,
                onSettingsClick = onOpenSettings,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        horizontal = metrics.horizontalSafePadding,
                        vertical = metrics.verticalSafePadding
                    )
            )
        }
    }

    if (uiState.isSettingsSheetOpen) {
        FlipClockSettingsSheet(
            timeFormat = uiState.timeFormat,
            showSeconds = uiState.showSeconds,
            fontStyle = uiState.fontStyle,
            onSelectTimeFormat = onSelectTimeFormat,
            onToggleShowSeconds = onToggleShowSeconds,
            onSelectFontStyle = onSelectFontStyle,
            onDismiss = onDismissSettings
        )
    }
}

/**
 * Handles both two-finger pinch-to-zoom and single-finger tap-to-reveal controls
 * without interfering with overlay buttons or ongoing split-flap animations:
 * - Two-finger pinch adjusts [onZoomChange] continuously and never triggers [onTap].
 * - Single tap (within touch slop, unconsumed by overlay buttons) triggers [onTap].
 */
internal suspend fun PointerInputScope.detectClockTapAndPinch(
    onTap: () -> Unit,
    onZoomChange: (Float) -> Unit
) {
    awaitEachGesture {
        val firstDown = awaitFirstDown(requireUnconsumed = true)
        val downPosition = firstDown.position
        var wasMultiTouch = false
        var movedBeyondSlop = false
        val touchSlop = viewConfiguration.touchSlop

        do {
            val event = awaitPointerEvent()
            val pressedCount = event.changes.count { it.pressed }

            if (pressedCount >= 2) {
                wasMultiTouch = true
                val zoomFactor = event.calculateZoom()
                if (zoomFactor.isFinite() && zoomFactor != 1f) {
                    onZoomChange(zoomFactor)
                    event.changes.forEach { change ->
                        if (change.positionChanged()) {
                            change.consume()
                        }
                    }
                }
            } else if (!wasMultiTouch) {
                val primaryChange = event.changes.firstOrNull { it.id == firstDown.id }
                if (primaryChange != null) {
                    if (primaryChange.isConsumed ||
                        (primaryChange.position - downPosition).getDistance() > touchSlop
                    ) {
                        movedBeyondSlop = true
                    }
                }
            }
        } while (event.changes.any { it.pressed })

        if (!wasMultiTouch && !movedBeyondSlop) {
            val upChange = currentEvent.changes.firstOrNull { it.id == firstDown.id }
            if (upChange == null || !upChange.isConsumed) {
                onTap()
            }
        }
    }
}
