package com.example.screens.tools.tasbih.data

import androidx.room.withTransaction
import com.example.core.data.database.AppDatabase
import kotlinx.coroutines.flow.Flow
import java.util.TimeZone
import java.util.UUID

interface TasbihDataSource {
    // Seed
    suspend fun ensurePresetsSeeded()

    // Tasbih CRUD & queries
    fun observeAllTasbihs(): Flow<List<TasbihEntity>>
    fun searchTasbihs(query: String): Flow<List<TasbihEntity>>
    suspend fun searchTasbihsSnapshot(query: String): List<TasbihEntity>
    suspend fun getTasbihById(id: String): TasbihEntity?
    suspend fun insertTasbih(
        name: String,
        arabicText: String? = null,
        pronunciation: String? = null,
        translation: String? = null,
        description: String? = null,
        targetCount: Int? = null,
        isFavorite: Boolean = false
    ): TasbihActionResult<TasbihEntity>
    suspend fun updateTasbih(
        id: String,
        name: String,
        arabicText: String? = null,
        pronunciation: String? = null,
        translation: String? = null,
        description: String? = null,
        targetCount: Int? = null
    ): TasbihActionResult<TasbihEntity>
    suspend fun deleteTasbih(id: String): TasbihActionResult<Unit>
    suspend fun toggleFavorite(id: String): TasbihActionResult<TasbihEntity>
    suspend fun markTasbihUsed(id: String)
    suspend fun resetPresetToDefault(id: String): TasbihActionResult<TasbihEntity>

    // Session CRUD & rules
    suspend fun createSession(
        tasbihId: String,
        selectedTarget: Int? = null
    ): TasbihActionResult<TasbihSessionEntity>
    suspend fun getActiveSession(tasbihId: String): TasbihSessionEntity?
    fun observeActiveSession(tasbihId: String): Flow<TasbihSessionEntity?>
    suspend fun incrementSession(sessionId: String): TasbihActionResult<TasbihSessionEntity>
    suspend fun undoSession(sessionId: String): TasbihActionResult<TasbihSessionEntity>
    suspend fun resetSession(sessionId: String): TasbihActionResult<TasbihSessionEntity>
    suspend fun finishSession(sessionId: String): TasbihActionResult<TasbihSessionEntity>
    fun observeSessionsByDate(sessionDate: String): Flow<List<TasbihSessionEntity>>
    fun observeAllSessions(): Flow<List<TasbihSessionEntity>>
    suspend fun getSessionById(sessionId: String): TasbihSessionEntity?

    // Summaries
    fun observeDailySummaries(): Flow<List<TasbihDailySummary>>
    suspend fun getDailySummariesSnapshot(): List<TasbihDailySummary>
    fun observeTodaySummary(todayDate: String? = null): Flow<TasbihTodaySummary>
    suspend fun getTodaySummary(todayDate: String? = null): TasbihTodaySummary
}

class TasbihRepository(
    private val tasbihDao: TasbihDao,
    private val sessionDao: TasbihSessionDao,
    private val atomicRunner: suspend (suspend () -> Any?) -> Any? = { block -> block() },
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() }
) : TasbihDataSource {

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T> runAtomic(block: suspend () -> T): T {
        return atomicRunner { block() } as T
    }

    override suspend fun ensurePresetsSeeded() {
        tasbihDao.insertIgnoreAll(TasbihPresetSeed.toEntities(clock()))
    }

    override fun observeAllTasbihs(): Flow<List<TasbihEntity>> = tasbihDao.observeAll()

    override fun searchTasbihs(query: String): Flow<List<TasbihEntity>> =
        tasbihDao.observeSearch(query.trim())

    override suspend fun searchTasbihsSnapshot(query: String): List<TasbihEntity> =
        tasbihDao.searchSnapshot(query.trim())

    override suspend fun getTasbihById(id: String): TasbihEntity? = tasbihDao.getById(id)

    override suspend fun insertTasbih(
        name: String,
        arabicText: String?,
        pronunciation: String?,
        translation: String?,
        description: String?,
        targetCount: Int?,
        isFavorite: Boolean
    ): TasbihActionResult<TasbihEntity> {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            return TasbihActionResult.Error(TasbihErrorReason.EMPTY_NAME)
        }
        if (targetCount != null && targetCount <= 0) {
            return TasbihActionResult.Error(TasbihErrorReason.INVALID_TARGET)
        }

        val now = clock()
        val entity = TasbihEntity(
            id = UUID.randomUUID().toString(),
            name = trimmedName,
            arabicText = arabicText?.trim()?.ifEmpty { null },
            pronunciation = pronunciation?.trim()?.ifEmpty { null },
            translation = translation?.trim()?.ifEmpty { null },
            description = description?.trim()?.ifEmpty { null },
            targetCount = targetCount,
            isCustom = true,
            isFavorite = isFavorite,
            isPreset = false,
            defaultName = null,
            defaultArabicText = null,
            defaultPronunciation = null,
            defaultTranslation = null,
            defaultDescription = null,
            defaultTargetCount = null,
            createdAt = now,
            updatedAt = now
        )
        tasbihDao.insert(entity)
        return TasbihActionResult.Success(entity)
    }

    /**
     * Updates a Tasbih item without ever altering existing session snapshots.
     */
    override suspend fun updateTasbih(
        id: String,
        name: String,
        arabicText: String?,
        pronunciation: String?,
        translation: String?,
        description: String?,
        targetCount: Int?
    ): TasbihActionResult<TasbihEntity> {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            return TasbihActionResult.Error(TasbihErrorReason.EMPTY_NAME)
        }
        if (targetCount != null && targetCount <= 0) {
            return TasbihActionResult.Error(TasbihErrorReason.INVALID_TARGET)
        }

        return runAtomic {
            val existing = tasbihDao.getById(id)
                ?: return@runAtomic TasbihActionResult.Error(TasbihErrorReason.TASBIH_NOT_FOUND)
            val now = clock()
            val updated = existing.copy(
                name = trimmedName,
                arabicText = arabicText?.trim()?.ifEmpty { null },
                pronunciation = pronunciation?.trim()?.ifEmpty { null },
                translation = translation?.trim()?.ifEmpty { null },
                description = description?.trim()?.ifEmpty { null },
                targetCount = targetCount,
                updatedAt = now
            )
            tasbihDao.update(updated)
            TasbihActionResult.Success(updated)
        }
    }

    /**
     * Deletes a custom Tasbih only. Preset records are protected.
     * Existing sessions keep their snapshots with `tasbihId` set to null via FK ON DELETE SET NULL.
     */
    override suspend fun deleteTasbih(id: String): TasbihActionResult<Unit> {
        return runAtomic {
            val existing = tasbihDao.getById(id)
                ?: return@runAtomic TasbihActionResult.Error(TasbihErrorReason.TASBIH_NOT_FOUND)
            if (existing.isPreset || !existing.isCustom) {
                return@runAtomic TasbihActionResult.Error(TasbihErrorReason.CANNOT_DELETE_PRESET)
            }
            tasbihDao.deleteCustomById(id)
            TasbihActionResult.Success(Unit)
        }
    }

    override suspend fun toggleFavorite(id: String): TasbihActionResult<TasbihEntity> {
        return runAtomic {
            val existing = tasbihDao.getById(id)
                ?: return@runAtomic TasbihActionResult.Error(TasbihErrorReason.TASBIH_NOT_FOUND)
            val now = clock()
            val newFavorite = !existing.isFavorite
            tasbihDao.setFavorite(id = id, isFavorite = newFavorite, updatedAt = now)
            TasbihActionResult.Success(existing.copy(isFavorite = newFavorite, updatedAt = now))
        }
    }

    override suspend fun markTasbihUsed(id: String) {
        tasbihDao.markLastUsed(id = id, lastUsedAt = clock())
    }

    /**
     * Restores a preset Tasbih back to the original default values stored on its row.
     */
    override suspend fun resetPresetToDefault(id: String): TasbihActionResult<TasbihEntity> {
        return runAtomic {
            val existing = tasbihDao.getById(id)
                ?: return@runAtomic TasbihActionResult.Error(TasbihErrorReason.TASBIH_NOT_FOUND)
            if (!existing.isPreset) {
                return@runAtomic TasbihActionResult.Error(TasbihErrorReason.NOT_A_PRESET)
            }
            val now = clock()
            val restored = existing.copy(
                name = existing.defaultName ?: existing.name,
                arabicText = existing.defaultArabicText,
                pronunciation = existing.defaultPronunciation,
                translation = existing.defaultTranslation,
                description = existing.defaultDescription,
                targetCount = existing.defaultTargetCount,
                updatedAt = now
            )
            tasbihDao.update(restored)
            TasbihActionResult.Success(restored)
        }
    }

    override suspend fun createSession(
        tasbihId: String,
        selectedTarget: Int?
    ): TasbihActionResult<TasbihSessionEntity> {
        return runAtomic {
            val tasbih = tasbihDao.getById(tasbihId)
                ?: return@runAtomic TasbihActionResult.Error(TasbihErrorReason.TASBIH_NOT_FOUND)

            val resolvedTarget = selectedTarget ?: tasbih.targetCount
            if (resolvedTarget == null || resolvedTarget <= 0) {
                return@runAtomic TasbihActionResult.Error(TasbihErrorReason.INVALID_TARGET)
            }

            if (sessionDao.getActiveSession(tasbihId) != null) {
                return@runAtomic TasbihActionResult.Error(TasbihErrorReason.ACTIVE_SESSION_ALREADY_EXISTS)
            }

            val now = clock()
            val session = TasbihSessionEntity(
                id = UUID.randomUUID().toString(),
                tasbihId = tasbih.id,
                tasbihNameSnapshot = tasbih.name,
                arabicTextSnapshot = tasbih.arabicText,
                selectedTarget = resolvedTarget,
                currentCount = 0,
                sessionDate = TasbihDateUtils.toLocalDateKey(now, timeZoneProvider()),
                startedAt = now,
                updatedAt = now,
                completedAt = null,
                status = TasbihSessionStatus.ACTIVE.name
            )
            sessionDao.insert(session)
            tasbihDao.markLastUsed(id = tasbih.id, lastUsedAt = now)
            TasbihActionResult.Success(session)
        }
    }

    override suspend fun getActiveSession(tasbihId: String): TasbihSessionEntity? =
        sessionDao.getActiveSession(tasbihId)

    override fun observeActiveSession(tasbihId: String): Flow<TasbihSessionEntity?> =
        sessionDao.observeActiveSession(tasbihId)

    /**
     * Increments an ACTIVE session by 1 if `currentCount < selectedTarget`.
     * Transitions the session to COMPLETED with `completedAt` in the same transaction
     * when `currentCount` reaches `selectedTarget`.
     */
    override suspend fun incrementSession(sessionId: String): TasbihActionResult<TasbihSessionEntity> {
        return runAtomic {
            val existing = sessionDao.getById(sessionId)
                ?: return@runAtomic TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_FOUND)
            if (TasbihSessionStatus.fromName(existing.status) != TasbihSessionStatus.ACTIVE) {
                return@runAtomic TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_ACTIVE)
            }
            if (existing.currentCount >= existing.selectedTarget) {
                return@runAtomic TasbihActionResult.Error(TasbihErrorReason.TARGET_ALREADY_REACHED)
            }

            val now = clock()
            val newCount = (existing.currentCount + 1).coerceIn(0, existing.selectedTarget)
            val isCompleted = newCount >= existing.selectedTarget
            val newStatus = if (isCompleted) TasbihSessionStatus.COMPLETED.name else TasbihSessionStatus.ACTIVE.name
            val completedAt = if (isCompleted) now else null

            val updatedRows = sessionDao.updateProgress(
                id = existing.id,
                currentCount = newCount,
                status = newStatus,
                completedAt = completedAt,
                updatedAt = now
            )
            if (updatedRows == 0) {
                return@runAtomic TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_ACTIVE)
            }
            existing.tasbihId?.let { tasbihDao.markLastUsed(id = it, lastUsedAt = now) }
            TasbihActionResult.Success(
                existing.copy(
                    currentCount = newCount,
                    status = newStatus,
                    completedAt = completedAt,
                    updatedAt = now
                )
            )
        }
    }

    /**
     * Decrements an ACTIVE session's count by 1 without ever going below 0.
     */
    override suspend fun undoSession(sessionId: String): TasbihActionResult<TasbihSessionEntity> {
        return runAtomic {
            val existing = sessionDao.getById(sessionId)
                ?: return@runAtomic TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_FOUND)
            if (TasbihSessionStatus.fromName(existing.status) != TasbihSessionStatus.ACTIVE) {
                return@runAtomic TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_ACTIVE)
            }
            if (existing.currentCount <= 0) {
                return@runAtomic TasbihActionResult.Success(existing)
            }

            val now = clock()
            val newCount = (existing.currentCount - 1).coerceAtLeast(0)
            val updatedRows = sessionDao.updateProgress(
                id = existing.id,
                currentCount = newCount,
                status = TasbihSessionStatus.ACTIVE.name,
                completedAt = null,
                updatedAt = now
            )
            if (updatedRows == 0) {
                return@runAtomic TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_ACTIVE)
            }
            existing.tasbihId?.let { tasbihDao.markLastUsed(id = it, lastUsedAt = now) }
            TasbihActionResult.Success(
                existing.copy(
                    currentCount = newCount,
                    status = TasbihSessionStatus.ACTIVE.name,
                    completedAt = null,
                    updatedAt = now
                )
            )
        }
    }

    /**
     * Marks the current ACTIVE session as RESET (preserving its row, count, target, and snapshots)
     * and creates a brand-new ACTIVE session with count 0 and the same target, in ONE transaction.
     */
    override suspend fun resetSession(sessionId: String): TasbihActionResult<TasbihSessionEntity> {
        return runAtomic {
            val existing = sessionDao.getById(sessionId)
                ?: return@runAtomic TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_FOUND)
            if (TasbihSessionStatus.fromName(existing.status) != TasbihSessionStatus.ACTIVE) {
                return@runAtomic TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_ACTIVE)
            }

            val now = clock()
            // Mark the old row RESET first so the one-active-session trigger allows the new ACTIVE row.
            val updatedRows = sessionDao.markReset(id = existing.id, updatedAt = now)
            if (updatedRows == 0) {
                return@runAtomic TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_ACTIVE)
            }

            val freshSession = TasbihSessionEntity(
                id = UUID.randomUUID().toString(),
                tasbihId = existing.tasbihId,
                tasbihNameSnapshot = existing.tasbihNameSnapshot,
                arabicTextSnapshot = existing.arabicTextSnapshot,
                selectedTarget = existing.selectedTarget,
                currentCount = 0,
                sessionDate = TasbihDateUtils.toLocalDateKey(now, timeZoneProvider()),
                startedAt = now,
                updatedAt = now,
                completedAt = null,
                status = TasbihSessionStatus.ACTIVE.name
            )
            sessionDao.insert(freshSession)
            existing.tasbihId?.let { tasbihDao.markLastUsed(id = it, lastUsedAt = now) }
            TasbihActionResult.Success(freshSession)
        }
    }

    /**
     * Marks an ACTIVE session as COMPLETED manually, recording `completedAt` while keeping `currentCount`.
     */
    override suspend fun finishSession(sessionId: String): TasbihActionResult<TasbihSessionEntity> {
        return runAtomic {
            val existing = sessionDao.getById(sessionId)
                ?: return@runAtomic TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_FOUND)
            if (TasbihSessionStatus.fromName(existing.status) != TasbihSessionStatus.ACTIVE) {
                return@runAtomic TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_ACTIVE)
            }

            val now = clock()
            val updatedRows = sessionDao.updateProgress(
                id = existing.id,
                currentCount = existing.currentCount,
                status = TasbihSessionStatus.COMPLETED.name,
                completedAt = now,
                updatedAt = now
            )
            if (updatedRows == 0) {
                return@runAtomic TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_ACTIVE)
            }
            TasbihActionResult.Success(
                existing.copy(
                    status = TasbihSessionStatus.COMPLETED.name,
                    completedAt = now,
                    updatedAt = now
                )
            )
        }
    }

    override fun observeSessionsByDate(sessionDate: String): Flow<List<TasbihSessionEntity>> =
        sessionDao.observeByDate(sessionDate)

    override fun observeAllSessions(): Flow<List<TasbihSessionEntity>> = sessionDao.observeAll()

    override suspend fun getSessionById(sessionId: String): TasbihSessionEntity? =
        sessionDao.getById(sessionId)

    override fun observeDailySummaries(): Flow<List<TasbihDailySummary>> =
        sessionDao.observeDailySummaries()

    override suspend fun getDailySummariesSnapshot(): List<TasbihDailySummary> =
        sessionDao.getDailySummariesSnapshot()

    override fun observeTodaySummary(todayDate: String?): Flow<TasbihTodaySummary> {
        val dateKey = todayDate ?: TasbihDateUtils.todayDateKey(clock(), timeZoneProvider())
        return sessionDao.observeTodaySummary(dateKey)
    }

    override suspend fun getTodaySummary(todayDate: String?): TasbihTodaySummary {
        val dateKey = todayDate ?: TasbihDateUtils.todayDateKey(clock(), timeZoneProvider())
        return sessionDao.getTodaySummary(dateKey)
    }

    companion object {
        fun fromDatabase(
            db: AppDatabase,
            clock: () -> Long = { System.currentTimeMillis() },
            timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() }
        ): TasbihRepository {
            return TasbihRepository(
                tasbihDao = db.tasbihDao(),
                sessionDao = db.tasbihSessionDao(),
                atomicRunner = { block -> db.withTransaction { block() } },
                clock = clock,
                timeZoneProvider = timeZoneProvider
            )
        }
    }
}
