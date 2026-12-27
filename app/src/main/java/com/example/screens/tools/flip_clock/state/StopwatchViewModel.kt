package com.example.screens.tools.flip_clock.state

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.screens.tools.flip_clock.data.StopwatchStateDataSource
import com.example.screens.tools.flip_clock.domain.StopwatchCalculator
import com.example.screens.tools.flip_clock.domain.StopwatchPersistedState
import com.example.screens.tools.flip_clock.domain.StopwatchSnapshot
import com.example.screens.tools.flip_clock.domain.StopwatchStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Manages Stopwatch state and monotonic second-boundary UI ticking.
 *
 * Key guarantees:
 * - Uses a monotonic clock ([elapsedRealtimeMillis]), never counter incrementing.
 * - Runs at most ONE ticker coroutine via [collectLatest], stopped when backgrounded.
 * - Backgrounding or swiping to the Clock page never pauses or resets a running stopwatch.
 * - Persists state on every transition so rotation, exit/re-entry, and process recreation
 *   keep accurate elapsed time (with safe reboot recovery).
 */
class StopwatchViewModel(
    private val stateRepository: StopwatchStateDataSource,
    private val elapsedRealtimeMillis: () -> Long = { SystemClock.elapsedRealtime() },
    private val bootCountProvider: () -> Int? = { null },
    private val controlsAutoHideMillis: Long = DEFAULT_CONTROLS_AUTO_HIDE_MS
) : ViewModel() {

    private data class TimingAnchor(
        val status: StopwatchStatus = StopwatchStatus.IDLE,
        val accumulatedElapsedMillis: Long = 0L,
        val startElapsedRealtimeMillis: Long? = null,
        val isReady: Boolean = false
    )

    private data class TickerConfig(
        val anchor: TimingAnchor,
        val isTickerActive: Boolean,
        val resyncTick: Long
    )

    private val anchorFlow = MutableStateFlow(TimingAnchor())
    private val isTickerActiveFlow = MutableStateFlow(true)
    private val resyncSignalFlow = MutableStateFlow(0L)

    private val _uiState = MutableStateFlow(StopwatchUiState())
    val uiState: StateFlow<StopwatchUiState> = _uiState.asStateFlow()

    private var autoHideJob: Job? = null
    private var isControlsInteracting: Boolean = false

    init {
        restorePersistedState()
        startTickerObserver()
    }

    private fun restorePersistedState() {
        viewModelScope.launch {
            val persisted = stateRepository.loadState()
            // Avoid overwriting a user action that already happened before load completed.
            if (anchorFlow.value.isReady) return@launch

            val restored = StopwatchCalculator.restoreState(
                persisted = persisted,
                currentElapsedRealtimeMillis = elapsedRealtimeMillis(),
                currentBootCount = bootCountProvider()
            )

            anchorFlow.value = TimingAnchor(
                status = restored.status,
                accumulatedElapsedMillis = restored.accumulatedElapsedMillis,
                startElapsedRealtimeMillis = restored.startElapsedRealtimeMillis,
                isReady = true
            )

            val initialElapsed = StopwatchCalculator.computeElapsedMillis(
                status = restored.status,
                accumulatedElapsedMillis = restored.accumulatedElapsedMillis,
                startElapsedRealtimeMillis = restored.startElapsedRealtimeMillis,
                currentElapsedRealtimeMillis = elapsedRealtimeMillis()
            ) ?: restored.accumulatedElapsedMillis

            val shouldShowControls = restored.status != StopwatchStatus.RUNNING
            _uiState.value = StopwatchUiState(
                status = restored.status,
                snapshot = StopwatchCalculator.createSnapshot(initialElapsed),
                isControlsVisible = shouldShowControls,
                isRestored = true
            )
            if (restored.status == StopwatchStatus.PAUSED) {
                scheduleControlsAutoHide()
            } else {
                cancelAutoHide()
            }

            if (restored.wasRecoveredFromInvalidClock) {
                persistCurrentAnchor()
            }
        }
    }

    private fun startTickerObserver() {
        viewModelScope.launch {
            combine(
                anchorFlow,
                isTickerActiveFlow,
                resyncSignalFlow
            ) { anchor, isTickerActive, resyncTick ->
                TickerConfig(
                    anchor = anchor,
                    isTickerActive = isTickerActive,
                    resyncTick = resyncTick
                )
            }.collectLatest { config ->
                val anchor = config.anchor
                if (!anchor.isReady) return@collectLatest

                if (anchor.status != StopwatchStatus.RUNNING) {
                    val staticElapsed = if (anchor.status == StopwatchStatus.PAUSED) {
                        anchor.accumulatedElapsedMillis
                    } else {
                        0L
                    }
                    updateSnapshotIfChanged(anchor.status, staticElapsed)
                    return@collectLatest
                }

                // Always compute the latest exact elapsed time right away on resume/resync,
                // even before checking whether periodic ticking should stay running.
                val nowImmediate = elapsedRealtimeMillis()
                val elapsedImmediate = StopwatchCalculator.computeElapsedMillis(
                    status = anchor.status,
                    accumulatedElapsedMillis = anchor.accumulatedElapsedMillis,
                    startElapsedRealtimeMillis = anchor.startElapsedRealtimeMillis,
                    currentElapsedRealtimeMillis = nowImmediate
                )
                if (elapsedImmediate == null) {
                    handleInvalidMonotonicReference(anchor.accumulatedElapsedMillis)
                    return@collectLatest
                }
                updateSnapshotIfChanged(StopwatchStatus.RUNNING, elapsedImmediate)

                if (!config.isTickerActive) return@collectLatest

                while (currentCoroutineContext().isActive) {
                    val now = elapsedRealtimeMillis()
                    val elapsed = StopwatchCalculator.computeElapsedMillis(
                        status = anchor.status,
                        accumulatedElapsedMillis = anchor.accumulatedElapsedMillis,
                        startElapsedRealtimeMillis = anchor.startElapsedRealtimeMillis,
                        currentElapsedRealtimeMillis = now
                    )
                    if (elapsed == null) {
                        handleInvalidMonotonicReference(anchor.accumulatedElapsedMillis)
                        return@collectLatest
                    }
                    updateSnapshotIfChanged(StopwatchStatus.RUNNING, elapsed)
                    delay(StopwatchCalculator.millisUntilNextSecond(elapsed))
                }
            }
        }
    }

    fun setTickerActive(active: Boolean) {
        isTickerActiveFlow.value = active
    }

    fun syncNow() {
        resyncSignalFlow.update { it + 1L }
    }

    fun onPrimaryAction() {
        val status = anchorFlow.value.status
        when (status) {
            StopwatchStatus.IDLE -> onStart()
            StopwatchStatus.RUNNING -> onPause()
            StopwatchStatus.PAUSED -> onResume()
        }
    }

    fun onScreenTapped() {
        val status = anchorFlow.value.status
        if (status == StopwatchStatus.IDLE) {
            cancelAutoHide()
            _uiState.update { if (it.isControlsVisible) it else it.copy(isControlsVisible = true) }
            return
        }
        _uiState.update { if (it.isControlsVisible) it else it.copy(isControlsVisible = true) }
        if (!isControlsInteracting) {
            scheduleControlsAutoHide()
        }
    }

    fun onControlsInteractionChanged(isInteracting: Boolean) {
        if (isControlsInteracting == isInteracting) return
        isControlsInteracting = isInteracting
        if (isInteracting) {
            cancelAutoHide()
        } else if (anchorFlow.value.status != StopwatchStatus.IDLE && _uiState.value.isControlsVisible) {
            scheduleControlsAutoHide()
        }
    }

    fun onStart() {
        val current = anchorFlow.value
        if (current.status != StopwatchStatus.IDLE) return

        cancelAutoHide()
        isControlsInteracting = false
        val startRef = elapsedRealtimeMillis()
        anchorFlow.value = TimingAnchor(
            status = StopwatchStatus.RUNNING,
            accumulatedElapsedMillis = 0L,
            startElapsedRealtimeMillis = startRef,
            isReady = true
        )
        _uiState.value = StopwatchUiState(
            status = StopwatchStatus.RUNNING,
            snapshot = StopwatchCalculator.createSnapshot(0L),
            isControlsVisible = false,
            isRestored = true
        )
        persistCurrentAnchor()
    }

    fun onPause() {
        val current = anchorFlow.value
        if (current.status != StopwatchStatus.RUNNING) return

        val now = elapsedRealtimeMillis()
        val exactElapsed = StopwatchCalculator.computeElapsedMillis(
            status = current.status,
            accumulatedElapsedMillis = current.accumulatedElapsedMillis,
            startElapsedRealtimeMillis = current.startElapsedRealtimeMillis,
            currentElapsedRealtimeMillis = now
        ) ?: current.accumulatedElapsedMillis.coerceAtLeast(0L)

        anchorFlow.value = TimingAnchor(
            status = StopwatchStatus.PAUSED,
            accumulatedElapsedMillis = exactElapsed,
            startElapsedRealtimeMillis = null,
            isReady = true
        )
        _uiState.value = StopwatchUiState(
            status = StopwatchStatus.PAUSED,
            snapshot = StopwatchCalculator.createSnapshot(exactElapsed),
            isControlsVisible = true,
            isRestored = true
        )
        isControlsInteracting = false
        scheduleControlsAutoHide()
        persistCurrentAnchor()
    }

    fun onResume() {
        val current = anchorFlow.value
        if (current.status != StopwatchStatus.PAUSED) return

        cancelAutoHide()
        isControlsInteracting = false
        val resumedElapsed = current.accumulatedElapsedMillis.coerceAtLeast(0L)
        val startRef = elapsedRealtimeMillis()
        anchorFlow.value = TimingAnchor(
            status = StopwatchStatus.RUNNING,
            accumulatedElapsedMillis = resumedElapsed,
            startElapsedRealtimeMillis = startRef,
            isReady = true
        )
        _uiState.value = StopwatchUiState(
            status = StopwatchStatus.RUNNING,
            snapshot = StopwatchCalculator.createSnapshot(resumedElapsed),
            isControlsVisible = false,
            isRestored = true
        )
        persistCurrentAnchor()
    }

    fun onReset() {
        val current = anchorFlow.value
        if (current.status == StopwatchStatus.IDLE && current.accumulatedElapsedMillis == 0L) {
            return
        }

        cancelAutoHide()
        isControlsInteracting = false
        anchorFlow.value = TimingAnchor(
            status = StopwatchStatus.IDLE,
            accumulatedElapsedMillis = 0L,
            startElapsedRealtimeMillis = null,
            isReady = true
        )
        _uiState.value = StopwatchUiState(
            status = StopwatchStatus.IDLE,
            snapshot = StopwatchSnapshot(),
            isControlsVisible = true,
            isRestored = true
        )
        persistCurrentAnchor()
    }

    private fun handleInvalidMonotonicReference(safeAccumulatedMillis: Long) {
        val clamped = safeAccumulatedMillis.coerceAtLeast(0L)
        val fallbackStatus = if (clamped > 0L) StopwatchStatus.PAUSED else StopwatchStatus.IDLE
        anchorFlow.value = TimingAnchor(
            status = fallbackStatus,
            accumulatedElapsedMillis = if (fallbackStatus == StopwatchStatus.PAUSED) clamped else 0L,
            startElapsedRealtimeMillis = null,
            isReady = true
        )
        _uiState.value = StopwatchUiState(
            status = fallbackStatus,
            snapshot = StopwatchCalculator.createSnapshot(
                if (fallbackStatus == StopwatchStatus.PAUSED) clamped else 0L
            ),
            isControlsVisible = true,
            isRestored = true
        )
        if (fallbackStatus == StopwatchStatus.PAUSED) {
            scheduleControlsAutoHide()
        } else {
            cancelAutoHide()
        }
        persistCurrentAnchor()
    }

    private fun scheduleControlsAutoHide() {
        cancelAutoHide()
        autoHideJob = viewModelScope.launch {
            delay(controlsAutoHideMillis)
            if (isControlsInteracting) return@launch
            _uiState.update { current ->
                if (current.status == StopwatchStatus.IDLE || !current.isControlsVisible) {
                    current
                } else {
                    current.copy(isControlsVisible = false)
                }
            }
        }
    }

    private fun cancelAutoHide() {
        autoHideJob?.cancel()
        autoHideJob = null
    }

    private fun updateSnapshotIfChanged(status: StopwatchStatus, elapsedMillis: Long) {
        val nextSnapshot = StopwatchCalculator.createSnapshot(elapsedMillis)
        _uiState.update { current ->
            if (current.status == status && current.snapshot == nextSnapshot && current.isRestored) {
                current
            } else {
                current.copy(
                    status = status,
                    snapshot = nextSnapshot,
                    isRestored = true
                )
            }
        }
    }

    private fun persistCurrentAnchor() {
        val anchor = anchorFlow.value
        val persisted = StopwatchPersistedState(
            status = anchor.status,
            accumulatedElapsedMillis = anchor.accumulatedElapsedMillis,
            startElapsedRealtimeMillis = anchor.startElapsedRealtimeMillis,
            savedBootCount = if (anchor.status == StopwatchStatus.RUNNING) bootCountProvider() else null
        )
        viewModelScope.launch {
            stateRepository.saveState(persisted)
        }
    }

    override fun onCleared() {
        cancelAutoHide()
        super.onCleared()
    }

    companion object {
        const val DEFAULT_CONTROLS_AUTO_HIDE_MS = 3_000L

        fun factory(
            stateRepository: StopwatchStateDataSource,
            elapsedRealtimeMillis: () -> Long = { SystemClock.elapsedRealtime() },
            bootCountProvider: () -> Int? = { null },
            controlsAutoHideMillis: Long = DEFAULT_CONTROLS_AUTO_HIDE_MS
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return StopwatchViewModel(
                    stateRepository = stateRepository,
                    elapsedRealtimeMillis = elapsedRealtimeMillis,
                    bootCountProvider = bootCountProvider,
                    controlsAutoHideMillis = controlsAutoHideMillis
                ) as T
            }
        }
    }
}
