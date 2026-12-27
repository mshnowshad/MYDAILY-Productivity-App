package com.example.screens.tools.tasbih

import androidx.compose.runtime.Immutable
import com.example.screens.tools.tasbih.data.TasbihSessionEntity
import com.example.screens.tools.tasbih.data.TasbihSessionStatus

enum class TasbihSaveState {
    IDLE,
    SAVING,
    SAVED,
    ERROR
}

enum class TasbihHapticEvent {
    TAP,
    COMPLETE
}

@Immutable
data class TasbihCounterUiState(
    val isLoading: Boolean = true,
    val session: TasbihSessionEntity? = null,
    val pronunciation: String? = null,
    val translation: String? = null,
    val saveState: TasbihSaveState = TasbihSaveState.IDLE,
    val errorRes: Int? = null,
    val showResetDialog: Boolean = false,
    val showFinishEarlyDialog: Boolean = false,
    val showCompletionDialog: Boolean = false,
    val isMissingSession: Boolean = false,
    val isBusy: Boolean = false
) {
    val status: TasbihSessionStatus
        get() = TasbihSessionStatus.fromName(session?.status)

    val isReadOnly: Boolean
        get() = session != null && status != TasbihSessionStatus.ACTIVE

    val currentCount: Int
        get() = session?.currentCount ?: 0

    val selectedTarget: Int
        get() = session?.selectedTarget ?: 0

    val progressFraction: Float
        get() {
            val target = selectedTarget
            if (target <= 0) return 0f
            return (currentCount.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        }

    val canIncrement: Boolean
        get() = session != null && status == TasbihSessionStatus.ACTIVE && currentCount < selectedTarget

    val canUndo: Boolean
        get() = session != null && status == TasbihSessionStatus.ACTIVE && currentCount > 0

    val canReset: Boolean
        get() = session != null && status == TasbihSessionStatus.ACTIVE

    val canFinish: Boolean
        get() = session != null && status == TasbihSessionStatus.ACTIVE
}
