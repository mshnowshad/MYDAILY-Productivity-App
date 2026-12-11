package com.example

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.core.currency.AppCurrency
import com.example.core.data.preferences.UserPreferencesRepository
import com.example.core.localization.AppLanguage
import com.example.screens.home.DashboardWidgetConfig
import com.example.screens.home.DashboardWidgetId
import com.example.screens.home.HomeViewModel
import com.example.screens.home.defaultWidgetConfigs
import com.example.screens.settings.AppThemeMode
import com.example.screens.tools.MydailyToolId
import com.example.screens.tools.defaultPinnedTools
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardAndPinPersistenceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createDataStoreScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + testDispatcher)

    private fun createRepo(prefsFile: File, scope: CoroutineScope): UserPreferencesRepository {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { prefsFile }
        )
        return UserPreferencesRepository(dataStore)
    }

    @Test
    fun pinnedTools_persistOrderUnpinAndEmptyStateAcrossRestarts() = runTest(testDispatcher) {
        val prefsFile = File(tempFolder.root, "pins_restart.preferences_pb")

        // Session 1: fresh install defaults -> pin 2 custom tools in specific order
        val scope1 = createDataStoreScope()
        val repo1 = createRepo(prefsFile, scope1)
        val initial = repo1.preferencesFlow.first()
        assertTrue(initial.isLoaded)
        assertEquals(defaultPinnedTools(), initial.pinnedTools)

        val customPins = listOf(MydailyToolId.WATER_REMINDER, MydailyToolId.HABIT_TRACKER)
        repo1.setPinnedTools(customPins)
        advanceUntilIdle()
        scope1.coroutineContext[Job]?.cancelAndJoin()

        // Session 2 (simulated restart): order and IDs are restored -> unpin one tool
        val scope2 = createDataStoreScope()
        val repo2 = createRepo(prefsFile, scope2)
        val afterFirstRestart = repo2.preferencesFlow.first()
        assertEquals(customPins, afterFirstRestart.pinnedTools)

        repo2.setPinnedTools(listOf(MydailyToolId.HABIT_TRACKER))
        advanceUntilIdle()
        scope2.coroutineContext[Job]?.cancelAndJoin()

        // Session 3 (simulated restart): 1 pinned tool persists -> unpin all tools
        val scope3 = createDataStoreScope()
        val repo3 = createRepo(prefsFile, scope3)
        val afterSecondRestart = repo3.preferencesFlow.first()
        assertEquals(listOf(MydailyToolId.HABIT_TRACKER), afterSecondRestart.pinnedTools)

        repo3.setPinnedTools(emptyList())
        advanceUntilIdle()
        scope3.coroutineContext[Job]?.cancelAndJoin()

        // Session 4 (simulated restart): 0 pinned tools stays empty and does NOT revert to defaults
        val scope4 = createDataStoreScope()
        val repo4 = createRepo(prefsFile, scope4)
        val afterClearRestart = repo4.preferencesFlow.first()
        assertTrue(afterClearRestart.pinnedTools.isEmpty())
        scope4.coroutineContext[Job]?.cancelAndJoin()
    }

    @Test
    fun homeWidgetConfigs_persistOrderVisibilityAndResetAcrossRestartsAndViewModel() =
        runTest(testDispatcher) {
            val prefsFile = File(tempFolder.root, "widgets_restart.preferences_pb")

            // Session 1: customize widgets through HomeViewModel
            val scope1 = createDataStoreScope()
            val repo1 = createRepo(prefsFile, scope1)
            val initialPrefs = repo1.preferencesFlow.first()
            val vm1 = HomeViewModel(
                preferencesRepository = repo1,
                initialWidgetConfigs = initialPrefs.widgetConfigs
            )
            advanceUntilIdle()

            // Move WATER_REMINDER up twice (above CLOCK_TIMER and HABITS) and hide SHORTS_BLOCKER + MONEY
            vm1.moveWidgetUp(DashboardWidgetId.WATER_REMINDER)
            vm1.moveWidgetUp(DashboardWidgetId.WATER_REMINDER)
            vm1.toggleWidgetVisibility(DashboardWidgetId.SHORTS_BLOCKER)
            vm1.toggleWidgetVisibility(DashboardWidgetId.MONEY)
            advanceUntilIdle()

            val editedConfigs = vm1.uiState.value.widgetConfigs
            assertEquals(
                listOf(
                    DashboardWidgetConfig(DashboardWidgetId.MONEY, isVisible = false),
                    DashboardWidgetConfig(DashboardWidgetId.TASKS, isVisible = true),
                    DashboardWidgetConfig(DashboardWidgetId.WATER_REMINDER, isVisible = true),
                    DashboardWidgetConfig(DashboardWidgetId.HABITS, isVisible = true),
                    DashboardWidgetConfig(DashboardWidgetId.CLOCK_TIMER, isVisible = true),
                    DashboardWidgetConfig(DashboardWidgetId.SHORTS_BLOCKER, isVisible = false)
                ),
                editedConfigs
            )
            scope1.coroutineContext[Job]?.cancelAndJoin()

            // Session 2 (simulated restart): create brand new DataStore & HomeViewModel and verify saved order & visibility
            val scope2 = createDataStoreScope()
            val repo2 = createRepo(prefsFile, scope2)
            val restoredPrefs = repo2.preferencesFlow.first()
            assertEquals(editedConfigs, restoredPrefs.widgetConfigs)

            // Even if HomeViewModel starts before reading initialWidgetConfigs explicitly, DataStore flow restores it without overwriting
            val vm2 = HomeViewModel(preferencesRepository = repo2)
            advanceUntilIdle()
            assertEquals(editedConfigs, vm2.uiState.value.widgetConfigs)

            // Explicit reset restores defaults and persists across next restart
            vm2.resetWidgetDefaults()
            advanceUntilIdle()
            assertEquals(defaultWidgetConfigs(), vm2.uiState.value.widgetConfigs)
            scope2.coroutineContext[Job]?.cancelAndJoin()

            val scope3 = createDataStoreScope()
            val repo3 = createRepo(prefsFile, scope3)
            val afterResetRestart = repo3.preferencesFlow.first()
            assertEquals(defaultWidgetConfigs(), afterResetRestart.widgetConfigs)
            scope3.coroutineContext[Job]?.cancelAndJoin()
        }

    @Test
    fun updatingOnePreference_doesNotResetOtherSavedPreferences() = runTest(testDispatcher) {
        val prefsFile = File(tempFolder.root, "independent_prefs.preferences_pb")

        val scope1 = createDataStoreScope()
        val repo1 = createRepo(prefsFile, scope1)
        repo1.setLanguage(AppLanguage.BANGLA)
        repo1.setThemeMode(AppThemeMode.DARK)
        repo1.setCurrency(AppCurrency.USD)
        repo1.setPinnedTools(listOf(MydailyToolId.SHORTS_BLOCKER))
        val customWidgets = listOf(
            DashboardWidgetConfig(DashboardWidgetId.HABITS, isVisible = true),
            DashboardWidgetConfig(DashboardWidgetId.MONEY, isVisible = false),
            DashboardWidgetConfig(DashboardWidgetId.TASKS, isVisible = true),
            DashboardWidgetConfig(DashboardWidgetId.CLOCK_TIMER, isVisible = true),
            DashboardWidgetConfig(DashboardWidgetId.WATER_REMINDER, isVisible = false),
            DashboardWidgetConfig(DashboardWidgetId.SHORTS_BLOCKER, isVisible = true)
        )
        repo1.setWidgetConfigs(customWidgets)
        advanceUntilIdle()

        // Change only pinnedTools later
        repo1.setPinnedTools(listOf(MydailyToolId.CLOCK_TIMER, MydailyToolId.INCOME_EXPENSE))
        advanceUntilIdle()
        scope1.coroutineContext[Job]?.cancelAndJoin()

        // Reload and verify ALL other preferences remain intact
        val scope2 = createDataStoreScope()
        val repo2 = createRepo(prefsFile, scope2)
        val restored = repo2.preferencesFlow.first()
        assertEquals(AppLanguage.BANGLA, restored.language)
        assertEquals(AppThemeMode.DARK, restored.themeMode)
        assertEquals(AppCurrency.USD, restored.currency)
        assertEquals(listOf(MydailyToolId.CLOCK_TIMER, MydailyToolId.INCOME_EXPENSE), restored.pinnedTools)
        assertEquals(customWidgets, restored.widgetConfigs)
        scope2.coroutineContext[Job]?.cancelAndJoin()
    }

    @Test
    fun corruptedOrPartialSavedValues_recoverSafelyWithoutCrashing() = runTest(testDispatcher) {
        // Test pure decoding safeguards
        assertEquals(
            defaultPinnedTools(),
            UserPreferencesRepository.decodePinnedTools(hasSavedKey = false, rawValue = null)
        )
        assertEquals(
            emptyList<MydailyToolId>(),
            UserPreferencesRepository.decodePinnedTools(hasSavedKey = true, rawValue = "")
        )
        assertEquals(
            defaultPinnedTools(),
            UserPreferencesRepository.decodePinnedTools(hasSavedKey = true, rawValue = "UNKNOWN_TOOL,INVALID")
        )
        assertEquals(
            listOf(MydailyToolId.SHORTS_BLOCKER, MydailyToolId.WATER_REMINDER),
            UserPreferencesRepository.decodePinnedTools(
                hasSavedKey = true,
                rawValue = "BAD,SHORTS_BLOCKER,SHORTS_BLOCKER,WATER_REMINDER,INCOME_EXPENSE"
            )
        )

        // Partial widget config preserves order/visibility of valid items and appends missing ones
        val partialWidgets = UserPreferencesRepository.decodeWidgetConfigs(
            "INVALID:0,CLOCK_TIMER:0,HABITS:1,CLOCK_TIMER:1"
        )
        assertEquals(6, partialWidgets.size)
        assertEquals(DashboardWidgetId.CLOCK_TIMER, partialWidgets[0].id)
        assertFalse(partialWidgets[0].isVisible)
        assertEquals(DashboardWidgetId.HABITS, partialWidgets[1].id)
        assertTrue(partialWidgets[1].isVisible)
        assertTrue(partialWidgets.any { it.id == DashboardWidgetId.MONEY && it.isVisible })

        // Completely corrupted widget config falls back cleanly to defaults
        assertEquals(
            defaultWidgetConfigs(),
            UserPreferencesRepository.decodeWidgetConfigs("FOO:9,BAR:bad")
        )

        // Verify real DataStore tolerates corrupt raw key strings on disk
        val prefsFile = File(tempFolder.root, "corrupt_recovery.preferences_pb")
        val scope = createDataStoreScope()
        val dataStore = PreferenceDataStoreFactory.create(scope = scope, produceFile = { prefsFile })
        dataStore.edit { prefs ->
            prefs[stringPreferencesKey("pinned_tool_ids")] = "CORRUPT_ID"
            prefs[stringPreferencesKey("home_widget_configs")] = "NOT_A_WIDGET:0"
        }
        val repo = UserPreferencesRepository(dataStore)
        val recovered = repo.preferencesFlow.first()
        assertEquals(defaultPinnedTools(), recovered.pinnedTools)
        assertEquals(defaultWidgetConfigs(), recovered.widgetConfigs)
        scope.coroutineContext[Job]?.cancelAndJoin()
    }
}
