package com.example

import com.example.screens.tools.flip_clock.data.StopwatchStateDataSource
import com.example.screens.tools.flip_clock.domain.StopwatchCalculator
import com.example.screens.tools.flip_clock.domain.StopwatchPersistedState
import com.example.screens.tools.flip_clock.domain.StopwatchPrimaryAction
import com.example.screens.tools.flip_clock.domain.StopwatchStatus
import com.example.screens.tools.flip_clock.state.StopwatchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

private class FakeStopwatchStateRepository(
    initial: StopwatchPersistedState = StopwatchPersistedState()
) : StopwatchStateDataSource {
    var storedState: StopwatchPersistedState = initial
        private set
    var saveCount: Int = 0
        private set

    override suspend fun loadState(): StopwatchPersistedState = storedState

    override suspend fun saveState(state: StopwatchPersistedState) {
        storedState = state
        saveCount++
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class StopwatchLogicTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun stopwatchCalculator_formatsBoundariesAndClampsOverflow() {
        val zero = StopwatchCalculator.createSnapshot(0L)
        assertEquals("00:00:00", zero.accessibleTimeLabel)
        assertFalse(zero.isOverflowed)

        val oneMinuteFive = StopwatchCalculator.createSnapshot(65_900L)
        assertEquals('0', oneMinuteFive.hourTens)
        assertEquals('0', oneMinuteFive.hourOnes)
        assertEquals('0', oneMinuteFive.minuteTens)
        assertEquals('1', oneMinuteFive.minuteOnes)
        assertEquals('0', oneMinuteFive.secondTens)
        assertEquals('5', oneMinuteFive.secondOnes)
        assertEquals("00:01:05", oneMinuteFive.accessibleTimeLabel)
        assertFalse(oneMinuteFive.isOverflowed)

        val twoHours = StopwatchCalculator.createSnapshot(
            (2L * 3_600L + 14L * 60L + 39L) * 1_000L
        )
        assertEquals("02:14:39", twoHours.accessibleTimeLabel)

        val maxExact = StopwatchCalculator.createSnapshot(StopwatchCalculator.MAX_DISPLAY_MILLIS)
        assertEquals("99:59:59", maxExact.accessibleTimeLabel)
        assertFalse(maxExact.isOverflowed)

        val overflow = StopwatchCalculator.createSnapshot(
            StopwatchCalculator.MAX_DISPLAY_MILLIS + 5_000L
        )
        assertEquals("99:59:59", overflow.accessibleTimeLabel)
        assertTrue(overflow.isOverflowed)
        assertEquals(StopwatchCalculator.MAX_DISPLAY_MILLIS + 5_000L, overflow.elapsedMillis)
    }

    @Test
    fun stopwatchCalculator_millisUntilNextSecondAlignsToBoundary() {
        assertEquals(1_005L, StopwatchCalculator.millisUntilNextSecond(0L))
        assertEquals(755L, StopwatchCalculator.millisUntilNextSecond(250L))
        assertEquals(16L, StopwatchCalculator.millisUntilNextSecond(999L))
        assertEquals(1_005L, StopwatchCalculator.millisUntilNextSecond(5_000L))
    }

    @Test
    fun viewModel_idleStartPauseResumeResetStateTransitionsAndButtonVisibility() = runTest(testDispatcher) {
        var monotonicNow = 10_000L
        val repo = FakeStopwatchStateRepository()
        val vm = StopwatchViewModel(
            stateRepository = repo,
            elapsedRealtimeMillis = { monotonicNow },
            bootCountProvider = { 7 }
        )

        try {
            runCurrent()

            // Idle state: 00:00:00, primary = Start, Reset hidden
            assertEquals(StopwatchStatus.IDLE, vm.uiState.value.status)
            assertEquals("00:00:00", vm.uiState.value.snapshot.accessibleTimeLabel)
            assertEquals(StopwatchPrimaryAction.START, vm.uiState.value.primaryAction)
            assertFalse(vm.uiState.value.isResetVisible)

            // Start -> Running, primary = Pause, Reset hidden
            vm.onPrimaryAction()
            runCurrent()
            assertEquals(StopwatchStatus.RUNNING, vm.uiState.value.status)
            assertEquals(StopwatchPrimaryAction.PAUSE, vm.uiState.value.primaryAction)
            assertFalse(vm.uiState.value.isResetVisible)
            assertEquals(10_000L, repo.storedState.startElapsedRealtimeMillis)
            assertEquals(7, repo.storedState.savedBootCount)

            // Advance monotonic clock by 3.4 seconds and ticker by 3.1s
            monotonicNow = 13_400L
            advanceTimeBy(3_100L)
            runCurrent()
            assertEquals("00:00:03", vm.uiState.value.snapshot.accessibleTimeLabel)

            // Pause -> preserves exact 3400ms, primary = Resume, Reset visible
            vm.onPrimaryAction()
            runCurrent()
            assertEquals(StopwatchStatus.PAUSED, vm.uiState.value.status)
            assertEquals(StopwatchPrimaryAction.RESUME, vm.uiState.value.primaryAction)
            assertTrue(vm.uiState.value.isResetVisible)
            assertEquals(3_400L, vm.uiState.value.snapshot.elapsedMillis)
            assertEquals(3_400L, repo.storedState.accumulatedElapsedMillis)
            assertNull(repo.storedState.startElapsedRealtimeMillis)

            // Time passes while paused -> elapsed MUST NOT advance
            monotonicNow = 40_000L
            advanceTimeBy(10_000L)
            runCurrent()
            assertEquals(3_400L, vm.uiState.value.snapshot.elapsedMillis)
            assertEquals("00:00:03", vm.uiState.value.snapshot.accessibleTimeLabel)

            // Resume -> continues smoothly from 3400ms
            vm.onPrimaryAction()
            runCurrent()
            assertEquals(StopwatchStatus.RUNNING, vm.uiState.value.status)
            assertEquals(StopwatchPrimaryAction.PAUSE, vm.uiState.value.primaryAction)
            assertFalse(vm.uiState.value.isResetVisible)

            // 1.6s later -> exact 5.0s elapsed (crosses from 3s -> 5s accurately)
            monotonicNow = 41_600L
            advanceTimeBy(700L)
            runCurrent()
            assertEquals("00:00:05", vm.uiState.value.snapshot.accessibleTimeLabel)
            assertEquals(5_000L, vm.uiState.value.snapshot.elapsedMillis)

            // Pause then Reset -> returns cleanly to Idle 00:00:00, Start visible, Reset hidden
            vm.onPause()
            runCurrent()
            assertTrue(vm.uiState.value.isResetVisible)

            vm.onReset()
            runCurrent()
            assertEquals(StopwatchStatus.IDLE, vm.uiState.value.status)
            assertEquals("00:00:00", vm.uiState.value.snapshot.accessibleTimeLabel)
            assertEquals(0L, vm.uiState.value.snapshot.elapsedMillis)
            assertEquals(StopwatchPrimaryAction.START, vm.uiState.value.primaryAction)
            assertFalse(vm.uiState.value.isResetVisible)
            assertEquals(StopwatchStatus.IDLE, repo.storedState.status)
            assertEquals(0L, repo.storedState.accumulatedElapsedMillis)
        } finally {
            vm.setTickerActive(false)
            runCurrent()
        }
    }

    @Test
    fun viewModel_backgroundingStopsUiTicksButPreservesMonotonicAccuracyOnResume() = runTest(testDispatcher) {
        var monotonicNow = 50_000L
        var clockReads = 0
        val repo = FakeStopwatchStateRepository()
        val vm = StopwatchViewModel(
            stateRepository = repo,
            elapsedRealtimeMillis = {
                clockReads++
                monotonicNow
            }
        )

        try {
            runCurrent()
            vm.onStart()
            runCurrent()

            // Backgrounded (ticker paused, stopwatch still RUNNING)
            vm.setTickerActive(false)
            runCurrent()
            val readsWhileBackgroundStart = clockReads

            // Simulate 12 seconds spent in background / on another app
            monotonicNow = 62_000L
            advanceTimeBy(12_000L)
            runCurrent()
            // Ticker did NOT loop while backgrounded (only one immediate sync read allowed)
            assertTrue(clockReads - readsWhileBackgroundStart <= 2)
            assertEquals(StopwatchStatus.RUNNING, vm.uiState.value.status)

            // Return to foreground -> immediately jumps to accurate 00:00:12
            vm.setTickerActive(true)
            vm.syncNow()
            runCurrent()
            assertEquals("00:00:12", vm.uiState.value.snapshot.accessibleTimeLabel)
            assertEquals(12_000L, vm.uiState.value.snapshot.elapsedMillis)
        } finally {
            vm.setTickerActive(false)
            runCurrent()
        }
    }

    @Test
    fun viewModel_restoresRunningStopwatchAcrossProcessRecreationUsingSameBoot() = runTest(testDispatcher) {
        val persisted = StopwatchPersistedState(
            status = StopwatchStatus.RUNNING,
            accumulatedElapsedMillis = 15_000L,
            startElapsedRealtimeMillis = 100_000L,
            savedBootCount = 12
        )
        val repo = FakeStopwatchStateRepository(initial = persisted)

        val monotonicNow = 145_500L // +45.5s since start -> total 60.5s (00:01:00)
        val vm = StopwatchViewModel(
            stateRepository = repo,
            elapsedRealtimeMillis = { monotonicNow },
            bootCountProvider = { 12 }
        )

        try {
            runCurrent()
            assertEquals(StopwatchStatus.RUNNING, vm.uiState.value.status)
            assertEquals("00:01:00", vm.uiState.value.snapshot.accessibleTimeLabel)
            assertEquals(60_500L, vm.uiState.value.snapshot.elapsedMillis)
            assertEquals(StopwatchPrimaryAction.PAUSE, vm.uiState.value.primaryAction)
            assertFalse(vm.uiState.value.isResetVisible)
        } finally {
            vm.setTickerActive(false)
            runCurrent()
        }
    }

    @Test
    fun restoreState_handlesDeviceRebootAndBackwardMonotonicClockSafely() {
        // Case 1: Boot count changed with previously paused accumulated time -> PAUSED at saved value
        val rebootedWithAccumulated = StopwatchCalculator.restoreState(
            persisted = StopwatchPersistedState(
                status = StopwatchStatus.RUNNING,
                accumulatedElapsedMillis = 22_000L,
                startElapsedRealtimeMillis = 500_000L,
                savedBootCount = 3
            ),
            currentElapsedRealtimeMillis = 900_000L,
            currentBootCount = 4
        )
        assertTrue(rebootedWithAccumulated.wasRecoveredFromInvalidClock)
        assertEquals(StopwatchStatus.PAUSED, rebootedWithAccumulated.status)
        assertEquals(22_000L, rebootedWithAccumulated.accumulatedElapsedMillis)
        assertNull(rebootedWithAccumulated.startElapsedRealtimeMillis)

        // Case 2: Rebooted with 0 accumulated time -> cleanly reset to IDLE 00:00:00
        val rebootedFromZero = StopwatchCalculator.restoreState(
            persisted = StopwatchPersistedState(
                status = StopwatchStatus.RUNNING,
                accumulatedElapsedMillis = 0L,
                startElapsedRealtimeMillis = 500_000L,
                savedBootCount = 3
            ),
            currentElapsedRealtimeMillis = 5_000L,
            currentBootCount = 4
        )
        assertTrue(rebootedFromZero.wasRecoveredFromInvalidClock)
        assertEquals(StopwatchStatus.IDLE, rebootedFromZero.status)
        assertEquals(0L, rebootedFromZero.accumulatedElapsedMillis)
        assertNull(rebootedFromZero.startElapsedRealtimeMillis)

        // Case 3: Boot count unavailable, but elapsedRealtime < startRef -> treated as invalid clock
        val clockBackwards = StopwatchCalculator.restoreState(
            persisted = StopwatchPersistedState(
                status = StopwatchStatus.RUNNING,
                accumulatedElapsedMillis = 8_000L,
                startElapsedRealtimeMillis = 200_000L,
                savedBootCount = null
            ),
            currentElapsedRealtimeMillis = 12_000L,
            currentBootCount = null
        )
        assertTrue(clockBackwards.wasRecoveredFromInvalidClock)
        assertEquals(StopwatchStatus.PAUSED, clockBackwards.status)
        assertEquals(8_000L, clockBackwards.accumulatedElapsedMillis)
        assertNull(clockBackwards.startElapsedRealtimeMillis)

        // Case 4: PAUSED with 0 accumulated -> normalized to IDLE
        val pausedZero = StopwatchCalculator.restoreState(
            persisted = StopwatchPersistedState(
                status = StopwatchStatus.PAUSED,
                accumulatedElapsedMillis = 0L,
                startElapsedRealtimeMillis = null,
                savedBootCount = null
            ),
            currentElapsedRealtimeMillis = 50_000L,
            currentBootCount = 1
        )
        assertFalse(pausedZero.wasRecoveredFromInvalidClock)
        assertEquals(StopwatchStatus.IDLE, pausedZero.status)
    }

    @Test
    fun viewModel_rapidSyncCallsNeverDuplicateTickerOrDoubleCount() = runTest(testDispatcher) {
        var monotonicNow = 1_000L
        val repo = FakeStopwatchStateRepository()
        val vm = StopwatchViewModel(
            stateRepository = repo,
            elapsedRealtimeMillis = { monotonicNow }
        )

        try {
            runCurrent()
            vm.onStart()
            runCurrent()

            // Fire multiple rapid syncs while running
            repeat(10) { vm.syncNow() }
            runCurrent()

            // Advance exactly 2 seconds -> must display 00:00:02 (never multiplied/drifted)
            monotonicNow = 3_000L
            advanceTimeBy(2_100L)
            runCurrent()
            assertEquals("00:00:02", vm.uiState.value.snapshot.accessibleTimeLabel)
            assertEquals(2_000L, vm.uiState.value.snapshot.elapsedMillis)
        } finally {
            vm.setTickerActive(false)
            runCurrent()
        }
    }

    @Test
    fun viewModel_autoHideControlsFlowRespectsStartTapRestartAndActiveInteraction() = runTest(testDispatcher) {
        var monotonicNow = 10_000L
        val repo = FakeStopwatchStateRepository()
        val vm = StopwatchViewModel(
            stateRepository = repo,
            elapsedRealtimeMillis = { monotonicNow },
            controlsAutoHideMillis = 3_000L
        )

        try {
            runCurrent()
            // Idle: Start button stays visible
            assertTrue(vm.uiState.value.isControlsVisible)
            advanceTimeBy(10_000L)
            runCurrent()
            assertTrue(vm.uiState.value.isControlsVisible)

            // Start: controls hide automatically while stopwatch starts running
            vm.onStart()
            runCurrent()
            assertEquals(StopwatchStatus.RUNNING, vm.uiState.value.status)
            assertFalse(vm.uiState.value.isControlsVisible)

            // Tap display while running -> controls appear and stay visible before 3s
            monotonicNow = 12_000L
            vm.onScreenTapped()
            runCurrent()
            assertTrue(vm.uiState.value.isControlsVisible)
            assertEquals(StopwatchPrimaryAction.PAUSE, vm.uiState.value.primaryAction)

            // 2s later: still visible; tap again to restart the 3s countdown
            monotonicNow = 14_000L
            advanceTimeBy(2_000L)
            runCurrent()
            assertTrue(vm.uiState.value.isControlsVisible)
            vm.onScreenTapped()
            runCurrent()

            // 2s after second tap (4s after first): still visible because countdown restarted
            monotonicNow = 16_000L
            advanceTimeBy(2_000L)
            runCurrent()
            assertTrue(vm.uiState.value.isControlsVisible)

            // User holds button before timeout -> must NOT auto-hide while interacting
            vm.onControlsInteractionChanged(true)
            monotonicNow = 20_000L
            advanceTimeBy(4_000L)
            runCurrent()
            assertTrue(vm.uiState.value.isControlsVisible)

            // User releases button -> auto-hides after 3s while timing continues accurately
            vm.onControlsInteractionChanged(false)
            monotonicNow = 23_100L
            advanceTimeBy(3_100L)
            runCurrent()
            assertFalse(vm.uiState.value.isControlsVisible)
            assertEquals(StopwatchStatus.RUNNING, vm.uiState.value.status)
            assertEquals("00:00:13", vm.uiState.value.snapshot.accessibleTimeLabel)

            // Pause -> Resume + Reset appear, then auto-hide after 3s
            vm.onScreenTapped()
            runCurrent()
            vm.onPause()
            runCurrent()
            assertEquals(StopwatchStatus.PAUSED, vm.uiState.value.status)
            assertTrue(vm.uiState.value.isControlsVisible)
            assertTrue(vm.uiState.value.isResetVisible)

            advanceTimeBy(3_000L)
            runCurrent()
            assertFalse(vm.uiState.value.isControlsVisible)

            // Tap while paused -> reveals Resume + Reset again; Reset returns to Idle (always visible)
            vm.onScreenTapped()
            runCurrent()
            assertTrue(vm.uiState.value.isControlsVisible)
            assertTrue(vm.uiState.value.isResetVisible)

            vm.onReset()
            runCurrent()
            assertEquals(StopwatchStatus.IDLE, vm.uiState.value.status)
            assertTrue(vm.uiState.value.isControlsVisible)
            assertFalse(vm.uiState.value.isResetVisible)
        } finally {
            vm.setTickerActive(false)
            runCurrent()
        }
    }

    @Test
    fun viewModel_restoredStatesSetInitialControlsVisibilityCorrectly() = runTest(testDispatcher) {
        val runningRepo = FakeStopwatchStateRepository(
            initial = StopwatchPersistedState(
                status = StopwatchStatus.RUNNING,
                accumulatedElapsedMillis = 5_000L,
                startElapsedRealtimeMillis = 10_000L,
                savedBootCount = 1
            )
        )
        val runningVm = StopwatchViewModel(
            stateRepository = runningRepo,
            elapsedRealtimeMillis = { 12_000L },
            bootCountProvider = { 1 },
            controlsAutoHideMillis = 3_000L
        )
        try {
            runCurrent()
            assertEquals(StopwatchStatus.RUNNING, runningVm.uiState.value.status)
            assertFalse(runningVm.uiState.value.isControlsVisible)
        } finally {
            runningVm.setTickerActive(false)
            runCurrent()
        }

        val pausedRepo = FakeStopwatchStateRepository(
            initial = StopwatchPersistedState(
                status = StopwatchStatus.PAUSED,
                accumulatedElapsedMillis = 8_000L,
                startElapsedRealtimeMillis = null,
                savedBootCount = null
            )
        )
        val pausedVm = StopwatchViewModel(
            stateRepository = pausedRepo,
            elapsedRealtimeMillis = { 12_000L },
            bootCountProvider = { 1 },
            controlsAutoHideMillis = 3_000L
        )
        try {
            runCurrent()
            assertEquals(StopwatchStatus.PAUSED, pausedVm.uiState.value.status)
            assertTrue(pausedVm.uiState.value.isControlsVisible)
            advanceTimeBy(3_000L)
            runCurrent()
            assertFalse(pausedVm.uiState.value.isControlsVisible)
        } finally {
            pausedVm.setTickerActive(false)
            runCurrent()
        }
    }
}
