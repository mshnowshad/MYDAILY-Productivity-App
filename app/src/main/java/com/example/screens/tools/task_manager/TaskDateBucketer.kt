package com.example.screens.tools.task_manager

import java.util.Calendar
import java.util.TimeZone

object TaskDateBucketer {

    private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L

    fun startOfDayMillis(
        timeMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            this.timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun addDaysStartOfDay(
        baseMillis: Long,
        days: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            this.timeInMillis = startOfDayMillis(baseMillis, timeZone)
            add(Calendar.DAY_OF_YEAR, days)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun utcDatePickerMillisToLocalDayMillis(
        utcDatePickerMillis: Long,
        localTimeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcDatePickerMillis
        }
        val localCal = Calendar.getInstance(localTimeZone).apply {
            clear()
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return localCal.timeInMillis
    }

    fun localDayMillisToUtcDatePickerMillis(
        localMillis: Long,
        localTimeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val localCal = Calendar.getInstance(localTimeZone).apply {
            timeInMillis = localMillis
        }
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return utcCal.timeInMillis
    }

    fun dayDeltaFromToday(
        dueDateMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Int {
        val dueUtcEpoch = localCalendarDayAsUtcMillis(dueDateMillis, timeZone)
        val todayUtcEpoch = localCalendarDayAsUtcMillis(nowMillis, timeZone)
        return ((dueUtcEpoch - todayUtcEpoch) / MILLIS_PER_DAY).toInt()
    }

    fun classifyBucket(
        dueDateMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): TaskDateBucket {
        val delta = dayDeltaFromToday(dueDateMillis, nowMillis, timeZone)
        return when {
            delta < 0 -> TaskDateBucket.OVERDUE
            delta == 0 -> TaskDateBucket.TODAY
            delta == 1 -> TaskDateBucket.TOMORROW
            delta in 2..7 -> TaskDateBucket.NEXT_7_DAYS
            else -> TaskDateBucket.LATER
        }
    }

    fun isWithinNext7Days(
        dueDateMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        val delta = dayDeltaFromToday(dueDateMillis, nowMillis, timeZone)
        return delta in 0..7
    }

    fun buildGroupedSections(
        tasks: List<TaskUiItem>,
        filter: TaskSectionFilter,
        searchQuery: String,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Pair<List<TaskSectionGroup>, List<TaskUiItem>> {
        val trimmedQuery = searchQuery.trim()
        val matchingTasks = if (trimmedQuery.isEmpty()) {
            tasks
        } else {
            tasks.filter { task ->
                task.title.contains(trimmedQuery, ignoreCase = true) ||
                    task.note.contains(trimmedQuery, ignoreCase = true)
            }
        }

        val sortedActive = matchingTasks
            .filter { !it.isCompleted }
            .sortedWith(
                compareBy<TaskUiItem> { startOfDayMillis(it.dueDateMillis, timeZone) }
                    .thenByDescending { priorityWeight(it.priority) }
                    .thenByDescending { it.createdAt }
            )

        val sortedCompleted = matchingTasks
            .filter { it.isCompleted }
            .sortedWith(
                compareByDescending<TaskUiItem> { it.completedAtMillis ?: it.updatedAt }
                    .thenByDescending { it.updatedAt }
            )

        val groups = when (filter) {
            TaskSectionFilter.ALL -> {
                val byBucket = sortedActive.groupBy { classifyBucket(it.dueDateMillis, nowMillis, timeZone) }
                listOf(
                    TaskDateBucket.OVERDUE,
                    TaskDateBucket.TODAY,
                    TaskDateBucket.TOMORROW,
                    TaskDateBucket.NEXT_7_DAYS,
                    TaskDateBucket.LATER
                ).mapNotNull { bucket ->
                    val list = byBucket[bucket].orEmpty()
                    if (list.isEmpty()) null else TaskSectionGroup(bucket, list)
                }
            }
            TaskSectionFilter.TODAY -> {
                val overdue = sortedActive.filter { classifyBucket(it.dueDateMillis, nowMillis, timeZone) == TaskDateBucket.OVERDUE }
                val today = sortedActive.filter { classifyBucket(it.dueDateMillis, nowMillis, timeZone) == TaskDateBucket.TODAY }
                buildList {
                    if (overdue.isNotEmpty()) add(TaskSectionGroup(TaskDateBucket.OVERDUE, overdue))
                    if (today.isNotEmpty()) add(TaskSectionGroup(TaskDateBucket.TODAY, today))
                }
            }
            TaskSectionFilter.TOMORROW -> {
                val tomorrow = sortedActive.filter { classifyBucket(it.dueDateMillis, nowMillis, timeZone) == TaskDateBucket.TOMORROW }
                if (tomorrow.isEmpty()) emptyList() else listOf(TaskSectionGroup(TaskDateBucket.TOMORROW, tomorrow))
            }
            TaskSectionFilter.NEXT_7_DAYS -> {
                val inNext7 = sortedActive.filter { isWithinNext7Days(it.dueDateMillis, nowMillis, timeZone) }
                val byBucket = inNext7.groupBy { classifyBucket(it.dueDateMillis, nowMillis, timeZone) }
                listOf(
                    TaskDateBucket.TODAY,
                    TaskDateBucket.TOMORROW,
                    TaskDateBucket.NEXT_7_DAYS
                ).mapNotNull { bucket ->
                    val list = byBucket[bucket].orEmpty()
                    if (list.isEmpty()) null else TaskSectionGroup(bucket, list)
                }
            }
            TaskSectionFilter.COMPLETED -> emptyList()
        }

        return groups to sortedCompleted
    }

    fun computeCounts(
        tasks: List<TaskUiItem>,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): TaskBucketCounts {
        var overdue = 0
        var today = 0
        var tomorrow = 0
        var next7Total = 0
        var completed = 0

        for (task in tasks) {
            if (task.isCompleted) {
                completed++
                continue
            }
            when (classifyBucket(task.dueDateMillis, nowMillis, timeZone)) {
                TaskDateBucket.OVERDUE -> overdue++
                TaskDateBucket.TODAY -> {
                    today++
                    next7Total++
                }
                TaskDateBucket.TOMORROW -> {
                    tomorrow++
                    next7Total++
                }
                TaskDateBucket.NEXT_7_DAYS -> next7Total++
                TaskDateBucket.LATER -> Unit
            }
        }

        return TaskBucketCounts(
            overdueCount = overdue,
            todayCount = today,
            tomorrowCount = tomorrow,
            next7DaysTotalCount = next7Total,
            completedCount = completed
        )
    }

    private fun priorityWeight(priority: TaskPriority?): Int = when (priority) {
        TaskPriority.HIGH -> 3
        TaskPriority.MEDIUM -> 2
        TaskPriority.LOW -> 1
        null -> 0
    }

    private fun localCalendarDayAsUtcMillis(timeMillis: Long, timeZone: TimeZone): Long {
        val localCal = Calendar.getInstance(timeZone).apply {
            this.timeInMillis = timeMillis
        }
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return utcCal.timeInMillis
    }
}
