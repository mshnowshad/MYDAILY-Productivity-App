package com.example.screens.tools.task_manager.data

import com.example.core.data.database.AppDatabase
import com.example.screens.tools.task_manager.TaskDateBucketer
import com.example.screens.tools.task_manager.TaskPriority
import com.example.screens.tools.task_manager.TaskUiItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.TimeZone
import java.util.UUID

interface TaskDataSource {
    fun observeAllTasks(): Flow<List<TaskUiItem>>
    suspend fun getAllSnapshot(): List<TaskUiItem>
    suspend fun createTask(
        title: String,
        note: String,
        dueDateMillis: Long,
        priority: TaskPriority?
    ): TaskUiItem?
    suspend fun updateTask(
        taskId: String,
        title: String,
        note: String,
        dueDateMillis: Long,
        priority: TaskPriority?
    ): TaskUiItem?
    suspend fun setTaskCompleted(taskId: String, completed: Boolean): TaskUiItem?
    suspend fun rescheduleTask(taskId: String, newDueDateMillis: Long): TaskUiItem?
    suspend fun deleteTask(taskId: String)
    suspend fun clearCompletedTasks()
    suspend fun getExistingIds(): Set<String>
    suspend fun applyImport(
        toUpsert: List<TaskUiItem>,
        toInsertIgnore: List<TaskUiItem>
    )
}

class TaskRepository(
    private val dao: TaskDao,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() }
) : TaskDataSource {

    override fun observeAllTasks(): Flow<List<TaskUiItem>> {
        return dao.observeAll().map { entities ->
            entities.map { it.toUiItem() }
        }
    }

    override suspend fun getAllSnapshot(): List<TaskUiItem> {
        return dao.getAllSnapshot().map { it.toUiItem() }
    }

    override suspend fun createTask(
        title: String,
        note: String,
        dueDateMillis: Long,
        priority: TaskPriority?
    ): TaskUiItem? {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return null
        val now = clock()
        val normalizedDue = TaskDateBucketer.startOfDayMillis(dueDateMillis, timeZoneProvider())
        val item = TaskUiItem(
            id = UUID.randomUUID().toString(),
            title = trimmedTitle,
            note = note.trim(),
            dueDateMillis = normalizedDue,
            priority = priority,
            isCompleted = false,
            completedAtMillis = null,
            createdAt = now,
            updatedAt = now
        )
        dao.upsert(item.toEntity())
        return item
    }

    override suspend fun updateTask(
        taskId: String,
        title: String,
        note: String,
        dueDateMillis: Long,
        priority: TaskPriority?
    ): TaskUiItem? {
        val existing = dao.getById(taskId) ?: return null
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return null
        val now = clock()
        val updated = existing.copy(
            title = trimmedTitle,
            note = note.trim(),
            dueDateMillis = TaskDateBucketer.startOfDayMillis(dueDateMillis, timeZoneProvider()),
            priority = priority?.name,
            updatedAt = now
        )
        dao.upsert(updated)
        return updated.toUiItem()
    }

    override suspend fun setTaskCompleted(taskId: String, completed: Boolean): TaskUiItem? {
        val existing = dao.getById(taskId) ?: return null
        val now = clock()
        val updated = existing.copy(
            isCompleted = completed,
            completedAtMillis = if (completed) now else null,
            updatedAt = now
        )
        dao.upsert(updated)
        return updated.toUiItem()
    }

    override suspend fun rescheduleTask(taskId: String, newDueDateMillis: Long): TaskUiItem? {
        val existing = dao.getById(taskId) ?: return null
        val now = clock()
        val updated = existing.copy(
            dueDateMillis = TaskDateBucketer.startOfDayMillis(newDueDateMillis, timeZoneProvider()),
            updatedAt = now
        )
        dao.upsert(updated)
        return updated.toUiItem()
    }

    override suspend fun deleteTask(taskId: String) {
        dao.deleteById(taskId)
    }

    override suspend fun clearCompletedTasks() {
        dao.deleteAllCompleted()
    }

    override suspend fun getExistingIds(): Set<String> = dao.getAllIds().toHashSet()

    override suspend fun applyImport(
        toUpsert: List<TaskUiItem>,
        toInsertIgnore: List<TaskUiItem>
    ) {
        val tz = timeZoneProvider()
        val existingIds = dao.getAllIds().toHashSet()
        val normalizedUpsert = toUpsert.map { item ->
            item.copy(
                title = item.title.trim(),
                note = item.note.trim(),
                dueDateMillis = TaskDateBucketer.startOfDayMillis(item.dueDateMillis, tz)
            )
        }
        val normalizedInsert = toInsertIgnore
            .filter { it.id !in existingIds }
            .map { item ->
                item.copy(
                    title = item.title.trim(),
                    note = item.note.trim(),
                    dueDateMillis = TaskDateBucketer.startOfDayMillis(item.dueDateMillis, tz)
                )
            }
        dao.applyImport(
            toUpsert = normalizedUpsert.map { it.toEntity() },
            toInsertIgnore = normalizedInsert.map { it.toEntity() }
        )
    }

    companion object {
        fun fromDatabase(db: AppDatabase, clock: () -> Long = { System.currentTimeMillis() }): TaskRepository {
            return TaskRepository(dao = db.taskDao(), clock = clock)
        }
    }
}

fun TaskEntity.toUiItem(): TaskUiItem = TaskUiItem(
    id = id,
    title = title,
    note = note,
    dueDateMillis = dueDateMillis,
    priority = TaskPriority.fromName(priority),
    isCompleted = isCompleted,
    completedAtMillis = completedAtMillis,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun TaskUiItem.toEntity(): TaskEntity = TaskEntity(
    id = id,
    title = title,
    note = note,
    dueDateMillis = dueDateMillis,
    priority = priority?.name,
    isCompleted = isCompleted,
    completedAtMillis = completedAtMillis,
    createdAt = createdAt,
    updatedAt = updatedAt
)
