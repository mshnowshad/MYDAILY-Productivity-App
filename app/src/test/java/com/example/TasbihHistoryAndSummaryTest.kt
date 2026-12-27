package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.database.AppDatabase
import com.example.screens.tools.tasbih.TasbihHistoryHelper
import com.example.screens.tools.tasbih.data.TasbihDailySummary
import com.example.screens.tools.tasbih.data.TasbihEntity
import com.example.screens.tools.tasbih.data.TasbihSessionEntity
import com.example.screens.tools.tasbih.data.TasbihSessionStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Tests for Tasbih daily summary SQLite queries and history date grouping.
 *
 * NOTE: Written for local JVM / Robolectric verification. Not executed in this build environment.
 */
class TasbihHistoryGroupingTest {

    @Test
    fun buildDailyHistoryGroups_emptyList_returnsEmpty() {
        assertTrue(TasbihHistoryHelper.buildDailyHistoryGroups(emptyList()).isEmpty())
    }

    @Test
    fun buildDailyHistoryGroups_groupsByDateDescending_neverMergesRows() {
        val sessions = listOf(
            TasbihSessionEntity(
                id = "s_prev",
                tasbihId = "p1",
                tasbihNameSnapshot = "SubhanAllah",
                arabicTextSnapshot = "سُبْحَانَ اللَّهِ",
                selectedTarget = 33,
                currentCount = 33,
                sessionDate = "2026-12-18",
                startedAt = 1_000L,
                updatedAt = 2_000L,
                completedAt = 2_000L,
                status = TasbihSessionStatus.COMPLETED.name
            ),
            TasbihSessionEntity(
                id = "s_today_reset",
                tasbihId = "p1",
                tasbihNameSnapshot = "SubhanAllah",
                arabicTextSnapshot = "سُبْحَانَ اللَّهِ",
                selectedTarget = 33,
                currentCount = 10,
                sessionDate = "2026-12-19",
                startedAt = 3_000L,
                updatedAt = 3_500L,
                completedAt = null,
                status = TasbihSessionStatus.RESET.name
            ),
            TasbihSessionEntity(
                id = "s_today_partial_complete",
                tasbihId = "p2",
                tasbihNameSnapshot = "Alhamdulillah",
                arabicTextSnapshot = "الْحَمْدُ لِلَّهِ",
                selectedTarget = 100,
                currentCount = 25,
                sessionDate = "2026-12-19",
                startedAt = 4_000L,
                updatedAt = 4_500L,
                completedAt = 4_500L,
                status = TasbihSessionStatus.COMPLETED.name
            ),
            TasbihSessionEntity(
                id = "s_today_active_deleted",
                tasbihId = null,
                tasbihNameSnapshot = "Morning Wird",
                arabicTextSnapshot = "يَا حَيُّ يَا قَيُّومُ",
                selectedTarget = 33,
                currentCount = 7,
                sessionDate = "2026-12-19",
                startedAt = 5_000L,
                updatedAt = 5_200L,
                completedAt = null,
                status = TasbihSessionStatus.ACTIVE.name
            )
        )

        val groups = TasbihHistoryHelper.buildDailyHistoryGroups(sessions)
        assertEquals(2, groups.size)

        val today = groups[0]
        assertEquals("2026-12-19", today.sessionDate)
        assertEquals(42L, today.totalCounts)
        assertEquals(3, today.sessionCount)
        assertEquals(1, today.completedCount)
        assertEquals(1, today.unfinishedCount)
        assertEquals(1, today.resetCount)
        assertEquals(
            listOf("s_today_active_deleted", "s_today_partial_complete", "s_today_reset"),
            today.sessions.map { it.id }
        )

        // Deleted custom Tasbih session keeps its immutable snapshots.
        val deletedRow = today.sessions.first()
        assertNull(deletedRow.tasbihId)
        assertEquals("Morning Wird", deletedRow.tasbihNameSnapshot)
        assertEquals("يَا حَيُّ يَا قَيُّومُ", deletedRow.arabicTextSnapshot)

        // Previous day stays separate.
        val yesterday = groups[1]
        assertEquals("2026-12-18", yesterday.sessionDate)
        assertEquals(33L, yesterday.totalCounts)
        assertEquals(1, yesterday.sessionCount)
        assertEquals(1, yesterday.completedCount)
        assertEquals(0, yesterday.unfinishedCount)
        assertEquals(0, yesterday.resetCount)
    }

    @Test
    fun buildDailyHistoryGroups_usesDbSummaryTotalsWhenProvided() {
        val sessions = listOf(
            TasbihSessionEntity(
                id = "s1",
                tasbihId = "p1",
                tasbihNameSnapshot = "SubhanAllah",
                selectedTarget = 33,
                currentCount = 12,
                sessionDate = "2026-12-19",
                startedAt = 100L,
                updatedAt = 200L,
                completedAt = 200L,
                status = TasbihSessionStatus.COMPLETED.name
            )
        )
        val summaries = listOf(
            TasbihDailySummary(
                sessionDate = "2026-12-19",
                totalCounts = 12L,
                sessionCount = 1
            )
        )

        val groups = TasbihHistoryHelper.buildDailyHistoryGroups(sessions, summaries)
        assertEquals(1, groups.size)
        assertEquals(12L, groups[0].totalCounts)
        assertEquals(1, groups[0].sessionCount)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TasbihDailySummaryDaoTest {

    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun dailySummaryQuery_aggregatesAcrossDatesAndPreservesDeletedTasbihHistory() = runTest {
        val tasbihDao = database.tasbihDao()
        val sessionDao = database.tasbihSessionDao()

        val custom = TasbihEntity(
            id = "custom_1",
            name = "Evening Dhikr",
            arabicText = "لَا إِلَهَ إِلَّا اللَّهُ",
            isCustom = true,
            isPreset = false,
            createdAt = 100L,
            updatedAt = 100L
        )
        tasbihDao.insert(custom)

        sessionDao.insert(
            TasbihSessionEntity(
                id = "prev_1",
                tasbihId = "custom_1",
                tasbihNameSnapshot = "Evening Dhikr",
                arabicTextSnapshot = "لَا إِلَهَ إِلَّا اللَّهُ",
                selectedTarget = 33,
                currentCount = 33,
                sessionDate = "2026-12-18",
                startedAt = 1_000L,
                updatedAt = 2_000L,
                completedAt = 2_000L,
                status = TasbihSessionStatus.COMPLETED.name
            )
        )
        sessionDao.insert(
            TasbihSessionEntity(
                id = "today_reset",
                tasbihId = "custom_1",
                tasbihNameSnapshot = "Evening Dhikr",
                arabicTextSnapshot = "لَا إِلَهَ إِلَّا اللَّهُ",
                selectedTarget = 33,
                currentCount = 11,
                sessionDate = "2026-12-19",
                startedAt = 3_000L,
                updatedAt = 3_200L,
                completedAt = null,
                status = TasbihSessionStatus.RESET.name
            )
        )
        sessionDao.insert(
            TasbihSessionEntity(
                id = "today_completed",
                tasbihId = "custom_1",
                tasbihNameSnapshot = "Evening Dhikr",
                arabicTextSnapshot = "لَا إِلَهَ إِلَّا اللَّهُ",
                selectedTarget = 33,
                currentCount = 20,
                sessionDate = "2026-12-19",
                startedAt = 4_000L,
                updatedAt = 4_500L,
                completedAt = 4_500L,
                status = TasbihSessionStatus.COMPLETED.name
            )
        )

        // Delete the custom Tasbih; ON DELETE SET NULL must keep all past sessions intact.
        tasbihDao.deleteCustomById("custom_1")

        val summaries = sessionDao.getDailySummariesSnapshot()
        assertEquals(2, summaries.size)
        assertEquals("2026-12-19", summaries[0].sessionDate)
        assertEquals(31L, summaries[0].totalCounts)
        assertEquals(2, summaries[0].sessionCount)

        assertEquals("2026-12-18", summaries[1].sessionDate)
        assertEquals(33L, summaries[1].totalCounts)
        assertEquals(1, summaries[1].sessionCount)

        val todaySummary = sessionDao.getTodaySummary("2026-12-19")
        assertEquals(31L, todaySummary.totalCounts)
        assertEquals(1, todaySummary.completedSessions)

        val allRows = sessionDao.observeAll().first()
        assertEquals(3, allRows.size)
        assertTrue(allRows.all { it.tasbihId == null })
        assertTrue(allRows.all { it.tasbihNameSnapshot == "Evening Dhikr" })
        assertTrue(allRows.all { it.arabicTextSnapshot == "لَا إِلَهَ إِلَّا اللَّهُ" })
    }
}
