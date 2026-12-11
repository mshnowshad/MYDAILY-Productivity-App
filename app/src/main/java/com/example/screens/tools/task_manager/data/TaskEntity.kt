package com.example.screens.tools.task_manager.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["isCompleted", "dueDateMillis"])
    ]
)
data class TaskEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val note: String,
    val dueDateMillis: Long,
    val priority: String?,
    val isCompleted: Boolean,
    val completedAtMillis: Long?,
    val createdAt: Long,
    val updatedAt: Long
)
