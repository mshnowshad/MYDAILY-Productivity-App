package com.example.screens.tools.task_manager.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.localization.LocalAppLanguage
import com.example.screens.tools.task_manager.TaskDateBucket
import com.example.screens.tools.task_manager.TaskPriority
import com.example.screens.tools.task_manager.TaskUiItem
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskItemCard(
    item: TaskUiItem,
    bucket: TaskDateBucket,
    onToggleComplete: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onRescheduleToday: () -> Unit,
    onRescheduleTomorrow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalAppLanguage.current
    val semantic = MydailyTheme.semanticColors
    val cardShape = MaterialTheme.shapes.medium

    val formattedDate = remember(item.dueDateMillis, language) {
        SimpleDateFormat("dd MMM yyyy", language.locale).format(Date(item.dueDateMillis))
    }

    val isOverdueActive = !item.isCompleted && bucket == TaskDateBucket.OVERDUE
    val dueBg = when {
        item.isCompleted -> semantic.surfaceContainer
        isOverdueActive -> semantic.expenseContainer
        bucket == TaskDateBucket.TODAY -> MaterialTheme.colorScheme.primaryContainer
        else -> semantic.surfaceContainer
    }
    val dueFg = when {
        item.isCompleted -> MaterialTheme.colorScheme.onSurfaceVariant
        isOverdueActive -> semantic.expense
        bucket == TaskDateBucket.TODAY -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val dueBadgeText = when {
        item.isCompleted -> formattedDate
        bucket == TaskDateBucket.OVERDUE -> stringResource(R.string.tm_due_badge_overdue_format, formattedDate)
        bucket == TaskDateBucket.TODAY -> stringResource(R.string.tm_due_badge_today_format, formattedDate)
        bucket == TaskDateBucket.TOMORROW -> stringResource(R.string.tm_due_badge_tomorrow_format, formattedDate)
        else -> formattedDate
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onEditClick)
            .testTag("tm_task_card_${item.id}"),
        shape = cardShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        border = BorderStroke(
            MydailyDimensions.cardBorderWidth,
            if (isOverdueActive) semantic.expense.copy(alpha = 0.35f) else semantic.hairlineBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = MydailySpacing.xs,
                    end = MydailySpacing.xs,
                    top = MydailySpacing.xs,
                    bottom = MydailySpacing.xs
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                IconButton(
                    onClick = onToggleComplete,
                    modifier = Modifier
                        .size(MydailyDimensions.minTouchTarget)
                        .testTag("tm_toggle_complete_${item.id}")
                ) {
                    Icon(
                        imageVector = if (item.isCompleted) {
                            Icons.Filled.CheckCircle
                        } else {
                            Icons.Outlined.RadioButtonUnchecked
                        },
                        contentDescription = stringResource(
                            if (item.isCompleted) R.string.tm_mark_incomplete_cd else R.string.tm_mark_complete_cd
                        ),
                        tint = when {
                            item.isCompleted -> semantic.success
                            isOverdueActive -> semantic.expense
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 10.dp, end = MydailySpacing.sm)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (item.isCompleted) {
                                TextDecoration.LineThrough
                            } else {
                                TextDecoration.None
                            }
                        ),
                        color = if (item.isCompleted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (item.note.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = item.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(MydailySpacing.sm))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(MydailySpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(MydailySpacing.xs)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = dueBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = dueFg,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = dueBadgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = dueFg,
                                    maxLines = 1
                                )
                            }
                        }

                        item.priority?.let { priority ->
                            val (prioBg, prioFg) = when (priority) {
                                TaskPriority.HIGH -> semantic.expenseContainer to semantic.expense
                                TaskPriority.MEDIUM -> semantic.warningContainer to semantic.warning
                                TaskPriority.LOW -> semantic.surfaceContainer to MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = prioBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Flag,
                                        contentDescription = null,
                                        tint = prioFg,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(priority.labelRes),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = prioFg,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = MydailySpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (!item.isCompleted) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(MydailySpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (bucket != TaskDateBucket.TODAY) {
                            FilledTonalButton(
                                onClick = onRescheduleToday,
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .testTag("tm_reschedule_today_${item.id}")
                            ) {
                                Text(
                                    text = stringResource(R.string.tm_quick_move_today),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1
                                )
                            }
                        }
                        if (bucket != TaskDateBucket.TOMORROW) {
                            OutlinedButton(
                                onClick = onRescheduleTomorrow,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, semantic.hairlineBorder),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .testTag("tm_reschedule_tomorrow_${item.id}")
                            ) {
                                Text(
                                    text = stringResource(R.string.tm_quick_move_tomorrow),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier
                            .size(MydailyDimensions.minTouchTarget)
                            .testTag("tm_edit_task_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.tm_edit_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(MydailyDimensions.minTouchTarget)
                            .testTag("tm_delete_task_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.tm_delete_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
