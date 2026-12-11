package com.example.screens.home.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.components.CardHeaderRow
import com.example.components.MydailyDashboardCard
import com.example.screens.home.SampleHabitItem
import com.example.screens.home.WaterStatusMode
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoneyOverviewCard(
    balance: String,
    income: String,
    expense: String,
    due: String,
    receivable: String = "৳0",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MydailyTheme.semanticColors
    MydailyDashboardCard(
        modifier = modifier.testTag("money_dashboard_card"),
        onClick = onClick
    ) {
        CardHeaderRow(
            icon = Icons.Outlined.AccountBalanceWallet,
            title = stringResource(R.string.widget_money_title)
        )
        Spacer(modifier = Modifier.height(MydailySpacing.md))
        Text(
            text = stringResource(R.string.money_current_balance_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(MydailySpacing.xs))
        Text(
            text = balance,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("home_net_balance_text")
        )
        Spacer(modifier = Modifier.height(MydailySpacing.md))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
        ) {
            StatusAmountPill(
                text = stringResource(R.string.money_income_chip_format, income),
                containerColor = semantic.successContainer,
                contentColor = semantic.success,
                modifier = Modifier.testTag("home_all_income_pill")
            )
            StatusAmountPill(
                text = stringResource(R.string.money_spent_chip_format, expense),
                containerColor = semantic.expenseContainer,
                contentColor = semantic.expense,
                modifier = Modifier.testTag("home_all_expense_pill")
            )
            StatusAmountPill(
                text = stringResource(R.string.money_due_chip_format, due),
                containerColor = semantic.warningContainer,
                contentColor = semantic.warning,
                modifier = Modifier.testTag("home_all_due_pill")
            )
            StatusAmountPill(
                text = stringResource(R.string.money_receivable_chip_format, receivable),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.testTag("home_all_receivable_pill")
            )
        }
    }
}

@Composable
private fun StatusAmountPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksOverviewCard(
    todayCount: Int,
    pendingCount: Int,
    pendingTaskTitles: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MydailyTheme.semanticColors
    MydailyDashboardCard(
        modifier = modifier.testTag("tasks_dashboard_card"),
        onClick = onClick
    ) {
        CardHeaderRow(
            icon = Icons.Outlined.TaskAlt,
            title = stringResource(R.string.widget_tasks_title)
        )
        Spacer(modifier = Modifier.height(MydailySpacing.md))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
        ) {
            StatusAmountPill(
                text = stringResource(R.string.home_tasks_today_chip_format, todayCount),
                containerColor = if (todayCount > 0) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    semantic.surfaceContainer
                },
                contentColor = if (todayCount > 0) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.testTag("home_tasks_today_pill")
            )
            StatusAmountPill(
                text = stringResource(R.string.home_tasks_pending_chip_format, pendingCount),
                containerColor = if (pendingCount > 0) {
                    semantic.warningContainer
                } else {
                    semantic.successContainer
                },
                contentColor = if (pendingCount > 0) {
                    semantic.warning
                } else {
                    semantic.success
                },
                modifier = Modifier.testTag("home_tasks_pending_pill")
            )
        }
        Spacer(modifier = Modifier.height(MydailySpacing.md))
        if (pendingTaskTitles.isEmpty()) {
            Text(
                text = stringResource(R.string.home_tasks_empty_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("home_tasks_empty_text")
            )
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(MydailySpacing.xs),
                modifier = Modifier.fillMaxWidth()
            ) {
                pendingTaskTitles.take(3).forEachIndexed { index, title ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_task_preview_item_$index"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(MydailySpacing.sm))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(MydailySpacing.md))
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("home_tasks_view_all_button"),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = stringResource(R.string.home_tasks_view_all),
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitsProgressCard(
    habits: List<SampleHabitItem>,
    completedCount: Int,
    totalCount: Int,
    progressFraction: Float,
    onToggleHabit: (String) -> Unit,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "habit_progress"
    )

    MydailyDashboardCard(
        modifier = modifier.testTag("habits_dashboard_card"),
        onClick = onCardClick
    ) {
        CardHeaderRow(
            icon = Icons.Outlined.CheckCircle,
            title = stringResource(R.string.widget_habits_title),
            trailingText = stringResource(R.string.habits_progress_format, completedCount, totalCount),
            showChevron = false
        )
        Spacer(modifier = Modifier.height(MydailySpacing.md))
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MydailyTheme.semanticColors.surfaceContainer,
            strokeCap = StrokeCap.Round
        )
        Spacer(modifier = Modifier.height(MydailySpacing.md))
        if (habits.isEmpty()) {
            Text(
                text = stringResource(R.string.habits_empty_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm),
                verticalArrangement = Arrangement.spacedBy(MydailySpacing.xs)
            ) {
                habits.take(4).forEach { habit ->
                    FilterChip(
                        selected = habit.isCompleted,
                        onClick = { onToggleHabit(habit.id) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("habit_chip_${habit.id}"),
                        label = {
                            Text(
                                text = habit.title,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (habit.isCompleted) {
                                    Icons.Outlined.CheckCircle
                                } else {
                                    Icons.Outlined.RadioButtonUnchecked
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                            containerColor = MydailyTheme.semanticColors.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            iconColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = null
                    )
                }
            }
        }
    }
}

@Composable
fun ClockTimerCard(
    focusMinutesToday: Int,
    onCardClick: () -> Unit,
    onQuickFocusClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MydailyDashboardCard(
        modifier = modifier.testTag("clock_dashboard_card"),
        onClick = onCardClick
    ) {
        CardHeaderRow(
            icon = Icons.Outlined.Timer,
            title = stringResource(R.string.widget_clock_title),
            showChevron = false
        )
        Spacer(modifier = Modifier.height(MydailySpacing.sm))
        Text(
            text = stringResource(R.string.clock_focus_summary_format, focusMinutesToday),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(MydailySpacing.md))
        Button(
            onClick = onQuickFocusClick,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("quick_focus_button"),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text(
                text = stringResource(R.string.clock_quick_focus_cta),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
    }
}

@Composable
fun WaterReminderCard(
    waterStatus: WaterStatusMode,
    nextInMinutes: Int,
    quietUntilLabel: String,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MydailyTheme.semanticColors
    val (badgeLabel, badgeContainer, badgeContent, subtitle) = when (waterStatus) {
        WaterStatusMode.ACTIVE -> Quad(
            stringResource(R.string.water_status_active),
            semantic.successContainer,
            semantic.success,
            stringResource(R.string.water_next_in_format, nextInMinutes)
        )
        WaterStatusMode.SLEEPING -> Quad(
            stringResource(R.string.water_status_sleeping),
            semantic.warningContainer,
            semantic.warning,
            stringResource(R.string.water_quiet_until_format, quietUntilLabel)
        )
        WaterStatusMode.PAUSED -> Quad(
            stringResource(R.string.water_status_off),
            semantic.surfaceContainer,
            MaterialTheme.colorScheme.onSurfaceVariant,
            stringResource(R.string.water_status_off)
        )
    }

    MydailyDashboardCard(
        modifier = modifier.testTag("water_dashboard_card"),
        onClick = onCardClick
    ) {
        CardHeaderRow(
            icon = Icons.Outlined.WaterDrop,
            title = stringResource(R.string.widget_water_title),
            showChevron = false
        )
        Spacer(modifier = Modifier.height(MydailySpacing.md))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = badgeContainer
        ) {
            Text(
                text = badgeLabel,
                style = MaterialTheme.typography.labelMedium,
                color = badgeContent,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(MydailySpacing.sm))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(MydailySpacing.xs))
    }
}

@Composable
fun BlockerStatusCard(
    isEnabled: Boolean,
    activePlatforms: List<String>,
    totalPlatformCount: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summaryText = if (isEnabled && activePlatforms.isNotEmpty()) {
        stringResource(
            R.string.blocker_active_summary_format,
            activePlatforms.size,
            totalPlatformCount,
            activePlatforms.joinToString(", ")
        )
    } else {
        stringResource(R.string.blocker_paused_summary)
    }

    MydailyDashboardCard(
        modifier = modifier.testTag("blocker_dashboard_card"),
        onClick = onCardClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isEnabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MydailyTheme.semanticColors.surfaceContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = if (isEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(MydailySpacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.widget_blocker_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(MydailySpacing.sm))
            Switch(
                checked = isEnabled,
                onCheckedChange = onToggleEnabled,
                modifier = Modifier.testTag("blocker_master_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
fun EmptyDashboardCard(
    onCustomizeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MydailyDashboardCard(modifier = modifier.testTag("empty_dashboard_card")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = MydailySpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MydailyTheme.semanticColors.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.DashboardCustomize,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(MydailySpacing.md))
            Text(
                text = stringResource(R.string.home_all_hidden_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(MydailySpacing.xs))
            Text(
                text = stringResource(R.string.home_all_hidden_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(MydailySpacing.lg))
            Button(
                onClick = onCustomizeClick,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("empty_state_customize_button"),
                shape = CircleShape
            ) {
                Text(text = stringResource(R.string.customize_sheet_title))
            }
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
