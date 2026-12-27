package com.example

import com.example.screens.tools.tasbih.data.TasbihActionResult
import com.example.screens.tools.tasbih.data.TasbihDailySummary
import com.example.screens.tools.tasbih.data.TasbihDao
import com.example.screens.tools.tasbih.data.TasbihDateUtils
import com.example.screens.tools.tasbih.data.TasbihEntity
import com.example.screens.tools.tasbih.data.TasbihErrorReason
import com.example.screens.tools.tasbih.data.TasbihPresetSeed
import com.example.screens.tools.tasbih.data.TasbihRepository
import com.example.screens.tools.tasbih.data.TasbihSessionDao
import com.example.screens.tools.tasbih.data.TasbihSessionEntity
import com.example.screens.tools.tasbih.data.TasbihSessionStatus
import com.example.screens.tools.tasbih.data.TasbihTodaySummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

private class InMemoryTasbihStore {
    val items = MutableStateFlow<List<TasbihEntity>>(emptyList())
    val sessions = MutableStateFlow<List<TasbihSessionEntity>>(emptyList())
}

private class FakeTasbihDao(private val store: InMemoryTasbihStore) : TasbihDao {

    override fun observeAll(): Flow<List<TasbihEntity>> = store.items.map { sortItems(it) }

    override suspend fun getAllSnapshot(): List<TasbihEntity> = sortItems(store.items.value)

    override suspend fun getById(id: String): TasbihEntity? =
        store.items.value.firstOrNull { it.id == id }

    override fun observeSearch(query: String): Flow<List<TasbihEntity>> =
        store.items.map { list -> filterItems(sortItems(list), query) }

    override suspend fun searchSnapshot(query: String): List<TasbihEntity> =
        filterItems(sortItems(store.items.value), query)

    override suspend fun insert(entity: TasbihEntity) {
        if (store.items.value.any { it.id == entity.id }) {
            error("UNIQUE constraint failed: tasbih_items.id")
        }
        store.items.value = store.items.value + entity
    }

    override suspend fun insertIgnoreAll(entities: List<TasbihEntity>) {
        val existingIds = store.items.value.mapTo(HashSet()) { it.id }
        val newItems = entities.filter { it.id !in existingIds }
        if (newItems.isNotEmpty()) {
            store.items.value = store.items.value + newItems
        }
    }

    override suspend fun update(entity: TasbihEntity) {
        store.items.value = store.items.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun setFavorite(id: String, isFavorite: Boolean, updatedAt: Long) {
        store.items.value = store.items.value.map {
            if (it.id == id) it.copy(isFavorite = isFavorite, updatedAt = updatedAt) else it
        }
    }

    override suspend fun markLastUsed(id: String, lastUsedAt: Long) {
        store.items.value = store.items.value.map {
            if (it.id == id) it.copy(lastUsedAt = lastUsedAt) else it
        }
    }

    override suspend fun deleteCustomById(id: String): Int {
        val target = store.items.value.firstOrNull { it.id == id && !it.isPreset } ?: return 0
        store.items.value = store.items.value.filterNot { it.id == target.id }
        // Mirror SQLite FOREIGN KEY ... ON DELETE SET NULL
        store.sessions.value = store.sessions.value.map { session ->
            if (session.tasbihId == target.id) session.copy(tasbihId = null) else session
        }
        return 1
    }

    private fun sortItems(list: List<TasbihEntity>): List<TasbihEntity> =
        list.sortedWith(
            compareByDescending<TasbihEntity> { it.lastUsedAt != null }
                .thenByDescending { it.lastUsedAt ?: Long.MIN_VALUE }
                .thenByDescending { it.isPreset }
                .thenBy { it.createdAt }
        )

    private fun filterItems(list: List<TasbihEntity>, query: String): List<TasbihEntity> {
        if (query.isEmpty()) return list
        return list.filter { item ->
            item.name.contains(query, ignoreCase = true) ||
                (item.arabicText?.contains(query) == true) ||
                (item.translation?.contains(query, ignoreCase = true) == true)
        }
    }
}

private class FakeTasbihSessionDao(private val store: InMemoryTasbihStore) : TasbihSessionDao {

    override fun observeAll(): Flow<List<TasbihSessionEntity>> =
        store.sessions.map { it.sortedWith(compareByDescending<TasbihSessionEntity> { s -> s.startedAt }.thenByDescending { s -> s.id }) }

    override suspend fun getAllSnapshot(): List<TasbihSessionEntity> = observeAll().first()

    override fun observeByDate(sessionDate: String): Flow<List<TasbihSessionEntity>> =
        observeAll().map { list -> list.filter { it.sessionDate == sessionDate } }

    override suspend fun getByDateSnapshot(sessionDate: String): List<TasbihSessionEntity> =
        observeByDate(sessionDate).first()

    override suspend fun getById(id: String): TasbihSessionEntity? =
        store.sessions.value.firstOrNull { it.id == id }

    override suspend fun getActiveSession(tasbihId: String): TasbihSessionEntity? =
        store.sessions.value.firstOrNull {
            it.tasbihId == tasbihId && it.status == TasbihSessionStatus.ACTIVE.name
        }

    override fun observeActiveSession(tasbihId: String): Flow<TasbihSessionEntity?> =
        store.sessions.map { list ->
            list.firstOrNull {
                it.tasbihId == tasbihId && it.status == TasbihSessionStatus.ACTIVE.name
            }
        }

    override suspend fun insert(entity: TasbihSessionEntity) {
        if (entity.status == TasbihSessionStatus.ACTIVE.name &&
            entity.tasbihId != null &&
            store.sessions.value.any { it.tasbihId == entity.tasbihId && it.status == TasbihSessionStatus.ACTIVE.name }
        ) {
            error("Tasbih already has an ACTIVE session")
        }
        store.sessions.value = store.sessions.value + entity
    }

    override suspend fun updateProgress(
        id: String,
        currentCount: Int,
        status: String,
        completedAt: Long?,
        updatedAt: Long
    ): Int {
        var count = 0
        store.sessions.value = store.sessions.value.map { session ->
            if (session.id == id &&
                session.status == TasbihSessionStatus.ACTIVE.name &&
                currentCount in 0..session.selectedTarget
            ) {
                count++
                session.copy(
                    currentCount = currentCount,
                    status = status,
                    completedAt = completedAt,
                    updatedAt = updatedAt
                )
            } else session
        }
        return count
    }

    override suspend fun markReset(id: String, updatedAt: Long): Int {
        var count = 0
        store.sessions.value = store.sessions.value.map { session ->
            if (session.id == id && session.status == TasbihSessionStatus.ACTIVE.name) {
                count++
                session.copy(status = TasbihSessionStatus.RESET.name, updatedAt = updatedAt)
            } else session
        }
        return count
    }

    override fun observeDailySummaries(): Flow<List<TasbihDailySummary>> =
        store.sessions.map { list ->
            list.groupBy { it.sessionDate }
                .entries
                .sortedByDescending { it.key }
                .map { (date, rows) ->
                    TasbihDailySummary(
                        sessionDate = date,
                        totalCounts = rows.sumOf { it.currentCount.toLong() },
                        sessionCount = rows.size
                    )
                }
        }

    override suspend fun getDailySummariesSnapshot(): List<TasbihDailySummary> =
        observeDailySummaries().first()

    override fun observeTodaySummary(todayDate: String): Flow<TasbihTodaySummary> =
        store.sessions.map { list ->
            val todayRows = list.filter { it.sessionDate == todayDate }
            TasbihTodaySummary(
                totalCounts = todayRows.sumOf { it.currentCount.toLong() },
                completedSessions = todayRows.count { it.status == TasbihSessionStatus.COMPLETED.name }
            )
        }

    override suspend fun getTodaySummary(todayDate: String): TasbihTodaySummary =
        observeTodaySummary(todayDate).first()
}

class TasbihDataLayerTest {

    private var nowMillis: Long = 1_765_500_000_000L // UTC baseline
    private val utcZone: TimeZone = TimeZone.getTimeZone("UTC")

    private fun createRepo(
        store: InMemoryTasbihStore = InMemoryTasbihStore(),
        timeZone: TimeZone = utcZone
    ): TasbihRepository = TasbihRepository(
        tasbihDao = FakeTasbihDao(store),
        sessionDao = FakeTasbihSessionDao(store),
        clock = { nowMillis },
        timeZoneProvider = { timeZone }
    )

    @Test
    fun seedPresets_insertsExactEightWithNoDuplicatesWhenSeededTwice() = runTest {
        val repo = createRepo()

        repo.ensurePresetsSeeded()
        repo.ensurePresetsSeeded()

        val all = repo.observeAllTasbihs().first()
        assertEquals(8, all.size)
        assertEquals(TasbihPresetSeed.presets.size, all.size)
        assertTrue(all.all { it.isPreset && !it.isCustom })
        assertTrue(all.all { it.defaultName != null && it.defaultArabicText != null })
    }

    @Test
    fun oneActiveSessionRule_blocksSecondActive_butAllowsMultipleCompletedAndResetSameDay() = runTest {
        val repo = createRepo()
        repo.ensurePresetsSeeded()
        val subhanAllahId = "preset_subhanallah"
        val alhamdulillahId = "preset_alhamdulillah"

        // First ACTIVE session succeeds
        val s1Res = repo.createSession(subhanAllahId, selectedTarget = 2)
        assertTrue(s1Res is TasbihActionResult.Success)
        val s1 = (s1Res as TasbihActionResult.Success).data

        // Second ACTIVE session for the same Tasbih is rejected
        val duplicateActiveRes = repo.createSession(subhanAllahId, selectedTarget = 33)
        assertEquals(
            TasbihActionResult.Error(TasbihErrorReason.ACTIVE_SESSION_ALREADY_EXISTS),
            duplicateActiveRes
        )

        // Different Tasbih can have its own ACTIVE session simultaneously
        val otherRes = repo.createSession(alhamdulillahId, selectedTarget = 33)
        assertTrue(otherRes is TasbihActionResult.Success)

        // Complete s1, then start a second session s2 on the same day and reset it
        repo.incrementSession(s1.id)
        repo.incrementSession(s1.id)
        assertNull(repo.getActiveSession(subhanAllahId))

        val s2Res = repo.createSession(subhanAllahId, selectedTarget = 5)
        assertTrue(s2Res is TasbihActionResult.Success)
        val s2 = (s2Res as TasbihActionResult.Success).data
        repo.incrementSession(s2.id)
        val resetRes = repo.resetSession(s2.id)
        assertTrue(resetRes is TasbihActionResult.Success)

        val s3 = (resetRes as TasbihActionResult.Success).data
        assertEquals(TasbihSessionStatus.ACTIVE.name, s3.status)
        assertEquals(s3.id, repo.getActiveSession(subhanAllahId)?.id)
        assertEquals(TasbihSessionStatus.COMPLETED.name, repo.getSessionById(s1.id)?.status)
        assertEquals(TasbihSessionStatus.RESET.name, repo.getSessionById(s2.id)?.status)
    }

    @Test
    fun incrementCapsAtTarget_andSetsCompletedAndCompletedAt() = runTest {
        val repo = createRepo()
        repo.ensurePresetsSeeded()

        val session = (repo.createSession("preset_subhanallah", selectedTarget = 2) as TasbihActionResult.Success).data

        nowMillis += 1_000L
        val inc1 = (repo.incrementSession(session.id) as TasbihActionResult.Success).data
        assertEquals(1, inc1.currentCount)
        assertEquals(TasbihSessionStatus.ACTIVE.name, inc1.status)
        assertNull(inc1.completedAt)

        nowMillis += 2_000L
        val inc2 = (repo.incrementSession(session.id) as TasbihActionResult.Success).data
        assertEquals(2, inc2.currentCount)
        assertEquals(TasbihSessionStatus.COMPLETED.name, inc2.status)
        assertEquals(nowMillis, inc2.completedAt)

        // Incrementing past target is blocked
        val inc3 = repo.incrementSession(session.id)
        assertEquals(TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_ACTIVE), inc3)
        assertEquals(2, repo.getSessionById(session.id)?.currentCount)
        assertNull(repo.getActiveSession("preset_subhanallah"))
    }

    @Test
    fun undoDecrementsByOne_andNeverGoesBelowZero() = runTest {
        val repo = createRepo()
        repo.ensurePresetsSeeded()

        val session = (repo.createSession("preset_allahu_akbar", selectedTarget = 33) as TasbihActionResult.Success).data

        // Undo at 0 stays at 0
        val undoAtZero = (repo.undoSession(session.id) as TasbihActionResult.Success).data
        assertEquals(0, undoAtZero.currentCount)

        repo.incrementSession(session.id)
        repo.incrementSession(session.id)
        val undoOnce = (repo.undoSession(session.id) as TasbihActionResult.Success).data
        assertEquals(1, undoOnce.currentCount)
        val undoTwice = (repo.undoSession(session.id) as TasbihActionResult.Success).data
        assertEquals(0, undoTwice.currentCount)
        val undoAgain = (repo.undoSession(session.id) as TasbihActionResult.Success).data
        assertEquals(0, undoAgain.currentCount)
    }

    @Test
    fun reset_marksOldSessionResetWithCount_andCreatesNewActiveWithSameTarget() = runTest {
        val repo = createRepo()
        repo.ensurePresetsSeeded()

        val original = (repo.createSession("preset_astaghfirullah", selectedTarget = 50) as TasbihActionResult.Success).data
        repeat(7) { repo.incrementSession(original.id) }

        nowMillis += 5_000L
        val resetRes = repo.resetSession(original.id)
        assertTrue(resetRes is TasbihActionResult.Success)
        val replacement = (resetRes as TasbihActionResult.Success).data

        val oldAfterReset = repo.getSessionById(original.id)
        assertNotNull(oldAfterReset)
        assertEquals(TasbihSessionStatus.RESET.name, oldAfterReset?.status)
        assertEquals(7, oldAfterReset?.currentCount)
        assertEquals(50, oldAfterReset?.selectedTarget)
        assertNull(oldAfterReset?.completedAt)

        assertNotEquals(original.id, replacement.id)
        assertEquals(TasbihSessionStatus.ACTIVE.name, replacement.status)
        assertEquals(0, replacement.currentCount)
        assertEquals(50, replacement.selectedTarget)
        assertEquals(original.tasbihNameSnapshot, replacement.tasbihNameSnapshot)
        assertEquals(original.arabicTextSnapshot, replacement.arabicTextSnapshot)
        assertEquals(replacement.id, repo.getActiveSession("preset_astaghfirullah")?.id)
    }

    @Test
    fun editingTasbih_doesNotChangeExistingSessionSnapshots() = runTest {
        val repo = createRepo()
        val created = (repo.insertTasbih(
            name = "Morning Dhikr",
            arabicText = "سُبْحَانَ اللَّهِ",
            translation = "Glory be to Allah",
            targetCount = 33
        ) as TasbihActionResult.Success).data

        val session = (repo.createSession(created.id) as TasbihActionResult.Success).data
        assertEquals("Morning Dhikr", session.tasbihNameSnapshot)
        assertEquals("سُبْحَانَ اللَّهِ", session.arabicTextSnapshot)

        repo.updateTasbih(
            id = created.id,
            name = "Renamed Evening Dhikr",
            arabicText = "الْحَمْدُ لِلَّهِ",
            translation = "All praise is due to Allah",
            targetCount = 100
        )

        val persistedSession = repo.getSessionById(session.id)
        assertEquals("Morning Dhikr", persistedSession?.tasbihNameSnapshot)
        assertEquals("سُبْحَانَ اللَّهِ", persistedSession?.arabicTextSnapshot)
        assertEquals(33, persistedSession?.selectedTarget)
    }

    @Test
    fun deletingCustomTasbih_preservesSessionSnapshots_andProtectsPresets() = runTest {
        val repo = createRepo()
        repo.ensurePresetsSeeded()

        // Presets cannot be deleted
        val deletePresetRes = repo.deleteTasbih("preset_subhanallah")
        assertEquals(TasbihActionResult.Error(TasbihErrorReason.CANNOT_DELETE_PRESET), deletePresetRes)

        // Custom Tasbih can be deleted without deleting its past sessions
        val custom = (repo.insertTasbih(name = "Custom Wird", arabicText = "يَا حَيُّ", targetCount = 10) as TasbihActionResult.Success).data
        val session = (repo.createSession(custom.id) as TasbihActionResult.Success).data
        repo.incrementSession(session.id)
        repo.finishSession(session.id)

        val deleteCustomRes = repo.deleteTasbih(custom.id)
        assertTrue(deleteCustomRes is TasbihActionResult.Success)
        assertNull(repo.getTasbihById(custom.id))

        val orphanedSession = repo.getSessionById(session.id)
        assertNotNull(orphanedSession)
        assertNull(orphanedSession?.tasbihId)
        assertEquals("Custom Wird", orphanedSession?.tasbihNameSnapshot)
        assertEquals("يَا حَيُّ", orphanedSession?.arabicTextSnapshot)
        assertEquals(1, orphanedSession?.currentCount)
        assertEquals(TasbihSessionStatus.COMPLETED.name, orphanedSession?.status)
    }

    @Test
    fun resetPresetToDefault_restoresOriginalFields_andSearchFavoriteWork() = runTest {
        val repo = createRepo()
        repo.ensurePresetsSeeded()

        val original = repo.getTasbihById("preset_durood")!!
        repo.updateTasbih(
            id = original.id,
            name = "Edited Durood",
            arabicText = "Edited Arabic",
            pronunciation = "Edited Pron",
            translation = "Edited Meaning",
            description = "My note",
            targetCount = 500
        )

        val restored = (repo.resetPresetToDefault(original.id) as TasbihActionResult.Success).data
        assertEquals(original.defaultName, restored.name)
        assertEquals(original.defaultArabicText, restored.arabicText)
        assertEquals(original.defaultPronunciation, restored.pronunciation)
        assertEquals(original.defaultTranslation, restored.translation)
        assertEquals(original.defaultTargetCount, restored.targetCount)

        // Favorite toggle and search by name / Arabic / translation
        val fav = (repo.toggleFavorite("preset_subhanallah") as TasbihActionResult.Success).data
        assertTrue(fav.isFavorite)
        val unfav = (repo.toggleFavorite("preset_subhanallah") as TasbihActionResult.Success).data
        assertFalse(unfav.isFavorite)

        assertEquals(1, repo.searchTasbihsSnapshot("forgive").size)
        assertEquals("preset_astaghfirullah", repo.searchTasbihsSnapshot("forgive").first().id)
        assertEquals(1, repo.searchTasbihsSnapshot("الْحَمْدُ").size)
        assertEquals(1, repo.searchTasbihsSnapshot("Durood").size)
    }

    @Test
    fun dailyAndTodaySummaries_andLocalTimezoneDateDerivation() = runTest {
        val dhakaZone = TimeZone.getTimeZone("Asia/Dhaka") // UTC+6
        // 2026-01-10 20:00:00 UTC == 2026-01-11 02:00:00 in Asia/Dhaka
        val boundaryUtcMillis = 1_768_075_200_000L
        assertEquals("2026-01-10", TasbihDateUtils.toLocalDateKey(boundaryUtcMillis, utcZone))
        assertEquals("2026-01-11", TasbihDateUtils.toLocalDateKey(boundaryUtcMillis, dhakaZone))

        nowMillis = boundaryUtcMillis
        val repo = createRepo(timeZone = dhakaZone)
        repo.ensurePresetsSeeded()

        val s1 = (repo.createSession("preset_subhanallah", selectedTarget = 2) as TasbihActionResult.Success).data
        repo.incrementSession(s1.id)
        repo.incrementSession(s1.id) // COMPLETED, count = 2

        val s2 = (repo.createSession("preset_alhamdulillah", selectedTarget = 10) as TasbihActionResult.Success).data
        repo.incrementSession(s2.id)
        repo.resetSession(s2.id) // RESET, count = 1, plus new ACTIVE count = 0

        val todayKey = TasbihDateUtils.toLocalDateKey(boundaryUtcMillis, dhakaZone)
        val today = repo.getTodaySummary(todayKey)
        assertEquals(3L, today.totalCounts)
        assertEquals(1, today.completedSessions)

        val daily = repo.getDailySummariesSnapshot()
        assertEquals(1, daily.size)
        assertEquals(todayKey, daily.first().sessionDate)
        assertEquals(3L, daily.first().totalCounts)
        assertEquals(3, daily.first().sessionCount)
    }

    @Test
    fun recentUsage_updatesLastUsedAtAndSortsMostRecentFirst() = runTest {
        val repo = createRepo()
        repo.ensurePresetsSeeded()

        val initialOrder = repo.observeAllTasbihs().first().map { it.id }
        assertTrue(repo.observeAllTasbihs().first().all { it.lastUsedAt == null })

        // Start a session on Durood (originally last) -> moves to top.
        nowMillis += 1_000L
        val duroodSession = (repo.createSession("preset_durood", selectedTarget = 33) as TasbihActionResult.Success).data
        assertEquals("preset_durood", repo.observeAllTasbihs().first().first().id)
        assertEquals(nowMillis, repo.getTasbihById("preset_durood")?.lastUsedAt)

        // Start a session on Alhamdulillah -> moves ahead of Durood.
        nowMillis += 2_000L
        repo.createSession("preset_alhamdulillah", selectedTarget = 33)
        val afterSecondStart = repo.observeAllTasbihs().first().map { it.id }
        assertEquals("preset_alhamdulillah", afterSecondStart[0])
        assertEquals("preset_durood", afterSecondStart[1])

        // Increment Durood -> moves back to top.
        nowMillis += 3_000L
        repo.incrementSession(duroodSession.id)
        val afterIncrement = repo.observeAllTasbihs().first().map { it.id }
        assertEquals("preset_durood", afterIncrement[0])
        assertEquals("preset_alhamdulillah", afterIncrement[1])

        // Unused items keep their original relative order below used items.
        val unusedInitial = initialOrder.filter { it != "preset_durood" && it != "preset_alhamdulillah" }
        assertEquals(unusedInitial, afterIncrement.drop(2))

        // Continuing / marking Astaghfirullah used moves it to top.
        nowMillis += 4_000L
        repo.markTasbihUsed("preset_astaghfirullah")
        assertEquals("preset_astaghfirullah", repo.observeAllTasbihs().first().first().id)
    }
}
