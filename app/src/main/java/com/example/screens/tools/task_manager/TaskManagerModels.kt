package com.example.screens.tools.task_manager

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R
import java.util.UUID

enum class TaskPriority(@StringRes val labelRes: Int) {
    LOW(R.string.tm_priority_low),
    MEDIUM(R.string.tm_priority_medium),
    HIGH(R.string.tm_priority_high);

    companion object {
        fun fromName(raw: String?): TaskPriority? {
            if (raw.isNullOrBlank()) return null
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
        }
    }
}

enum class TaskDateBucket(@StringRes val labelRes: Int) {
    OVERDUE(R.string.tm_bucket_overdue),
    TODAY(R.string.tm_bucket_today),
    TOMORROW(R.string.tm_bucket_tomorrow),
    NEXT_7_DAYS(R.string.tm_bucket_next_7_days),
    LATER(R.string.tm_bucket_later)
}

enum class TaskSectionFilter(@StringRes val labelRes: Int) {
    ALL(R.string.tm_filter_all),
    TODAY(R.string.tm_filter_today),
    TOMORROW(R.string.tm_filter_tomorrow),
    NEXT_7_DAYS(R.string.tm_filter_next_7_days),
    COMPLETED(R.string.tm_filter_completed)
}

@Immutable
data class TaskUiItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val note: String = "",
    val dueDateMillis: Long,
    val priority: TaskPriority? = null,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
data class TaskBucketCounts(
    val overdueCount: Int = 0,
    val todayCount: Int = 0,
    val tomorrowCount: Int = 0,
    val next7DaysTotalCount: Int = 0,
    val completedCount: Int = 0
) {
    val activeTodayAndOverdueCount: Int
        get() = overdueCount + todayCount
}

@Immutable
data class TaskSectionGroup(
    val bucket: TaskDateBucket,
    val tasks: List<TaskUiItem>
)

@Immutable
data class TaskManagerUiState(
    val allTasks: List<TaskUiItem> = emptyList(),
    val activeGroups: List<TaskSectionGroup> = emptyList(),
    val completedTasks: List<TaskUiItem> = emptyList(),
    val counts: TaskBucketCounts = TaskBucketCounts(),
    val selectedFilter: TaskSectionFilter = TaskSectionFilter.ALL,
    val searchQuery: String = "",
    val showCompletedInAll: Boolean = true,
    val isLoaded: Boolean = false,
    val errorMessageRes: Int? = null
)
