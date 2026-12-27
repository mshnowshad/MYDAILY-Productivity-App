package com.example.screens.tools.tasbih

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R
import com.example.screens.tools.tasbih.data.TasbihDailySummary
import com.example.screens.tools.tasbih.data.TasbihEntity
import com.example.screens.tools.tasbih.data.TasbihSessionEntity

@Immutable
data class TasbihItemUiModel(
    val entity: TasbihEntity,
    val todayCount: Long = 0L,
    val todayCompletedCount: Int = 0,
    val activeSession: TasbihSessionEntity? = null
)

@Immutable
data class TasbihDashboardUiState(
    val isLoading: Boolean = true,
    @StringRes val loadErrorRes: Int? = null,
    @StringRes val feedbackErrorRes: Int? = null,
    val searchQuery: String = "",
    val todayDateKey: String = "",
    val todayTotalCounts: Long = 0L,
    val todayCompletedSessions: Int = 0,
    val todaySessionCount: Int = 0,
    val activeSessionsCount: Int = 0,
    val recentDailySummaries: List<TasbihDailySummary> = emptyList(),
    val allItems: List<TasbihItemUiModel> = emptyList(),
    val favoriteItems: List<TasbihItemUiModel> = emptyList(),
    val filteredItems: List<TasbihItemUiModel> = emptyList()
)

sealed class CustomTargetValidationResult {
    data class Valid(val target: Int) : CustomTargetValidationResult()
    data class Invalid(@StringRes val errorRes: Int) : CustomTargetValidationResult()
}

object CustomTargetValidator {
    const val MIN_TARGET = 1
    const val MAX_TARGET = 100_000

    fun validate(rawInput: String): CustomTargetValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return CustomTargetValidationResult.Invalid(R.string.tasbih_target_error_empty)
        }
        if (trimmed.startsWith("-") && trimmed.length > 1 && trimmed.drop(1).all { it in '0'..'9' }) {
            return CustomTargetValidationResult.Invalid(R.string.tasbih_target_error_positive_only)
        }
        if (trimmed.contains('.') || trimmed.contains(',')) {
            return CustomTargetValidationResult.Invalid(R.string.tasbih_target_error_whole_number)
        }
        if (!trimmed.all { it in '0'..'9' }) {
            return CustomTargetValidationResult.Invalid(R.string.tasbih_target_error_whole_number)
        }
        val parsed = trimmed.toLongOrNull()
            ?: return CustomTargetValidationResult.Invalid(R.string.tasbih_target_error_max)
        if (parsed < MIN_TARGET) {
            return CustomTargetValidationResult.Invalid(R.string.tasbih_target_error_min)
        }
        if (parsed > MAX_TARGET) {
            return CustomTargetValidationResult.Invalid(R.string.tasbih_target_error_max)
        }
        return CustomTargetValidationResult.Valid(parsed.toInt())
    }
}
