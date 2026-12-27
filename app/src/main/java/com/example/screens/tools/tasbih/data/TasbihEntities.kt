package com.example.screens.tools.tasbih.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TasbihSessionStatus {
    ACTIVE,
    COMPLETED,
    RESET;

    companion object {
        fun fromName(value: String?): TasbihSessionStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ACTIVE
    }
}

/**
 * Persisted Tasbih (Dhikr) item.
 *
 * Preset records retain their original default values in the `default*` columns
 * so "Reset to default" can restore them accurately without relying on code constants.
 */
@Entity(
    tableName = "tasbih_items",
    indices = [
        Index(value = ["isPreset"]),
        Index(value = ["isFavorite"]),
        Index(value = ["name"]),
        Index(value = ["lastUsedAt"])
    ]
)
data class TasbihEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val arabicText: String? = null,
    val pronunciation: String? = null,
    val translation: String? = null,
    val description: String? = null,
    val targetCount: Int? = null,
    val isCustom: Boolean,
    val isFavorite: Boolean = false,
    val isPreset: Boolean = false,
    val defaultName: String? = null,
    val defaultArabicText: String? = null,
    val defaultPronunciation: String? = null,
    val defaultTranslation: String? = null,
    val defaultDescription: String? = null,
    val defaultTargetCount: Int? = null,
    val lastUsedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * Persisted counting session for a Tasbih.
 *
 * Foreign key uses `tasbihId: String?` with `ON DELETE SET NULL` so deleting a custom
 * Tasbih never deletes past session history. Snapshots (`tasbihNameSnapshot` and
 * `arabicTextSnapshot`) keep historical rows readable and immutable.
 */
@Entity(
    tableName = "tasbih_sessions",
    foreignKeys = [
        ForeignKey(
            entity = TasbihEntity::class,
            parentColumns = ["id"],
            childColumns = ["tasbihId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["tasbihId"]),
        Index(value = ["sessionDate"]),
        Index(value = ["status"]),
        Index(value = ["tasbihId", "status"])
    ]
)
data class TasbihSessionEntity(
    @PrimaryKey
    val id: String,
    val tasbihId: String?,
    val tasbihNameSnapshot: String,
    val arabicTextSnapshot: String? = null,
    val selectedTarget: Int,
    val currentCount: Int,
    val sessionDate: String,
    val startedAt: Long,
    val updatedAt: Long,
    val completedAt: Long? = null,
    val status: String = TasbihSessionStatus.ACTIVE.name
)

/**
 * Aggregated daily summary across all sessions for a given local date (`YYYY-MM-DD`).
 */
data class TasbihDailySummary(
    val sessionDate: String,
    val totalCounts: Long,
    val sessionCount: Int
)

/**
 * Summary for today's local date.
 */
data class TasbihTodaySummary(
    val totalCounts: Long,
    val completedSessions: Int
)

enum class TasbihErrorReason {
    EMPTY_NAME,
    INVALID_TARGET,
    TASBIH_NOT_FOUND,
    SESSION_NOT_FOUND,
    CANNOT_DELETE_PRESET,
    NOT_A_PRESET,
    ACTIVE_SESSION_ALREADY_EXISTS,
    SESSION_NOT_ACTIVE,
    TARGET_ALREADY_REACHED
}

sealed class TasbihActionResult<out T> {
    data class Success<T>(val data: T) : TasbihActionResult<T>()
    data class Error(val reason: TasbihErrorReason) : TasbihActionResult<Nothing>()
}
