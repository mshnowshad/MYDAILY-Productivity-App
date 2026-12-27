package com.example

import com.example.screens.tools.tasbih.TasbihCounterViewModel
import com.example.screens.tools.tasbih.TasbihHapticEvent
import com.example.screens.tools.tasbih.TasbihSaveState
import com.example.screens.tools.tasbih.data.TasbihActionResult
import com.example.screens.tools.tasbih.data.TasbihDailySummary
import com.example.screens.tools.tasbih.data.TasbihDataSource
import com.example.screens.tools.tasbih.data.TasbihEntity
import com.example.screens.tools.tasbih.data.TasbihErrorReason
import com.example.screens.tools.tasbih.data.TasbihSessionEntity
import com.example.screens.tools.tasbih.data.TasbihSessionStatus
import com.example.screens.tools.tasbih.data.TasbihTodaySummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pure JVM unit tests for [TasbihCounterViewModel] covering:
 * increment, target cap, undo, atomic reset, manual finish, and read-only completed mode.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TasbihCounterViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeDataSource: FakeCounterTasbihDataSource
    private lateinit var viewModel: TasbihCounterViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDataSource = FakeCounterTasbihDataSource()
        viewModel = TasbihCounterViewModel(fakeDataSource)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadActiveSession_populatesStateAndIsEditable() = runTest(testDispatcher) {
        val session = fakeDataSource.seedSession(target = 33, count = 5)
        viewModel.loadSession(session.id)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isReadOnly)
        assertEquals(5, state.currentCount)
        assertEquals(33, state.selectedTarget)
        assertEquals("SubhanAllah", state.session?.tasbihNameSnapshot)
        assertEquals("SubhanAllah", state.pronunciation)
        assertEquals("Glory be to Allah", state.translation)
    }

    @Test
    fun increment_addsOneAndPersistsImmediately() = runTest(testDispatcher) {
        val session = fakeDataSource.seedSession(target = 33, count = 0)
        viewModel.loadSession(session.id)
        advanceUntilIdle()

        val emittedHaptics = mutableListOf<TasbihHapticEvent>()
        val collectJob = launch { viewModel.hapticEvents.collect { emittedHaptics.add(it) } }

        viewModel.increment()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.currentCount)
        assertEquals(1, fakeDataSource.getSessionById(session.id)?.currentCount)
        assertEquals(TasbihSaveState.SAVED, viewModel.uiState.value.saveState)
        assertEquals(listOf(TasbihHapticEvent.TAP), emittedHaptics)
        collectJob.cancel()
    }

    @Test
    fun increment_reachingTarget_completesSessionAndShowsDialog() = runTest(testDispatcher) {
        val session = fakeDataSource.seedSession(target = 3, count = 2)
        viewModel.loadSession(session.id)
        advanceUntilIdle()

        val emittedHaptics = mutableListOf<TasbihHapticEvent>()
        val collectJob = launch { viewModel.hapticEvents.collect { emittedHaptics.add(it) } }

        viewModel.increment()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        val persisted = fakeDataSource.getSessionById(session.id)
        assertEquals(3, state.currentCount)
        assertEquals(TasbihSessionStatus.COMPLETED, state.status)
        assertTrue(state.isReadOnly)
        assertTrue(state.showCompletionDialog)
        assertEquals(TasbihSessionStatus.COMPLETED.name, persisted?.status)
        assertNotNull(persisted?.completedAt)
        assertEquals(listOf(TasbihHapticEvent.COMPLETE), emittedHaptics)
        collectJob.cancel()
    }

    @Test
    fun increment_afterTargetReached_doesNothing() = runTest(testDispatcher) {
        val session = fakeDataSource.seedSession(target = 2, count = 1)
        viewModel.loadSession(session.id)
        advanceUntilIdle()

        val emittedHaptics = mutableListOf<TasbihHapticEvent>()
        val collectJob = launch { viewModel.hapticEvents.collect { emittedHaptics.add(it) } }

        viewModel.increment()
        advanceUntilIdle()
        val callsAfterComplete = fakeDataSource.incrementCalls

        viewModel.increment()
        viewModel.increment()
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.currentCount)
        assertEquals(2, fakeDataSource.getSessionById(session.id)?.currentCount)
        assertEquals(callsAfterComplete, fakeDataSource.incrementCalls)
        assertEquals(listOf(TasbihHapticEvent.COMPLETE), emittedHaptics)
        collectJob.cancel()
    }

    @Test
    fun undo_decreasesByOneAndNeverBelowZero() = runTest(testDispatcher) {
        val session = fakeDataSource.seedSession(target = 33, count = 1)
        viewModel.loadSession(session.id)
        advanceUntilIdle()

        viewModel.undo()
        advanceUntilIdle()
        assertEquals(0, viewModel.uiState.value.currentCount)
        assertEquals(0, fakeDataSource.getSessionById(session.id)?.currentCount)

        val undoCallsAtZero = fakeDataSource.undoCalls
        viewModel.undo()
        advanceUntilIdle()
        assertEquals(0, viewModel.uiState.value.currentCount)
        assertEquals(undoCallsAtZero, fakeDataSource.undoCalls)
    }

    @Test
    fun reset_marksOldSessionResetAndCreatesNewActiveSessionWithSameTarget() = runTest(testDispatcher) {
        val original = fakeDataSource.seedSession(target = 33, count = 14)
        viewModel.loadSession(original.id)
        advanceUntilIdle()

        var newSessionId: String? = null
        viewModel.requestReset()
        assertTrue(viewModel.uiState.value.showResetDialog)

        viewModel.confirmReset { createdId -> newSessionId = createdId }
        advanceUntilIdle()

        assertNotNull(newSessionId)
        assertNotEquals(original.id, newSessionId)

        val oldRow = fakeDataSource.getSessionById(original.id)
        val freshRow = fakeDataSource.getSessionById(newSessionId!!)
        assertEquals(TasbihSessionStatus.RESET.name, oldRow?.status)
        assertEquals(14, oldRow?.currentCount)
        assertEquals(TasbihSessionStatus.ACTIVE.name, freshRow?.status)
        assertEquals(0, freshRow?.currentCount)
        assertEquals(33, freshRow?.selectedTarget)
        assertEquals(newSessionId, viewModel.uiState.value.session?.id)
        assertFalse(viewModel.uiState.value.showResetDialog)
    }

    @Test
    fun finishEarly_promptsConfirmationThenPersistsPartialCompletedCount() = runTest(testDispatcher) {
        val session = fakeDataSource.seedSession(target = 33, count = 12)
        viewModel.loadSession(session.id)
        advanceUntilIdle()

        var finishedCalled = false
        viewModel.requestFinish { finishedCalled = true }
        assertTrue(viewModel.uiState.value.showFinishEarlyDialog)
        assertFalse(finishedCalled)

        viewModel.confirmFinish { finishedCalled = true }
        advanceUntilIdle()

        assertTrue(finishedCalled)
        val persisted = fakeDataSource.getSessionById(session.id)
        assertEquals(TasbihSessionStatus.COMPLETED.name, persisted?.status)
        assertEquals(12, persisted?.currentCount)
        assertEquals(33, persisted?.selectedTarget)
        assertNotNull(persisted?.completedAt)
    }

    @Test
    fun reopenCompletedSession_isReadOnlyWithoutCompletionDialog() = runTest(testDispatcher) {
        val completed = fakeDataSource.seedSession(
            target = 33,
            count = 33,
            status = TasbihSessionStatus.COMPLETED.name,
            completedAt = 2_000L
        )
        viewModel.loadSession(completed.id)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isReadOnly)
        assertFalse(state.showCompletionDialog)
        assertFalse(state.canIncrement)
        assertFalse(state.canUndo)
        assertFalse(state.canReset)
        assertFalse(state.canFinish)

        viewModel.increment()
        viewModel.undo()
        viewModel.requestReset()
        advanceUntilIdle()

        assertEquals(33, viewModel.uiState.value.currentCount)
        assertEquals(0, fakeDataSource.incrementCalls)
        assertEquals(0, fakeDataSource.undoCalls)
        assertFalse(viewModel.uiState.value.showResetDialog)
    }
}

private class FakeCounterTasbihDataSource : TasbihDataSource {
    private val tasbihItems = linkedMapOf<String, TasbihEntity>()
    private val sessions = linkedMapOf<String, TasbihSessionEntity>()
    private val sessionsFlow = MutableStateFlow<List<TasbihSessionEntity>>(emptyList())
    private var nextId = 1
    private var now = 1_000L

    var incrementCalls = 0
    var undoCalls = 0

    init {
        tasbihItems["preset_1"] = TasbihEntity(
            id = "preset_1",
            name = "SubhanAllah",
            arabicText = "سُبْحَانَ اللَّهِ",
            pronunciation = "SubhanAllah",
            translation = "Glory be to Allah",
            isCustom = false,
            isPreset = true,
            createdAt = 1L,
            updatedAt = 1L
        )
    }

    fun seedSession(
        target: Int,
        count: Int,
        status: String = TasbihSessionStatus.ACTIVE.name,
        completedAt: Long? = null
    ): TasbihSessionEntity {
        val id = "session_${nextId++}"
        val entity = TasbihSessionEntity(
            id = id,
            tasbihId = "preset_1",
            tasbihNameSnapshot = "SubhanAllah",
            arabicTextSnapshot = "سُبْحَانَ اللَّهِ",
            selectedTarget = target,
            currentCount = count,
            sessionDate = "2026-12-19",
            startedAt = now++,
            updatedAt = now,
            completedAt = completedAt,
            status = status
        )
        sessions[id] = entity
        emitSessions()
        return entity
    }

    private fun emitSessions() {
        sessionsFlow.value = sessions.values.toList()
    }

    override suspend fun ensurePresetsSeeded() = Unit
    override fun observeAllTasbihs(): Flow<List<TasbihEntity>> = flowOf(tasbihItems.values.toList())
    override fun searchTasbihs(query: String): Flow<List<TasbihEntity>> = observeAllTasbihs()
    override suspend fun searchTasbihsSnapshot(query: String): List<TasbihEntity> = tasbihItems.values.toList()
    override suspend fun getTasbihById(id: String): TasbihEntity? = tasbihItems[id]

    override suspend fun insertTasbih(
        name: String,
        arabicText: String?,
        pronunciation: String?,
        translation: String?,
        description: String?,
        targetCount: Int?,
        isFavorite: Boolean
    ): TasbihActionResult<TasbihEntity> = TasbihActionResult.Error(TasbihErrorReason.TASBIH_NOT_FOUND)

    override suspend fun updateTasbih(
        id: String,
        name: String,
        arabicText: String?,
        pronunciation: String?,
        translation: String?,
        description: String?,
        targetCount: Int?
    ): TasbihActionResult<TasbihEntity> = TasbihActionResult.Error(TasbihErrorReason.TASBIH_NOT_FOUND)

    override suspend fun deleteTasbih(id: String): TasbihActionResult<Unit> =
        TasbihActionResult.Error(TasbihErrorReason.CANNOT_DELETE_PRESET)

    override suspend fun toggleFavorite(id: String): TasbihActionResult<TasbihEntity> =
        TasbihActionResult.Error(TasbihErrorReason.TASBIH_NOT_FOUND)

    override suspend fun markTasbihUsed(id: String) = Unit

    override suspend fun resetPresetToDefault(id: String): TasbihActionResult<TasbihEntity> =
        TasbihActionResult.Error(TasbihErrorReason.NOT_A_PRESET)

    override suspend fun createSession(
        tasbihId: String,
        selectedTarget: Int?
    ): TasbihActionResult<TasbihSessionEntity> = TasbihActionResult.Error(TasbihErrorReason.TASBIH_NOT_FOUND)

    override suspend fun getActiveSession(tasbihId: String): TasbihSessionEntity? =
        sessions.values.firstOrNull { it.tasbihId == tasbihId && it.status == TasbihSessionStatus.ACTIVE.name }

    override fun observeActiveSession(tasbihId: String): Flow<TasbihSessionEntity?> =
        sessionsFlow.map { list ->
            list.firstOrNull { it.tasbihId == tasbihId && it.status == TasbihSessionStatus.ACTIVE.name }
        }

    override suspend fun incrementSession(sessionId: String): TasbihActionResult<TasbihSessionEntity> {
        incrementCalls++
        val existing = sessions[sessionId]
            ?: return TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_FOUND)
        if (existing.status != TasbihSessionStatus.ACTIVE.name) {
            return TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_ACTIVE)
        }
        if (existing.currentCount >= existing.selectedTarget) {
            return TasbihActionResult.Error(TasbihErrorReason.TARGET_ALREADY_REACHED)
        }
        val nextCount = existing.currentCount + 1
        val completed = nextCount >= existing.selectedTarget
        val updated = existing.copy(
            currentCount = nextCount,
            status = if (completed) TasbihSessionStatus.COMPLETED.name else TasbihSessionStatus.ACTIVE.name,
            completedAt = if (completed) ++now else null,
            updatedAt = now
        )
        sessions[sessionId] = updated
        emitSessions()
        return TasbihActionResult.Success(updated)
    }

    override suspend fun undoSession(sessionId: String): TasbihActionResult<TasbihSessionEntity> {
        undoCalls++
        val existing = sessions[sessionId]
            ?: return TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_FOUND)
        if (existing.status != TasbihSessionStatus.ACTIVE.name) {
            return TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_ACTIVE)
        }
        val nextCount = (existing.currentCount - 1).coerceAtLeast(0)
        val updated = existing.copy(currentCount = nextCount, updatedAt = ++now)
        sessions[sessionId] = updated
        emitSessions()
        return TasbihActionResult.Success(updated)
    }

    override suspend fun resetSession(sessionId: String): TasbihActionResult<TasbihSessionEntity> {
        val existing = sessions[sessionId]
            ?: return TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_FOUND)
        if (existing.status != TasbihSessionStatus.ACTIVE.name) {
            return TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_ACTIVE)
        }
        sessions[sessionId] = existing.copy(
            status = TasbihSessionStatus.RESET.name,
            updatedAt = ++now
        )
        val fresh = TasbihSessionEntity(
            id = "session_${nextId++}",
            tasbihId = existing.tasbihId,
            tasbihNameSnapshot = existing.tasbihNameSnapshot,
            arabicTextSnapshot = existing.arabicTextSnapshot,
            selectedTarget = existing.selectedTarget,
            currentCount = 0,
            sessionDate = existing.sessionDate,
            startedAt = ++now,
            updatedAt = now,
            completedAt = null,
            status = TasbihSessionStatus.ACTIVE.name
        )
        sessions[fresh.id] = fresh
        emitSessions()
        return TasbihActionResult.Success(fresh)
    }

    override suspend fun finishSession(sessionId: String): TasbihActionResult<TasbihSessionEntity> {
        val existing = sessions[sessionId]
            ?: return TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_FOUND)
        if (existing.status != TasbihSessionStatus.ACTIVE.name) {
            return TasbihActionResult.Error(TasbihErrorReason.SESSION_NOT_ACTIVE)
        }
        val updated = existing.copy(
            status = TasbihSessionStatus.COMPLETED.name,
            completedAt = ++now,
            updatedAt = now
        )
        sessions[sessionId] = updated
        emitSessions()
        return TasbihActionResult.Success(updated)
    }

    override fun observeSessionsByDate(sessionDate: String): Flow<List<TasbihSessionEntity>> =
        sessionsFlow.map { list -> list.filter { it.sessionDate == sessionDate } }

    override fun observeAllSessions(): Flow<List<TasbihSessionEntity>> = sessionsFlow

    override suspend fun getSessionById(sessionId: String): TasbihSessionEntity? = sessions[sessionId]

    override fun observeDailySummaries(): Flow<List<TasbihDailySummary>> = flowOf(emptyList())
    override suspend fun getDailySummariesSnapshot(): List<TasbihDailySummary> = emptyList()
    override fun observeTodaySummary(todayDate: String?): Flow<TasbihTodaySummary> =
        flowOf(TasbihTodaySummary(0L, 0))
    override suspend fun getTodaySummary(todayDate: String?): TasbihTodaySummary =
        TasbihTodaySummary(0L, 0)
}
