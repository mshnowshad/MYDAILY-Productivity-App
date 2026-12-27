package com.example.screens.tools.tasbih.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TasbihDao {

    @Query(
        "SELECT * FROM tasbih_items " +
            "ORDER BY CASE WHEN lastUsedAt IS NULL THEN 1 ELSE 0 END ASC, " +
            "lastUsedAt DESC, isPreset DESC, createdAt ASC"
    )
    fun observeAll(): Flow<List<TasbihEntity>>

    @Query(
        "SELECT * FROM tasbih_items " +
            "ORDER BY CASE WHEN lastUsedAt IS NULL THEN 1 ELSE 0 END ASC, " +
            "lastUsedAt DESC, isPreset DESC, createdAt ASC"
    )
    suspend fun getAllSnapshot(): List<TasbihEntity>

    @Query("SELECT * FROM tasbih_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TasbihEntity?

    @Query(
        """
        SELECT * FROM tasbih_items
        WHERE :query = ''
           OR name LIKE '%' || :query || '%' COLLATE NOCASE
           OR COALESCE(arabicText, '') LIKE '%' || :query || '%'
           OR COALESCE(translation, '') LIKE '%' || :query || '%' COLLATE NOCASE
        ORDER BY CASE WHEN lastUsedAt IS NULL THEN 1 ELSE 0 END ASC,
                 lastUsedAt DESC, isPreset DESC, createdAt ASC
        """
    )
    fun observeSearch(query: String): Flow<List<TasbihEntity>>

    @Query(
        """
        SELECT * FROM tasbih_items
        WHERE :query = ''
           OR name LIKE '%' || :query || '%' COLLATE NOCASE
           OR COALESCE(arabicText, '') LIKE '%' || :query || '%'
           OR COALESCE(translation, '') LIKE '%' || :query || '%' COLLATE NOCASE
        ORDER BY CASE WHEN lastUsedAt IS NULL THEN 1 ELSE 0 END ASC,
                 lastUsedAt DESC, isPreset DESC, createdAt ASC
        """
    )
    suspend fun searchSnapshot(query: String): List<TasbihEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: TasbihEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreAll(entities: List<TasbihEntity>)

    @Update
    suspend fun update(entity: TasbihEntity)

    @Query("UPDATE tasbih_items SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean, updatedAt: Long)

    @Query("UPDATE tasbih_items SET lastUsedAt = :lastUsedAt WHERE id = :id")
    suspend fun markLastUsed(id: String, lastUsedAt: Long)

    @Query("DELETE FROM tasbih_items WHERE id = :id AND isPreset = 0")
    suspend fun deleteCustomById(id: String): Int
}

@Dao
interface TasbihSessionDao {

    @Query("SELECT * FROM tasbih_sessions ORDER BY startedAt DESC, id DESC")
    fun observeAll(): Flow<List<TasbihSessionEntity>>

    @Query("SELECT * FROM tasbih_sessions ORDER BY startedAt DESC, id DESC")
    suspend fun getAllSnapshot(): List<TasbihSessionEntity>

    @Query(
        "SELECT * FROM tasbih_sessions " +
            "WHERE sessionDate = :sessionDate " +
            "ORDER BY startedAt DESC, id DESC"
    )
    fun observeByDate(sessionDate: String): Flow<List<TasbihSessionEntity>>

    @Query(
        "SELECT * FROM tasbih_sessions " +
            "WHERE sessionDate = :sessionDate " +
            "ORDER BY startedAt DESC, id DESC"
    )
    suspend fun getByDateSnapshot(sessionDate: String): List<TasbihSessionEntity>

    @Query("SELECT * FROM tasbih_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TasbihSessionEntity?

    @Query(
        "SELECT * FROM tasbih_sessions " +
            "WHERE tasbihId = :tasbihId AND status = 'ACTIVE' " +
            "LIMIT 1"
    )
    suspend fun getActiveSession(tasbihId: String): TasbihSessionEntity?

    @Query(
        "SELECT * FROM tasbih_sessions " +
            "WHERE tasbihId = :tasbihId AND status = 'ACTIVE' " +
            "LIMIT 1"
    )
    fun observeActiveSession(tasbihId: String): Flow<TasbihSessionEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: TasbihSessionEntity)

    /**
     * Updates only mutable progress fields.
     * `selectedTarget`, `tasbihNameSnapshot`, `arabicTextSnapshot`, `sessionDate`, and `startedAt`
     * are intentionally excluded so they remain immutable after session creation.
     */
    @Query(
        """
        UPDATE tasbih_sessions
        SET currentCount = :currentCount,
            status = :status,
            completedAt = :completedAt,
            updatedAt = :updatedAt
        WHERE id = :id
          AND status = 'ACTIVE'
          AND :currentCount >= 0
          AND :currentCount <= selectedTarget
        """
    )
    suspend fun updateProgress(
        id: String,
        currentCount: Int,
        status: String,
        completedAt: Long?,
        updatedAt: Long
    ): Int

    /**
     * Marks an ACTIVE session as RESET while keeping its row, count, target, and snapshots intact.
     */
    @Query(
        """
        UPDATE tasbih_sessions
        SET status = 'RESET',
            updatedAt = :updatedAt
        WHERE id = :id AND status = 'ACTIVE'
        """
    )
    suspend fun markReset(id: String, updatedAt: Long): Int

    /**
     * Daily summary: per local date -> total counts and total number of sessions.
     */
    @Query(
        """
        SELECT
            sessionDate,
            COALESCE(SUM(currentCount), 0) AS totalCounts,
            COUNT(*) AS sessionCount
        FROM tasbih_sessions
        GROUP BY sessionDate
        ORDER BY sessionDate DESC
        """
    )
    fun observeDailySummaries(): Flow<List<TasbihDailySummary>>

    @Query(
        """
        SELECT
            sessionDate,
            COALESCE(SUM(currentCount), 0) AS totalCounts,
            COUNT(*) AS sessionCount
        FROM tasbih_sessions
        GROUP BY sessionDate
        ORDER BY sessionDate DESC
        """
    )
    suspend fun getDailySummariesSnapshot(): List<TasbihDailySummary>

    /**
     * Today summary: total counts today and number of completed sessions today.
     */
    @Query(
        """
        SELECT
            COALESCE(SUM(currentCount), 0) AS totalCounts,
            COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END), 0) AS completedSessions
        FROM tasbih_sessions
        WHERE sessionDate = :todayDate
        """
    )
    fun observeTodaySummary(todayDate: String): Flow<TasbihTodaySummary>

    @Query(
        """
        SELECT
            COALESCE(SUM(currentCount), 0) AS totalCounts,
            COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END), 0) AS completedSessions
        FROM tasbih_sessions
        WHERE sessionDate = :todayDate
        """
    )
    suspend fun getTodaySummary(todayDate: String): TasbihTodaySummary
}
