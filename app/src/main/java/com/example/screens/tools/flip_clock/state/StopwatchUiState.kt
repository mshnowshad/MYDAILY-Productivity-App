package com.example.screens.tools.flip_clock.state

import androidx.compose.runtime.Immutable
import com.example.screens.tools.flip_clock.domain.StopwatchPrimaryAction
import com.example.screens.tools.flip_clock.domain.StopwatchSnapshot
import com.example.screens.tools.flip_clock.domain.StopwatchStatus

@Immutable
data class StopwatchUiState(
    val status: StopwatchStatus = StopwatchStatus.IDLE,
    val snapshot: StopwatchSnapshot = StopwatchSnapshot(),
    val isControlsVisible: Boolean = true,
    val isRestored: Boolean = false
) {
    val primaryAction: StopwatchPrimaryAction
        get() = when (status) {
            StopwatchStatus.IDLE -> StopwatchPrimaryAction.START
            StopwatchStatus.RUNNING -> StopwatchPrimaryAction.PAUSE
            StopwatchStatus.PAUSED -> StopwatchPrimaryAction.RESUME
        }

    val isResetVisible: Boolean
        get() = status == StopwatchStatus.PAUSED
}
