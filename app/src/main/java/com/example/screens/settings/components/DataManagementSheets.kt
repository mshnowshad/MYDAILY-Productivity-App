package com.example.screens.settings.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AllInclusive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.currency.CurrencyFormatter
import com.example.core.currency.LocalAppCurrency
import com.example.core.data.validation.BackupFileFormat
import com.example.core.data.validation.BackupToolId
import com.example.core.data.validation.ImportConflictStrategy
import com.example.core.data.validation.ImportIssueReason
import com.example.core.data.validation.ImportPreviewReport
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.WithActiveAppLanguage
import com.example.screens.tools.income_expense.TransactionType
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme
import java.text.SimpleDateFormat
import java.util.Date

enum class ExportFileFormat {
    JSON,
    CSV;

    fun toBackupFormat(): BackupFileFormat = when (this) {
        JSON -> BackupFileFormat.JSON
        CSV -> BackupFileFormat.CSV
    }
}

enum class ExportScopeOption {
    ALL_TOOLS,
    INCOME_EXPENSE,
    TASK_MANAGER
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataExportSheet(
    onDismiss: () -> Unit,
    onConfirmExport: (ExportFileFormat, ExportScopeOption) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedFormat by remember { mutableStateOf(ExportFileFormat.JSON) }
    var selectedScope by remember { mutableStateOf(ExportScopeOption.INCOME_EXPENSE) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        WithActiveAppLanguage {
            Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MydailySpacing.xl)
                .padding(bottom = MydailySpacing.xl)
                .navigationBarsPadding()
        ) {
            Text(
                text = stringResource(R.string.dm_export_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.dm_export_sheet_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(MydailySpacing.lg))

            Text(
                text = stringResource(R.string.dm_format_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(MydailySpacing.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
            ) {
                FormatSelectCard(
                    icon = Icons.Outlined.DataObject,
                    title = stringResource(R.string.dm_format_json),
                    subtitle = stringResource(R.string.dm_format_json_desc),
                    selected = selectedFormat == ExportFileFormat.JSON,
                    onClick = { selectedFormat = ExportFileFormat.JSON },
                    testTag = "dm_export_format_json",
                    modifier = Modifier.weight(1f)
                )
                FormatSelectCard(
                    icon = Icons.Outlined.TableChart,
                    title = stringResource(R.string.dm_format_csv),
                    subtitle = stringResource(R.string.dm_format_csv_desc),
                    selected = selectedFormat == ExportFileFormat.CSV,
                    onClick = {
                        selectedFormat = ExportFileFormat.CSV
                        if (selectedScope == ExportScopeOption.ALL_TOOLS) {
                            selectedScope = ExportScopeOption.INCOME_EXPENSE
                        }
                    },
                    testTag = "dm_export_format_csv",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(MydailySpacing.lg))

            Text(
                text = stringResource(R.string.dm_scope_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(MydailySpacing.sm))

            ScopeSelectRow(
                icon = Icons.Outlined.AllInclusive,
                title = stringResource(R.string.dm_scope_all_tools),
                subtitle = stringResource(R.string.dm_scope_all_tools_hint),
                selected = selectedScope == ExportScopeOption.ALL_TOOLS,
                enabled = selectedFormat == ExportFileFormat.JSON,
                badgeText = null,
                onClick = { selectedScope = ExportScopeOption.ALL_TOOLS },
                testTag = "dm_scope_all_tools"
            )
            Spacer(modifier = Modifier.height(MydailySpacing.sm))
            ScopeSelectRow(
                icon = Icons.Outlined.AccountBalanceWallet,
                title = stringResource(R.string.tool_money_name),
                subtitle = stringResource(R.string.tool_money_subtitle),
                selected = selectedScope == ExportScopeOption.INCOME_EXPENSE,
                enabled = true,
                badgeText = null,
                onClick = { selectedScope = ExportScopeOption.INCOME_EXPENSE },
                testTag = "dm_scope_income_expense"
            )
            Spacer(modifier = Modifier.height(MydailySpacing.sm))
            ScopeSelectRow(
                icon = Icons.Outlined.TaskAlt,
                title = stringResource(R.string.tool_tasks_name),
                subtitle = stringResource(R.string.tool_tasks_subtitle),
                selected = selectedScope == ExportScopeOption.TASK_MANAGER,
                enabled = true,
                badgeText = null,
                onClick = { selectedScope = ExportScopeOption.TASK_MANAGER },
                testTag = "dm_scope_task_manager"
            )
            Spacer(modifier = Modifier.height(MydailySpacing.sm))
            ScopeSelectRow(
                icon = Icons.Outlined.CheckCircle,
                title = stringResource(R.string.tool_habits_name),
                subtitle = stringResource(R.string.tool_habits_subtitle),
                selected = false,
                enabled = false,
                badgeText = stringResource(R.string.dm_scope_upcoming_badge),
                onClick = {},
                testTag = "dm_scope_habits_disabled"
            )
            Spacer(modifier = Modifier.height(MydailySpacing.sm))
            ScopeSelectRow(
                icon = Icons.Outlined.Timer,
                title = stringResource(R.string.tool_clock_name),
                subtitle = stringResource(R.string.tool_clock_subtitle),
                selected = false,
                enabled = false,
                badgeText = stringResource(R.string.dm_scope_upcoming_badge),
                onClick = {},
                testTag = "dm_scope_clock_disabled"
            )
            Spacer(modifier = Modifier.height(MydailySpacing.sm))
            ScopeSelectRow(
                icon = Icons.Outlined.Shield,
                title = stringResource(R.string.tool_blocker_name),
                subtitle = stringResource(R.string.tool_blocker_subtitle),
                selected = false,
                enabled = false,
                badgeText = stringResource(R.string.dm_scope_upcoming_badge),
                onClick = {},
                testTag = "dm_scope_blocker_disabled"
            )
            Spacer(modifier = Modifier.height(MydailySpacing.sm))
            ScopeSelectRow(
                icon = Icons.Outlined.WaterDrop,
                title = stringResource(R.string.tool_water_name),
                subtitle = stringResource(R.string.tool_water_subtitle),
                selected = false,
                enabled = false,
                badgeText = stringResource(R.string.dm_scope_upcoming_badge),
                onClick = {},
                testTag = "dm_scope_water_disabled"
            )

            Spacer(modifier = Modifier.height(MydailySpacing.lg))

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
                ) {
                    Text(stringResource(R.string.ie_cancel_button))
                }
                Button(
                    onClick = { onConfirmExport(selectedFormat, selectedScope) },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1.5f)
                        .heightIn(min = MydailyDimensions.minTouchTarget)
                        .testTag("dm_export_confirm_button")
                ) {
                    Text(stringResource(R.string.dm_export_choose_location))
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataImportSheet(
    previewReport: ImportPreviewReport?,
    selectedStrategy: ImportConflictStrategy,
    awaitingOverwriteConfirmation: Boolean,
    isBusy: Boolean,
    resolveIssueLabel: (ImportIssueReason) -> String,
    onDismiss: () -> Unit,
    onPickImportFile: () -> Unit,
    onSelectStrategy: (ImportConflictStrategy) -> Unit,
    onConfirmImport: () -> Unit,
    onCancelOverwrite: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = MydailyTheme.semanticColors
    val language = LocalAppLanguage.current
    val currency = LocalAppCurrency.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        WithActiveAppLanguage {
            val context = LocalContext.current
            Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MydailySpacing.xl)
                .padding(bottom = MydailySpacing.xl)
                .navigationBarsPadding()
        ) {
            Text(
                text = stringResource(
                    if (previewReport == null) R.string.dm_import_sheet_title else R.string.dm_import_preview_title
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))

            if (previewReport == null) {
                Text(
                    text = stringResource(R.string.dm_import_sheet_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(MydailySpacing.lg))

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = semantic.surfaceContainer,
                    border = BorderStroke(1.dp, semantic.hairlineBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(MydailySpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(MydailySpacing.xs)
                    ) {
                        Text(
                            text = stringResource(R.string.dm_import_steps_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.dm_import_step_1),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.dm_import_step_2),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.dm_import_step_3),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(MydailySpacing.lg))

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
                    ) {
                        Text(stringResource(R.string.ie_cancel_button))
                    }
                    Button(
                        onClick = onPickImportFile,
                        enabled = !isBusy,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1.5f)
                            .heightIn(min = MydailyDimensions.minTouchTarget)
                            .testTag("dm_import_pick_file_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.UploadFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.dm_import_pick_file))
                    }
                }
            } else {
                val failureReason = previewReport.fileFailureReason
                if (failureReason != null) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = semantic.expenseContainer,
                        border = BorderStroke(1.dp, semantic.expense)
                    ) {
                        Text(
                            text = resolveIssueLabel(failureReason),
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.expense,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(MydailySpacing.lg)
                        )
                    }
                } else {
                    val toolNames = if (previewReport.detectedTools.isEmpty()) {
                        stringResource(BackupToolId.INCOME_EXPENSE.titleRes)
                    } else {
                        previewReport.detectedTools.joinToString(", ") { context.getString(it.titleRes) }
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = semantic.surfaceContainer,
                        border = BorderStroke(1.dp, semantic.hairlineBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(MydailySpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.dm_detected_format_label,
                                    previewReport.detectedFormat.name
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.dm_detected_tools_label, toolNames),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(
                                    R.string.dm_preview_counts_format,
                                    previewReport.totalValidRecordsCount,
                                    previewReport.invalidRows.size,
                                    previewReport.newRecordsCount,
                                    previewReport.duplicateCount
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (previewReport.hasValidRecords) {
                        val dateFmt = remember(language) { SimpleDateFormat("dd MMM yyyy", language.locale) }
                        if (previewReport.validTransactions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(MydailySpacing.md))
                            Text(
                                text = stringResource(R.string.dm_sample_records_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(MydailySpacing.xs))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                previewReport.validTransactions.take(3).forEach { tx ->
                                    val noteText = tx.note.ifBlank { stringResource(R.string.ie_no_note_fallback) }
                                    val catText = tx.resolveCategoryLabel(context)
                                    val dateText = dateFmt.format(Date(tx.transactionDateMillis))
                                    val amtText = when {
                                        tx.isDue -> CurrencyFormatter.formatPaisa(tx.amountPaisa, currency = currency)
                                        tx.type == TransactionType.INCOME -> CurrencyFormatter.formatPaisa(
                                            tx.amountPaisa,
                                            currency = currency,
                                            includePlusSign = true
                                        )
                                        else -> "−${CurrencyFormatter.formatPaisa(tx.amountPaisa, currency = currency)}"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, semantic.hairlineBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = noteText,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "$catText · $dateText",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = amtText,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = when {
                                                    tx.isDue -> semantic.warning
                                                    tx.type == TransactionType.INCOME -> semantic.success
                                                    else -> semantic.expense
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (previewReport.validTasks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(MydailySpacing.md))
                            Text(
                                text = stringResource(R.string.dm_sample_tasks_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(MydailySpacing.xs))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                previewReport.validTasks.take(3).forEach { task ->
                                    val dateText = dateFmt.format(Date(task.dueDateMillis))
                                    val statusLabel = stringResource(
                                        if (task.isCompleted) R.string.dm_task_completed_badge else R.string.dm_task_pending_badge
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, semantic.hairlineBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = task.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = dateText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (task.isCompleted) semantic.successContainer else semantic.surfaceContainer
                                            ) {
                                                Text(
                                                    text = statusLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (task.isCompleted) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(MydailySpacing.md))
                        Text(
                            text = stringResource(R.string.dm_no_valid_records),
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.expense
                        )
                    }

                    if (previewReport.invalidRows.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(MydailySpacing.md))
                        val shownIssues = previewReport.invalidRows.take(3)
                        Text(
                            text = stringResource(R.string.dm_invalid_rows_label, shownIssues.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = semantic.expense
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        shownIssues.forEach { issue ->
                            Text(
                                text = stringResource(
                                    R.string.dm_invalid_row_item_format,
                                    issue.rowNumber,
                                    resolveIssueLabel(issue.reason)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.expense
                            )
                        }
                    }

                    if (previewReport.duplicateCount > 0 && previewReport.hasValidRecords) {
                        Spacer(modifier = Modifier.height(MydailySpacing.lg))
                        Text(
                            text = stringResource(R.string.dm_conflict_options_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(MydailySpacing.sm))

                        ConflictOptionRow(
                            label = stringResource(R.string.dm_conflict_skip),
                            selected = selectedStrategy == ImportConflictStrategy.SKIP_DUPLICATES,
                            onClick = { onSelectStrategy(ImportConflictStrategy.SKIP_DUPLICATES) },
                            testTag = "dm_conflict_skip_option"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ConflictOptionRow(
                            label = stringResource(R.string.dm_conflict_replace),
                            selected = selectedStrategy == ImportConflictStrategy.REPLACE_MATCHING,
                            onClick = { onSelectStrategy(ImportConflictStrategy.REPLACE_MATCHING) },
                            testTag = "dm_conflict_replace_option"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ConflictOptionRow(
                            label = stringResource(R.string.dm_conflict_new_only),
                            selected = selectedStrategy == ImportConflictStrategy.IMPORT_NEW_ONLY,
                            onClick = { onSelectStrategy(ImportConflictStrategy.IMPORT_NEW_ONLY) },
                            testTag = "dm_conflict_new_only_option"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(MydailySpacing.lg))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MydailySpacing.md)
                ) {
                    OutlinedButton(
                        onClick = onPickImportFile,
                        enabled = !isBusy,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = MydailyDimensions.minTouchTarget)
                            .testTag("dm_import_another_file_button")
                    ) {
                        Text(
                            text = stringResource(R.string.dm_import_pick_another),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (previewReport.hasValidRecords) {
                        Button(
                            onClick = onConfirmImport,
                            enabled = !isBusy,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = MydailyDimensions.minTouchTarget)
                                .testTag("dm_confirm_import_button")
                        ) {
                            Text(stringResource(R.string.dm_confirm_import_button))
                        }
                    }
                }
            }
        }
        }
    }

    if (awaitingOverwriteConfirmation && previewReport != null) {
        AlertDialog(
            onDismissRequest = onCancelOverwrite,
            title = { WithActiveAppLanguage { Text(stringResource(R.string.dm_overwrite_dialog_title)) } },
            text = {
                WithActiveAppLanguage {
                    Text(
                        stringResource(
                            R.string.dm_overwrite_dialog_body,
                            previewReport.duplicateCount
                        )
                    )
                }
            },
            confirmButton = {
                WithActiveAppLanguage {
                    Button(
                        onClick = onConfirmImport,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semantic.warning,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("dm_overwrite_confirm_button")
                    ) {
                        Text(stringResource(R.string.dm_overwrite_confirm_button))
                    }
                }
            },
            dismissButton = {
                WithActiveAppLanguage {
                    TextButton(onClick = onCancelOverwrite) {
                        Text(stringResource(R.string.ie_cancel_button))
                    }
                }
            }
        )
    }
}

@Composable
private fun ConflictOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MydailyDimensions.minTouchTarget)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MydailyTheme.semanticColors.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MydailyTheme.semanticColors.hairlineBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (selected) Icons.Outlined.RadioButtonChecked else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun FormatSelectCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .heightIn(min = 92.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = shape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MydailyTheme.semanticColors.surfaceContainer
        },
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MydailyTheme.semanticColors.hairlineBorder
        )
    ) {
        Column(modifier = Modifier.padding(MydailySpacing.md)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ScopeSelectRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    badgeText: String?,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.58f)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        shape = shape,
        color = if (selected && enabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MydailyTheme.semanticColors.surfaceContainer
        },
        border = BorderStroke(
            1.dp,
            if (selected && enabled) MaterialTheme.colorScheme.primary else MydailyTheme.semanticColors.hairlineBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MydailySpacing.md, vertical = MydailySpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected && enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(MydailySpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = if (selected && enabled) {
                        Icons.Outlined.RadioButtonChecked
                    } else {
                        Icons.Outlined.RadioButtonUnchecked
                    },
                    contentDescription = null,
                    tint = if (selected && enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
