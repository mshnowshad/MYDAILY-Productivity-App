package com.example.screens.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.data.database.AppDatabase
import com.example.core.data.export.DataExportManager
import com.example.core.data.importdata.DataImportManager
import com.example.core.data.repositories.TransactionDataSource
import com.example.core.data.validation.BackupFileFormat
import com.example.core.data.validation.BackupToolId
import com.example.core.data.validation.ImportConflictStrategy
import com.example.core.data.validation.ImportIssueReason
import com.example.core.data.validation.ImportPreviewReport
import com.example.screens.tools.task_manager.data.TaskDataSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendingExportRequest(
    val format: BackupFileFormat,
    val exportAllTools: Boolean,
    val selectedTool: BackupToolId
)

data class DataManagementUiState(
    val isBusy: Boolean = false,
    val pendingExportRequest: PendingExportRequest? = null,
    val importPreviewReport: ImportPreviewReport? = null,
    val selectedConflictStrategy: ImportConflictStrategy = ImportConflictStrategy.SKIP_DUPLICATES,
    val awaitingOverwriteConfirmation: Boolean = false,
    val feedbackMessage: String? = null
)

class DataManagementViewModel(
    private val exportManager: DataExportManager,
    private val importManager: DataImportManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(DataManagementUiState())
    val uiState: StateFlow<DataManagementUiState> = _uiState.asStateFlow()

    fun setPendingExport(
        format: BackupFileFormat,
        exportAllTools: Boolean,
        selectedTool: BackupToolId
    ) {
        _uiState.update {
            it.copy(
                pendingExportRequest = PendingExportRequest(
                    format = format,
                    exportAllTools = exportAllTools,
                    selectedTool = selectedTool
                )
            )
        }
    }

    fun exportToUri(context: Context, uri: Uri) {
        val request = _uiState.value.pendingExportRequest ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = exportManager.writeToUri(
                context = context,
                uri = uri,
                format = request.format,
                exportAllTools = request.exportAllTools,
                selectedTool = request.selectedTool
            )
            val message = result.fold(
                onSuccess = { count ->
                    context.getString(R.string.dm_export_success_format, count)
                },
                onFailure = {
                    context.getString(R.string.dm_export_error)
                }
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    pendingExportRequest = null,
                    feedbackMessage = message
                )
            }
        }
    }

    fun inspectImportUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    awaitingOverwriteConfirmation = false
                )
            }
            val result = importManager.inspectUri(context, uri)
            result.fold(
                onSuccess = { report ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            importPreviewReport = report,
                            selectedConflictStrategy = ImportConflictStrategy.SKIP_DUPLICATES,
                            awaitingOverwriteConfirmation = false
                        )
                    }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            importPreviewReport = null,
                            feedbackMessage = context.getString(R.string.dm_import_read_error)
                        )
                    }
                }
            )
        }
    }

    fun selectConflictStrategy(strategy: ImportConflictStrategy) {
        _uiState.update {
            it.copy(
                selectedConflictStrategy = strategy,
                awaitingOverwriteConfirmation = false
            )
        }
    }

    fun requestConfirmImport(context: Context) {
        val state = _uiState.value
        val report = state.importPreviewReport ?: return
        if (!report.hasValidRecords) return

        val needsExtraConfirm =
            state.selectedConflictStrategy == ImportConflictStrategy.REPLACE_MATCHING &&
                report.duplicateCount > 0 &&
                !state.awaitingOverwriteConfirmation

        if (needsExtraConfirm) {
            _uiState.update { it.copy(awaitingOverwriteConfirmation = true) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val outcome = runCatching {
                importManager.executeImport(report, state.selectedConflictStrategy)
            }
            val message = outcome.fold(
                onSuccess = { exec ->
                    context.getString(
                        R.string.dm_import_success_format,
                        exec.insertedCount,
                        exec.replacedCount,
                        exec.skippedCount
                    )
                },
                onFailure = {
                    context.getString(R.string.dm_import_apply_error)
                }
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    importPreviewReport = null,
                    awaitingOverwriteConfirmation = false,
                    feedbackMessage = message
                )
            }
        }
    }

    fun cancelOverwriteConfirmation() {
        _uiState.update { it.copy(awaitingOverwriteConfirmation = false) }
    }

    fun clearImportPreview() {
        _uiState.update {
            it.copy(
                importPreviewReport = null,
                awaitingOverwriteConfirmation = false
            )
        }
    }

    fun consumeFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    fun resolveIssueLabel(context: Context, reason: ImportIssueReason): String {
        val resId = when (reason) {
            ImportIssueReason.EMPTY_FILE -> R.string.dm_err_empty_file
            ImportIssueReason.UNSUPPORTED_FORMAT -> R.string.dm_err_unsupported_format
            ImportIssueReason.INVALID_JSON_STRUCTURE -> R.string.dm_err_invalid_json
            ImportIssueReason.MISSING_CSV_HEADER -> R.string.dm_err_missing_csv_header
            ImportIssueReason.MISSING_ID -> R.string.dm_err_missing_id
            ImportIssueReason.INVALID_TYPE -> R.string.dm_err_invalid_type
            ImportIssueReason.INVALID_AMOUNT -> R.string.dm_err_invalid_amount
            ImportIssueReason.MISSING_CATEGORY -> R.string.dm_err_missing_category
            ImportIssueReason.INVALID_DATE -> R.string.dm_err_invalid_date
            ImportIssueReason.DUPLICATE_IN_FILE -> R.string.dm_err_duplicate_in_file
            ImportIssueReason.MISSING_TASK_TITLE -> R.string.dm_err_missing_task_title
        }
        return context.getString(resId)
    }

    companion object {
        fun factory(
            repository: TransactionDataSource,
            taskRepository: TaskDataSource? = null,
            database: AppDatabase? = null
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DataManagementViewModel(
                        exportManager = DataExportManager(
                            transactionRepository = repository,
                            taskRepository = taskRepository
                        ),
                        importManager = DataImportManager(
                            transactionRepository = repository,
                            taskRepository = taskRepository,
                            database = database
                        )
                    ) as T
                }
            }
        }
    }
}
