package com.example.screens.tools.income_expense.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.currency.CurrencyFormatter
import com.example.core.currency.LocalAppCurrency
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.WithActiveAppLanguage
import com.example.screens.tools.income_expense.CategoryUiItem
import com.example.screens.tools.income_expense.PersonUiItem
import com.example.screens.tools.income_expense.TransactionType
import com.example.screens.tools.income_expense.TransactionUiItem
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun TransactionDeleteDialog(
    item: TransactionUiItem,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit,
    categories: List<CategoryUiItem> = emptyList(),
    persons: List<PersonUiItem> = emptyList()
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val currency = LocalAppCurrency.current
    val semantic = MydailyTheme.semanticColors
    val isDueEntry = item.type.isDueOrigin || item.type.isSettlement
    val resolvedPersonName = remember(item.personId, persons, context) {
        item.personId?.let { pid ->
            persons.firstOrNull { it.id == pid }?.resolveName(context)
        }?.takeIf { it.isNotBlank() }
    }
    val hasNote = item.note.isNotBlank()
    val categoryLabel = item.resolveCategoryLabel(context, categories, persons)
    val primaryTitle = if (isDueEntry) {
        resolvedPersonName ?: stringResource(R.string.ie_unknown_person)
    } else if (hasNote) {
        item.note
    } else {
        categoryLabel
    }
    val dueTypeLabel = when (item.type) {
        TransactionType.BORROW -> stringResource(R.string.ie_type_borrow)
        TransactionType.LEND -> stringResource(R.string.ie_type_lend)
        TransactionType.PAYABLE_REPAYMENT -> stringResource(R.string.ie_type_repayment)
        TransactionType.RECEIVABLE_COLLECTION -> stringResource(R.string.ie_type_collection)
        else -> categoryLabel
    }
    val amountText = when {
        item.type.isMoneyIn -> CurrencyFormatter.formatPaisa(
            item.amountPaisa,
            currency = currency,
            includePlusSign = true
        )
        else -> "−${CurrencyFormatter.formatPaisa(item.amountPaisa, currency = currency)}"
    }
    val formattedDate = remember(item.transactionDateMillis, language) {
        SimpleDateFormat("dd MMM yyyy", language.locale).format(Date(item.transactionDateMillis))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            WithActiveAppLanguage {
                Text(
                    text = stringResource(R.string.ie_delete_dialog_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        },
        text = {
            WithActiveAppLanguage {
                Column(verticalArrangement = Arrangement.spacedBy(MydailySpacing.sm)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(MydailySpacing.md)
                        ) {
                            Text(
                                text = primaryTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (isDueEntry && hasNote) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isDueEntry) {
                                    "$dueTypeLabel · $amountText"
                                } else if (hasNote) {
                                    "$categoryLabel · $amountText"
                                } else {
                                    amountText
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = when (item.type) {
                                    TransactionType.INCOME -> semantic.success
                                    TransactionType.EXPENSE -> semantic.expense
                                    TransactionType.BORROW, TransactionType.PAYABLE_REPAYMENT -> semantic.warning
                                    TransactionType.LEND, TransactionType.RECEIVABLE_COLLECTION -> MaterialTheme.colorScheme.primary
                                }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formattedDate,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.ie_delete_dialog_warning),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            WithActiveAppLanguage {
                Button(
                    onClick = onConfirmDelete,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.expense,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("ie_confirm_delete_button")
                ) {
                    Text(stringResource(R.string.ie_delete_confirm_button))
                }
            }
        },
        dismissButton = {
            WithActiveAppLanguage {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("ie_cancel_delete_button")
                ) {
                    Text(stringResource(R.string.ie_cancel_button))
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomDateRangeDialog(
    initialStartMillis: Long?,
    initialEndMillis: Long?,
    onConfirmRange: (Long, Long) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialStartMillis,
        initialSelectedEndDateMillis = initialEndMillis
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            WithActiveAppLanguage {
                TextButton(
                    onClick = {
                        val start = state.selectedStartDateMillis
                        val end = state.selectedEndDateMillis ?: start
                        if (start != null && end != null) {
                            onConfirmRange(start, end)
                        } else {
                            onDismiss()
                        }
                    }
                ) {
                    Text(stringResource(R.string.customize_done))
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
    ) {
        WithActiveAppLanguage {
            DateRangePicker(
                state = state,
                modifier = Modifier.height(420.dp)
            )
        }
    }
}
