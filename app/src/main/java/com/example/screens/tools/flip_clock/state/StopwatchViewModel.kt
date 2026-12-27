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
    private val bootCountProvider: () -> Int? = { null }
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

            _uiState.value = StopwatchUiState(
                status = restored.status,
                snapshot = StopwatchCalculator.createSnapshot(initialElapsed),
                isRestored = true
            )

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

    fun onStart() {
        val current = anchorFlow.value
        if (current.status != StopwatchStatus.IDLE) return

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
            isRestored = true
        )
        persistCurrentAnchor()
    }

    fun onResume() {
        val current = anchorFlow.value
        if (current.status != StopwatchStatus.PAUSED) return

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
            isRestored = true
        )
        persistCurrentAnchor()
    }

    fun onReset() {
        val current = anchorFlow.value
        if (current.status == StopwatchStatus.IDLE && current.accumulatedElapsedMillis == 0L) {
            return
        }

        anchorFlow.value = TimingAnchor(
            status = StopwatchStatus.IDLE,
            accumulatedElapsedMillis = 0L,
            startElapsedRealtimeMillis = null,
            isReady = true
        )
        _uiState.value = StopwatchUiState(
            status = StopwatchStatus.IDLE,
            snapshot = StopwatchSnapshot(),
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
            isRestored = true
        )
        persistCurrentAnchor()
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

    companion object {
        fun factory(
            stateRepository: StopwatchStateDataSource,
            elapsedRealtimeMillis: () -> Long = { SystemClock.elapsedRealtime() },
            bootCountProvider: () -> Int? = { null }
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return StopwatchViewModel(
                    stateRepository = stateRepository,
                    elapsedRealtimeMillis = elapsedRealtimeMillis,
                    bootCountProvider = bootCountProvider
                ) as T
            }
        }
    }
}
