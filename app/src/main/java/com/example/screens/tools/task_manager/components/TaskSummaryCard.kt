package com.example.screens.tools.task_manager.components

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
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.WarningAmber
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
import com.example.screens.tools.task_manager.TaskBucketCounts
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme

@Composable
fun TaskSummaryCard(
    counts: TaskBucketCounts,
    modifier: Modifier = Modifier
) {
    val semantic = MydailyTheme.semanticColors
    val cardShape = MaterialTheme.shapes.large

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .testTag("tm_summary_card"),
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
                            imageVector = Icons.Outlined.TaskAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(MydailySpacing.sm))
                    Text(
                        text = stringResource(R.string.tm_summary_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (counts.completedCount > 0) {
                        semantic.successContainer
                    } else {
                        semantic.surfaceContainer
                    }
                ) {
                    Text(
                        text = stringResource(R.string.tm_completed_pill_format, counts.completedCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (counts.completedCount > 0) {
                            semantic.success
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(MydailySpacing.sm))

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
            ) {
                Text(
                    text = counts.activeTodayAndOverdueCount.toString(),
                    style = MaterialTheme.typography.displayLarge,
                    color = if (counts.overdueCount > 0) {
                        semantic.expense
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    modifier = Modifier.testTag("tm_due_now_count_text")
                )
                Text(
                    text = stringResource(R.string.tm_summary_due_now_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(MydailySpacing.lg))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.md)
            ) {
                TaskSummaryTile(
                    label = stringResource(R.string.tm_bucket_today),
                    valueText = stringResource(R.string.tm_tasks_count_format, counts.todayCount),
                    icon = Icons.Outlined.Today,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tm_summary_today_tile")
                )
                TaskSummaryTile(
                    label = stringResource(R.string.tm_bucket_overdue),
                    valueText = stringResource(R.string.tm_tasks_count_format, counts.overdueCount),
                    icon = Icons.Outlined.WarningAmber,
                    containerColor = if (counts.overdueCount > 0) {
                        semantic.expenseContainer
                    } else {
                        semantic.surfaceContainer
                    },
                    contentColor = if (counts.overdueCount > 0) {
                        semantic.expense
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tm_summary_overdue_tile")
                )
            }

            Spacer(modifier = Modifier.height(MydailySpacing.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.md)
            ) {
                TaskSummaryTile(
                    label = stringResource(R.string.tm_bucket_tomorrow),
                    valueText = stringResource(R.string.tm_tasks_count_format, counts.tomorrowCount),
                    icon = Icons.Outlined.Event,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tm_summary_tomorrow_tile")
                )
                TaskSummaryTile(
                    label = stringResource(R.string.tm_bucket_next_7_days),
                    valueText = stringResource(R.string.tm_tasks_count_format, counts.next7DaysTotalCount),
                    icon = Icons.Outlined.DateRange,
                    containerColor = semantic.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tm_summary_next7_tile")
                )
            }
        }
    }
}

@Composable
private fun TaskSummaryTile(
    label: String,
    valueText: String,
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
        Column(modifier = Modifier.padding(MydailySpacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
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
                text = valueText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
