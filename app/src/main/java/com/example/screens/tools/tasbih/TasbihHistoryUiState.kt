package com.example.screens.tools.tasbih

import androidx.compose.runtime.Immutable
import com.example.screens.tools.tasbih.data.TasbihSessionEntity

enum class TasbihHistoryMode {
    DAILY,
    SESSIONS
}

@Immutable
data class TasbihDailyHistoryGroup(
    val sessionDate: String,
    val totalCounts: Long,
    val sessionCount: Int,
    val completedCount: Int,
    val unfinishedCount: Int,
    val resetCount: Int,
    val sessions: List<TasbihSessionEntity>
)

@Immutable
data class TasbihHistoryUiState(
    val isLoading: Boolean = true,
    val errorRes: Int? = null,
    val todayDateKey: String = "",
    val mode: TasbihHistoryMode = TasbihHistoryMode.DAILY,
    val selectedDateKey: String? = null,
    val dailyGroups: List<TasbihDailyHistoryGroup> = emptyList(),
    val allSessions: List<TasbihSessionEntity> = emptyList()
) {
    val selectedDateGroup: TasbihDailyHistoryGroup?
        get() = selectedDateKey?.let { key ->
            dailyGroups.firstOrNull { it.sessionDate == key }
        }

    val isEmpty: Boolean
        get() = !isLoading && errorRes == null && allSessions.isEmpty()
}
