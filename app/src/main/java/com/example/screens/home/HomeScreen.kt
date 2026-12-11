package com.example.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.components.ScreenHeader
import com.example.screens.home.components.BlockerStatusCard
import com.example.screens.home.components.ClockTimerCard
import com.example.screens.home.components.CustomizeDashboardSheet
import com.example.screens.home.components.EmptyDashboardCard
import com.example.screens.home.components.HabitsProgressCard
import com.example.screens.home.components.MoneyOverviewCard
import com.example.screens.home.components.TasksOverviewCard
import com.example.screens.home.components.WaterReminderCard
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    uiState: HomeDashboardUiState,
    onToggleHabit: (String) -> Unit,
    onToggleBlockerMaster: (Boolean) -> Unit,
    onOpenCustomize: () -> Unit,
    onDismissCustomize: () -> Unit,
    onToggleWidgetVisibility: (DashboardWidgetId) -> Unit,
    onMoveWidgetUp: (DashboardWidgetId) -> Unit,
    onMoveWidgetDown: (DashboardWidgetId) -> Unit,
    onResetWidgetDefaults: () -> Unit,
    onWidgetNavigate: (DashboardWidgetId) -> Unit,
    onQuickFocusClick: () -> Unit,
    modifier: Modifier = Modifier,
    onRefreshTaskSummary: () -> Unit = {}
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshTaskSummary()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    val greetingText = rememberGreetingText()
    val currentDateText = rememberFormattedDate()
    val visibleWidgets = remember(uiState.widgetConfigs) {
        uiState.widgetConfigs.filter { it.isVisible }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val horizontalMargin = if (maxWidth >= MydailyDimensions.widePhoneThreshold) {
            MydailySpacing.xl
        } else {
            MydailySpacing.lg
        }
        val canShowQuickToolsSideBySide = maxWidth >= MydailyDimensions.compactPhoneThreshold

        Column(
            modifier = Modifier
                .widthIn(max = MydailyDimensions.maxContentWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalMargin, vertical = MydailySpacing.lg)
        ) {
            HomeHeader(
                greeting = greetingText,
                dateText = currentDateText,
                onCustomizeClick = onOpenCustomize
            )

            Spacer(modifier = Modifier.height(MydailySpacing.lg))

            if (visibleWidgets.isEmpty()) {
                EmptyDashboardCard(onCustomizeClick = onOpenCustomize)
            } else {
                DashboardWidgetFeed(
                    visibleWidgets = visibleWidgets,
                    uiState = uiState,
                    allowSideBySideQuickTools = canShowQuickToolsSideBySide,
                    onToggleHabit = onToggleHabit,
                    onToggleBlockerMaster = onToggleBlockerMaster,
                    onWidgetNavigate = onWidgetNavigate,
                    onQuickFocusClick = onQuickFocusClick
                )
            }

            Spacer(modifier = Modifier.height(MydailySpacing.lg))
        }
    }

    if (uiState.isCustomizeSheetOpen) {
        CustomizeDashboardSheet(
            widgetConfigs = uiState.widgetConfigs,
            onToggleVisibility = onToggleWidgetVisibility,
            onMoveUp = onMoveWidgetUp,
            onMoveDown = onMoveWidgetDown,
            onResetDefault = onResetWidgetDefaults,
            onDismiss = onDismissCustomize
        )
    }
}

@Composable
private fun HomeHeader(
    greeting: String,
    dateText: String,
    onCustomizeClick: () -> Unit
) {
    ScreenHeader(
        title = greeting,
        subtitle = dateText
    ) {
        OutlinedButton(
            onClick = onCustomizeClick,
            modifier = Modifier
                .size(MydailyDimensions.minTouchTarget)
                .testTag("customize_dashboard_button"),
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp),
            border = BorderStroke(1.dp, MydailyTheme.semanticColors.hairlineBorder)
        ) {
            Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = stringResource(R.string.customize_sheet_title),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun DashboardWidgetFeed(
    visibleWidgets: List<DashboardWidgetConfig>,
    uiState: HomeDashboardUiState,
    allowSideBySideQuickTools: Boolean,
    onToggleHabit: (String) -> Unit,
    onToggleBlockerMaster: (Boolean) -> Unit,
    onWidgetNavigate: (DashboardWidgetId) -> Unit,
    onQuickFocusClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(MydailySpacing.md)) {
        var index = 0
        while (index < visibleWidgets.size) {
            val current = visibleWidgets[index]
            val next = visibleWidgets.getOrNull(index + 1)

            val isQuickToolsPair = allowSideBySideQuickTools && next != null && (
                (current.id == DashboardWidgetId.CLOCK_TIMER && next.id == DashboardWidgetId.WATER_REMINDER) ||
                    (current.id == DashboardWidgetId.WATER_REMINDER && next.id == DashboardWidgetId.CLOCK_TIMER)
                )

            if (isQuickToolsPair && next != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(MydailySpacing.md)
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        SingleWidgetCard(
                            widgetId = current.id,
                            uiState = uiState,
                            onToggleHabit = onToggleHabit,
                            onToggleBlockerMaster = onToggleBlockerMaster,
                            onWidgetNavigate = onWidgetNavigate,
                            onQuickFocusClick = onQuickFocusClick,
                            modifier = Modifier.fillMaxHeight()
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        SingleWidgetCard(
                            widgetId = next.id,
                            uiState = uiState,
                            onToggleHabit = onToggleHabit,
                            onToggleBlockerMaster = onToggleBlockerMaster,
                            onWidgetNavigate = onWidgetNavigate,
                            onQuickFocusClick = onQuickFocusClick,
                            modifier = Modifier.fillMaxHeight()
                        )
                    }
                }
                index += 2
            } else {
                SingleWidgetCard(
                    widgetId = current.id,
                    uiState = uiState,
                    onToggleHabit = onToggleHabit,
                    onToggleBlockerMaster = onToggleBlockerMaster,
                    onWidgetNavigate = onWidgetNavigate,
                    onQuickFocusClick = onQuickFocusClick
                )
                index += 1
            }
        }
    }
}

@Composable
private fun SingleWidgetCard(
    widgetId: DashboardWidgetId,
    uiState: HomeDashboardUiState,
    onToggleHabit: (String) -> Unit,
    onToggleBlockerMaster: (Boolean) -> Unit,
    onWidgetNavigate: (DashboardWidgetId) -> Unit,
    onQuickFocusClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (widgetId) {
        DashboardWidgetId.MONEY -> MoneyOverviewCard(
            balance = uiState.currentBalanceFormatted,
            income = uiState.allIncomeFormatted,
            expense = uiState.allExpenseFormatted,
            due = uiState.allDueFormatted,
            receivable = uiState.allReceivableFormatted,
            onClick = { onWidgetNavigate(DashboardWidgetId.MONEY) },
            modifier = modifier
        )

        DashboardWidgetId.TASKS -> TasksOverviewCard(
            todayCount = uiState.tasksTodayCount,
            pendingCount = uiState.tasksPendingCount,
            pendingTaskTitles = uiState.pendingTaskTitles,
            onClick = { onWidgetNavigate(DashboardWidgetId.TASKS) },
            modifier = modifier
        )

        DashboardWidgetId.HABITS -> HabitsProgressCard(
            habits = uiState.sampleHabits,
            completedCount = uiState.completedHabitsCount,
            totalCount = uiState.totalHabitsCount,
            progressFraction = uiState.habitProgressFraction,
            onToggleHabit = onToggleHabit,
            onCardClick = { onWidgetNavigate(DashboardWidgetId.HABITS) },
            modifier = modifier
        )

        DashboardWidgetId.CLOCK_TIMER -> ClockTimerCard(
            focusMinutesToday = uiState.focusMinutesToday,
            onCardClick = { onWidgetNavigate(DashboardWidgetId.CLOCK_TIMER) },
            onQuickFocusClick = onQuickFocusClick,
            modifier = modifier
        )

        DashboardWidgetId.WATER_REMINDER -> WaterReminderCard(
            waterStatus = uiState.waterStatus,
            nextInMinutes = uiState.nextWaterInMinutes,
            quietUntilLabel = uiState.waterQuietUntilLabel,
            onCardClick = { onWidgetNavigate(DashboardWidgetId.WATER_REMINDER) },
            modifier = modifier
        )

        DashboardWidgetId.SHORTS_BLOCKER -> BlockerStatusCard(
            isEnabled = uiState.blockerMasterEnabled,
            activePlatforms = uiState.activePlatforms,
            totalPlatformCount = uiState.totalPlatformCount,
            onToggleEnabled = onToggleBlockerMaster,
            onCardClick = { onWidgetNavigate(DashboardWidgetId.SHORTS_BLOCKER) },
            modifier = modifier
        )
    }
}

@Composable
private fun rememberGreetingText(): String {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    return when (hour) {
        in 5..11 -> stringResource(R.string.greeting_morning)
        in 12..16 -> stringResource(R.string.greeting_afternoon)
        else -> stringResource(R.string.greeting_evening)
    }
}

@Composable
private fun rememberFormattedDate(): String {
    val language = com.example.core.localization.LocalAppLanguage.current
    return remember(language) {
        SimpleDateFormat("EEEE, MMM d", language.locale).format(Date())
    }
}
