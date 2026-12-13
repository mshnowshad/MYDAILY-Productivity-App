package com.example

import android.os.BatteryManager
import androidx.compose.ui.unit.dp
import com.example.screens.tools.flip_clock.data.FlipClockSettings
import com.example.screens.tools.flip_clock.data.FlipClockSettingsDataSource
import com.example.screens.tools.flip_clock.domain.ClockFontStyle
import com.example.screens.tools.flip_clock.domain.ClockTimeCalculator
import com.example.screens.tools.flip_clock.domain.ClockTimeFormat
import com.example.screens.tools.flip_clock.state.FlipClockViewModel
import com.example.screens.tools.flip_clock.system.BatteryStatus
import com.example.screens.tools.flip_clock.system.BatteryStatusParser
import com.example.screens.tools.flip_clock.ui.FlipClockLayoutCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private class FakeFlipClockSettingsRepository(
    initial: FlipClockSettings = FlipClockSettings()
) : FlipClockSettingsDataSource {
    private val state = MutableStateFlow(initial)
    override val settingsFlow: Flow<FlipClockSettings> = state

    override suspend fun setTimeFormat(format: ClockTimeFormat) {
        state.update { it.copy(timeFormat = format) }
    }

    override suspend fun setShowSeconds(showSeconds: Boolean) {
        state.update { it.copy(showSeconds = showSeconds) }
    }

    override suspend fun setFontStyle(fontStyle: ClockFontStyle) {
        state.update { it.copy(fontStyle = fontStyle) }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class FlipClockLogicTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun localMillis(
        year: Int,
        monthZeroBased: Int,
        day: Int,
        hour24: Int,
        minute: Int,
        second: Int,
        millis: Int = 0,
        timeZone: TimeZone = TimeZone.getTimeZone("UTC")
    ): Long {
        return Calendar.getInstance(timeZone, Locale.ENGLISH).apply {
            clear()
            set(year, monthZeroBased, day, hour24, minute, second)
            set(Calendar.MILLISECOND, millis)
        }.timeInMillis
    }

    @Test
    fun clockTimeCalculator_formats12hAnd24hAndDateDayCorrectly() {
        val utc = TimeZone.getTimeZone("UTC")

        // Sunday, 13 December 2026 at 00:05:09 UTC (midnight)
        val midnight = localMillis(2026, Calendar.DECEMBER, 13, 0, 5, 9, timeZone = utc)
        val snap12Midnight = ClockTimeCalculator.createSnapshot(
            nowMillis = midnight,
            timeFormat = ClockTimeFormat.HOUR_12,
            showSeconds = true,
            timeZone = utc,
            locale = Locale.ENGLISH
        )
        assertEquals('1', snap12Midnight.hourTens)
        assertEquals('2', snap12Midnight.hourOnes)
        assertEquals('0', snap12Midnight.minuteTens)
        assertEquals('5', snap12Midnight.minuteOnes)
        assertEquals('0', snap12Midnight.secondTens)
        assertEquals('9', snap12Midnight.secondOnes)
        assertEquals("AM", snap12Midnight.amPm)
        assertEquals("13 DECEMBER | SUNDAY", snap12Midnight.dateDayLabel)

        val snap24Midnight = ClockTimeCalculator.createSnapshot(
            nowMillis = midnight,
            timeFormat = ClockTimeFormat.HOUR_24,
            showSeconds = true,
            timeZone = utc,
            locale = Locale.ENGLISH
        )
        assertEquals('0', snap24Midnight.hourTens)
        assertEquals('0', snap24Midnight.hourOnes)
        assertNull(snap24Midnight.amPm)

        // Afternoon 15:42:58 -> 03:42:58 PM in 12h, 15:42:58 in 24h
        val afternoon = localMillis(2026, Calendar.DECEMBER, 13, 15, 42, 58, timeZone = utc)
        val snap12Afternoon = ClockTimeCalculator.createSnapshot(
            nowMillis = afternoon,
            timeFormat = ClockTimeFormat.HOUR_12,
            showSeconds = false,
            timeZone = utc,
            locale = Locale.ENGLISH
        )
        assertEquals('0', snap12Afternoon.hourTens)
        assertEquals('3', snap12Afternoon.hourOnes)
        assertEquals("PM", snap12Afternoon.amPm)
        assertEquals("03:42 PM", snap12Afternoon.accessibleTimeLabel)

        val snap24Afternoon = ClockTimeCalculator.createSnapshot(
            nowMillis = afternoon,
            timeFormat = ClockTimeFormat.HOUR_24,
            showSeconds = true,
            timeZone = utc,
            locale = Locale.ENGLISH
        )
        assertEquals('1', snap24Afternoon.hourTens)
        assertEquals('5', snap24Afternoon.hourOnes)
        assertNull(snap24Afternoon.amPm)
        assertEquals("15:42:58", snap24Afternoon.accessibleTimeLabel)
    }

    @Test
    fun clockTimeCalculator_boundaryDelaysAlignWithSecondAndMinuteTicks() {
        assertEquals(1_005L, ClockTimeCalculator.millisUntilNextSecond(10_000L))
        assertEquals(755L, ClockTimeCalculator.millisUntilNextSecond(10_250L))
        assertEquals(16L, ClockTimeCalculator.millisUntilNextSecond(10_999L))

        assertEquals(60_005L, ClockTimeCalculator.millisUntilNextMinute(60_000L))
        assertEquals(15_005L, ClockTimeCalculator.millisUntilNextMinute(105_000L))
    }

    @Test
    fun batteryStatusParser_calculatesPercentageAndChargingAccurately() {
        assertEquals(75, BatteryStatusParser.computePercentage(level = 75, scale = 100))
        assertEquals(50, BatteryStatusParser.computePercentage(level = 1, scale = 2))
        assertEquals(100, BatteryStatusParser.computePercentage(level = 120, scale = 100))
        assertEquals(42, BatteryStatusParser.computePercentage(level = -1, scale = -1, fallbackCapacity = 42))
        assertNull(BatteryStatusParser.computePercentage(level = -1, scale = 0, fallbackCapacity = null))

        assertTrue(
            BatteryStatusParser.isChargingFromExtras(
                status = BatteryManager.BATTERY_STATUS_CHARGING,
                plugged = 0
            )
        )
        assertTrue(
            BatteryStatusParser.isChargingFromExtras(
                status = BatteryManager.BATTERY_STATUS_FULL,
                plugged = BatteryManager.BATTERY_PLUGGED_AC
            )
        )
        assertFalse(
            BatteryStatusParser.isChargingFromExtras(
                status = BatteryManager.BATTERY_STATUS_DISCHARGING,
                plugged = 0
            )
        )
    }

    @Test
    fun layoutCalculator_scalesCleanlyAcrossSmallAndLargeLandscapeDisplays() {
        val sizes = listOf(
            480.dp to 280.dp,
            800.dp to 360.dp,
            1280.dp to 800.dp
        )

        sizes.forEach { (width, height) ->
            val withSeconds = FlipClockLayoutCalculator.calculate(
                maxWidth = width,
                maxHeight = height,
                showSeconds = true,
                showAmPm = true
            )
            val withoutSeconds = FlipClockLayoutCalculator.calculate(
                maxWidth = width,
                maxHeight = height,
                showSeconds = false,
                showAmPm = false
            )

            assertTrue("Cards with seconds must fit inside screen height", withSeconds.cardHeight < height)
            assertTrue("Cards without seconds must fit inside screen height", withoutSeconds.cardHeight < height)
            assertTrue(
                "Hiding seconds should allow equal or larger card width for better balance",
                withoutSeconds.cardWidth >= withSeconds.cardWidth
            )

            // Verify 6 cards + 3 gaps + 2 colons fit comfortably within screen width
            val sixCardTotalWidth =
                (withSeconds.cardWidth * 6f) +
                    (withSeconds.digitPairGap * 3f) +
                    (withSeconds.colonSlotWidth * 2f)
            assertTrue(
                "Total clock width ($sixCardTotalWidth) must not exceed screen width ($width)",
                sixCardTotalWidth < width
            )
        }
    }

    @Test
    fun viewModel_ticksAtBoundariesPersistsSettingsResyncsAndAutoHidesControls() = runTest(testDispatcher) {
        val utc = TimeZone.getTimeZone("UTC")
        var activeTz = utc
        var now = localMillis(2026, Calendar.DECEMBER, 13, 23, 59, 59, millis = 0, timeZone = utc)

        val settingsRepo = FakeFlipClockSettingsRepository()
        val viewModel = FlipClockViewModel(
            settingsRepository = settingsRepo,
            clockMillis = { now },
            timeZoneProvider = { activeTz },
            localeProvider = { Locale.ENGLISH },
            controlsAutoHideMillis = 3_500L
        )

        runCurrent()
        assertEquals('1', viewModel.uiState.value.timeSnapshot.hourTens)
        assertEquals('1', viewModel.uiState.value.timeSnapshot.hourOnes)
        assertEquals('5', viewModel.uiState.value.timeSnapshot.secondTens)
        assertEquals('9', viewModel.uiState.value.timeSnapshot.secondOnes)
        assertEquals("PM", viewModel.uiState.value.timeSnapshot.amPm)
        assertEquals("13 DECEMBER | SUNDAY", viewModel.uiState.value.timeSnapshot.dateDayLabel)

        // Advance past midnight boundary -> date updates automatically to 14 DECEMBER | MONDAY
        now += 1_005L
        advanceTimeBy(1_005L)
        runCurrent()
        assertEquals('1', viewModel.uiState.value.timeSnapshot.hourTens)
        assertEquals('2', viewModel.uiState.value.timeSnapshot.hourOnes)
        assertEquals('0', viewModel.uiState.value.timeSnapshot.secondOnes)
        assertEquals("AM", viewModel.uiState.value.timeSnapshot.amPm)
        assertEquals("14 DECEMBER | MONDAY", viewModel.uiState.value.timeSnapshot.dateDayLabel)

        // Switch to 24-hour format and hide seconds -> persists & updates snapshot
        viewModel.onSelectTimeFormat(ClockTimeFormat.HOUR_24)
        viewModel.onToggleShowSeconds(false)
        runCurrent()
        assertEquals(ClockTimeFormat.HOUR_24, viewModel.uiState.value.timeFormat)
        assertFalse(viewModel.uiState.value.showSeconds)
        assertNull(viewModel.uiState.value.timeSnapshot.amPm)
        assertEquals('0', viewModel.uiState.value.timeSnapshot.hourTens)
        assertEquals('0', viewModel.uiState.value.timeSnapshot.hourOnes)

        // Timezone change + syncNow() updates clock immediately
        activeTz = TimeZone.getTimeZone("Asia/Dhaka") // UTC+6
        viewModel.syncNow()
        runCurrent()
        assertEquals('0', viewModel.uiState.value.timeSnapshot.hourTens)
        assertEquals('6', viewModel.uiState.value.timeSnapshot.hourOnes)

        // Battery updates propagate cleanly
        viewModel.onBatteryStatusChanged(BatteryStatus(percentage = 82, isCharging = true, isAvailable = true))
        assertEquals(82, viewModel.uiState.value.batteryStatus.percentage)
        assertTrue(viewModel.uiState.value.batteryStatus.isCharging)

        // Tap-to-reveal overlay shows controls, then auto-hides after 3.5 seconds
        assertFalse(viewModel.uiState.value.isControlsVisible)
        viewModel.onScreenTapped()
        assertTrue(viewModel.uiState.value.isControlsVisible)

        // Opening settings keeps controls visible past auto-hide window
        viewModel.onOpenSettings()
        assertTrue(viewModel.uiState.value.isSettingsSheetOpen)
        advanceTimeBy(5_000L)
        runCurrent()
        assertTrue(viewModel.uiState.value.isControlsVisible)

        // Dismissing settings resumes 3.5s auto-hide countdown
        viewModel.onDismissSettings()
        assertFalse(viewModel.uiState.value.isSettingsSheetOpen)
        advanceTimeBy(3_500L)
        runCurrent()
        assertFalse(viewModel.uiState.value.isControlsVisible)

        // Stop clock cleanly so test scope finishes without lingering coroutines
        viewModel.setClockActive(false)
        viewModel.onPrepareExit()
        runCurrent()
    }

    @Test
    fun splitPanelGeometry_partitionsEvenAndOddCardHeightsIntoOneSeamlessDigit() {
        val even = com.example.screens.tools.flip_clock.ui.components.computeSplitPanelGeometry(
            fullWidthPx = 120,
            fullHeightPx = 180
        )
        assertEquals(90, even.topHalfHeightPx)
        assertEquals(90, even.bottomHalfHeightPx)
        assertEquals(180, even.topHalfHeightPx + even.bottomHalfHeightPx)
        assertEquals(-90, even.bottomContentOffsetYPx)

        val odd = com.example.screens.tools.flip_clock.ui.components.computeSplitPanelGeometry(
            fullWidthPx = 121,
            fullHeightPx = 181
        )
        assertEquals(90, odd.topHalfHeightPx)
        assertEquals(91, odd.bottomHalfHeightPx)
        assertEquals(181, odd.topHalfHeightPx + odd.bottomHalfHeightPx)
        // Bottom half starts strictly where top half ends -> 0px gap, 0px overlap
        assertEquals(-odd.topHalfHeightPx, odd.bottomContentOffsetYPx)
    }

    @Test
    fun fontStyle_defaultsToRobotoPersistsSelectionAndAdaptsDigitSizing() = runTest(testDispatcher) {
        assertEquals(ClockFontStyle.ROBOTO_INTER, ClockFontStyle.DEFAULT)
        assertEquals(ClockFontStyle.ROBOTO_INTER, ClockFontStyle.fromStorageKey(null))
        assertEquals(ClockFontStyle.ROBOTO_INTER, ClockFontStyle.fromStorageKey("unknown_key"))
        assertEquals(ClockFontStyle.ARIAL_BLACK, ClockFontStyle.fromStorageKey("arial_black"))
        assertEquals(ClockFontStyle.OSWALD_BEBAS, ClockFontStyle.fromStorageKey("oswald_bebas"))

        // Verify per-font layout sizing: heavy wide font < standard < condensed tall font
        val heavyMetrics = FlipClockLayoutCalculator.calculate(800.dp, 360.dp, true, true, ClockFontStyle.ARIAL_BLACK)
        val defaultMetrics = FlipClockLayoutCalculator.calculate(800.dp, 360.dp, true, true, ClockFontStyle.ROBOTO_INTER)
        val condensedMetrics = FlipClockLayoutCalculator.calculate(800.dp, 360.dp, true, true, ClockFontStyle.OSWALD_BEBAS)
        assertEquals(heavyMetrics.cardWidth, defaultMetrics.cardWidth)
        assertEquals(defaultMetrics.cardWidth, condensedMetrics.cardWidth)
        assertTrue(heavyMetrics.digitHeightDp < defaultMetrics.digitHeightDp)
        assertTrue(condensedMetrics.digitHeightDp > defaultMetrics.digitHeightDp)

        val settingsRepo = FakeFlipClockSettingsRepository()
        val viewModel = FlipClockViewModel(
            settingsRepository = settingsRepo,
            clockMillis = { 1_765_430_000_000L }
        )
        runCurrent()
        assertEquals(ClockFontStyle.ROBOTO_INTER, viewModel.uiState.value.fontStyle)

        viewModel.onSelectFontStyle(ClockFontStyle.OSWALD_BEBAS)
        runCurrent()
        assertEquals(ClockFontStyle.OSWALD_BEBAS, viewModel.uiState.value.fontStyle)

        viewModel.onSelectFontStyle(ClockFontStyle.ARIAL_BLACK)
        runCurrent()
        assertEquals(ClockFontStyle.ARIAL_BLACK, viewModel.uiState.value.fontStyle)

        viewModel.setClockActive(false)
        viewModel.onPrepareExit()
        runCurrent()
    }

    @Test
    fun palette_followsGlobalThemeAndPreservesLightBorderAndDarkBackground() {
        val darkScheme = androidx.compose.material3.darkColorScheme(
            background = com.example.theme.DarkBackground,
            surface = com.example.theme.DarkSurface,
            surfaceVariant = com.example.theme.DarkSurfaceContainer,
            onSurface = com.example.theme.DarkTextPrimary,
            onSurfaceVariant = com.example.theme.DarkTextSecondary,
            outline = com.example.theme.DarkOutline,
            error = com.example.theme.DarkError
        )
        val darkSemantic = com.example.theme.MydailySemanticColors(
            success = com.example.theme.DarkSuccess,
            successContainer = com.example.theme.DarkSuccessContainer,
            warning = com.example.theme.DarkWarning,
            warningContainer = com.example.theme.DarkWarningContainer,
            expense = com.example.theme.DarkError,
            expenseContainer = com.example.theme.DarkErrorContainer,
            hairlineBorder = com.example.theme.DarkOutline,
            surfaceContainer = com.example.theme.DarkSurfaceContainer
        )
        val darkPalette = com.example.screens.tools.flip_clock.ui.createFlipClockPalette(
            isDarkTheme = true,
            colorScheme = darkScheme,
            semanticColors = darkSemantic
        )
        assertEquals(com.example.theme.DarkBackground, darkPalette.background)
        assertFalse(darkPalette.background == androidx.compose.ui.graphics.Color.Black)
        assertEquals(com.example.theme.DarkSurfaceContainer, darkPalette.cardBackground)
        assertEquals(com.example.theme.DarkTextPrimary, darkPalette.digitText)

        val lightScheme = androidx.compose.material3.lightColorScheme(
            background = com.example.theme.LightBackground,
            surface = com.example.theme.LightSurface,
            surfaceVariant = com.example.theme.LightSurfaceContainer,
            onSurface = com.example.theme.LightTextPrimary,
            onSurfaceVariant = com.example.theme.LightTextSecondary,
            outline = com.example.theme.LightOutline,
            error = com.example.theme.LightError
        )
        val lightSemantic = com.example.theme.MydailySemanticColors(
            success = com.example.theme.LightSuccess,
            successContainer = com.example.theme.LightSuccessContainer,
            warning = com.example.theme.LightWarning,
            warningContainer = com.example.theme.LightWarningContainer,
            expense = com.example.theme.LightError,
            expenseContainer = com.example.theme.LightErrorContainer,
            hairlineBorder = com.example.theme.LightOutline,
            surfaceContainer = com.example.theme.LightSurfaceContainer
        )
        val lightPalette = com.example.screens.tools.flip_clock.ui.createFlipClockPalette(
            isDarkTheme = false,
            colorScheme = lightScheme,
            semanticColors = lightSemantic
        )
        assertEquals(com.example.theme.LightBackground, lightPalette.background)
        assertEquals(com.example.theme.LightSurface, lightPalette.cardBackground)
        assertEquals(com.example.theme.LightTextPrimary, lightPalette.digitText)
        assertFalse("Light border must contrast with card surface", lightPalette.cardBorder == lightPalette.cardBackground)
        assertFalse("Light border must contrast with screen background", lightPalette.cardBorder == lightPalette.background)
        assertFalse("Light middle seam must be clearly visible against card surface", lightPalette.seamColor == lightPalette.cardBackground)
    }

    @Test
    fun pinchZoom_scalesProportionallyClampsToScreenBoundsAndKeepsAmPmClearOfSeam() {
        val sizes = listOf(
            480.dp to 280.dp,
            800.dp to 360.dp,
            1280.dp to 800.dp
        )

        sizes.forEach { (width, height) ->
            val minZoom = FlipClockLayoutCalculator.calculate(
                maxWidth = width,
                maxHeight = height,
                showSeconds = true,
                showAmPm = true,
                zoomScale = 0.10f // below min -> should clamp to MIN_ZOOM_SCALE
            )
            val exactMinZoom = FlipClockLayoutCalculator.calculate(
                maxWidth = width,
                maxHeight = height,
                showSeconds = true,
                showAmPm = true,
                zoomScale = FlipClockLayoutCalculator.MIN_ZOOM_SCALE
            )
            val defaultZoom = FlipClockLayoutCalculator.calculate(
                maxWidth = width,
                maxHeight = height,
                showSeconds = true,
                showAmPm = true,
                zoomScale = FlipClockLayoutCalculator.DEFAULT_ZOOM_SCALE
            )
            val maxZoom = FlipClockLayoutCalculator.calculate(
                maxWidth = width,
                maxHeight = height,
                showSeconds = true,
                showAmPm = true,
                zoomScale = 5.0f // above max -> should clamp to MAX_ZOOM_SCALE
            )
            val exactMaxZoom = FlipClockLayoutCalculator.calculate(
                maxWidth = width,
                maxHeight = height,
                showSeconds = true,
                showAmPm = true,
                zoomScale = FlipClockLayoutCalculator.MAX_ZOOM_SCALE
            )

            assertEquals(exactMinZoom.cardWidth, minZoom.cardWidth)
            assertEquals(exactMaxZoom.cardWidth, maxZoom.cardWidth)

            assertTrue("Zooming out must shrink card width", minZoom.cardWidth < defaultZoom.cardWidth)
            assertTrue("Zooming in must enlarge card width", maxZoom.cardWidth > defaultZoom.cardWidth)
            assertTrue("Zooming in must enlarge digits proportionally", maxZoom.digitHeightDp > defaultZoom.digitHeightDp)
            assertTrue("Zooming out must shrink digits proportionally", minZoom.digitHeightDp < defaultZoom.digitHeightDp)

            // Even at maximum zoom, total rendered width and height must stay inside screen bounds
            val maxTotalWidth =
                (maxZoom.cardWidth * 6f) +
                    (maxZoom.digitPairGap * 3f) +
                    (maxZoom.colonSlotWidth * 2f)
            assertTrue(
                "Max-zoom clock width ($maxTotalWidth) must stay within screen width ($width)",
                maxTotalWidth <= width
            )
            assertTrue(
                "Max-zoom card height (${maxZoom.cardHeight}) must stay within screen height ($height)",
                maxZoom.cardHeight < height
            )

            // Digits for all 3 fonts must stay inside card height bounds
            ClockFontStyle.entries.forEach { style ->
                val styled = FlipClockLayoutCalculator.calculate(
                    maxWidth = width,
                    maxHeight = height,
                    showSeconds = true,
                    showAmPm = true,
                    fontStyle = style,
                    zoomScale = FlipClockLayoutCalculator.MAX_ZOOM_SCALE
                )
                assertTrue(
                    "Digit height for $style must stay strictly inside card height",
                    styled.digitHeightDp < styled.cardHeight
                )
            }

            // In-card AM/PM indicator stays in the top-right upper zone, well above the 50% middle seam
            val amPmBottomEdge = defaultZoom.amPmTopPadding + defaultZoom.amPmFontDp
            assertTrue(
                "AM/PM indicator ($amPmBottomEdge) must remain well above midpoint (${defaultZoom.cardHeight * 0.5f})",
                amPmBottomEdge < defaultZoom.cardHeight * 0.25f
            )
        }
    }
}
