package com.example.screens.tools.income_expense.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.currency.CurrencyFormatter
import com.example.core.currency.LocalAppCurrency
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme

@Composable
fun TransactionSummaryCard(
    totalIncomePaisa: Long,
    totalExpensePaisa: Long,
    totalDuePaisa: Long,
    netBalancePaisa: Long,
    entryCount: Int,
    modifier: Modifier = Modifier
) {
    val semantic = MydailyTheme.semanticColors
    val currency = LocalAppCurrency.current
    val cardShape = MaterialTheme.shapes.large

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .testTag("ie_summary_card"),
        shape = cardShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        border = BorderStroke(
            MydailyDimensions.cardBorderWidth,
            semantic.hairlineBorder
        )
    ) {
        Column(modifier = Modifier.padding(MydailySpacing.lg)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(MydailySpacing.sm))
                    Text(
                        text = stringResource(R.string.ie_net_balance_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = semantic.surfaceContainer
                ) {
                    Text(
                        text = stringResource(R.string.ie_entry_count_format, entryCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(MydailySpacing.sm))

            Text(
                text = CurrencyFormatter.formatPaisa(netBalancePaisa, currency = currency),
                style = MaterialTheme.typography.displayLarge,
                color = if (netBalancePaisa < 0L) semantic.expense else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("ie_net_balance_text")
            )

            Spacer(modifier = Modifier.height(MydailySpacing.lg))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.md)
            ) {
                SummaryStatTile(
                    label = stringResource(R.string.ie_total_income_label),
                    amountText = CurrencyFormatter.formatPaisa(
                        totalIncomePaisa,
                        currency = currency,
                        includePlusSign = true
                    ),
                    icon = Icons.Outlined.ArrowDownward,
                    containerColor = semantic.successContainer,
                    contentColor = semantic.success,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ie_total_income_tile")
                )
                SummaryStatTile(
                    label = stringResource(R.string.ie_total_expense_label),
                    amountText = "-${CurrencyFormatter.formatPaisa(totalExpensePaisa, currency = currency)}",
                    icon = Icons.Outlined.ArrowUpward,
                    containerColor = semantic.expenseContainer,
                    contentColor = semantic.expense,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ie_total_expense_tile")
                )
            }

            Spacer(modifier = Modifier.height(MydailySpacing.sm))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ie_total_due_tile"),
                shape = RoundedCornerShape(14.dp),
                color = semantic.warningContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = semantic.warning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.ie_total_due_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = semantic.warning,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = CurrencyFormatter.formatPaisa(totalDuePaisa, currency = currency),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = semantic.warning,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    amountText: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = containerColor
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
