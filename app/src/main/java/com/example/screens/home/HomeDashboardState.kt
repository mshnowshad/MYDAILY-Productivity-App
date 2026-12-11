package com.example.screens.home

import androidx.compose.runtime.Immutable

enum class DashboardWidgetId {
    MONEY,
    TASKS,
    HABITS,
    CLOCK_TIMER,
    WATER_REMINDER,
    SHORTS_BLOCKER
}

@Immutable
data class DashboardWidgetConfig(
    val id: DashboardWidgetId,
    val isVisible: Boolean = true
)

@Immutable
data class SampleHabitItem(
    val id: String,
    val title: String,
    val isCompleted: Boolean
)

enum class WaterStatusMode {
    ACTIVE,
    SLEEPING,
    PAUSED
}

@Immutable
data class HomeDashboardUiState(
    val currentBalanceFormatted: String = "৳27,619.50",
    val allIncomeFormatted: String = "৳29,500",
    val allExpenseFormatted: String = "৳1,880.50",
    val allDueFormatted: String = "৳5,000",
    val allReceivableFormatted: String = "৳0",
    val tasksTodayCount: Int = 0,
    val tasksPendingCount: Int = 0,
    val pendingTaskTitles: List<String> = emptyList(),
    val sampleHabits: List<SampleHabitItem> = defaultSampleHabits(),
    val extraCompletedCount: Int = 1,
    val extraTotalCount: Int = 1,
    val focusMinutesToday: Int = 45,
    val waterStatus: WaterStatusMode = WaterStatusMode.ACTIVE,
    val nextWaterInMinutes: Int = 35,
    val waterQuietUntilLabel: String = "7:00 AM",
    val blockerMasterEnabled: Boolean = true,
    val activePlatforms: List<String> = listOf("YouTube", "Instagram"),
    val totalPlatformCount: Int = 3,
    val widgetConfigs: List<DashboardWidgetConfig> = defaultWidgetConfigs(),
    val isCustomizeSheetOpen: Boolean = false
) {
    val completedHabitsCount: Int
        get() = sampleHabits.count { it.isCompleted } + extraCompletedCount

    val totalHabitsCount: Int
        get() = sampleHabits.size + extraTotalCount

    val habitProgressFraction: Float
        get() = if (totalHabitsCount == 0) {
            0f
        } else {
            (completedHabitsCount.toFloat() / totalHabitsCount.toFloat()).coerceIn(0f, 1f)
        }
}

fun defaultSampleHabits(): List<SampleHabitItem> = listOf(
    SampleHabitItem(id = "habit_read", title = "Read 20m", isCompleted = true),
    SampleHabitItem(id = "habit_notes", title = "Review notes", isCompleted = true),
    SampleHabitItem(id = "habit_walk", title = "Walk 15m", isCompleted = false),
    SampleHabitItem(id = "habit_sleep", title = "Sleep by 11", isCompleted = false)
)

fun defaultWidgetConfigs(): List<DashboardWidgetConfig> = listOf(
    DashboardWidgetConfig(DashboardWidgetId.MONEY, isVisible = true),
    DashboardWidgetConfig(DashboardWidgetId.TASKS, isVisible = true),
    DashboardWidgetConfig(DashboardWidgetId.HABITS, isVisible = true),
    DashboardWidgetConfig(DashboardWidgetId.CLOCK_TIMER, isVisible = true),
    DashboardWidgetConfig(DashboardWidgetId.WATER_REMINDER, isVisible = true),
    DashboardWidgetConfig(DashboardWidgetId.SHORTS_BLOCKER, isVisible = true)
)
