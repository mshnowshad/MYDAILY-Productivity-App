package com.example.screens.tools.tasbih

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.components.MydailyDashboardCard
import com.example.components.SectionHeader
import com.example.screens.tools.tasbih.data.TasbihSessionEntity
import com.example.screens.tools.tasbih.data.TasbihSessionStatus
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme

@Composable
fun TasbihHistoryScreen(
    uiState: TasbihHistoryUiState,
    onSelectMode: (TasbihHistoryMode) -> Unit,
    onSelectDate: (String) -> Unit,
    onClearSelectedDate: () -> Unit,
    onSessionClick: (String) -> Unit,
    onRefreshDay: () -> Unit,
    onRetry: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshDay()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val selectedGroup = uiState.selectedDateGroup
    val titleText = if (selectedGroup != null) {
        TasbihHistoryHelper.formatSessionDateLabel(selectedGroup.sessionDate)
    } else {
        stringResource(R.string.tasbih_history_title)
    }
    val subtitleText = if (selectedGroup != null) {
        val sessionCountLabel = if (selectedGroup.sessionCount == 1) {
            stringResource(R.string.tasbih_history_session_count_one)
        } else {
            stringResource(R.string.tasbih_history_session_count_many, selectedGroup.sessionCount)
        }
        stringResource(
            R.string.tasbih_history_date_summary_format,
            selectedGroup.totalCounts,
            sessionCountLabel
        )
    } else {
        stringResource(R.string.tasbih_history_subtitle)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("tasbih_history_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val horizontalMargin = if (maxWidth >= MydailyDimensions.widePhoneThreshold) {
                MydailySpacing.xl
            } else {
                MydailySpacing.lg
            }

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = MydailyDimensions.maxContentWidth)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = horizontalMargin,
                    vertical = MydailySpacing.md
                ),
                verticalArrangement = Arrangement.spacedBy(MydailySpacing.md)
            ) {
                item(key = "header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (selectedGroup != null) {
                                    onClearSelectedDate()
                                } else {
                                    onBackClick()
                                }
                            },
                            modifier = Modifier
                                .size(MydailyDimensions.minTouchTarget)
                                .testTag("tasbih_history_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.tasbih_back_cd),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.width(MydailySpacing.xs))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                when {
                    uiState.isLoading -> {
                        item(key = "loading") {
                            MydailyDashboardCard(modifier = Modifier.testTag("tasbih_history_loading")) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = MydailySpacing.xl),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(MydailySpacing.md)
                                ) {
                                    CircularProgressIndicator()
                                    Text(
                                        text = stringResource(R.string.tasbih_history_loading),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    uiState.errorRes != null -> {
                        item(key = "error") {
                            MydailyDashboardCard(modifier = Modifier.testTag("tasbih_history_error")) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = MydailySpacing.lg),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.tasbih_history_error_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(uiState.errorRes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(MydailySpacing.xs))
                                    Button(
                                        onClick = onRetry,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .heightIn(min = MydailyDimensions.minTouchTarget)
                                            .testTag("tasbih_history_retry_button")
                                    ) {
                                        Text(stringResource(R.string.tasbih_retry_button))
                                    }
                                }
                            }
                        }
                    }

                    uiState.isEmpty -> {
                        item(key = "empty") {
                            MydailyDashboardCard(modifier = Modifier.testTag("tasbih_history_empty")) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = MydailySpacing.xl),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.tasbih_history_empty_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.tasbih_history_empty_body),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    selectedGroup != null -> {
                        item(key = "all_dates_bar") {
                            OutlinedButton(
                                onClick = onClearSelectedDate,
                                shape = CircleShape,
                                modifier = Modifier
                                    .heightIn(min = MydailyDimensions.minTouchTarget)
                                    .testTag("tasbih_history_all_dates_button")
                            ) {
                                Text(stringResource(R.string.tasbih_history_all_dates_button))
                            }
                        }
                        item(key = "selected_date_header") {
                            SectionHeader(
                                title = stringResource(R.string.tasbih_history_tab_sessions)
                            )
                        }
                        items(
                            items = selectedGroup.sessions,
                            key = { "day_session_${it.id}" }
                        ) { session ->
                            SessionHistoryCard(
                                session = session,
                                onClick = { onSessionClick(session.id) }
                            )
                        }
                    }

                    else -> {
                        item(key = "mode_chips") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
                            ) {
                                FilterChip(
                                    selected = uiState.mode == TasbihHistoryMode.DAILY,
                                    onClick = { onSelectMode(TasbihHistoryMode.DAILY) },
                                    label = { Text(stringResource(R.string.tasbih_history_tab_daily)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = MydailyDimensions.minTouchTarget)
                                        .testTag("tasbih_history_tab_daily")
                                )
                                FilterChip(
                                    selected = uiState.mode == TasbihHistoryMode.SESSIONS,
                                    onClick = { onSelectMode(TasbihHistoryMode.SESSIONS) },
                                    label = { Text(stringResource(R.string.tasbih_history_tab_sessions)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = MydailyDimensions.minTouchTarget)
                                        .testTag("tasbih_history_tab_sessions")
                                )
                            }
                        }

                        if (uiState.mode == TasbihHistoryMode.DAILY) {
                            items(
                                items = uiState.dailyGroups,
                                key = { "daily_${it.sessionDate}" }
                            ) { group ->
                                DailyHistoryCard(
                                    group = group,
                                    isToday = group.sessionDate == uiState.todayDateKey,
                                    onClick = { onSelectDate(group.sessionDate) }
                                )
                            }
                        } else {
                            items(
                                items = uiState.allSessions,
                                key = { "session_${it.id}" }
                            ) { session ->
                                SessionHistoryCard(
                                    session = session,
                                    onClick = { onSessionClick(session.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyHistoryCard(
    group: TasbihDailyHistoryGroup,
    isToday: Boolean,
    onClick: () -> Unit
) {
    val semantic = MydailyTheme.semanticColors
    val dateLabel = TasbihHistoryHelper.formatSessionDateLabel(group.sessionDate)
    val sessionsText = if (group.sessionCount == 1) {
        stringResource(R.string.tasbih_history_session_count_one)
    } else {
        stringResource(R.string.tasbih_history_session_count_many, group.sessionCount)
    }
    val cardCd = stringResource(R.string.tasbih_history_date_card_cd, dateLabel)

    MydailyDashboardCard(
        modifier = Modifier
            .semantics { contentDescription = cardCd }
            .testTag("tasbih_history_date_${group.sessionDate}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(MydailySpacing.md))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MydailySpacing.xs)
                ) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isToday) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = semantic.successContainer
                        ) {
                            Text(
                                text = stringResource(R.string.tasbih_history_today_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.success,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(
                        R.string.tasbih_history_date_summary_format,
                        group.totalCounts,
                        sessionsText
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)) {
                    if (group.completedCount > 0) {
                        Text(
                            text = stringResource(
                                R.string.tasbih_history_completed_breakdown_format,
                                group.completedCount
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.success
                        )
                    }
                    if (group.unfinishedCount > 0) {
                        Text(
                            text = stringResource(
                                R.string.tasbih_history_unfinished_breakdown_format,
                                group.unfinishedCount
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (group.resetCount > 0) {
                        Text(
                            text = stringResource(
                                R.string.tasbih_history_reset_breakdown_format,
                                group.resetCount
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun SessionHistoryCard(
    session: TasbihSessionEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MydailyTheme.semanticColors
    val status = TasbihSessionStatus.fromName(session.status)
    val cardCd = stringResource(
        R.string.tasbih_history_session_card_cd,
        session.tasbihNameSnapshot,
        session.currentCount,
        session.selectedTarget
    )
    val dateLabel = TasbihHistoryHelper.formatSessionDateLabel(session.sessionDate)
    val startTimeLabel = TasbihHistoryHelper.formatTime(session.startedAt)
    val completedTimeLabel = session.completedAt?.let { TasbihHistoryHelper.formatTime(it) }

    MydailyDashboardCard(
        modifier = modifier
            .semantics { contentDescription = cardCd }
            .testTag("tasbih_history_session_${session.id}"),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(MydailySpacing.xs)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = session.tasbihNameSnapshot,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(MydailySpacing.sm))
                TasbihSessionStatusBadge(status = status)
            }

            if (session.tasbihId == null) {
                Text(
                    text = stringResource(R.string.tasbih_history_deleted_item_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!session.arabicTextSnapshot.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(semantic.surfaceContainer)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = session.arabicTextSnapshot,
                            style = MaterialTheme.typography.titleMedium.copy(
                                textDirection = TextDirection.Rtl
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(
                        R.string.tasbih_counter_progress_format,
                        session.currentCount,
                        session.selectedTarget
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.md)
            ) {
                Text(
                    text = stringResource(R.string.tasbih_history_started_at_format, startTimeLabel),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (completedTimeLabel != null) {
                    Text(
                        text = stringResource(R.string.tasbih_history_completed_at_format, completedTimeLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.success
                    )
                }
            }

            if (status == TasbihSessionStatus.COMPLETED && session.currentCount < session.selectedTarget) {
                Text(
                    text = stringResource(
                        R.string.tasbih_details_partial_note,
                        session.currentCount,
                        session.selectedTarget
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun TasbihSessionStatusBadge(
    status: TasbihSessionStatus,
    modifier: Modifier = Modifier
) {
    val semantic = MydailyTheme.semanticColors
    val (bg, fg, labelRes) = when (status) {
        TasbihSessionStatus.ACTIVE -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            R.string.tasbih_counter_status_active
        )
        TasbihSessionStatus.COMPLETED -> Triple(
            semantic.successContainer,
            semantic.success,
            R.string.tasbih_counter_status_completed
        )
        TasbihSessionStatus.RESET -> Triple(
            semantic.surfaceContainer,
            MaterialTheme.colorScheme.onSurfaceVariant,
            R.string.tasbih_counter_status_reset
        )
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}
