package com.example.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.components.MydailyBottomBar
import com.example.components.MydailyTab
import com.example.components.PinnedToolShortcutsBar
import com.example.core.currency.AppCurrency
import com.example.core.data.database.AppDatabase
import com.example.core.data.preferences.UserPreferencesRepository
import com.example.core.data.repositories.TransactionRepository
import com.example.core.localization.AppLanguage
import com.example.screens.home.DashboardWidgetConfig
import com.example.screens.home.DashboardWidgetId
import com.example.screens.home.HomeScreen
import com.example.screens.home.HomeViewModel
import com.example.screens.home.defaultWidgetConfigs
import com.example.screens.settings.AppThemeMode
import com.example.screens.settings.DataManagementViewModel
import com.example.screens.settings.SettingsScreen
import androidx.compose.ui.res.stringResource
import com.example.screens.tools.MydailyToolId
import com.example.screens.tools.ToolBadgeTone
import com.example.screens.tools.ToolsScreen
import com.example.screens.tools.components.PinToolsBottomSheet
import com.example.screens.tools.defaultPinnedTools
import com.example.screens.tools.flip_clock.ui.FlipClockScreen
import com.example.screens.tools.income_expense.IncomeExpenseScreen
import com.example.screens.tools.income_expense.IncomeExpenseViewModel
import com.example.screens.tools.sampleToolCards
import com.example.screens.tools.task_manager.TaskManagerScreen
import com.example.screens.tools.task_manager.TaskManagerViewModel
import com.example.screens.tools.task_manager.data.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@Composable
fun AppNavigation(
    themeMode: AppThemeMode,
    selectedLanguage: AppLanguage,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    selectedCurrency: AppCurrency = AppCurrency.BDT,
    onSelectCurrency: (AppCurrency) -> Unit = {},
    pinnedTools: List<MydailyToolId> = defaultPinnedTools(),
    onSelectPinnedTools: (List<MydailyToolId>) -> Unit = {},
    widgetConfigs: List<DashboardWidgetConfig> = defaultWidgetConfigs(),
    preferencesRepository: UserPreferencesRepository? = null
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val database = remember(appContext) {
        AppDatabase.getInstance(appContext)
    }
    val transactionRepository = remember(database) {
        TransactionRepository.fromDatabase(database)
    }
    val taskRepository = remember(database) {
        TaskRepository.fromDatabase(database)
    }
    val effectivePreferencesRepository = remember(appContext, preferencesRepository) {
        preferencesRepository ?: UserPreferencesRepository(appContext)
    }
    val currencyFlow = remember { MutableStateFlow(selectedCurrency) }
    LaunchedEffect(selectedCurrency) {
        currencyFlow.value = selectedCurrency
    }

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.factory(
            transactionRepository = transactionRepository,
            currencyFlow = currencyFlow,
            preferencesRepository = effectivePreferencesRepository,
            initialWidgetConfigs = widgetConfigs,
            taskRepository = taskRepository
        )
    )
    val incomeExpenseViewModel: IncomeExpenseViewModel = viewModel(
        factory = IncomeExpenseViewModel.factory(transactionRepository)
    )
    val taskManagerViewModel: TaskManagerViewModel = viewModel(
        factory = TaskManagerViewModel.factory(taskRepository)
    )
    val dataManagementViewModel: DataManagementViewModel = viewModel(
        factory = DataManagementViewModel.factory(
            repository = transactionRepository,
            taskRepository = taskRepository,
            database = database
        )
    )

    var selectedTab by rememberSaveable { mutableStateOf(MydailyTab.HOME) }
    var isIncomeExpenseOpen by rememberSaveable { mutableStateOf(false) }
    var isTaskManagerOpen by rememberSaveable { mutableStateOf(false) }
    var isFlipClockOpen by rememberSaveable { mutableStateOf(false) }
    var isPinSheetOpen by rememberSaveable { mutableStateOf(false) }

    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val incomeExpenseUiState by incomeExpenseViewModel.uiState.collectAsStateWithLifecycle()
    val taskManagerUiState by taskManagerViewModel.uiState.collectAsStateWithLifecycle()
    val dataManagementUiState by dataManagementViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showFeedback(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    if (isIncomeExpenseOpen) {
        BackHandler {
            isIncomeExpenseOpen = false
        }
        IncomeExpenseScreen(
            uiState = incomeExpenseUiState,
            onSearchQueryChange = incomeExpenseViewModel::setSearchQuery,
            onSelectHistoryFilter = incomeExpenseViewModel::setHistoryFilter,
            onSelectDateFilter = incomeExpenseViewModel::setDateFilter,
            onSelectCustomDateRange = incomeExpenseViewModel::setCustomDateRange,
            onSelectCategoryFilter = incomeExpenseViewModel::setCategoryFilter,
            onAddTransaction = { type, amountPaisa, categoryKey, customName, note, dateMillis, accountId, personId, personName ->
                incomeExpenseViewModel.addTransaction(
                    type = type,
                    amountPaisa = amountPaisa,
                    categoryKey = categoryKey,
                    customCategoryName = customName,
                    note = note,
                    transactionDateMillis = dateMillis,
                    currency = selectedCurrency,
                    accountId = accountId,
                    personId = personId,
                    personName = personName
                )
            },
            onUpdateTransaction = incomeExpenseViewModel::updateTransaction,
            onDeleteTransaction = incomeExpenseViewModel::deleteTransaction,
            onBackClick = { isIncomeExpenseOpen = false },
            onRecordSettlement = { dueId, settlementType, amountPaisa, accountId, dateMillis, note ->
                incomeExpenseViewModel.recordSettlement(
                    dueRecordId = dueId,
                    settlementType = settlementType,
                    amountPaisa = amountPaisa,
                    accountId = accountId,
                    settlementDateMillis = dateMillis,
                    note = note,
                    currency = selectedCurrency
                )
            },
            onEditSettlement = incomeExpenseViewModel::editSettlement,
            onDeleteSettlement = incomeExpenseViewModel::deleteSettlement,
            onAddCategory = incomeExpenseViewModel::addCustomCategory,
            onUpdateCategory = incomeExpenseViewModel::updateCustomCategory,
            onToggleCategoryArchive = incomeExpenseViewModel::setCategoryArchived,
            onDeleteOrReassignCategory = incomeExpenseViewModel::deleteOrReassignCategory,
            getCategoryUsageCount = incomeExpenseViewModel::getCategoryUsageCount,
            onConsumeFeedback = incomeExpenseViewModel::consumeFeedback,
            onAddBorrowWithExpenseOption = { amountPaisa, note, dateMillis, accountId, personId, personName, addToExpense ->
                incomeExpenseViewModel.addTransaction(
                    type = com.example.screens.tools.income_expense.TransactionType.BORROW,
                    amountPaisa = amountPaisa,
                    categoryKey = "",
                    customCategoryName = null,
                    note = note,
                    transactionDateMillis = dateMillis,
                    currency = selectedCurrency,
                    accountId = accountId,
                    personId = personId,
                    personName = personName,
                    addToExpense = addToExpense
                )
            },
            onUpdateBorrowWithExpenseOption = { original, amountPaisa, note, dateMillis, accountId, personId, personName, addToExpense ->
                incomeExpenseViewModel.updateTransaction(
                    original = original,
                    type = com.example.screens.tools.income_expense.TransactionType.BORROW,
                    amountPaisa = amountPaisa,
                    categoryKey = "",
                    customCategoryName = null,
                    note = note,
                    transactionDateMillis = dateMillis,
                    accountId = accountId,
                    personId = personId,
                    personName = personName,
                    addToExpense = addToExpense
                )
            }
        )
        return
    }

    if (isTaskManagerOpen) {
        BackHandler {
            isTaskManagerOpen = false
        }
        TaskManagerScreen(
            uiState = taskManagerUiState,
            onSelectFilter = taskManagerViewModel::setFilter,
            onSearchQueryChange = taskManagerViewModel::setSearchQuery,
            onToggleShowCompletedInAll = taskManagerViewModel::toggleShowCompletedInAll,
            onRefreshBuckets = taskManagerViewModel::refreshDateBuckets,
            onAddTask = taskManagerViewModel::addTask,
            onUpdateTask = taskManagerViewModel::updateTask,
            onToggleCompleted = taskManagerViewModel::toggleCompleted,
            onRescheduleToday = taskManagerViewModel::rescheduleToToday,
            onRescheduleTomorrow = taskManagerViewModel::rescheduleToTomorrow,
            onDeleteTask = taskManagerViewModel::deleteTask,
            onClearCompletedTasks = taskManagerViewModel::clearCompletedTasks,
            onConsumeError = taskManagerViewModel::consumeError,
            onBackClick = { isTaskManagerOpen = false }
        )
        return
    }

    if (isFlipClockOpen) {
        FlipClockScreen(
            onExit = { isFlipClockOpen = false }
        )
        return
    }

    if (selectedTab != MydailyTab.HOME) {
        BackHandler {
            selectedTab = MydailyTab.HOME
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            Column {
                if (selectedTab == MydailyTab.HOME || selectedTab == MydailyTab.TOOLS) {
                    PinnedToolShortcutsBar(
                        pinnedTools = pinnedTools,
                        onToolClick = { tool ->
                            when (tool) {
                                MydailyToolId.INCOME_EXPENSE -> isIncomeExpenseOpen = true
                                MydailyToolId.TASK_MANAGER -> isTaskManagerOpen = true
                                MydailyToolId.CLOCK_TIMER -> isFlipClockOpen = true
                                else -> Unit
                            }
                        },
                        onEditPinsClick = { isPinSheetOpen = true }
                    )
                }
                MydailyBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it }
                )
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            MydailyTab.HOME -> {
                HomeScreen(
                    uiState = homeUiState,
                    onToggleHabit = homeViewModel::toggleHabitCompletion,
                    onToggleBlockerMaster = homeViewModel::toggleBlockerMaster,
                    onOpenCustomize = homeViewModel::openCustomizeSheet,
                    onDismissCustomize = homeViewModel::dismissCustomizeSheet,
                    onToggleWidgetVisibility = homeViewModel::toggleWidgetVisibility,
                    onMoveWidgetUp = homeViewModel::moveWidgetUp,
                    onMoveWidgetDown = homeViewModel::moveWidgetDown,
                    onResetWidgetDefaults = homeViewModel::resetWidgetDefaults,
                    onWidgetNavigate = { widgetId ->
                        when (widgetId) {
                            DashboardWidgetId.MONEY -> isIncomeExpenseOpen = true
                            DashboardWidgetId.TASKS -> isTaskManagerOpen = true
                            DashboardWidgetId.CLOCK_TIMER -> isFlipClockOpen = true
                            else -> Unit
                        }
                    },
                    onQuickFocusClick = {},
                    onRefreshTaskSummary = homeViewModel::refreshTaskSummary,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            MydailyTab.TOOLS -> {
                val activeTaskCount = taskManagerUiState.counts.activeTodayAndOverdueCount
                val taskBadgeText = if (activeTaskCount > 0) {
                    stringResource(R.string.tm_tool_badge_today_format, activeTaskCount)
                } else {
                    stringResource(R.string.tm_tool_badge_clear)
                }
                val taskBadgeTone = if (activeTaskCount > 0) {
                    ToolBadgeTone.PRIMARY
                } else {
                    ToolBadgeTone.SUCCESS
                }
                val flipClockBadgeText = stringResource(R.string.fc_tool_badge_active)
                val toolCards = remember(
                    homeUiState.currentBalanceFormatted,
                    taskBadgeText,
                    taskBadgeTone,
                    flipClockBadgeText
                ) {
                    sampleToolCards().map { card ->
                        when (card.id) {
                            MydailyToolId.INCOME_EXPENSE -> card.copy(
                                statusText = homeUiState.currentBalanceFormatted
                            )
                            MydailyToolId.TASK_MANAGER -> card.copy(
                                statusText = taskBadgeText,
                                badgeTone = taskBadgeTone
                            )
                            MydailyToolId.CLOCK_TIMER -> card.copy(
                                statusText = flipClockBadgeText,
                                badgeTone = ToolBadgeTone.PRIMARY
                            )
                            else -> card
                        }
                    }
                }
                ToolsScreen(
                    toolCards = toolCards,
                    onToolClick = { tool ->
                        when (tool) {
                            MydailyToolId.INCOME_EXPENSE -> isIncomeExpenseOpen = true
                            MydailyToolId.TASK_MANAGER -> isTaskManagerOpen = true
                            MydailyToolId.CLOCK_TIMER -> isFlipClockOpen = true
                            else -> Unit
                        }
                    },
                    onOpenPinSheet = { isPinSheetOpen = true },
                    modifier = Modifier.padding(innerPadding)
                )
            }

            MydailyTab.SETTINGS -> {
                SettingsScreen(
                    themeMode = themeMode,
                    selectedLanguage = selectedLanguage,
                    pinnedTools = pinnedTools,
                    onSelectThemeMode = onSelectThemeMode,
                    onSelectLanguage = onSelectLanguage,
                    onOpenCustomizeDashboard = {
                        selectedTab = MydailyTab.HOME
                        homeViewModel.openCustomizeSheet()
                    },
                    onOpenPinTools = { isPinSheetOpen = true },
                    onSettingItemClick = { title ->
                        showFeedback(
                            context.getString(R.string.preview_setting_feedback_format, title)
                        )
                    },
                    selectedCurrency = selectedCurrency,
                    onSelectCurrency = onSelectCurrency,
                    dataManagementState = dataManagementUiState,
                    onPrepareExport = dataManagementViewModel::setPendingExport,
                    onExportUriSelected = { uri ->
                        dataManagementViewModel.exportToUri(context, uri)
                    },
                    onImportUriSelected = { uri ->
                        dataManagementViewModel.inspectImportUri(context, uri)
                    },
                    onSelectConflictStrategy = dataManagementViewModel::selectConflictStrategy,
                    onConfirmImport = {
                        dataManagementViewModel.requestConfirmImport(context)
                    },
                    onCancelOverwrite = dataManagementViewModel::cancelOverwriteConfirmation,
                    onClearImportPreview = dataManagementViewModel::clearImportPreview,
                    onConsumeDataFeedback = dataManagementViewModel::consumeFeedback,
                    onShowDataFeedback = ::showFeedback,
                    resolveImportIssueLabel = { reason ->
                        dataManagementViewModel.resolveIssueLabel(context, reason)
                    },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }

    if (isPinSheetOpen) {
        PinToolsBottomSheet(
            pinnedTools = pinnedTools,
            onTogglePin = { tool ->
                val updated = if (tool in pinnedTools) {
                    pinnedTools - tool
                } else if (tool.isImplemented && pinnedTools.size < UserPreferencesRepository.MAX_PINNED_TOOLS) {
                    pinnedTools + tool
                } else {
                    pinnedTools
                }
                if (updated != pinnedTools) {
                    onSelectPinnedTools(updated)
                }
            },
            onClearAll = {
                if (pinnedTools.isNotEmpty()) {
                    onSelectPinnedTools(emptyList())
                }
            },
            onDismiss = { isPinSheetOpen = false }
        )
    }
}
