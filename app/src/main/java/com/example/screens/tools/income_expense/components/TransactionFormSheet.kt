package com.example.screens.tools.income_expense.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.currency.CurrencyFormatter
import com.example.core.currency.LocalAppCurrency
import com.example.core.localization.LocalAppLanguage
import com.example.screens.tools.income_expense.TransactionCategoryPreset
import com.example.screens.tools.income_expense.TransactionType
import com.example.screens.tools.income_expense.TransactionUiItem
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme
import java.text.SimpleDateFormat
import java.util.Date

private const val CUSTOM_CATEGORY_KEY = "custom"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormSheet(
    editingItem: TransactionUiItem?,
    initialType: TransactionType = TransactionType.EXPENSE,
    onDismiss: () -> Unit,
    onSubmit: (
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        TransactionFormContent(
            editingItem = editingItem,
            initialType = initialType,
            onDismiss = onDismiss,
            onSubmit = onSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MydailySpacing.xl)
                .padding(bottom = MydailySpacing.xl)
                .navigationBarsPadding()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionFormContent(
    editingItem: TransactionUiItem?,
    initialType: TransactionType = TransactionType.EXPENSE,
    onDismiss: () -> Unit,
    onSubmit: (
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalAppLanguage.current
    val currency = LocalAppCurrency.current
    val semantic = MydailyTheme.semanticColors

    var selectedType by remember(editingItem, initialType) {
        mutableStateOf(editingItem?.type ?: initialType)
    }
    var noteText by remember(editingItem) {
        mutableStateOf(editingItem?.note ?: "")
    }
    var amountText by remember(editingItem) {
        mutableStateOf(editingItem?.let { CurrencyFormatter.paisaToInputText(it.amountPaisa) } ?: "")
    }
    val initialIsCustom = editingItem?.customCategoryName?.isNotBlank() == true ||
        (editingItem != null && TransactionCategoryPreset.findByKey(editingItem.categoryKey) == null)
    var selectedCategoryKey by remember(editingItem, initialType) {
        mutableStateOf(
            when {
                editingItem == null -> TransactionCategoryPreset.forType(initialType).first().key
                initialIsCustom -> CUSTOM_CATEGORY_KEY
                else -> editingItem.categoryKey
            }
        )
    }
    var customCategoryText by remember(editingItem) {
        mutableStateOf(
            editingItem?.customCategoryName
                ?: if (initialIsCustom) editingItem?.categoryKey.orEmpty() else ""
        )
    }
    var selectedDateMillis by remember(editingItem) {
        mutableLongStateOf(editingItem?.transactionDateMillis ?: System.currentTimeMillis())
    }

    var amountError by remember { mutableStateOf(false) }
    var categoryError by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val availablePresets = remember(selectedType) {
        TransactionCategoryPreset.forType(selectedType)
    }
    val formattedDate = remember(selectedDateMillis, language) {
        SimpleDateFormat("dd MMM yyyy", language.locale).format(Date(selectedDateMillis))
    }

    val titleRes = when {
        editingItem == null && selectedType == TransactionType.INCOME -> R.string.ie_add_income_title
        editingItem == null && selectedType == TransactionType.EXPENSE -> R.string.ie_add_expense_title
        selectedType == TransactionType.INCOME -> R.string.ie_edit_income_title
        else -> R.string.ie_edit_expense_title
    }

    Column(modifier = modifier) {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(MydailySpacing.md))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
        ) {
            TypeToggleChip(
                label = stringResource(R.string.ie_type_expense),
                icon = Icons.Outlined.ArrowUpward,
                selected = selectedType == TransactionType.EXPENSE,
                selectedContainer = semantic.expenseContainer,
                selectedContent = semantic.expense,
                onClick = {
                    if (selectedType != TransactionType.EXPENSE) {
                        selectedType = TransactionType.EXPENSE
                        if (selectedCategoryKey != CUSTOM_CATEGORY_KEY) {
                            selectedCategoryKey = TransactionCategoryPreset.forType(TransactionType.EXPENSE).first().key
                        }
                    }
                },
                testTag = "ie_type_expense_chip",
                modifier = Modifier.weight(1f)
            )
            TypeToggleChip(
                label = stringResource(R.string.ie_type_income),
                icon = Icons.Outlined.ArrowDownward,
                selected = selectedType == TransactionType.INCOME,
                selectedContainer = semantic.successContainer,
                selectedContent = semantic.success,
                onClick = {
                    if (selectedType != TransactionType.INCOME) {
                        selectedType = TransactionType.INCOME
                        if (selectedCategoryKey != CUSTOM_CATEGORY_KEY) {
                            selectedCategoryKey = TransactionCategoryPreset.forType(TransactionType.INCOME).first().key
                        }
                    }
                },
                testTag = "ie_type_income_chip",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(MydailySpacing.lg))

        // 1. Note (MUST appear above Amount)
        OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = { Text(stringResource(R.string.ie_note_label)) },
            placeholder = { Text(stringResource(R.string.ie_note_placeholder)) },
            maxLines = 3,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ie_note_input")
        )

        Spacer(modifier = Modifier.height(MydailySpacing.md))

        // 2. Amount
        OutlinedTextField(
            value = amountText,
            onValueChange = {
                amountText = it
                amountError = false
            },
            label = { Text(stringResource(R.string.ie_amount_label, currency.symbol)) },
            placeholder = { Text(stringResource(R.string.ie_amount_placeholder)) },
            prefix = {
                Text(
                    text = "${currency.symbol} ",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            isError = amountError,
            supportingText = if (amountError) {
                { Text(stringResource(R.string.ie_error_invalid_amount)) }
            } else null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ie_amount_input")
        )

        Spacer(modifier = Modifier.height(MydailySpacing.md))

        // 3. Category
        Text(
            text = stringResource(R.string.ie_category_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(MydailySpacing.sm))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MydailySpacing.xs)
        ) {
            availablePresets.forEach { preset ->
                val isSelected = selectedCategoryKey == preset.key
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        selectedCategoryKey = preset.key
                        categoryError = false
                    },
                    label = { Text(stringResource(preset.labelRes)) },
                    leadingIcon = {
                        Icon(
                            imageVector = preset.icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("ie_cat_chip_${preset.key}")
                )
            }

            FilterChip(
                selected = selectedCategoryKey == CUSTOM_CATEGORY_KEY,
                onClick = {
                    selectedCategoryKey = CUSTOM_CATEGORY_KEY
                    categoryError = false
                },
                label = { Text(stringResource(R.string.ie_cat_custom)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Category,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("ie_cat_chip_custom")
            )
        }

        if (selectedCategoryKey == CUSTOM_CATEGORY_KEY) {
            Spacer(modifier = Modifier.height(MydailySpacing.sm))
            OutlinedTextField(
                value = customCategoryText,
                onValueChange = {
                    customCategoryText = it
                    categoryError = false
                },
                label = { Text(stringResource(R.string.ie_custom_category_label)) },
                placeholder = { Text(stringResource(R.string.ie_custom_category_placeholder)) },
                isError = categoryError,
                supportingText = if (categoryError) {
                    { Text(stringResource(R.string.ie_error_empty_category)) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ie_custom_category_input")
            )
        }

        Spacer(modifier = Modifier.height(MydailySpacing.md))

        // 4. Date
        OutlinedButton(
            onClick = { showDatePicker = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MydailyDimensions.minTouchTarget)
                .testTag("ie_date_picker_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, semantic.hairlineBorder)
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(MydailySpacing.sm))
            Text(
                text = "${stringResource(R.string.ie_date_label)}: $formattedDate",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(MydailySpacing.xl))

        // 5. Save Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MydailySpacing.md)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = MydailyDimensions.minTouchTarget)
                    .testTag("ie_cancel_form_button")
            ) {
                Text(stringResource(R.string.ie_cancel_button))
            }
            Button(
                onClick = {
                    val parsedPaisa = CurrencyFormatter.parseToPaisa(amountText)
                    val trimmedCustom = customCategoryText.trim()
                    val isCustom = selectedCategoryKey == CUSTOM_CATEGORY_KEY
                    val validCategory = !isCustom || trimmedCustom.isNotEmpty()

                    if (parsedPaisa == null) {
                        amountError = true
                    }
                    if (!validCategory) {
                        categoryError = true
                    }
                    if (parsedPaisa != null && validCategory) {
                        onSubmit(
                            selectedType,
                            parsedPaisa,
                            if (isCustom) trimmedCustom else selectedCategoryKey,
                            if (isCustom) trimmedCustom else null,
                            noteText.trim(),
                            selectedDateMillis
                        )
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .weight(1.4f)
                    .heightIn(min = MydailyDimensions.minTouchTarget)
                    .testTag("ie_save_form_button")
            ) {
                Text(stringResource(R.string.ie_save_button))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedDateMillis = it }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.customize_done))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.ie_cancel_button))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun TypeToggleChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    selectedContainer: Color,
    selectedContent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .heightIn(min = MydailyDimensions.minTouchTarget)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = shape,
        color = if (selected) selectedContainer else MydailyTheme.semanticColors.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (selected) selectedContent else MydailyTheme.semanticColors.hairlineBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) selectedContent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) selectedContent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
