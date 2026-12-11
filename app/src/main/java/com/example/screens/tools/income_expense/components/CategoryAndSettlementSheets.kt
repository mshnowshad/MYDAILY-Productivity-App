package com.example.screens.tools.income_expense.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.currency.CurrencyFormatter
import com.example.core.currency.LocalAppCurrency
import com.example.core.data.database.DatabaseMigrations
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.WithActiveAppLanguage
import com.example.screens.tools.income_expense.CategoryIconOption
import com.example.screens.tools.income_expense.CategoryUiItem
import com.example.screens.tools.income_expense.SettlementStatus
import com.example.screens.tools.income_expense.SettlementUiItem
import com.example.screens.tools.income_expense.TransactionType
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryManagerSheet(
    initialType: TransactionType,
    categories: List<CategoryUiItem>,
    onAddCategory: (name: String, type: TransactionType, iconKey: String) -> Unit,
    onUpdateCategory: (id: String, name: String, iconKey: String) -> Unit,
    onToggleArchive: (id: String, archived: Boolean) -> Unit,
    onDeleteOrReassign: (id: String, reassignToCategoryId: String?) -> Unit,
    getUsageCount: suspend (String) -> Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val semantic = MydailyTheme.semanticColors
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember(initialType) {
        mutableStateOf(
            if (initialType == TransactionType.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
        )
    }
    var showAddOrEditDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryUiItem?>(null) }
    var reassigningCategory by remember { mutableStateOf<CategoryUiItem?>(null) }
    var reassignUsageCount by remember { mutableIntStateOf(0) }

    val filteredCategories = remember(categories, selectedType) {
        categories.filter { it.type == selectedType }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        WithActiveAppLanguage {
            val localizedContext = LocalContext.current
            Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MydailySpacing.xl)
                .padding(bottom = MydailySpacing.xl)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.ie_cat_mgr_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Button(
                    onClick = {
                        editingCategory = null
                        showAddOrEditDialog = true
                    },
                    shape = CircleShape,
                    modifier = Modifier.testTag("ie_cat_mgr_add_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.ie_cat_mgr_add))
                }
            }

            Spacer(modifier = Modifier.height(MydailySpacing.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
            ) {
                FilterChip(
                    selected = selectedType == TransactionType.EXPENSE,
                    onClick = { selectedType = TransactionType.EXPENSE },
                    label = { Text(stringResource(R.string.ie_type_expense)) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = selectedType == TransactionType.INCOME,
                    onClick = { selectedType = TransactionType.INCOME },
                    label = { Text(stringResource(R.string.ie_type_income)) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(MydailySpacing.md))

            filteredCategories.forEach { cat ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = semantic.surfaceContainer,
                    border = BorderStroke(1.dp, semantic.hairlineBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MydailySpacing.md, vertical = MydailySpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = cat.resolveIcon(),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(MydailySpacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cat.resolveName(localizedContext),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val badgeText = when {
                                cat.isArchived -> stringResource(R.string.ie_cat_mgr_archived_badge)
                                cat.isDefault -> stringResource(R.string.ie_cat_mgr_default_badge)
                                else -> null
                            }
                            if (badgeText != null) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (!cat.isDefault) {
                            IconButton(
                                onClick = {
                                    editingCategory = cat
                                    showAddOrEditDialog = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = stringResource(R.string.ie_cat_mgr_edit)
                                )
                            }
                            IconButton(
                                onClick = { onToggleArchive(cat.id, !cat.isArchived) }
                            ) {
                                Icon(
                                    imageVector = if (cat.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                    contentDescription = stringResource(
                                        if (cat.isArchived) R.string.ie_cat_mgr_unarchive else R.string.ie_cat_mgr_archive
                                    )
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        val count = getUsageCount(cat.id)
                                        if (count == 0) {
                                            onDeleteOrReassign(cat.id, null)
                                        } else {
                                            reassignUsageCount = count
                                            reassigningCategory = cat
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.ie_cat_mgr_delete),
                                    tint = semantic.expense
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (showAddOrEditDialog) {
        CategoryEditDialog(
            initialCategory = editingCategory,
            type = selectedType,
            onConfirm = { name, iconKey ->
                val current = editingCategory
                if (current == null) {
                    onAddCategory(name, selectedType, iconKey)
                } else {
                    onUpdateCategory(current.id, name, iconKey)
                }
                showAddOrEditDialog = false
                editingCategory = null
            },
            onDismiss = {
                showAddOrEditDialog = false
                editingCategory = null
            }
        )
    }

    reassigningCategory?.let { target ->
        val replacementOptions = remember(categories, target) {
            categories.filter {
                it.type == target.type && !it.isArchived && it.id != target.id
            }
        }
        var selectedReplacementId by remember(replacementOptions) {
            mutableStateOf(replacementOptions.firstOrNull()?.id.orEmpty())
        }

        AlertDialog(
            onDismissRequest = { reassigningCategory = null },
            title = { WithActiveAppLanguage { Text(stringResource(R.string.ie_cat_mgr_reassign_title)) } },
            text = {
                WithActiveAppLanguage {
                    val localizedContext = LocalContext.current
                    Column(verticalArrangement = Arrangement.spacedBy(MydailySpacing.xs)) {
                        Text(
                            text = "${stringResource(R.string.ie_cat_mgr_reassign_body)} ($reassignUsageCount)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(MydailySpacing.xs))
                        replacementOptions.forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedReplacementId = option.id }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedReplacementId == option.id,
                                    onClick = { selectedReplacementId = option.id }
                                )
                                Text(option.resolveName(localizedContext))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                WithActiveAppLanguage {
                    Button(
                        onClick = {
                            if (selectedReplacementId.isNotBlank()) {
                                onDeleteOrReassign(target.id, selectedReplacementId)
                                reassigningCategory = null
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = semantic.expense)
                    ) {
                        Text(stringResource(R.string.ie_cat_mgr_delete))
                    }
                }
            },
            dismissButton = {
                WithActiveAppLanguage {
                    TextButton(onClick = { reassigningCategory = null }) {
                        Text(stringResource(R.string.ie_cancel_button))
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryEditDialog(
    initialCategory: CategoryUiItem?,
    type: TransactionType,
    onConfirm: (name: String, iconKey: String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameText by remember(initialCategory) { mutableStateOf(initialCategory?.name ?: "") }
    var selectedIconKey by remember(initialCategory, type) {
        mutableStateOf(
            initialCategory?.iconKey
                ?: if (type == TransactionType.INCOME) "payments" else "category"
        )
    }
    var nameError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            WithActiveAppLanguage {
                Text(
                    stringResource(
                        if (initialCategory == null) R.string.ie_cat_mgr_add else R.string.ie_cat_mgr_edit
                    )
                )
            }
        },
        text = {
            WithActiveAppLanguage {
                Column(verticalArrangement = Arrangement.spacedBy(MydailySpacing.md)) {
                    OutlinedTextField(
                        value = nameText,
                        onValueChange = {
                            nameText = it
                            nameError = false
                        },
                        label = { Text(stringResource(R.string.ie_cat_mgr_name_label)) },
                        isError = nameError,
                        supportingText = if (nameError) {
                            { Text(stringResource(R.string.ie_error_empty_category)) }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = stringResource(R.string.ie_cat_mgr_icon_label),
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(MydailySpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(MydailySpacing.xs)
                    ) {
                        CategoryIconOption.entries.forEach { option ->
                            FilterChip(
                                selected = selectedIconKey == option.key,
                                onClick = { selectedIconKey = option.key },
                                label = {
                                    Icon(
                                        imageVector = option.icon,
                                        contentDescription = stringResource(option.labelRes),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            WithActiveAppLanguage {
                Button(
                    onClick = {
                        val trimmed = nameText.trim()
                        if (trimmed.isEmpty()) {
                            nameError = true
                        } else {
                            onConfirm(trimmed, selectedIconKey)
                        }
                    }
                ) {
                    Text(stringResource(R.string.ie_save_button))
                }
            }
        },
        dismissButton = {
            WithActiveAppLanguage {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.ie_cancel_button))
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettlementHistorySheet(
    isPayable: Boolean,
    personName: String,
    originalAmountPaisa: Long,
    settledAmountPaisa: Long,
    remainingDuePaisa: Long,
    status: SettlementStatus,
    settlements: List<SettlementUiItem>,
    onAddSettlementClick: () -> Unit,
    onEditSettlement: (SettlementUiItem) -> Unit,
    onDeleteSettlement: (SettlementUiItem) -> Unit,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val currency = LocalAppCurrency.current
    val semantic = MydailyTheme.semanticColors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        WithActiveAppLanguage {
            Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MydailySpacing.xl)
                .padding(bottom = MydailySpacing.xl)
                .navigationBarsPadding()
        ) {
            Text(
                text = stringResource(
                    if (isPayable) R.string.ie_settlement_sheet_title_payable
                    else R.string.ie_settlement_sheet_title_receivable
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (personName.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = personName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(MydailySpacing.sm))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = semantic.surfaceContainer,
                border = BorderStroke(1.dp, semantic.hairlineBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(MydailySpacing.md),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val remainingStr = CurrencyFormatter.formatPaisa(remainingDuePaisa, currency = currency)
                    val originalStr = CurrencyFormatter.formatPaisa(originalAmountPaisa, currency = currency)
                    Text(
                        text = stringResource(R.string.ie_remaining_due_format, remainingStr, originalStr),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isPayable) semantic.warning else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(status.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (remainingDuePaisa > 0L) {
                Spacer(modifier = Modifier.height(MydailySpacing.md))
                Button(
                    onClick = onAddSettlementClick,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = MydailyDimensions.minTouchTarget)
                        .testTag("ie_settlement_add_button")
                ) {
                    Text(
                        stringResource(
                            if (isPayable) R.string.ie_settlement_record_new_repay
                            else R.string.ie_settlement_record_new_collect
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(MydailySpacing.md))

            if (settlements.isEmpty()) {
                Text(
                    text = stringResource(R.string.ie_settlement_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = MydailySpacing.md)
                )
            } else {
                settlements.forEach { s ->
                    val dateStr = remember(s.settlementDateMillis, language) {
                        SimpleDateFormat("dd MMM yyyy", language.locale).format(Date(s.settlementDateMillis))
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, semantic.hairlineBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MydailySpacing.md, vertical = MydailySpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (s.note.isNotBlank()) {
                                    Text(
                                        text = s.note,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "$dateStr · ${CurrencyFormatter.formatPaisa(s.amountPaisa, currency = currency)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isPayable) semantic.warning else MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onEditSettlement(s) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = stringResource(R.string.ie_edit_cd)
                                )
                            }
                            IconButton(onClick = { onDeleteSettlement(s) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.ie_delete_cd),
                                    tint = semantic.expense
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettlementFormDialog(
    isPayable: Boolean,
    personName: String,
    maxAllowedPaisa: Long,
    editingSettlement: SettlementUiItem?,
    onConfirm: (amountPaisa: Long, accountId: String, dateMillis: Long, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val currency = LocalAppCurrency.current
    val semantic = MydailyTheme.semanticColors

    var noteText by remember(editingSettlement) {
        mutableStateOf(editingSettlement?.note ?: "")
    }
    var amountText by remember(editingSettlement) {
        mutableStateOf(
            editingSettlement?.let { CurrencyFormatter.paisaToInputText(it.amountPaisa) } ?: ""
        )
    }
    var selectedDateMillis by remember(editingSettlement) {
        mutableLongStateOf(editingSettlement?.settlementDateMillis ?: System.currentTimeMillis())
    }
    var amountErrorMessage by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val formattedDate = remember(selectedDateMillis, language) {
        SimpleDateFormat("dd MMM yyyy", language.locale).format(Date(selectedDateMillis))
    }
    val maxFormatted = remember(maxAllowedPaisa, currency) {
        CurrencyFormatter.formatPaisa(maxAllowedPaisa, currency = currency)
    }
    val invalidAmountMsg = stringResource(R.string.ie_error_invalid_amount)
    val overSettlementMsg = stringResource(R.string.ie_error_over_settlement, maxFormatted)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            WithActiveAppLanguage {
                Text(
                    text = stringResource(
                        when {
                            editingSettlement == null && isPayable -> R.string.ie_add_repayment_title
                            editingSettlement == null && !isPayable -> R.string.ie_add_collection_title
                            isPayable -> R.string.ie_edit_repayment_title
                            else -> R.string.ie_edit_collection_title
                        }
                    )
                )
            }
        },
        text = {
            WithActiveAppLanguage {
                Column(verticalArrangement = Arrangement.spacedBy(MydailySpacing.md)) {
                    if (personName.isNotBlank()) {
                        Text(
                            text = "$personName · ${stringResource(R.string.ie_max_settlement_hint_format, maxFormatted)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Note above Amount
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text(stringResource(R.string.ie_note_label)) },
                        placeholder = { Text(stringResource(R.string.ie_note_placeholder)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = it
                            amountErrorMessage = null
                        },
                        label = { Text(stringResource(R.string.ie_amount_label, currency.symbol)) },
                        placeholder = { Text(stringResource(R.string.ie_amount_placeholder)) },
                        prefix = {
                            Text(
                                text = "${currency.symbol} ",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        },
                        isError = amountErrorMessage != null,
                        supportingText = {
                            Text(
                                amountErrorMessage
                                    ?: stringResource(R.string.ie_max_settlement_hint_format, maxFormatted)
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ie_settlement_amount_input")
                    )

                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, semantic.hairlineBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(MydailySpacing.sm))
                        Text("${stringResource(R.string.ie_date_label)}: $formattedDate")
                    }
                }
            }
        },
        confirmButton = {
            WithActiveAppLanguage {
                Button(
                    onClick = {
                        val parsed = CurrencyFormatter.parseToPaisa(amountText)
                        when {
                            parsed == null || parsed <= 0L -> amountErrorMessage = invalidAmountMsg
                            parsed > maxAllowedPaisa -> amountErrorMessage = overSettlementMsg
                            else -> onConfirm(
                                parsed,
                                editingSettlement?.accountId ?: DatabaseMigrations.DEFAULT_ACCOUNT_ID,
                                selectedDateMillis,
                                noteText.trim()
                            )
                        }
                    },
                    modifier = Modifier.testTag("ie_settlement_save_button")
                ) {
                    Text(stringResource(R.string.ie_save_button))
                }
            }
        },
        dismissButton = {
            WithActiveAppLanguage {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.ie_cancel_button))
                }
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                WithActiveAppLanguage {
                    TextButton(
                        onClick = {
                            datePickerState.selectedDateMillis?.let { selectedDateMillis = it }
                            showDatePicker = false
                        }
                    ) {
                        Text(stringResource(R.string.customize_done))
                    }
                }
            },
            dismissButton = {
                WithActiveAppLanguage {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text(stringResource(R.string.ie_cancel_button))
                    }
                }
            }
        ) {
            WithActiveAppLanguage {
                DatePicker(state = datePickerState)
            }
        }
    }
}
