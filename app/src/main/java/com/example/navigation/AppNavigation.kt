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
import com.example.screens.tools.MydailyToolId
import com.example.screens.tools.ToolsScreen
import com.example.screens.tools.components.PinToolsBottomSheet
import com.example.screens.tools.defaultPinnedTools
import com.example.screens.tools.income_expense.IncomeExpenseScreen
import com.example.screens.tools.income_expense.IncomeExpenseViewModel
import com.example.screens.tools.sampleToolCards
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
    val transactionRepository = remember(appContext) {
        TransactionRepository(AppDatabase.getInstance(appContext).transactionDao())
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
            initialWidgetConfigs = widgetConfigs
        )
    )
    val incomeExpenseViewModel: IncomeExpenseViewModel = viewModel(
        factory = IncomeExpenseViewModel.factory(transactionRepository)
    )
    val dataManagementViewModel: DataManagementViewModel = viewModel(
        factory = DataManagementViewModel.factory(transactionRepository)
    )

    var selectedTab by rememberSaveable { mutableStateOf(MydailyTab.HOME) }
    var isIncomeExpenseOpen by rememberSaveable { mutableStateOf(false) }
    var isPinSheetOpen by rememberSaveable { mutableStateOf(false) }

    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val incomeExpenseUiState by incomeExpenseViewModel.uiState.collectAsStateWithLifecycle()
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
            onAddTransaction = { type, amountPaisa, categoryKey, customName, note, dateMillis ->
                incomeExpenseViewModel.addTransaction(
                    type = type,
                    amountPaisa = amountPaisa,
                    categoryKey = categoryKey,
                    customCategoryName = customName,
                    note = note,
                    transactionDateMillis = dateMillis,
                    currency = selectedCurrency
                )
            },
            onUpdateTransaction = incomeExpenseViewModel::updateTransaction,
            onDeleteTransaction = incomeExpenseViewModel::deleteTransaction,
            onBackClick = { isIncomeExpenseOpen = false }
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
                            if (tool == MydailyToolId.INCOME_EXPENSE) {
                                isIncomeExpenseOpen = true
                            } else {
                                val title = context.getString(tool.titleRes)
                                showFeedback(
                                    context.getString(R.string.preview_click_feedback_format, title)
                                )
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
                        if (widgetId == DashboardWidgetId.MONEY) {
                            isIncomeExpenseOpen = true
                        } else {
                            val titleRes = when (widgetId) {
                                DashboardWidgetId.MONEY -> R.string.widget_money_title
                                DashboardWidgetId.HABITS -> R.string.widget_habits_title
                                DashboardWidgetId.CLOCK_TIMER -> R.string.widget_clock_title
                                DashboardWidgetId.WATER_REMINDER -> R.string.widget_water_title
                                DashboardWidgetId.SHORTS_BLOCKER -> R.string.widget_blocker_title
                            }
                            showFeedback(
                                context.getString(
                                    R.string.preview_click_feedback_format,
                                    context.getString(titleRes)
                                )
                            )
                        }
                    },
                    onQuickFocusClick = {
                        showFeedback(context.getString(R.string.preview_focus_shortcut_feedback))
                    },
                    modifier = Modifier.padding(innerPadding)
                )
            }

            MydailyTab.TOOLS -> {
                val toolCards = remember(homeUiState.currentBalanceFormatted) {
                    sampleToolCards().map { card ->
                        if (card.id == MydailyToolId.INCOME_EXPENSE) {
                            card.copy(statusText = homeUiState.currentBalanceFormatted)
                        } else {
                            card
                        }
                    }
                }
                ToolsScreen(
                    toolCards = toolCards,
                    onToolClick = { tool ->
                        if (tool == MydailyToolId.INCOME_EXPENSE) {
                            isIncomeExpenseOpen = true
                        } else {
                            val title = context.getString(tool.titleRes)
                            showFeedback(
                                context.getString(R.string.preview_click_feedback_format, title)
                            )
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
                } else if (pinnedTools.size < UserPreferencesRepository.MAX_PINNED_TOOLS) {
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
