package com.example.screens.tools.task_manager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.screens.tools.task_manager.components.ClearCompletedTasksDialog
import com.example.screens.tools.task_manager.components.TaskDeleteDialog
import com.example.screens.tools.task_manager.components.TaskFormSheet
import com.example.screens.tools.task_manager.components.TaskItemCard
import com.example.screens.tools.task_manager.components.TaskSummaryCard
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme

@Composable
fun TaskManagerScreen(
    uiState: TaskManagerUiState,
    onSelectFilter: (TaskSectionFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleShowCompletedInAll: () -> Unit,
    onRefreshBuckets: () -> Unit,
    onAddTask: (title: String, note: String, dueDateMillis: Long, priority: TaskPriority?) -> Unit,
    onUpdateTask: (taskId: String, title: String, note: String, dueDateMillis: Long, priority: TaskPriority?) -> Unit,
    onToggleCompleted: (TaskUiItem) -> Unit,
    onRescheduleToday: (String) -> Unit,
    onRescheduleTomorrow: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onClearCompletedTasks: () -> Unit,
    onConsumeError: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semantic = MydailyTheme.semanticColors
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    var isFormOpen by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskUiItem?>(null) }
    var deletingTask by remember { mutableStateOf<TaskUiItem?>(null) }
    var showClearCompletedDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshBuckets()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(uiState.errorMessageRes) {
        val resId = uiState.errorMessageRes ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(context.getString(resId))
        onConsumeError()
    }

    val isCompletedOnlyView = uiState.selectedFilter == TaskSectionFilter.COMPLETED
    val hasVisibleActiveTasks = uiState.activeGroups.any { it.tasks.isNotEmpty() }
    val showCompletedSection = when {
        isCompletedOnlyView -> uiState.completedTasks.isNotEmpty()
        uiState.selectedFilter == TaskSectionFilter.ALL -> uiState.completedTasks.isNotEmpty()
        else -> false
    }
    val hasAnyVisibleContent = hasVisibleActiveTasks ||
        (isCompletedOnlyView && uiState.completedTasks.isNotEmpty()) ||
        (uiState.selectedFilter == TaskSectionFilter.ALL && uiState.completedTasks.isNotEmpty())

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingTask = null
                    isFormOpen = true
                },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.tm_add_fab_label),
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("tm_add_task_fab")
            )
        }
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
                    start = horizontalMargin,
                    end = horizontalMargin,
                    top = MydailySpacing.md,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(MydailySpacing.md)
            ) {
                item(key = "header") {
                    TaskManagerTopBar(onBackClick = onBackClick)
                }

                item(key = "summary") {
                    TaskSummaryCard(counts = uiState.counts)
                }

                item(key = "section_filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
                    ) {
                        TaskSectionFilter.entries.forEach { filter ->
                            val selected = uiState.selectedFilter == filter
                            val chipShape = RoundedCornerShape(12.dp)
                            val countSuffix = when (filter) {
                                TaskSectionFilter.ALL -> null
                                TaskSectionFilter.TODAY -> uiState.counts.activeTodayAndOverdueCount
                                TaskSectionFilter.TOMORROW -> uiState.counts.tomorrowCount
                                TaskSectionFilter.NEXT_7_DAYS -> uiState.counts.next7DaysTotalCount
                                TaskSectionFilter.COMPLETED -> uiState.counts.completedCount
                            }
                            val labelText = if (countSuffix != null && countSuffix > 0) {
                                "${stringResource(filter.labelRes)} ($countSuffix)"
                            } else {
                                stringResource(filter.labelRes)
                            }

                            Surface(
                                modifier = Modifier
                                    .heightIn(min = MydailyDimensions.minTouchTarget)
                                    .clip(chipShape)
                                    .clickable { onSelectFilter(filter) }
                                    .testTag("tm_filter_tab_${filter.name.lowercase()}"),
                                shape = chipShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    semantic.surfaceContainer
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else semantic.hairlineBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = labelText,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "search") {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.tm_search_placeholder),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null
                            )
                        },
                        trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("tm_clear_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.ie_clear_search_cd)
                                    )
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tm_search_input")
                    )
                }

                if (!hasAnyVisibleContent) {
                    item(key = "empty_state") {
                        val hasSearch = uiState.searchQuery.isNotBlank()
                        val hasFilter = uiState.selectedFilter != TaskSectionFilter.ALL
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tm_empty_state"),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, semantic.hairlineBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(MydailySpacing.xxl),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.TaskAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(MydailySpacing.md))
                                Text(
                                    text = stringResource(
                                        when {
                                            hasSearch -> R.string.tm_empty_search_title
                                            hasFilter -> R.string.tm_empty_filter_title
                                            else -> R.string.tm_empty_title
                                        }
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(MydailySpacing.xs))
                                Text(
                                    text = stringResource(
                                        when {
                                            hasSearch -> R.string.tm_empty_search_body
                                            hasFilter -> R.string.tm_empty_filter_body
                                            else -> R.string.tm_empty_body
                                        }
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    uiState.activeGroups.forEach { group ->
                        item(key = "section_${group.bucket.name}") {
                            TaskSectionHeader(
                                title = stringResource(group.bucket.labelRes),
                                count = group.tasks.size,
                                isOverdue = group.bucket == TaskDateBucket.OVERDUE,
                                isToday = group.bucket == TaskDateBucket.TODAY
                            )
                        }

                        items(
                            items = group.tasks,
                            key = { "active_${it.id}" }
                        ) { task ->
                            TaskItemCard(
                                item = task,
                                bucket = group.bucket,
                                onToggleComplete = { onToggleCompleted(task) },
                                onEditClick = {
                                    editingTask = task
                                    isFormOpen = true
                                },
                                onDeleteClick = { deletingTask = task },
                                onRescheduleToday = { onRescheduleToday(task.id) },
                                onRescheduleTomorrow = { onRescheduleTomorrow(task.id) }
                            )
                        }
                    }

                    if (showCompletedSection) {
                        val isExpanded = isCompletedOnlyView || uiState.showCompletedInAll
                        item(key = "completed_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = MydailySpacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .then(
                                            if (!isCompletedOnlyView) {
                                                Modifier.clickable(onClick = onToggleShowCompletedInAll)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(vertical = 6.dp, horizontal = 4.dp)
                                        .testTag("tm_completed_section_toggle")
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.tm_completed_section_format,
                                            uiState.completedTasks.size
                                        ),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!isCompletedOnlyView) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = if (isExpanded) {
                                                Icons.Outlined.KeyboardArrowUp
                                            } else {
                                                Icons.Outlined.KeyboardArrowDown
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                TextButton(
                                    onClick = { showClearCompletedDialog = true },
                                    modifier = Modifier.testTag("tm_clear_completed_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteSweep,
                                        contentDescription = null,
                                        tint = semantic.expense,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.tm_clear_completed_action),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = semantic.expense
                                    )
                                }
                            }
                        }

                        if (isExpanded) {
                            items(
                                items = uiState.completedTasks,
                                key = { "completed_${it.id}" }
                            ) { task ->
                                val bucket = remember(task.dueDateMillis) {
                                    TaskDateBucketer.classifyBucket(task.dueDateMillis)
                                }
                                TaskItemCard(
                                    item = task,
                                    bucket = bucket,
                                    onToggleComplete = { onToggleCompleted(task) },
                                    onEditClick = {
                                        editingTask = task
                                        isFormOpen = true
                                    },
                                    onDeleteClick = { deletingTask = task },
                                    onRescheduleToday = { onRescheduleToday(task.id) },
                                    onRescheduleTomorrow = { onRescheduleTomorrow(task.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (isFormOpen) {
        TaskFormSheet(
            editingTask = editingTask,
            defaultFilter = uiState.selectedFilter,
            onDismiss = {
                isFormOpen = false
                editingTask = null
            },
            onSubmit = { title, note, dueDateMillis, priority ->
                val currentEditing = editingTask
                if (currentEditing == null) {
                    onAddTask(title, note, dueDateMillis, priority)
                } else {
                    onUpdateTask(currentEditing.id, title, note, dueDateMillis, priority)
                }
                isFormOpen = false
                editingTask = null
            }
        )
    }

    deletingTask?.let { target ->
        TaskDeleteDialog(
            task = target,
            onConfirmDelete = {
                onDeleteTask(target.id)
                deletingTask = null
            },
            onDismiss = { deletingTask = null }
        )
    }

    if (showClearCompletedDialog) {
        ClearCompletedTasksDialog(
            completedCount = uiState.completedTasks.size,
            onConfirmClear = {
                onClearCompletedTasks()
                showClearCompletedDialog = false
            },
            onDismiss = { showClearCompletedDialog = false }
        )
    }
}

@Composable
private fun TaskSectionHeader(
    title: String,
    count: Int,
    isOverdue: Boolean,
    isToday: Boolean
) {
    val semantic = MydailyTheme.semanticColors
    val titleColor = when {
        isOverdue -> semantic.expense
        isToday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onBackground
    }
    val pillBg = when {
        isOverdue -> semantic.expenseContainer
        isToday -> MaterialTheme.colorScheme.primaryContainer
        else -> semantic.surfaceContainer
    }
    val pillFg = when {
        isOverdue -> semantic.expense
        isToday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = MydailySpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = titleColor
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = pillBg
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = pillFg,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun TaskManagerTopBar(
    onBackClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .size(MydailyDimensions.minTouchTarget)
                .testTag("tm_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.ie_back_cd),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.width(MydailySpacing.xs))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.tool_tasks_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.tm_screen_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
