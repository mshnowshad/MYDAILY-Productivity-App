package com.example.screens.tools.income_expense

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.currency.AppCurrency
import com.example.core.currency.CurrencyFormatter
import com.example.core.currency.LocalAppCurrency
import com.example.core.data.database.DatabaseMigrations
import com.example.core.data.repositories.TransactionRepository
import com.example.core.localization.LocalAppLanguage
import com.example.screens.tools.income_expense.components.CategoryManagerSheet
import com.example.screens.tools.income_expense.components.CustomDateRangeDialog
import com.example.screens.tools.income_expense.components.SettlementFormDialog
import com.example.screens.tools.income_expense.components.SettlementHistorySheet
import com.example.screens.tools.income_expense.components.TransactionDeleteDialog
import com.example.screens.tools.income_expense.components.TransactionFormSheet
import com.example.screens.tools.income_expense.components.TransactionListItem
import com.example.screens.tools.income_expense.components.TransactionSummaryCard
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun IncomeExpenseScreen(
    uiState: IncomeExpenseUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectHistoryFilter: (TransactionHistoryFilter) -> Unit,
    onSelectDateFilter: (DateFilterOption) -> Unit,
    onSelectCustomDateRange: (Long, Long) -> Unit,
    onSelectCategoryFilter: (String?) -> Unit,
    onAddTransaction: (
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long,
        accountId: String,
        personId: String?,
        personName: String?
    ) -> Unit,
    onUpdateTransaction: (
        original: TransactionUiItem,
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long,
        accountId: String,
        personId: String?,
        personName: String?
    ) -> Unit,
    onDeleteTransaction: (TransactionUiItem) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    onRecordSettlement: (
        dueRecordId: String,
        settlementType: TransactionType,
        amountPaisa: Long,
        accountId: String,
        settlementDateMillis: Long,
        note: String
    ) -> Unit = { _, _, _, _, _, _ -> },
    onEditSettlement: (
        settlementId: String,
        amountPaisa: Long,
        accountId: String,
        settlementDateMillis: Long,
        note: String
    ) -> Unit = { _, _, _, _, _ -> },
    onDeleteSettlement: (String) -> Unit = {},
    onAddCategory: (String, TransactionType, String) -> Unit = { _, _, _ -> },
    onUpdateCategory: (String, String, String) -> Unit = { _, _, _ -> },
    onToggleCategoryArchive: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteOrReassignCategory: (String, String?) -> Unit = { _, _ -> },
    getCategoryUsageCount: suspend (String) -> Int = { 0 },
    onConsumeFeedback: () -> Unit = {},
    onAddBorrowWithExpenseOption: ((
        amountPaisa: Long,
        note: String,
        transactionDateMillis: Long,
        accountId: String,
        personId: String?,
        personName: String?,
        addToExpense: Boolean
    ) -> Unit)? = null,
    onUpdateBorrowWithExpenseOption: ((
        original: TransactionUiItem,
        amountPaisa: Long,
        note: String,
        transactionDateMillis: Long,
        accountId: String,
        personId: String?,
        personName: String?,
        addToExpense: Boolean
    ) -> Unit)? = null
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val currency = LocalAppCurrency.current
    val semantic = MydailyTheme.semanticColors
    val snackbarHostState = remember { SnackbarHostState() }

    var isFormOpen by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<TransactionUiItem?>(null) }
    var deletingItem by remember { mutableStateOf<TransactionUiItem?>(null) }
    var showCustomRangeDialog by remember { mutableStateOf(false) }
    var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var isFiltersExpanded by rememberSaveable { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    var categoryManagerInitialType by remember { mutableStateOf<TransactionType?>(null) }
    var activeSettlementDueTx by remember { mutableStateOf<TransactionUiItem?>(null) }
    var activeHistoryDueTx by remember { mutableStateOf<TransactionUiItem?>(null) }
    var editingSettlement by remember { mutableStateOf<SettlementUiItem?>(null) }

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(uiState.feedbackError) {
        val err = uiState.feedbackError ?: return@LaunchedEffect
        val message = resolveFinancialErrorMessage(context, err, currency)
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(message)
        onConsumeFeedback()
    }

    val payablesById = remember(uiState.payables) {
        uiState.payables.associateBy { it.id }
    }
    val receivablesById = remember(uiState.receivables) {
        uiState.receivables.associateBy { it.id }
    }
    val personsById = remember(uiState.persons) {
        uiState.persons.associateBy { it.id }
    }

    val dateAndCategoryFiltered = remember(uiState, language, context) {
        TransactionFilterEngine.filter(
            uiState = uiState,
            applyHistoryType = false,
            categoryLabelResolver = { it.resolveCategoryLabel(context, uiState.categories, uiState.persons) },
            personNameResolver = { it.personId?.let { pid -> personsById[pid]?.resolveName(context) }.orEmpty() }
        )
    }
    val visibleTransactions = remember(uiState, language, context) {
        TransactionFilterEngine.filter(
            uiState = uiState,
            applyHistoryType = true,
            categoryLabelResolver = { it.resolveCategoryLabel(context, uiState.categories, uiState.persons) },
            personNameResolver = { it.personId?.let { pid -> personsById[pid]?.resolveName(context) }.orEmpty() }
        )
    }

    val isUnfiltered = uiState.selectedDateFilter == DateFilterOption.ALL &&
        uiState.selectedCategoryFilter == null &&
        uiState.searchQuery.isBlank()

    val summary = remember(dateAndCategoryFiltered, uiState.accounts, uiState.receivables, uiState.payables, isUnfiltered) {
        if (isUnfiltered) {
            TransactionFilterEngine.calculateSummary(
                transactions = uiState.transactions,
                accounts = uiState.accounts,
                receivables = uiState.receivables,
                payables = uiState.payables
            )
        } else {
            val filteredIds = dateAndCategoryFiltered.mapTo(HashSet()) { it.id }
            TransactionFilterEngine.calculateSummary(
                transactions = dateAndCategoryFiltered,
                accounts = uiState.accounts,
                receivables = uiState.receivables.filter { it.originTransactionId in filteredIds },
                payables = uiState.payables.filter { it.originTransactionId in filteredIds }
            )
        }
    }

    val availableCategoryFilters = remember(uiState.transactions, uiState.selectedHistoryFilter) {
        uiState.transactions
            .filter { item ->
                item.type.requiresCategory && item.categoryKey.isNotBlank() &&
                    when (uiState.selectedHistoryFilter) {
                        TransactionHistoryFilter.ALL -> true
                        TransactionHistoryFilter.INCOME -> item.type == TransactionType.INCOME
                        TransactionHistoryFilter.EXPENSE -> item.type == TransactionType.EXPENSE
                        TransactionHistoryFilter.BORROW, TransactionHistoryFilter.LEND -> false
                    }
            }
            .map { it.categoryKey }
            .distinct()
    }

    val defaultNewType = when (uiState.selectedHistoryFilter) {
        TransactionHistoryFilter.INCOME -> TransactionType.INCOME
        TransactionHistoryFilter.BORROW -> TransactionType.BORROW
        TransactionHistoryFilter.LEND -> TransactionType.LEND
        else -> TransactionType.EXPENSE
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingItem = null
                    isFormOpen = true
                },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.ie_add_fab_label),
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_transaction_fab")
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val horizontalMargin = if (maxWidth >= MydailyDimensions.widePhoneThreshold) {
                MydailySpacing.xl
            } else {
                MydailySpacing.lg
            }

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = MydailyDimensions.maxContentWidth)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = horizontalMargin,
                    end = horizontalMargin,
                    top = MydailySpacing.md,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(MydailySpacing.md)
            ) {
                item(key = "header") {
                    IncomeExpenseTopBar(
                        currencyLabel = stringResource(currency.displayNameRes),
                        onBackClick = onBackClick
                    )
                }

                item(key = "summary") {
                    TransactionSummaryCard(
                        totalIncomePaisa = summary.totalIncomePaisa,
                        totalExpensePaisa = summary.totalExpensePaisa,
                        totalDuePaisa = summary.totalPayableDuePaisa,
                        netBalancePaisa = summary.accountBalancePaisa,
                        entryCount = visibleTransactions.size,
                        totalReceivableDuePaisa = summary.totalReceivableDuePaisa
                    )
                }

                item(key = "history_tabs") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
                    ) {
                        TransactionHistoryFilter.entries.forEach { tab ->
                            val selected = uiState.selectedHistoryFilter == tab
                            val chipShape = RoundedCornerShape(12.dp)
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = MydailyDimensions.minTouchTarget)
                                    .clip(chipShape)
                                    .clickable { onSelectHistoryFilter(tab) }
                                    .testTag("ie_history_tab_${tab.name.lowercase()}"),
                                shape = chipShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    semantic.surfaceContainer
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else semantic.hairlineBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "search_and_filter_controls") {
                    val activeFilterCount = (if (uiState.selectedDateFilter != DateFilterOption.ALL) 1 else 0) +
                        (if (uiState.selectedCategoryFilter != null) 1 else 0)
                    val controlShape = RoundedCornerShape(12.dp)
                    val isSearchActive = uiState.searchQuery.isNotBlank()
                    val isFilterHighlighted = isFiltersExpanded || activeFilterCount > 0
                    val filterToggleCd = stringResource(
                        if (isFiltersExpanded) R.string.ie_filters_collapse_cd else R.string.ie_filters_expand_cd
                    )

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isSearchExpanded) {
                                OutlinedTextField(
                                    value = uiState.searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.ie_search_placeholder),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = null
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = {
                                                if (uiState.searchQuery.isNotEmpty()) {
                                                    onSearchQueryChange("")
                                                }
                                                isSearchExpanded = false
                                            },
                                            modifier = Modifier.testTag("ie_close_search_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = stringResource(R.string.ie_search_close_cd)
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(searchFocusRequester)
                                        .testTag("ie_search_input")
                                )
                            } else {
                                Surface(
                                    modifier = Modifier
                                        .size(MydailyDimensions.minTouchTarget)
                                        .clip(controlShape)
                                        .clickable { isSearchExpanded = true }
                                        .testTag("ie_search_toggle_button"),
                                    shape = controlShape,
                                    color = if (isSearchActive) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        semantic.surfaceContainer
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSearchActive) MaterialTheme.colorScheme.primary else semantic.hairlineBorder
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = stringResource(R.string.ie_search_open_cd),
                                            tint = if (isSearchActive) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .then(
                                        if (isSearchExpanded) {
                                            Modifier.size(MydailyDimensions.minTouchTarget)
                                        } else {
                                            Modifier.heightIn(min = MydailyDimensions.minTouchTarget)
                                        }
                                    )
                                    .clip(controlShape)
                                    .clickable { isFiltersExpanded = !isFiltersExpanded }
                                    .testTag("ie_filter_toggle_button"),
                                shape = controlShape,
                                color = if (isFilterHighlighted) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    semantic.surfaceContainer
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isFilterHighlighted) MaterialTheme.colorScheme.primary else semantic.hairlineBorder
                                )
                            ) {
                                if (isSearchExpanded) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.FilterList,
                                            contentDescription = filterToggleCd,
                                            tint = if (isFilterHighlighted) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val contentTint = if (isFilterHighlighted) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Icon(
                                            imageVector = Icons.Outlined.FilterList,
                                            contentDescription = null,
                                            tint = contentTint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (activeFilterCount > 0) {
                                                stringResource(R.string.ie_filters_button_active_format, activeFilterCount)
                                            } else {
                                                stringResource(R.string.ie_filters_button)
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = contentTint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = if (isFiltersExpanded) {
                                                Icons.Outlined.ExpandLess
                                            } else {
                                                Icons.Outlined.ExpandMore
                                            },
                                            contentDescription = filterToggleCd,
                                            tint = contentTint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = isFiltersExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = MydailySpacing.sm)
                                    .testTag("ie_filters_container"),
                                verticalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
                                ) {
                                    DateFilterOption.entries.forEach { option ->
                                        val isSelected = uiState.selectedDateFilter == option
                                        val label = if (option == DateFilterOption.CUSTOM &&
                                            isSelected &&
                                            uiState.customStartMillis != null &&
                                            uiState.customEndMillis != null
                                        ) {
                                            val fmt = SimpleDateFormat("dd MMM", language.locale)
                                            stringResource(
                                                R.string.ie_filter_custom_range_format,
                                                fmt.format(Date(uiState.customStartMillis)),
                                                fmt.format(Date(uiState.customEndMillis))
                                            )
                                        } else {
                                            stringResource(option.labelRes)
                                        }

                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                if (option == DateFilterOption.CUSTOM) {
                                                    showCustomRangeDialog = true
                                                } else {
                                                    onSelectDateFilter(option)
                                                }
                                            },
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier.testTag("ie_date_filter_${option.name.lowercase()}")
                                        )
                                    }
                                }

                                if (availableCategoryFilters.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
                                    ) {
                                        FilterChip(
                                            selected = uiState.selectedCategoryFilter == null,
                                            onClick = { onSelectCategoryFilter(null) },
                                            label = { Text(stringResource(R.string.ie_filter_all_categories)) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            ),
                                            modifier = Modifier.testTag("ie_cat_filter_all")
                                        )
                                        availableCategoryFilters.forEach { catKey ->
                                            val storedCat = uiState.categories.firstOrNull {
                                                it.id.equals(catKey, ignoreCase = true)
                                            }
                                            val preset = TransactionCategoryPreset.findByKey(catKey)
                                            val legacyRes = TransactionCategoryPreset.legacyLabelRes(catKey)
                                            val label = when {
                                                storedCat != null -> storedCat.resolveName(context)
                                                preset != null -> stringResource(preset.labelRes)
                                                legacyRes != null -> stringResource(legacyRes)
                                                else -> catKey
                                            }
                                            FilterChip(
                                                selected = uiState.selectedCategoryFilter == catKey,
                                                onClick = {
                                                    onSelectCategoryFilter(
                                                        if (uiState.selectedCategoryFilter == catKey) null else catKey
                                                    )
                                                },
                                                label = { Text(label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                ),
                                                modifier = Modifier.testTag("ie_cat_filter_$catKey")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (visibleTransactions.isEmpty()) {
                    item(key = "empty_state") {
                        val isFiltered = uiState.searchQuery.isNotBlank() ||
                            uiState.selectedHistoryFilter != TransactionHistoryFilter.ALL ||
                            uiState.selectedDateFilter != DateFilterOption.ALL ||
                            uiState.selectedCategoryFilter != null

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, semantic.hairlineBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(MydailySpacing.xxl),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(MydailySpacing.md))
                                Text(
                                    text = stringResource(
                                        if (isFiltered) R.string.ie_empty_search_title else R.string.ie_empty_title
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(MydailySpacing.xs))
                                Text(
                                    text = stringResource(
                                        if (isFiltered) R.string.ie_empty_search_body else R.string.ie_empty_body
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = visibleTransactions,
                        key = { it.id }
                    ) { item ->
                        val matchedPayable = if (item.type == TransactionType.BORROW) {
                            item.relatedDueId?.let { payablesById[it] }
                                ?: uiState.payables.firstOrNull { it.originTransactionId == item.id }
                        } else null
                        val matchedReceivable = if (item.type == TransactionType.LEND) {
                            item.relatedDueId?.let { receivablesById[it] }
                                ?: uiState.receivables.firstOrNull { it.originTransactionId == item.id }
                        } else null

                        TransactionListItem(
                            item = item,
                            onEditClick = {
                                editingItem = item
                                isFormOpen = true
                            },
                            onDeleteClick = { deletingItem = item },
                            categories = uiState.categories,
                            persons = uiState.persons,
                            payable = matchedPayable,
                            receivable = matchedReceivable,
                            onSettleClick = if (item.type.isDueOrigin) {
                                {
                                    editingSettlement = null
                                    activeSettlementDueTx = item
                                }
                            } else null,
                            onSettlementHistoryClick = if (item.type.isDueOrigin) {
                                { activeHistoryDueTx = item }
                            } else null
                        )
                    }
                }
            }
        }
    }

    if (isFormOpen) {
        val currentEditingItem = editingItem
        val initialAddToExpense = remember(currentEditingItem, uiState.transactions) {
            if (currentEditingItem != null && currentEditingItem.type == TransactionType.BORROW) {
                val expectedExpenseId = TransactionRepository.linkedExpenseIdForBorrow(currentEditingItem.id)
                uiState.transactions.any { it.id == expectedExpenseId && it.type == TransactionType.EXPENSE }
            } else {
                false
            }
        }

        TransactionFormSheet(
            editingItem = currentEditingItem,
            initialType = defaultNewType,
            onDismiss = {
                isFormOpen = false
                editingItem = null
            },
            onSubmit = { type, amountPaisa, categoryKey, customName, note, dateMillis, accountId, personId, personName ->
                if (currentEditingItem == null) {
                    onAddTransaction(
                        type,
                        amountPaisa,
                        categoryKey,
                        customName,
                        note,
                        dateMillis,
                        accountId,
                        personId,
                        personName
                    )
                } else {
                    onUpdateTransaction(
                        currentEditingItem,
                        type,
                        amountPaisa,
                        categoryKey,
                        customName,
                        note,
                        dateMillis,
                        accountId,
                        personId,
                        personName
                    )
                }
                isFormOpen = false
                editingItem = null
            },
            categories = uiState.categories,
            persons = uiState.persons,
            accounts = uiState.accounts,
            onOpenCategoryManager = { type ->
                categoryManagerInitialType = type
            },
            initialAddToExpense = initialAddToExpense,
            onSubmitWithOptions = { type, amountPaisa, categoryKey, customName, note, dateMillis, accountId, personId, personName, addToExpense ->
                if (currentEditingItem == null) {
                    if (type == TransactionType.BORROW && onAddBorrowWithExpenseOption != null) {
                        onAddBorrowWithExpenseOption(
                            amountPaisa,
                            note,
                            dateMillis,
                            accountId,
                            personId,
                            personName,
                            addToExpense
                        )
                    } else {
                        onAddTransaction(
                            type,
                            amountPaisa,
                            categoryKey,
                            customName,
                            note,
                            dateMillis,
                            accountId,
                            personId,
                            personName
                        )
                    }
                } else {
                    if (type == TransactionType.BORROW && onUpdateBorrowWithExpenseOption != null) {
                        onUpdateBorrowWithExpenseOption(
                            currentEditingItem,
                            amountPaisa,
                            note,
                            dateMillis,
                            accountId,
                            personId,
                            personName,
                            addToExpense
                        )
                    } else {
                        onUpdateTransaction(
                            currentEditingItem,
                            type,
                            amountPaisa,
                            categoryKey,
                            customName,
                            note,
                            dateMillis,
                            accountId,
                            personId,
                            personName
                        )
                    }
                }
                isFormOpen = false
                editingItem = null
            }
        )
    }

    categoryManagerInitialType?.let { initialType ->
        CategoryManagerSheet(
            initialType = initialType,
            categories = uiState.categories,
            onAddCategory = onAddCategory,
            onUpdateCategory = onUpdateCategory,
            onToggleArchive = onToggleCategoryArchive,
            onDeleteOrReassign = onDeleteOrReassignCategory,
            getUsageCount = getCategoryUsageCount,
            onDismiss = { categoryManagerInitialType = null }
        )
    }

    activeHistoryDueTx?.let { dueTx ->
        val isPayable = dueTx.type == TransactionType.BORROW
        val dueId = dueTx.relatedDueId
            ?: if (isPayable) {
                uiState.payables.firstOrNull { it.originTransactionId == dueTx.id }?.id
            } else {
                uiState.receivables.firstOrNull { it.originTransactionId == dueTx.id }?.id
            }
        val payable = if (isPayable) dueId?.let { payablesById[it] } else null
        val receivable = if (!isPayable) dueId?.let { receivablesById[it] } else null
        val personName = dueTx.personId?.let { personsById[it]?.resolveName(context) }.orEmpty()
        val relatedSettlements = remember(uiState.settlements, dueId) {
            if (dueId == null) emptyList() else uiState.settlements.filter { it.dueRecordId == dueId }
        }
        val original = payable?.originalAmountPaisa ?: receivable?.originalAmountPaisa ?: dueTx.amountPaisa
        val settled = payable?.totalRepaidPaisa ?: receivable?.totalCollectedPaisa ?: 0L
        val remaining = payable?.remainingDuePaisa ?: receivable?.remainingDuePaisa ?: dueTx.amountPaisa
        val status = payable?.status ?: receivable?.status ?: SettlementStatus.UNSETTLED

        SettlementHistorySheet(
            isPayable = isPayable,
            personName = personName,
            originalAmountPaisa = original,
            settledAmountPaisa = settled,
            remainingDuePaisa = remaining,
            status = status,
            settlements = relatedSettlements,
            onAddSettlementClick = {
                editingSettlement = null
                activeSettlementDueTx = dueTx
            },
            onEditSettlement = { settlement ->
                editingSettlement = settlement
                activeSettlementDueTx = dueTx
            },
            onDeleteSettlement = { settlement ->
                onDeleteSettlement(settlement.id)
            },
            onDismiss = { activeHistoryDueTx = null }
        )
    }

    activeSettlementDueTx?.let { dueTx ->
        val isPayable = dueTx.type == TransactionType.BORROW
        val dueId = dueTx.relatedDueId
            ?: if (isPayable) {
                uiState.payables.firstOrNull { it.originTransactionId == dueTx.id }?.id
            } else {
                uiState.receivables.firstOrNull { it.originTransactionId == dueTx.id }?.id
            }
        val payable = if (isPayable) dueId?.let { payablesById[it] } else null
        val receivable = if (!isPayable) dueId?.let { receivablesById[it] } else null
        val currentRemaining = payable?.remainingDuePaisa ?: receivable?.remainingDuePaisa ?: dueTx.amountPaisa
        val editing = editingSettlement
        val maxAllowed = if (editing != null) currentRemaining + editing.amountPaisa else currentRemaining
        val personName = dueTx.personId?.let { personsById[it]?.resolveName(context) }.orEmpty()

        if (dueId != null) {
            SettlementFormDialog(
                isPayable = isPayable,
                personName = personName,
                maxAllowedPaisa = maxAllowed,
                editingSettlement = editing,
                onConfirm = { amountPaisa, accountId, dateMillis, note ->
                    if (editing == null) {
                        onRecordSettlement(
                            dueId,
                            if (isPayable) TransactionType.PAYABLE_REPAYMENT else TransactionType.RECEIVABLE_COLLECTION,
                            amountPaisa,
                            accountId.ifBlank { DatabaseMigrations.DEFAULT_ACCOUNT_ID },
                            dateMillis,
                            note
                        )
                    } else {
                        onEditSettlement(
                            editing.id,
                            amountPaisa,
                            accountId.ifBlank { DatabaseMigrations.DEFAULT_ACCOUNT_ID },
                            dateMillis,
                            note
                        )
                    }
                    activeSettlementDueTx = null
                    editingSettlement = null
                },
                onDismiss = {
                    activeSettlementDueTx = null
                    editingSettlement = null
                }
            )
        }
    }

    deletingItem?.let { target ->
        TransactionDeleteDialog(
            item = target,
            onConfirmDelete = {
                onDeleteTransaction(target)
                deletingItem = null
            },
            onDismiss = { deletingItem = null },
            categories = uiState.categories,
            persons = uiState.persons
        )
    }

    if (showCustomRangeDialog) {
        CustomDateRangeDialog(
            initialStartMillis = uiState.customStartMillis,
            initialEndMillis = uiState.customEndMillis,
            onConfirmRange = { start, end ->
                onSelectCustomDateRange(start, end)
                showCustomRangeDialog = false
            },
            onDismiss = { showCustomRangeDialog = false }
        )
    }
}

private fun resolveFinancialErrorMessage(
    context: Context,
    error: FinancialActionResult.Error,
    currency: AppCurrency
): String {
    val formattedAmount = error.contextAmountPaisa?.let {
        CurrencyFormatter.formatPaisa(it, currency = currency)
    }.orEmpty()
    return when (error.reason) {
        FinancialErrorReason.INVALID_AMOUNT -> context.getString(R.string.ie_error_invalid_amount)
        FinancialErrorReason.INVALID_CATEGORY -> context.getString(R.string.ie_error_empty_category)
        FinancialErrorReason.EMPTY_PERSON -> context.getString(R.string.ie_error_empty_person)
        FinancialErrorReason.INVALID_ACCOUNT -> context.getString(R.string.ie_error_invalid_account)
        FinancialErrorReason.OVER_SETTLEMENT -> context.getString(R.string.ie_error_over_settlement, formattedAmount)
        FinancialErrorReason.AMOUNT_BELOW_SETTLED -> context.getString(R.string.ie_error_amount_below_settled, formattedAmount)
        FinancialErrorReason.CANNOT_DELETE_DUE_WITH_SETTLEMENTS -> context.getString(R.string.ie_error_delete_due_with_settlements)
        FinancialErrorReason.CATEGORY_IN_USE -> context.getString(R.string.ie_error_category_in_use)
        FinancialErrorReason.DUPLICATE_CATEGORY -> context.getString(R.string.ie_error_duplicate_category)
        FinancialErrorReason.RECORD_NOT_FOUND,
        FinancialErrorReason.INVALID_OPERATION -> context.getString(R.string.ie_error_generic)
    }
}

@Composable
private fun IncomeExpenseTopBar(
    currencyLabel: String,
    onBackClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .size(MydailyDimensions.minTouchTarget)
                .testTag("ie_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.ie_back_cd),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.width(MydailySpacing.xs))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.ie_screen_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.ie_screen_subtitle, currencyLabel),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
