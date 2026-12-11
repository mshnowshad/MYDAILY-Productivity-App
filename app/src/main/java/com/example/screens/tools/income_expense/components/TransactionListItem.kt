package com.example.screens.tools.income_expense.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.currency.CurrencyFormatter
import com.example.core.currency.LocalAppCurrency
import com.example.core.localization.LocalAppLanguage
import com.example.screens.tools.income_expense.CategoryUiItem
import com.example.screens.tools.income_expense.PayableUiItem
import com.example.screens.tools.income_expense.PersonUiItem
import com.example.screens.tools.income_expense.ReceivableUiItem
import com.example.screens.tools.income_expense.SettlementStatus
import com.example.screens.tools.income_expense.TransactionType
import com.example.screens.tools.income_expense.TransactionUiItem
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun TransactionListItem(
    item: TransactionUiItem,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    categories: List<CategoryUiItem> = emptyList(),
    persons: List<PersonUiItem> = emptyList(),
    payable: PayableUiItem? = null,
    receivable: ReceivableUiItem? = null,
    onSettleClick: (() -> Unit)? = null,
    onSettlementHistoryClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val currency = LocalAppCurrency.current
    val semantic = MydailyTheme.semanticColors

    val iconBg = when (item.type) {
        TransactionType.INCOME -> semantic.successContainer
        TransactionType.EXPENSE -> semantic.expenseContainer
        TransactionType.BORROW, TransactionType.PAYABLE_REPAYMENT -> semantic.warningContainer
        TransactionType.LEND, TransactionType.RECEIVABLE_COLLECTION -> MaterialTheme.colorScheme.primaryContainer
    }
    val accentColor = when (item.type) {
        TransactionType.INCOME -> semantic.success
        TransactionType.EXPENSE -> semantic.expense
        TransactionType.BORROW, TransactionType.PAYABLE_REPAYMENT -> semantic.warning
        TransactionType.LEND, TransactionType.RECEIVABLE_COLLECTION -> MaterialTheme.colorScheme.primary
    }

    val isDueEntry = item.type.isDueOrigin || item.type.isSettlement
    val resolvedPersonName = remember(item.personId, persons, context) {
        item.personId?.let { pid ->
            persons.firstOrNull { it.id == pid }?.resolveName(context)
        }?.takeIf { it.isNotBlank() }
    }
    val hasNote = item.note.isNotBlank()
    val categoryLabel = item.resolveCategoryLabel(
        context = context,
        categories = categories,
        persons = persons
    )
    val primaryTitle = if (isDueEntry) {
        resolvedPersonName ?: stringResource(R.string.ie_unknown_person)
    } else if (hasNote) {
        item.note
    } else {
        categoryLabel
    }
    val isPrimaryMuted = isDueEntry && resolvedPersonName == null
    val dueTypeLabel = when (item.type) {
        TransactionType.BORROW -> stringResource(R.string.ie_type_borrow)
        TransactionType.LEND -> stringResource(R.string.ie_type_lend)
        TransactionType.PAYABLE_REPAYMENT -> stringResource(R.string.ie_type_repayment)
        TransactionType.RECEIVABLE_COLLECTION -> stringResource(R.string.ie_type_collection)
        else -> ""
    }
    val formattedDate = remember(item.transactionDateMillis, language) {
        SimpleDateFormat("dd MMM yyyy", language.locale).format(Date(item.transactionDateMillis))
    }
    val signedAmount = when {
        item.type.isMoneyIn -> CurrencyFormatter.formatPaisa(
            item.amountPaisa,
            currency = currency,
            includePlusSign = true
        )
        else -> "−${CurrencyFormatter.formatPaisa(item.amountPaisa, currency = currency)}"
    }

    val dueStatus: SettlementStatus? = when (item.type) {
        TransactionType.BORROW -> payable?.status ?: SettlementStatus.UNSETTLED
        TransactionType.LEND -> receivable?.status ?: SettlementStatus.UNSETTLED
        else -> null
    }
    val remainingDuePaisa: Long? = when (item.type) {
        TransactionType.BORROW -> payable?.remainingDuePaisa ?: item.amountPaisa
        TransactionType.LEND -> receivable?.remainingDuePaisa ?: item.amountPaisa
        else -> null
    }

    val shape = MaterialTheme.shapes.medium
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onEditClick)
            .testTag("transaction_item_${item.id}"),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        border = BorderStroke(
            MydailyDimensions.cardBorderWidth,
            semantic.hairlineBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = MydailySpacing.lg,
                    end = MydailySpacing.xs,
                    top = MydailySpacing.md,
                    bottom = MydailySpacing.xs
                ),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.resolveIcon(categories),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(MydailySpacing.md))

            Column(modifier = Modifier.weight(1f)) {
                // 1. Person (for Borrow/Lend) or Note (for Income/Expense) + Amount
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = MydailySpacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = primaryTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isPrimaryMuted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(MydailySpacing.sm))
                    Text(
                        text = signedAmount,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = accentColor,
                        maxLines = 1
                    )
                }

                // 2. Note (below Person for Borrow/Lend when present) OR Category (below Note for Income/Expense when note is present)
                if (isDueEntry) {
                    if (hasNote) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = item.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(end = MydailySpacing.md)
                        )
                    }
                } else if (hasNote) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = MydailySpacing.md)
                    )
                }

                // Type & Settlement status line for Borrow / Lend / Settlements
                if (dueStatus != null && remainingDuePaisa != null) {
                    Spacer(modifier = Modifier.height(3.dp))
                    val remainingText = CurrencyFormatter.formatPaisa(remainingDuePaisa, currency = currency)
                    val originalText = CurrencyFormatter.formatPaisa(item.amountPaisa, currency = currency)
                    val statusLabel = stringResource(dueStatus.labelRes)
                    Text(
                        text = "$dueTypeLabel · ${stringResource(R.string.ie_remaining_due_format, remainingText, originalText)} · $statusLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = MydailySpacing.md)
                    )
                } else if (isDueEntry && dueTypeLabel.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = dueTypeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = MydailySpacing.md)
                    )
                }

                // 3. Date + Edit / Delete actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier
                                .size(MydailyDimensions.minTouchTarget)
                                .testTag("edit_transaction_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.ie_edit_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier
                                .size(MydailyDimensions.minTouchTarget)
                                .testTag("delete_transaction_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.ie_delete_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // 4. Distinct tappable Repay / Collect and History buttons for Borrow / Lend
                val showSettleButton = item.type.isDueOrigin &&
                    remainingDuePaisa != null &&
                    remainingDuePaisa > 0L &&
                    onSettleClick != null
                val showHistoryButton = item.type.isDueOrigin && onSettlementHistoryClick != null
                if (showSettleButton || showHistoryButton) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                end = MydailySpacing.md,
                                top = MydailySpacing.xs,
                                bottom = MydailySpacing.sm
                            ),
                        horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showSettleButton && onSettleClick != null) {
                            FilledTonalButton(
                                onClick = onSettleClick,
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = iconBg,
                                    contentColor = accentColor
                                ),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .testTag("settle_transaction_${item.id}")
                            ) {
                                Text(
                                    text = stringResource(
                                        if (item.type == TransactionType.BORROW) {
                                            R.string.ie_repay_action
                                        } else {
                                            R.string.ie_collect_action
                                        }
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1
                                )
                            }
                        }
                        if (showHistoryButton && onSettlementHistoryClick != null) {
                            OutlinedButton(
                                onClick = onSettlementHistoryClick,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, semantic.hairlineBorder),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .testTag("settlement_history_${item.id}")
                            ) {
                                Text(
                                    text = stringResource(R.string.ie_settlements_action),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
