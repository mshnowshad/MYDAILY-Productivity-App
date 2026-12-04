package com.example.screens.tools.income_expense

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.currency.LocalAppCurrency
import com.example.core.localization.LocalAppLanguage
import com.example.screens.tools.income_expense.components.CustomDateRangeDialog
import com.example.screens.tools.income_expense.components.TransactionDeleteDialog
import com.example.screens.tools.income_expense.components.TransactionFormSheet
import com.example.screens.tools.income_expense.components.TransactionListItem
import com.example.screens.tools.income_expense.components.TransactionSummaryCard
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

@Composable
fun IncomeExpenseScreen(
    uiState: IncomeExpenseUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectHistoryFilter: (TransactionHistoryFilter) -> Unit,
    onSelectDateFilter: (DateFilterOption) -> Unit,
    onSelectCustomDateRange: (Long, Long) -> Unit,
    onSelectCategoryFilter: (String?) -> Unit,
    onAddTransaction: (TransactionType, Long, String, String?, String, Long) -> Unit,
    onUpdateTransaction: (TransactionUiItem, TransactionType, Long, String, String?, String, Long) -> Unit,
    onDeleteTransaction: (TransactionUiItem) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val currency = LocalAppCurrency.current
    val semantic = MydailyTheme.semanticColors

    var isFormOpen by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<TransactionUiItem?>(null) }
    var deletingItem by remember { mutableStateOf<TransactionUiItem?>(null) }
    var showCustomRangeDialog by remember { mutableStateOf(false) }

    val dateAndCategoryFiltered = remember(uiState, language) {
        TransactionFilterEngine.filter(
            uiState = uiState,
            applyHistoryType = false,
            categoryLabelResolver = { it.resolveCategoryLabel(context) }
        )
    }
    val visibleTransactions = remember(uiState, language) {
        TransactionFilterEngine.filter(
            uiState = uiState,
            applyHistoryType = true,
            categoryLabelResolver = { it.resolveCategoryLabel(context) }
        )
    }

    val summary = remember(dateAndCategoryFiltered) {
        TransactionFilterEngine.calculateSummary(dateAndCategoryFiltered)
    }
    val totalIncomePaisa = summary.totalIncomePaisa
    val totalExpensePaisa = summary.totalExpensePaisa
    val totalDuePaisa = summary.totalDuePaisa
    val netBalancePaisa = summary.netBalancePaisa

    val availableCategoryFilters = remember(uiState.transactions, uiState.selectedHistoryFilter) {
        uiState.transactions
            .filter {
                when (uiState.selectedHistoryFilter) {
                    TransactionHistoryFilter.ALL -> true
                    TransactionHistoryFilter.INCOME -> it.type == TransactionType.INCOME
                    TransactionHistoryFilter.EXPENSE -> it.type == TransactionType.EXPENSE
                }
            }
            .map { it.categoryKey }
            .distinct()
    }

    val defaultNewType = when (uiState.selectedHistoryFilter) {
        TransactionHistoryFilter.INCOME -> TransactionType.INCOME
        else -> TransactionType.EXPENSE
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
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
                        totalIncomePaisa = totalIncomePaisa,
                        totalExpensePaisa = totalExpensePaisa,
                        totalDuePaisa = totalDuePaisa,
                        netBalancePaisa = netBalancePaisa,
                        entryCount = visibleTransactions.size
                    )
                }

                item(key = "history_tabs") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
                    ) {
                        TransactionHistoryFilter.entries.forEach { tab ->
                            val selected = uiState.selectedHistoryFilter == tab
                            val chipShape = RoundedCornerShape(12.dp)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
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
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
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

                item(key = "search") {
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
                        trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("ie_clear_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.ie_clear_search_cd)
                                    )
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ie_search_input")
                    )
                }

                item(key = "date_filters") {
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
                }

                if (availableCategoryFilters.isNotEmpty()) {
                    item(key = "category_filters") {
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
                                val preset = TransactionCategoryPreset.findByKey(catKey)
                                val label = if (preset != null) {
                                    stringResource(preset.labelRes)
                                } else {
                                    catKey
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
                        TransactionListItem(
                            item = item,
                            onEditClick = {
                                editingItem = item
                                isFormOpen = true
                            },
                            onDeleteClick = { deletingItem = item }
                        )
                    }
                }
            }
        }
    }

    if (isFormOpen) {
        TransactionFormSheet(
            editingItem = editingItem,
            initialType = defaultNewType,
            onDismiss = {
                isFormOpen = false
                editingItem = null
            },
            onSubmit = { type, amountPaisa, categoryKey, customName, note, dateMillis ->
                val currentEditing = editingItem
                if (currentEditing == null) {
                    onAddTransaction(type, amountPaisa, categoryKey, customName, note, dateMillis)
                } else {
                    onUpdateTransaction(
                        currentEditing,
                        type,
                        amountPaisa,
                        categoryKey,
                        customName,
                        note,
                        dateMillis
                    )
                }
                isFormOpen = false
                editingItem = null
            }
        )
    }

    deletingItem?.let { target ->
        TransactionDeleteDialog(
            item = target,
            onConfirmDelete = {
                onDeleteTransaction(target)
                deletingItem = null
            },
            onDismiss = { deletingItem = null }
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

