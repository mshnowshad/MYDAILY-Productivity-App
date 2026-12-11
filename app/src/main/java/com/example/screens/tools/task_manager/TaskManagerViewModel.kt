package com.example.screens.tools.task_manager

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.screens.tools.task_manager.data.TaskDataSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.TimeZone

class TaskManagerViewModel(
    private val repository: TaskDataSource,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() }
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(TaskSectionFilter.ALL)
    private val searchQuery = MutableStateFlow("")
    private val showCompletedInAll = MutableStateFlow(true)
    private val errorMessageRes = MutableStateFlow<Int?>(null)
    private val refreshTick = MutableStateFlow(0L)

    private val filterControlsFlow = combine(
        selectedFilter,
        searchQuery,
        showCompletedInAll,
        errorMessageRes,
        refreshTick
    ) { filter, query, showCompleted, errorRes, _ ->
        FilterControlSnapshot(
            filter = filter,
            query = query,
            showCompleted = showCompleted,
            errorRes = errorRes
        )
    }

    val uiState: StateFlow<TaskManagerUiState> = combine(
        repository.observeAllTasks(),
        filterControlsFlow
    ) { tasks, controls ->
        val now = clock()
        val tz = timeZoneProvider()
        val (activeGroups, completed) = TaskDateBucketer.buildGroupedSections(
            tasks = tasks,
            filter = controls.filter,
            searchQuery = controls.query,
            nowMillis = now,
            timeZone = tz
        )
        val counts = TaskDateBucketer.computeCounts(
            tasks = tasks,
            nowMillis = now,
            timeZone = tz
        )
        TaskManagerUiState(
            allTasks = tasks,
            activeGroups = activeGroups,
            completedTasks = completed,
            counts = counts,
            selectedFilter = controls.filter,
            searchQuery = controls.query,
            showCompletedInAll = controls.showCompleted,
            isLoaded = true,
            errorMessageRes = controls.errorRes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TaskManagerUiState()
    )

    fun setFilter(filter: TaskSectionFilter) {
        selectedFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun toggleShowCompletedInAll() {
        showCompletedInAll.value = !showCompletedInAll.value
    }

    fun refreshDateBuckets() {
        refreshTick.value += 1L
    }

    fun addTask(
        title: String,
        note: String,
        dueDateMillis: Long,
        priority: TaskPriority?
    ) {
        if (title.trim().isEmpty()) {
            errorMessageRes.value = R.string.tm_error_empty_title
            return
        }
        viewModelScope.launch {
            val created = repository.createTask(
                title = title,
                note = note,
                dueDateMillis = dueDateMillis,
                priority = priority
            )
            if (created == null) {
                errorMessageRes.value = R.string.tm_error_generic
            }
        }
    }

    fun updateTask(
        taskId: String,
        title: String,
        note: String,
        dueDateMillis: Long,
        priority: TaskPriority?
    ) {
        if (title.trim().isEmpty()) {
            errorMessageRes.value = R.string.tm_error_empty_title
            return
        }
        viewModelScope.launch {
            val updated = repository.updateTask(
                taskId = taskId,
                title = title,
                note = note,
                dueDateMillis = dueDateMillis,
                priority = priority
            )
            if (updated == null) {
                errorMessageRes.value = R.string.tm_error_generic
            }
        }
    }

    fun toggleCompleted(task: TaskUiItem) {
        viewModelScope.launch {
            repository.setTaskCompleted(
                taskId = task.id,
                completed = !task.isCompleted
            )
        }
    }

    fun rescheduleToToday(taskId: String) {
        val todayMillis = TaskDateBucketer.startOfDayMillis(clock(), timeZoneProvider())
        rescheduleToDate(taskId, todayMillis)
    }

    fun rescheduleToTomorrow(taskId: String) {
        val tomorrowMillis = TaskDateBucketer.addDaysStartOfDay(clock(), 1, timeZoneProvider())
        rescheduleToDate(taskId, tomorrowMillis)
    }

    fun rescheduleToDate(taskId: String, newDueDateMillis: Long) {
        viewModelScope.launch {
            val normalized = TaskDateBucketer.startOfDayMillis(newDueDateMillis, timeZoneProvider())
            val updated = repository.rescheduleTask(taskId, normalized)
            if (updated == null) {
                errorMessageRes.value = R.string.tm_error_generic
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
        }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            repository.clearCompletedTasks()
        }
    }

    fun consumeError() {
        errorMessageRes.value = null
    }

    private data class FilterControlSnapshot(
        val filter: TaskSectionFilter,
        val query: String,
        val showCompleted: Boolean,
        val errorRes: Int?
    )

    companion object {
        fun factory(
            repository: TaskDataSource,
            clock: () -> Long = { System.currentTimeMillis() }
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TaskManagerViewModel(
                        repository = repository,
                        clock = clock
                    ) as T
                }
            }
        }
    }
}
