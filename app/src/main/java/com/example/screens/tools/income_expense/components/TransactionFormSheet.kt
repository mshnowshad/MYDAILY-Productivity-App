package com.example.screens.tools.income_expense.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.currency.CurrencyFormatter
import com.example.core.currency.LocalAppCurrency
import com.example.core.data.database.DatabaseMigrations
import com.example.core.data.repositories.defaultCategoryUiItems
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.WithActiveAppLanguage
import com.example.screens.tools.income_expense.AccountUiItem
import com.example.screens.tools.income_expense.CategoryUiItem
import com.example.screens.tools.income_expense.PersonUiItem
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
        transactionDateMillis: Long,
        accountId: String,
        personId: String?,
        personName: String?
    ) -> Unit,
    categories: List<CategoryUiItem> = emptyList(),
    persons: List<PersonUiItem> = emptyList(),
    accounts: List<AccountUiItem> = emptyList(),
    onOpenCategoryManager: ((TransactionType) -> Unit)? = null,
    initialAddToExpense: Boolean = false,
    onSubmitWithOptions: ((
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long,
        accountId: String,
        personId: String?,
        personName: String?,
        addToExpense: Boolean
    ) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        WithActiveAppLanguage {
            TransactionFormContent(
                editingItem = editingItem,
                initialType = initialType,
                onDismiss = onDismiss,
                onSubmit = onSubmit,
                categories = categories,
                persons = persons,
                accounts = accounts,
                onOpenCategoryManager = onOpenCategoryManager,
                initialAddToExpense = initialAddToExpense,
                onSubmitWithOptions = onSubmitWithOptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = MydailySpacing.xl)
                    .padding(bottom = MydailySpacing.xl)
                    .navigationBarsPadding()
            )
        }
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
        transactionDateMillis: Long,
        accountId: String,
        personId: String?,
        personName: String?
    ) -> Unit,
    modifier: Modifier = Modifier,
    categories: List<CategoryUiItem> = emptyList(),
    persons: List<PersonUiItem> = emptyList(),
    accounts: List<AccountUiItem> = emptyList(),
    onOpenCategoryManager: ((TransactionType) -> Unit)? = null,
    initialAddToExpense: Boolean = false,
    onSubmitWithOptions: ((
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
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

    val allCategories = remember(categories) {
        if (categories.isEmpty()) defaultCategoryUiItems() else categories
    }
    val effectiveInitialType = remember(editingItem, initialType) {
        editingItem?.type ?: if (initialType.isSettlement) TransactionType.EXPENSE else initialType
    }

    var selectedType by remember(editingItem, effectiveInitialType) {
        mutableStateOf(effectiveInitialType)
    }
    var noteText by remember(editingItem) {
        mutableStateOf(editingItem?.note ?: "")
    }
    var amountText by remember(editingItem) {
        mutableStateOf(editingItem?.let { CurrencyFormatter.paisaToInputText(it.amountPaisa) } ?: "")
    }

    val activeCategoriesForType = remember(allCategories, selectedType) {
        allCategories.filter { it.type == selectedType && !it.isArchived }
    }
    val initialCatExists = editingItem != null &&
        editingItem.type.requiresCategory &&
        allCategories.any { it.id.equals(editingItem.categoryKey, ignoreCase = true) && it.type == editingItem.type }

    var selectedCategoryKey by remember(editingItem, effectiveInitialType) {
        mutableStateOf(
            when {
                editingItem == null -> allCategories.firstOrNull {
                    it.type == effectiveInitialType && !it.isArchived
                }?.id.orEmpty()
                !editingItem.type.requiresCategory -> ""
                initialCatExists -> editingItem.categoryKey
                editingItem.customCategoryName?.isNotBlank() == true -> CUSTOM_CATEGORY_KEY
                else -> editingItem.categoryKey.ifBlank { CUSTOM_CATEGORY_KEY }
            }
        )
    }
    var customCategoryText by remember(editingItem) {
        mutableStateOf(
            if (editingItem != null && !initialCatExists && editingItem.type.requiresCategory) {
                editingItem.customCategoryName ?: editingItem.categoryKey
            } else {
                ""
            }
        )
    }

    var selectedPersonId by remember(editingItem) {
        mutableStateOf(editingItem?.personId)
    }
    var personNameText by remember(editingItem, persons, context) {
        mutableStateOf(
            editingItem?.personId?.let { pid ->
                persons.firstOrNull { it.id == pid }?.resolveName(context)
            }.orEmpty()
        )
    }
    var selectedAccountId by remember(editingItem, accounts) {
        mutableStateOf(
            editingItem?.accountId
                ?: accounts.firstOrNull { it.isDefault && !it.isArchived }?.id
                ?: DatabaseMigrations.DEFAULT_ACCOUNT_ID
        )
    }
    var selectedDateMillis by remember(editingItem) {
        mutableLongStateOf(editingItem?.transactionDateMillis ?: System.currentTimeMillis())
    }

    var amountError by remember { mutableStateOf(false) }
    var categoryError by remember { mutableStateOf(false) }
    var personError by remember { mutableStateOf(false) }
    var addToExpense by remember(editingItem, initialAddToExpense) {
        mutableStateOf(if (editingItem != null) initialAddToExpense else false)
    }
    var hasSubmitted by remember(editingItem) { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val formattedDate = remember(selectedDateMillis, language) {
        SimpleDateFormat("dd MMM yyyy", language.locale).format(Date(selectedDateMillis))
    }

    val titleRes = when {
        editingItem == null && selectedType == TransactionType.INCOME -> R.string.ie_add_income_title
        editingItem == null && selectedType == TransactionType.EXPENSE -> R.string.ie_add_expense_title
        editingItem == null && selectedType == TransactionType.BORROW -> R.string.ie_add_borrow_title
        editingItem == null && selectedType == TransactionType.LEND -> R.string.ie_add_lend_title
        selectedType == TransactionType.INCOME -> R.string.ie_edit_income_title
        selectedType == TransactionType.EXPENSE -> R.string.ie_edit_expense_title
        selectedType == TransactionType.BORROW -> R.string.ie_edit_borrow_title
        selectedType == TransactionType.LEND -> R.string.ie_edit_lend_title
        selectedType == TransactionType.PAYABLE_REPAYMENT -> R.string.ie_edit_repayment_title
        else -> R.string.ie_edit_collection_title
    }

    val isLockedTypeEdit = editingItem != null && (editingItem.type.isDueOrigin || editingItem.type.isSettlement)

    Column(modifier = modifier) {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(MydailySpacing.md))

        if (!isLockedTypeEdit) {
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
                            selectedCategoryKey = allCategories.firstOrNull {
                                it.type == TransactionType.EXPENSE && !it.isArchived
                            }?.id.orEmpty()
                            categoryError = false
                            addToExpense = false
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
                            selectedCategoryKey = allCategories.firstOrNull {
                                it.type == TransactionType.INCOME && !it.isArchived
                            }?.id.orEmpty()
                            categoryError = false
                            addToExpense = false
                        }
                    },
                    testTag = "ie_type_income_chip",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(MydailySpacing.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
            ) {
                TypeToggleChip(
                    label = stringResource(R.string.ie_type_borrow),
                    icon = Icons.Outlined.AccountBalanceWallet,
                    selected = selectedType == TransactionType.BORROW,
                    selectedContainer = semantic.warningContainer,
                    selectedContent = semantic.warning,
                    onClick = {
                        selectedType = TransactionType.BORROW
                        categoryError = false
                    },
                    testTag = "ie_type_borrow_chip",
                    modifier = Modifier.weight(1f)
                )
                TypeToggleChip(
                    label = stringResource(R.string.ie_type_lend),
                    icon = Icons.Outlined.AccountBalanceWallet,
                    selected = selectedType == TransactionType.LEND,
                    selectedContainer = MaterialTheme.colorScheme.primaryContainer,
                    selectedContent = MaterialTheme.colorScheme.primary,
                    onClick = {
                        selectedType = TransactionType.LEND
                        categoryError = false
                        addToExpense = false
                    },
                    testTag = "ie_type_lend_chip",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(MydailySpacing.lg))
        }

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

        // 3. Category (for Income & Expense) OR Person (for Borrow & Lend)
        if (selectedType.requiresCategory) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.ie_category_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (onOpenCategoryManager != null) {
                    TextButton(
                        onClick = { onOpenCategoryManager(selectedType) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("ie_manage_categories_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.ie_manage_categories),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(MydailySpacing.xs))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm),
                verticalArrangement = Arrangement.spacedBy(MydailySpacing.xs)
            ) {
                activeCategoriesForType.forEach { cat ->
                    val isSelected = selectedCategoryKey.equals(cat.id, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedCategoryKey = cat.id
                            categoryError = false
                        },
                        label = { Text(cat.resolveName(context)) },
                        leadingIcon = {
                            Icon(
                                imageVector = cat.resolveIcon(),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("ie_cat_chip_${cat.id}")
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
        } else if (selectedType.isDueOrigin) {
            OutlinedTextField(
                value = personNameText,
                onValueChange = {
                    personNameText = it
                    selectedPersonId = persons.firstOrNull { p ->
                        p.name.equals(it.trim(), ignoreCase = true) ||
                            p.resolveName(context).equals(it.trim(), ignoreCase = true)
                    }?.id
                    personError = false
                },
                label = { Text(stringResource(R.string.ie_person_label)) },
                placeholder = { Text(stringResource(R.string.ie_person_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.PersonOutline,
                        contentDescription = null
                    )
                },
                isError = personError,
                supportingText = if (personError) {
                    { Text(stringResource(R.string.ie_error_empty_person)) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ie_person_input")
            )

            val activePersons = persons.filter { !it.isArchived }
            if (activePersons.isNotEmpty()) {
                Spacer(modifier = Modifier.height(MydailySpacing.xs))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(MydailySpacing.xs)
                ) {
                    activePersons.take(6).forEach { person ->
                        val resolvedPersonLabel = person.resolveName(context)
                        FilterChip(
                            selected = selectedPersonId == person.id,
                            onClick = {
                                selectedPersonId = person.id
                                personNameText = resolvedPersonLabel
                                personError = false
                            },
                            label = { Text(resolvedPersonLabel) }
                        )
                    }
                }
            }
        }

        val activeAccounts = accounts.filter { !it.isArchived }
        if (activeAccounts.size > 1) {
            Spacer(modifier = Modifier.height(MydailySpacing.sm))
            Text(
                text = stringResource(R.string.ie_account_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(MydailySpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm),
                verticalArrangement = Arrangement.spacedBy(MydailySpacing.xs)
            ) {
                activeAccounts.forEach { acc ->
                    FilterChip(
                        selected = selectedAccountId == acc.id,
                        onClick = { selectedAccountId = acc.id },
                        label = { Text(acc.resolveName(context)) }
                    )
                }
            }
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

        if (selectedType == TransactionType.BORROW) {
            Spacer(modifier = Modifier.height(MydailySpacing.md))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = MydailyDimensions.minTouchTarget),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.ie_borrow_add_to_expense),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = addToExpense,
                    onCheckedChange = { addToExpense = it },
                    modifier = Modifier.testTag("ie_borrow_add_to_expense_switch")
                )
            }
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
                enabled = !hasSubmitted,
                onClick = {
                    if (hasSubmitted) return@Button
                    val parsedPaisa = CurrencyFormatter.parseToPaisa(amountText)
                    val trimmedCustom = customCategoryText.trim()
                    val isCustom = selectedType.requiresCategory && selectedCategoryKey == CUSTOM_CATEGORY_KEY
                    val validCategory = when {
                        !selectedType.requiresCategory -> true
                        isCustom -> trimmedCustom.isNotEmpty()
                        else -> selectedCategoryKey.isNotBlank()
                    }
                    val trimmedPerson = personNameText.trim()
                    val validPerson = !selectedType.isDueOrigin ||
                        !selectedPersonId.isNullOrBlank() ||
                        trimmedPerson.isNotEmpty()

                    if (parsedPaisa == null) amountError = true
                    if (!validCategory) categoryError = true
                    if (!validPerson) personError = true

                    if (parsedPaisa != null && validCategory && validPerson) {
                        hasSubmitted = true
                        val finalKey = when {
                            !selectedType.requiresCategory -> ""
                            isCustom -> trimmedCustom
                            else -> selectedCategoryKey
                        }
                        val finalCustom = if (isCustom) trimmedCustom else null
                        val shouldAddToExpense = selectedType == TransactionType.BORROW && addToExpense
                        if (onSubmitWithOptions != null) {
                            onSubmitWithOptions(
                                selectedType,
                                parsedPaisa,
                                finalKey,
                                finalCustom,
                                noteText.trim(),
                                selectedDateMillis,
                                selectedAccountId,
                                selectedPersonId,
                                trimmedPerson.ifEmpty { null },
                                shouldAddToExpense
                            )
                        } else {
                            onSubmit(
                                selectedType,
                                parsedPaisa,
                                finalKey,
                                finalCustom,
                                noteText.trim(),
                                selectedDateMillis,
                                selectedAccountId,
                                selectedPersonId,
                                trimmedPerson.ifEmpty { null }
                            )
                        }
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
