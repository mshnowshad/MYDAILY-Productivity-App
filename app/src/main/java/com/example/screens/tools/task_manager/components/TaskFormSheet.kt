package com.example.screens.tools.task_manager.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.WithActiveAppLanguage
import com.example.screens.tools.task_manager.TaskDateBucket
import com.example.screens.tools.task_manager.TaskDateBucketer
import com.example.screens.tools.task_manager.TaskPriority
import com.example.screens.tools.task_manager.TaskSectionFilter
import com.example.screens.tools.task_manager.TaskUiItem
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskFormSheet(
    editingTask: TaskUiItem?,
    defaultFilter: TaskSectionFilter,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        note: String,
        dueDateMillis: Long,
        priority: TaskPriority?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        WithActiveAppLanguage {
            TaskFormContent(
                editingTask = editingTask,
                defaultFilter = defaultFilter,
                onDismiss = onDismiss,
                onSubmit = onSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = MydailySpacing.xl)
                    .padding(bottom = MydailySpacing.xl)
                    .navigationBarsPadding()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskFormContent(
    editingTask: TaskUiItem?,
    defaultFilter: TaskSectionFilter,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        note: String,
        dueDateMillis: Long,
        priority: TaskPriority?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalAppLanguage.current
    val semantic = MydailyTheme.semanticColors

    val nowMillis = remember { System.currentTimeMillis() }
    val todayMillis = remember(nowMillis) { TaskDateBucketer.startOfDayMillis(nowMillis) }
    val tomorrowMillis = remember(nowMillis) { TaskDateBucketer.addDaysStartOfDay(nowMillis, 1) }
    val nextWeekMillis = remember(nowMillis) { TaskDateBucketer.addDaysStartOfDay(nowMillis, 7) }

    val initialDueMillis = remember(editingTask, defaultFilter, todayMillis, tomorrowMillis, nextWeekMillis) {
        editingTask?.let { TaskDateBucketer.startOfDayMillis(it.dueDateMillis) } ?: when (defaultFilter) {
            TaskSectionFilter.TOMORROW -> tomorrowMillis
            TaskSectionFilter.NEXT_7_DAYS -> nextWeekMillis
            else -> todayMillis
        }
    }

    var titleText by remember(editingTask) { mutableStateOf(editingTask?.title ?: "") }
    var noteText by remember(editingTask) { mutableStateOf(editingTask?.note ?: "") }
    var selectedDueDateMillis by remember(editingTask, initialDueMillis) {
        mutableLongStateOf(initialDueMillis)
    }
    var selectedPriority by remember(editingTask) { mutableStateOf(editingTask?.priority) }
    var titleError by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val formattedDueDate = remember(selectedDueDateMillis, language) {
        SimpleDateFormat("dd MMM yyyy", language.locale).format(Date(selectedDueDateMillis))
    }
    val selectedBucket = remember(selectedDueDateMillis, nowMillis) {
        TaskDateBucketer.classifyBucket(selectedDueDateMillis, nowMillis)
    }

    Column(modifier = modifier) {
        Text(
            text = stringResource(
                if (editingTask == null) R.string.tm_add_task_title else R.string.tm_edit_task_title
            ),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(MydailySpacing.md))

        OutlinedTextField(
            value = titleText,
            onValueChange = {
                titleText = it
                titleError = false
            },
            label = { Text(stringResource(R.string.tm_title_label)) },
            placeholder = { Text(stringResource(R.string.tm_title_placeholder)) },
            isError = titleError,
            supportingText = if (titleError) {
                { Text(stringResource(R.string.tm_error_empty_title)) }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tm_title_input")
        )

        Spacer(modifier = Modifier.height(MydailySpacing.md))

        OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = { Text(stringResource(R.string.tm_note_label)) },
            placeholder = { Text(stringResource(R.string.tm_note_placeholder)) },
            maxLines = 3,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tm_note_input")
        )

        Spacer(modifier = Modifier.height(MydailySpacing.md))

        Text(
            text = stringResource(R.string.tm_due_date_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(MydailySpacing.xs))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MydailySpacing.xs)
        ) {
            FilterChip(
                selected = selectedBucket == TaskDateBucket.TODAY,
                onClick = { selectedDueDateMillis = todayMillis },
                label = { Text(stringResource(R.string.tm_due_preset_today)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.testTag("tm_due_chip_today")
            )
            FilterChip(
                selected = selectedBucket == TaskDateBucket.TOMORROW,
                onClick = { selectedDueDateMillis = tomorrowMillis },
                label = { Text(stringResource(R.string.tm_due_preset_tomorrow)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.testTag("tm_due_chip_tomorrow")
            )
            FilterChip(
                selected = selectedBucket == TaskDateBucket.NEXT_7_DAYS,
                onClick = { selectedDueDateMillis = nextWeekMillis },
                label = { Text(stringResource(R.string.tm_due_preset_next_7_days)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.testTag("tm_due_chip_next7")
            )
        }

        Spacer(modifier = Modifier.height(MydailySpacing.sm))

        OutlinedButton(
            onClick = { showDatePicker = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MydailyDimensions.minTouchTarget)
                .testTag("tm_custom_date_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, semantic.hairlineBorder)
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(MydailySpacing.sm))
            Text(
                text = stringResource(R.string.tm_due_date_button_format, formattedDueDate),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(MydailySpacing.md))

        Text(
            text = stringResource(R.string.tm_priority_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(MydailySpacing.xs))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MydailySpacing.xs)
        ) {
            FilterChip(
                selected = selectedPriority == null,
                onClick = { selectedPriority = null },
                label = { Text(stringResource(R.string.tm_priority_none)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier.testTag("tm_priority_none")
            )
            TaskPriority.entries.forEach { priority ->
                FilterChip(
                    selected = selectedPriority == priority,
                    onClick = { selectedPriority = priority },
                    label = { Text(stringResource(priority.labelRes)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("tm_priority_${priority.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(MydailySpacing.xl))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MydailySpacing.md)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = MydailyDimensions.minTouchTarget)
                    .testTag("tm_cancel_form_button")
            ) {
                Text(stringResource(R.string.ie_cancel_button))
            }
            Button(
                onClick = {
                    val trimmedTitle = titleText.trim()
                    if (trimmedTitle.isEmpty()) {
                        titleError = true
                    } else {
                        onSubmit(
                            trimmedTitle,
                            noteText.trim(),
                            selectedDueDateMillis,
                            selectedPriority
                        )
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .weight(1.4f)
                    .heightIn(min = MydailyDimensions.minTouchTarget)
                    .testTag("tm_save_form_button")
            ) {
                Text(stringResource(R.string.ie_save_button))
            }
        }
    }

    if (showDatePicker) {
        val initialUtcMillis = remember(selectedDueDateMillis) {
            TaskDateBucketer.localDayMillisToUtcDatePickerMillis(selectedDueDateMillis)
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                WithActiveAppLanguage {
                    TextButton(
                        onClick = {
                            datePickerState.selectedDateMillis?.let { utcMillis ->
                                selectedDueDateMillis = TaskDateBucketer.utcDatePickerMillisToLocalDayMillis(utcMillis)
                            }
                            showDatePicker = false
                        }
                    ) {
                        Text(stringResource(R.string.customize_done))
                    }
                }
            },
            dismissButton = {
                WithActiveAppLanguage {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text(stringResource(R.string.ie_cancel_button))
                    }
                }
            }
        ) {
            WithActiveAppLanguage {
                DatePicker(state = datePickerState)
            }
        }
    }
}
