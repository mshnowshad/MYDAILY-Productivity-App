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
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val currency = LocalAppCurrency.current
    val semantic = MydailyTheme.semanticColors
    val primaryNote = item.note.ifBlank { stringResource(R.string.ie_no_note_fallback) }
    val categoryLabel = item.resolveCategoryLabel(context)
    val amountText = when {
        item.isDue -> CurrencyFormatter.formatPaisa(item.amountPaisa, currency = currency)
        item.type == TransactionType.INCOME -> CurrencyFormatter.formatPaisa(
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
            Text(
                text = stringResource(R.string.ie_delete_dialog_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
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
                            text = primaryNote,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$categoryLabel · $amountText",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = when {
                                item.isDue -> semantic.warning
                                item.type == TransactionType.INCOME -> semantic.success
                                else -> semantic.expense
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
        },
        confirmButton = {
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
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("ie_cancel_delete_button")
            ) {
                Text(stringResource(R.string.ie_cancel_button))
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
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.ie_cancel_button))
            }
        }
    ) {
        DateRangePicker(
            state = state,
            modifier = Modifier.height(420.dp)
        )
    }
}
