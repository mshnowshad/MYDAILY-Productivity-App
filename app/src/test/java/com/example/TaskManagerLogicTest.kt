package com.example

import com.example.core.currency.AppCurrency
import com.example.core.data.export.CsvExporter
import com.example.core.data.export.DataExportManager
import com.example.core.data.export.JsonExporter
import com.example.core.data.importdata.CsvImporter
import com.example.core.data.importdata.DataImportManager
import com.example.core.data.importdata.JsonImporter
import com.example.core.data.repositories.TransactionDataSource
import com.example.core.data.validation.BackupFileFormat
import com.example.core.data.validation.BackupToolId
import com.example.core.data.validation.ImportConflictStrategy
import com.example.core.data.validation.ImportIssueReason
import com.example.screens.home.HomeViewModel
import com.example.screens.tools.MydailyToolId
import com.example.screens.tools.income_expense.TransactionType
import com.example.screens.tools.income_expense.TransactionUiItem
import com.example.screens.tools.task_manager.TaskDateBucket
import com.example.screens.tools.task_manager.TaskDateBucketer
import com.example.screens.tools.task_manager.TaskManagerViewModel
import com.example.screens.tools.task_manager.TaskPriority
import com.example.screens.tools.task_manager.TaskSectionFilter
import com.example.screens.tools.task_manager.TaskUiItem
import com.example.screens.tools.task_manager.data.TaskDao
import com.example.screens.tools.task_manager.data.TaskEntity
import com.example.screens.tools.task_manager.data.TaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

private class FakeTaskDao : TaskDao {
    private val backing = MutableStateFlow<List<TaskEntity>>(emptyList())

    override fun observeAll(): Flow<List<TaskEntity>> = backing

    override suspend fun getAllSnapshot(): List<TaskEntity> = backing.value

    override suspend fun getById(id: String): TaskEntity? = backing.value.firstOrNull { it.id == id }

    override suspend fun upsert(entity: TaskEntity) {
        backing.value = backing.value.filterNot { it.id == entity.id } + entity
    }

    override suspend fun update(entity: TaskEntity) {
        backing.value = backing.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun deleteById(id: String) {
        backing.value = backing.value.filterNot { it.id == id }
    }

    override suspend fun getAllIds(): List<String> = backing.value.map { it.id }

    override suspend fun upsertAll(entities: List<TaskEntity>) {
        val byId = backing.value.associateBy { it.id }.toMutableMap()
        entities.forEach { byId[it.id] = it }
        backing.value = byId.values.toList()
    }

    override suspend fun insertIgnoreDuplicates(entities: List<TaskEntity>) {
        val byId = backing.value.associateBy { it.id }.toMutableMap()
        entities.forEach { if (!byId.containsKey(it.id)) byId[it.id] = it }
        backing.value = byId.values.toList()
    }

    override suspend fun deleteAllCompleted() {
        backing.value = backing.value.filterNot { it.isCompleted }
    }
}

private class TestTransactionStore(
    initial: List<TransactionUiItem> = emptyList()
) : TransactionDataSource {
    private val items = MutableStateFlow(initial)
    override fun observeAll(): Flow<List<TransactionUiItem>> = items
    override suspend fun getAllSnapshot(): List<TransactionUiItem> = items.value
    override suspend fun getExistingIds(): Set<String> = items.value.map { it.id }.toSet()
    override suspend fun addTransaction(
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long,
        currency: AppCurrency
    ): TransactionUiItem = error("Unused in task backup test")
    override suspend fun updateTransaction(
        original: TransactionUiItem,
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long
    ): TransactionUiItem = error("Unused in task backup test")
    override suspend fun deleteTransaction(id: String) = Unit
    override suspend fun applyImport(
        toUpsert: List<TransactionUiItem>,
        toInsertIgnore: List<TransactionUiItem>
    ) {
        val byId = items.value.associateBy { it.id }.toMutableMap()
        toInsertIgnore.forEach { if (!byId.containsKey(it.id)) byId[it.id] = it }
        toUpsert.forEach { byId[it.id] = it }
        items.value = byId.values.toList()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TaskManagerLogicTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun localTime(
        year: Int,
        monthZeroBased: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int = 0,
        millis: Int = 0,
        timeZone: TimeZone
    ): Long {
        return Calendar.getInstance(timeZone).apply {
            clear()
            set(year, monthZeroBased, day, hour, minute, second)
            set(Calendar.MILLISECOND, millis)
        }.timeInMillis
    }

    @Test
    fun dateBucketer_classifiesBoundariesAccuratelyAcrossTimeZones() {
        listOf(TimeZone.getTimeZone("Asia/Dhaka"), TimeZone.getTimeZone("America/Los_Angeles")).forEach { tz ->
            val now = localTime(2026, Calendar.DECEMBER, 11, 23, 59, 59, 999, tz)
            val yesterday = localTime(2026, Calendar.DECEMBER, 10, 12, 0, timeZone = tz)
            val todayMorning = localTime(2026, Calendar.DECEMBER, 11, 0, 0, 0, 0, tz)
            val tomorrowMorning = localTime(2026, Calendar.DECEMBER, 12, 0, 0, 0, 0, tz)
            val plusTwoDays = localTime(2026, Calendar.DECEMBER, 13, 18, 30, timeZone = tz)
            val plusSevenDays = localTime(2026, Calendar.DECEMBER, 18, 22, 0, timeZone = tz)
            val plusEightDays = localTime(2026, Calendar.DECEMBER, 19, 0, 0, timeZone = tz)

            assertEquals(TaskDateBucket.OVERDUE, TaskDateBucketer.classifyBucket(yesterday, now, tz))
            assertEquals(TaskDateBucket.TODAY, TaskDateBucketer.classifyBucket(todayMorning, now, tz))
            assertEquals(TaskDateBucket.TOMORROW, TaskDateBucketer.classifyBucket(tomorrowMorning, now, tz))
            assertEquals(TaskDateBucket.NEXT_7_DAYS, TaskDateBucketer.classifyBucket(plusTwoDays, now, tz))
            assertEquals(TaskDateBucket.NEXT_7_DAYS, TaskDateBucketer.classifyBucket(plusSevenDays, now, tz))
            assertEquals(TaskDateBucket.LATER, TaskDateBucketer.classifyBucket(plusEightDays, now, tz))

            assertTrue(TaskDateBucketer.isWithinNext7Days(todayMorning, now, tz))
            assertTrue(TaskDateBucketer.isWithinNext7Days(tomorrowMorning, now, tz))
            assertTrue(TaskDateBucketer.isWithinNext7Days(plusSevenDays, now, tz))
            assertFalse(TaskDateBucketer.isWithinNext7Days(yesterday, now, tz))
            assertFalse(TaskDateBucketer.isWithinNext7Days(plusEightDays, now, tz))
        }
    }

    @Test
    fun datePickerUtcRoundTrip_preservesSelectedCalendarDayAcrossTimeZones() {
        listOf(TimeZone.getTimeZone("Asia/Dhaka"), TimeZone.getTimeZone("America/Los_Angeles")).forEach { tz ->
            val utcSelected = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(2026, Calendar.DECEMBER, 15, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val localDay = TaskDateBucketer.utcDatePickerMillisToLocalDayMillis(utcSelected, tz)
            val localCal = Calendar.getInstance(tz).apply { timeInMillis = localDay }

            assertEquals(2026, localCal.get(Calendar.YEAR))
            assertEquals(Calendar.DECEMBER, localCal.get(Calendar.MONTH))
            assertEquals(15, localCal.get(Calendar.DAY_OF_MONTH))
            assertEquals(0, localCal.get(Calendar.HOUR_OF_DAY))

            val roundTripUtc = TaskDateBucketer.localDayMillisToUtcDatePickerMillis(localDay, tz)
            assertEquals(utcSelected, roundTripUtc)
        }
    }

    @Test
    fun repository_validatesBlankTitleAndSupportsCrudCompletionAndReschedule() = runTest(testDispatcher) {
        var fakeClock = 1_765_430_000_000L
        val dao = FakeTaskDao()
        val repo = TaskRepository(dao = dao, clock = { fakeClock })

        assertNull(repo.createTask("   ", "ignored note", fakeClock, TaskPriority.HIGH))
        assertTrue(repo.getAllSnapshot().isEmpty())

        val created = repo.createTask(
            title = "  Pay Wi-Fi bill  ",
            note = "  Monthly fiber plan  ",
            dueDateMillis = fakeClock,
            priority = TaskPriority.HIGH
        )
        assertNotNull(created)
        requireNotNull(created)
        assertEquals("Pay Wi-Fi bill", created.title)
        assertEquals("Monthly fiber plan", created.note)
        assertEquals(TaskPriority.HIGH, created.priority)
        assertFalse(created.isCompleted)

        // Blank title rejected on update too
        assertNull(repo.updateTask(created.id, "  ", "note", fakeClock, null))
        assertEquals("Pay Wi-Fi bill", dao.getById(created.id)?.title)

        // Complete task
        fakeClock += 1_000L
        val completed = repo.setTaskCompleted(created.id, true)
        assertNotNull(completed)
        assertTrue(completed!!.isCompleted)
        assertEquals(fakeClock, completed.completedAtMillis)

        // Uncomplete task
        fakeClock += 1_000L
        val reopened = repo.setTaskCompleted(created.id, false)
        assertFalse(reopened!!.isCompleted)
        assertNull(reopened.completedAtMillis)

        // Reschedule task
        val nextDay = TaskDateBucketer.addDaysStartOfDay(fakeClock, 1)
        val rescheduled = repo.rescheduleTask(created.id, nextDay)
        assertEquals(TaskDateBucketer.startOfDayMillis(nextDay), rescheduled!!.dueDateMillis)

        // Complete and clear completed
        repo.setTaskCompleted(created.id, true)
        val second = repo.createTask("Read book", "", fakeClock, null)!!
        repo.clearCompletedTasks()

        val remaining = repo.getAllSnapshot()
        assertEquals(1, remaining.size)
        assertEquals(second.id, remaining.first().id)

        repo.deleteTask(second.id)
        assertTrue(repo.getAllSnapshot().isEmpty())
    }

    @Test
    fun viewModel_filtersBucketsSearchesReschedulesAndHandlesMidnightRollover() = runTest(testDispatcher) {
        val tz = TimeZone.getTimeZone("Asia/Dhaka")
        var currentNow = localTime(2026, Calendar.DECEMBER, 11, 10, 0, timeZone = tz)

        val dao = FakeTaskDao()
        val repo = TaskRepository(
            dao = dao,
            clock = { currentNow },
            timeZoneProvider = { tz }
        )
        val viewModel = TaskManagerViewModel(
            repository = repo,
            clock = { currentNow },
            timeZoneProvider = { tz }
        )

        val collectorJob = backgroundScope.launch {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        // Blank title sets error
        viewModel.addTask("   ", "", currentNow, null)
        advanceUntilIdle()
        assertEquals(R.string.tm_error_empty_title, viewModel.uiState.value.errorMessageRes)
        viewModel.consumeError()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.errorMessageRes)

        val overdueMillis = TaskDateBucketer.addDaysStartOfDay(currentNow, -1, tz)
        val todayMillis = TaskDateBucketer.startOfDayMillis(currentNow, tz)
        val tomorrowMillis = TaskDateBucketer.addDaysStartOfDay(currentNow, 1, tz)
        val day5Millis = TaskDateBucketer.addDaysStartOfDay(currentNow, 5, tz)
        val day10Millis = TaskDateBucketer.addDaysStartOfDay(currentNow, 10, tz)

        viewModel.addTask("Overdue report", "Urgent tax form", overdueMillis, TaskPriority.HIGH)
        viewModel.addTask("Today groceries", "", todayMillis, TaskPriority.MEDIUM)
        viewModel.addTask("Tomorrow dentist", "Bring card", tomorrowMillis, TaskPriority.LOW)
        viewModel.addTask("Weekend trip prep", "", day5Millis, null)
        viewModel.addTask("Next month plan", "", day10Millis, null)
        advanceUntilIdle()

        val initialState = viewModel.uiState.value
        assertEquals(1, initialState.counts.overdueCount)
        assertEquals(1, initialState.counts.todayCount)
        assertEquals(1, initialState.counts.tomorrowCount)
        assertEquals(3, initialState.counts.next7DaysTotalCount) // today + tomorrow + day5
        assertEquals(2, initialState.counts.activeTodayAndOverdueCount)

        // Filter Today includes Overdue & Today
        viewModel.setFilter(TaskSectionFilter.TODAY)
        advanceUntilIdle()
        assertEquals(
            listOf(TaskDateBucket.OVERDUE, TaskDateBucket.TODAY),
            viewModel.uiState.value.activeGroups.map { it.bucket }
        )

        // Filter Tomorrow
        viewModel.setFilter(TaskSectionFilter.TOMORROW)
        advanceUntilIdle()
        assertEquals(listOf(TaskDateBucket.TOMORROW), viewModel.uiState.value.activeGroups.map { it.bucket })
        assertEquals("Tomorrow dentist", viewModel.uiState.value.activeGroups.first().tasks.first().title)

        // Filter Next 7 Days
        viewModel.setFilter(TaskSectionFilter.NEXT_7_DAYS)
        advanceUntilIdle()
        assertEquals(
            listOf(TaskDateBucket.TODAY, TaskDateBucket.TOMORROW, TaskDateBucket.NEXT_7_DAYS),
            viewModel.uiState.value.activeGroups.map { it.bucket }
        )

        // Search matches note
        viewModel.setFilter(TaskSectionFilter.ALL)
        viewModel.setSearchQuery("tax form")
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.activeGroups.size)
        assertEquals("Overdue report", viewModel.uiState.value.activeGroups.first().tasks.first().title)
        viewModel.setSearchQuery("")
        advanceUntilIdle()

        // Reschedule Overdue report to Today
        val overdueItem = viewModel.uiState.value.activeGroups
            .first { it.bucket == TaskDateBucket.OVERDUE }
            .tasks
            .first()
        viewModel.rescheduleToToday(overdueItem.id)
        advanceUntilIdle()
        assertEquals(0, viewModel.uiState.value.counts.overdueCount)
        assertEquals(2, viewModel.uiState.value.counts.todayCount)

        // Complete one Today task -> moves to completedTasks
        val todayTask = viewModel.uiState.value.activeGroups
            .first { it.bucket == TaskDateBucket.TODAY }
            .tasks
            .first()
        viewModel.toggleCompleted(todayTask)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.counts.completedCount)
        assertEquals(1, viewModel.uiState.value.counts.todayCount)

        // Advance clock by 1 day (midnight rollover) and refreshDateBuckets()
        currentNow = localTime(2026, Calendar.DECEMBER, 12, 8, 0, timeZone = tz)
        viewModel.refreshDateBuckets()
        advanceUntilIdle()
        // Previous Today task becomes Overdue, previous Tomorrow dentist becomes Today
        assertEquals(1, viewModel.uiState.value.counts.overdueCount)
        assertEquals(1, viewModel.uiState.value.counts.todayCount)
        assertEquals(0, viewModel.uiState.value.counts.tomorrowCount)

        collectorJob.cancel()
    }

    @Test
    fun homeViewModel_reactivelyUpdatesTaskSummaryOnCreateCompleteEditRescheduleDelete() =
        runTest(testDispatcher) {
            val tz = TimeZone.getTimeZone("Asia/Dhaka")
            var currentNow = localTime(2026, Calendar.DECEMBER, 11, 10, 0, timeZone = tz)

            val dao = FakeTaskDao()
            val taskRepo = TaskRepository(
                dao = dao,
                clock = { currentNow },
                timeZoneProvider = { tz }
            )
            val homeVm = HomeViewModel(
                taskRepository = taskRepo,
                clock = { currentNow },
                timeZoneProvider = { tz }
            )
            val job = backgroundScope.launch { homeVm.uiState.collect {} }
            advanceUntilIdle()

            assertEquals(0, homeVm.uiState.value.tasksTodayCount)
            assertEquals(0, homeVm.uiState.value.tasksPendingCount)
            assertTrue(homeVm.uiState.value.pendingTaskTitles.isEmpty())

            val todayMillis = TaskDateBucketer.startOfDayMillis(currentNow, tz)
            val tomorrowMillis = TaskDateBucketer.addDaysStartOfDay(currentNow, 1, tz)
            val day3Millis = TaskDateBucketer.addDaysStartOfDay(currentNow, 3, tz)

            val t1 = taskRepo.createTask("Today Low", "", todayMillis, TaskPriority.LOW)!!
            val t2 = taskRepo.createTask("Today High", "", todayMillis, TaskPriority.HIGH)!!
            val t3 = taskRepo.createTask("Tomorrow Task", "", tomorrowMillis, TaskPriority.MEDIUM)!!
            val t4 = taskRepo.createTask("Later Task", "", day3Millis, null)!!
            advanceUntilIdle()

            assertEquals(2, homeVm.uiState.value.tasksTodayCount)
            assertEquals(4, homeVm.uiState.value.tasksPendingCount)
            assertEquals(
                listOf("Today High", "Today Low", "Tomorrow Task"),
                homeVm.uiState.value.pendingTaskTitles
            )

            // Complete a today task -> counts decrement and 4th pending task surfaces
            taskRepo.setTaskCompleted(t2.id, true)
            advanceUntilIdle()
            assertEquals(1, homeVm.uiState.value.tasksTodayCount)
            assertEquals(3, homeVm.uiState.value.tasksPendingCount)
            assertEquals(
                listOf("Today Low", "Tomorrow Task", "Later Task"),
                homeVm.uiState.value.pendingTaskTitles
            )

            // Edit task title & reschedule tomorrow -> today updates
            taskRepo.updateTask(t3.id, "Tomorrow Updated", "", tomorrowMillis, TaskPriority.HIGH)
            taskRepo.rescheduleTask(t4.id, todayMillis)
            advanceUntilIdle()
            assertEquals(2, homeVm.uiState.value.tasksTodayCount)
            assertTrue("Tomorrow Updated" in homeVm.uiState.value.pendingTaskTitles)

            // Delete remaining tasks -> empty state returns
            taskRepo.deleteTask(t1.id)
            taskRepo.deleteTask(t3.id)
            taskRepo.deleteTask(t4.id)
            advanceUntilIdle()
            assertEquals(0, homeVm.uiState.value.tasksTodayCount)
            assertEquals(0, homeVm.uiState.value.tasksPendingCount)
            assertTrue(homeVm.uiState.value.pendingTaskTitles.isEmpty())

            job.cancel()
        }

    @Test
    fun taskBackup_jsonAndCsvRoundtripConflictsValidationAndBackwardCompat() = runTest {
        val tz = TimeZone.getDefault()
        val todayMillis = TaskDateBucketer.startOfDayMillis(1_765_430_000_000L, tz)
        val tomorrowMillis = TaskDateBucketer.addDaysStartOfDay(todayMillis, 1, tz)

        val sourceTxStore = TestTransactionStore(
            listOf(
                TransactionUiItem(
                    id = "tx-1",
                    type = TransactionType.INCOME,
                    amountPaisa = 50_000L,
                    currency = AppCurrency.BDT,
                    categoryKey = "salary",
                    note = "Freelance",
                    transactionDateMillis = todayMillis
                )
            )
        )
        val sourceTaskDao = FakeTaskDao()
        val sourceTaskRepo = TaskRepository(dao = sourceTaskDao, clock = { 1_765_430_000_000L })
        val taskA = sourceTaskRepo.createTask("বিদ্যুৎ বিল দিন", "মাসিক বিল", todayMillis, TaskPriority.HIGH)!!
        val taskB = sourceTaskRepo.createTask("Call doctor", "", tomorrowMillis, TaskPriority.LOW)!!
        sourceTaskRepo.setTaskCompleted(taskB.id, true)

        val exportManager = DataExportManager(sourceTxStore, sourceTaskRepo)

        // 1. All-tools JSON export includes both INCOME_EXPENSE and TASK_MANAGER
        val fullJson = exportManager.buildExportPayload(
            format = BackupFileFormat.JSON,
            exportAllTools = true,
            selectedTool = BackupToolId.INCOME_EXPENSE
        )
        assertTrue(fullJson.contains("income_expense"))
        assertTrue(fullJson.contains("task_manager"))
        assertTrue(fullJson.contains("বিদ্যুৎ বিল দিন"))

        val targetTxStore = TestTransactionStore()
        val targetTaskRepo = TaskRepository(dao = FakeTaskDao(), clock = { 1_765_430_000_000L })
        val targetImport = DataImportManager(targetTxStore, targetTaskRepo)

        val fullReport = targetImport.inspectContent(fullJson, fileName = "full.json")
        assertTrue(fullReport.hasValidRecords)
        assertEquals(listOf(BackupToolId.INCOME_EXPENSE, BackupToolId.TASK_MANAGER), fullReport.detectedTools)
        assertEquals(1, fullReport.validTransactions.size)
        assertEquals(2, fullReport.validTasks.size)
        assertEquals(3, fullReport.totalValidRecordsCount)
        assertEquals(3, fullReport.newRecordsCount)
        assertEquals(0, fullReport.duplicateCount)

        val execFull = targetImport.executeImport(fullReport, ImportConflictStrategy.SKIP_DUPLICATES)
        assertEquals(3, execFull.insertedCount)
        assertEquals(1, targetTxStore.getAllSnapshot().size)
        assertEquals(2, targetTaskRepo.getAllSnapshot().size)
        val restoredB = targetTaskRepo.getAllSnapshot().first { it.id == taskB.id }
        assertTrue(restoredB.isCompleted)
        assertEquals(TaskPriority.LOW, restoredB.priority)

        // 2. Duplicate prevention & REPLACE_MATCHING
        val modifiedJson = JsonExporter.export(
            transactions = emptyList(),
            includedTools = listOf(BackupToolId.TASK_MANAGER),
            tasks = listOf(taskA.copy(title = "Updated Bill Title"))
        )
        val conflictReport = targetImport.inspectContent(modifiedJson, fileName = "tasks.json")
        assertEquals(0, conflictReport.newRecordsCount)
        assertEquals(1, conflictReport.duplicateCount)

        val skipExec = targetImport.executeImport(conflictReport, ImportConflictStrategy.SKIP_DUPLICATES)
        assertEquals(0, skipExec.insertedCount)
        assertEquals(1, skipExec.skippedCount)
        assertEquals("বিদ্যুৎ বিল দিন", targetTaskRepo.getAllSnapshot().first { it.id == taskA.id }.title)

        val replaceExec = targetImport.executeImport(conflictReport, ImportConflictStrategy.REPLACE_MATCHING)
        assertEquals(1, replaceExec.replacedCount)
        assertEquals("Updated Bill Title", targetTaskRepo.getAllSnapshot().first { it.id == taskA.id }.title)

        // 3. Task-only CSV export & import roundtrip + invalid row rejection
        val csvPayload = exportManager.buildExportPayload(
            format = BackupFileFormat.CSV,
            exportAllTools = false,
            selectedTool = BackupToolId.TASK_MANAGER
        )
        val csvTargetRepo = TaskRepository(dao = FakeTaskDao())
        val csvImport = DataImportManager(TestTransactionStore(), csvTargetRepo)
        val csvReport = csvImport.inspectContent(csvPayload, fileName = "tasks.csv")
        assertEquals(BackupFileFormat.CSV, csvReport.detectedFormat)
        assertEquals(listOf(BackupToolId.TASK_MANAGER), csvReport.detectedTools)
        assertEquals(2, csvReport.validTasks.size)
        csvImport.executeImport(csvReport, ImportConflictStrategy.SKIP_DUPLICATES)
        assertEquals(2, csvTargetRepo.getAllSnapshot().size)

        val invalidTaskCsv = """
            id,title,note,dueDateMillis,priority,isCompleted
            ,Missing Id,,$todayMillis,HIGH,false
            t-bad-title,   ,,$todayMillis,LOW,false
            t-bad-date,Valid Title,,not-a-date,LOW,false
            t-ok,Valid Task,Keep note,$todayMillis,MEDIUM,false
            t-ok,Dup Task,,$todayMillis,HIGH,false
        """.trimIndent()
        val mixedTaskReport = CsvImporter.parseAndValidate(invalidTaskCsv, emptySet(), emptySet())
        assertEquals(1, mixedTaskReport.validTasks.size)
        assertEquals(
            listOf(
                ImportIssueReason.MISSING_ID,
                ImportIssueReason.MISSING_TASK_TITLE,
                ImportIssueReason.INVALID_DATE,
                ImportIssueReason.DUPLICATE_IN_FILE
            ),
            mixedTaskReport.invalidRows.map { it.reason }
        )

        // 4. Backward compatibility: legacy v2 JSON without "tasks" key parses cleanly
        val legacyJson = """{"app":"MYDAILY","schemaVersion":2,"exportedAtMillis":1,"exportedAtIso":"2026-01-01T00:00:00Z","includedTools":["income_expense"],"incomeExpense":[]}"""
        val legacyReport = JsonImporter.parseAndValidate(legacyJson, emptySet(), emptySet())
        assertNull(legacyReport.fileFailureReason)
        assertTrue(legacyReport.validTasks.isEmpty())
    }

    @Test
    fun toolsImplementationFlags_distinguishActiveVsUpcomingTools() {
        assertTrue(MydailyToolId.INCOME_EXPENSE.isImplemented)
        assertTrue(MydailyToolId.TASK_MANAGER.isImplemented)
        assertFalse(MydailyToolId.HABIT_TRACKER.isImplemented)
        assertFalse(MydailyToolId.CLOCK_TIMER.isImplemented)
        assertFalse(MydailyToolId.SHORTS_BLOCKER.isImplemented)
        assertFalse(MydailyToolId.WATER_REMINDER.isImplemented)

        assertTrue(BackupToolId.INCOME_EXPENSE.isImplemented)
        assertTrue(BackupToolId.TASK_MANAGER.isImplemented)
        assertFalse(BackupToolId.HABIT_TRACKER.isImplemented)
    }
}
