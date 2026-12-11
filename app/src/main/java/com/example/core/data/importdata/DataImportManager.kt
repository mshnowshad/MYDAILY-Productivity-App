package com.example.core.data.importdata

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.room.withTransaction
import com.example.core.data.database.AppDatabase
import com.example.core.data.repositories.TransactionDataSource
import com.example.core.data.validation.BackupFileFormat
import com.example.core.data.validation.ImportConflictStrategy
import com.example.core.data.validation.ImportExecutionResult
import com.example.core.data.validation.ImportIssueReason
import com.example.core.data.validation.ImportPreviewReport
import com.example.screens.tools.task_manager.data.TaskDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

class DataImportManager(
    private val transactionRepository: TransactionDataSource,
    private val taskRepository: TaskDataSource? = null,
    private val database: AppDatabase? = null
) {

    suspend fun inspectUri(
        context: Context,
        uri: Uri
    ): Result<ImportPreviewReport> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = resolveDisplayName(context, uri)
            val mimeType = context.contentResolver.getType(uri)
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Cannot read selected file")
            val rawContent = inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            inspectContent(
                rawContent = rawContent,
                fileName = fileName,
                mimeType = mimeType
            )
        }
    }

    suspend fun inspectContent(
        rawContent: String,
        fileName: String? = null,
        mimeType: String? = null
    ): ImportPreviewReport {
        val trimmed = rawContent.removePrefix("\uFEFF").trim()
        if (trimmed.isEmpty()) {
            return ImportPreviewReport(
                detectedFormat = BackupFileFormat.JSON,
                detectedTools = emptyList(),
                totalRecordsScanned = 0,
                validTransactions = emptyList(),
                invalidRows = emptyList(),
                existingDuplicateIds = emptySet(),
                fileFailureReason = ImportIssueReason.EMPTY_FILE
            )
        }

        val format = detectFormat(trimmed, fileName, mimeType)
            ?: return ImportPreviewReport(
                detectedFormat = BackupFileFormat.JSON,
                detectedTools = emptyList(),
                totalRecordsScanned = 0,
                validTransactions = emptyList(),
                invalidRows = emptyList(),
                existingDuplicateIds = emptySet(),
                fileFailureReason = ImportIssueReason.UNSUPPORTED_FORMAT
            )

        val existingIds = transactionRepository.getExistingIds()
        val existingTaskIds = taskRepository?.getExistingIds().orEmpty()
        return when (format) {
            BackupFileFormat.JSON -> JsonImporter.parseAndValidate(trimmed, existingIds, existingTaskIds)
            BackupFileFormat.CSV -> CsvImporter.parseAndValidate(trimmed, existingIds, existingTaskIds)
        }
    }

    suspend fun executeImport(
        report: ImportPreviewReport,
        strategy: ImportConflictStrategy
    ): ImportExecutionResult {
        if (!report.hasValidRecords) {
            return ImportExecutionResult(0, 0, 0)
        }

        val currentIds = transactionRepository.getExistingIds()
        val matchingTx = report.validTransactions.filter { it.id in currentIds }
        val newTx = report.validTransactions.filter { it.id !in currentIds }

        val currentTaskIds = taskRepository?.getExistingIds().orEmpty()
        val matchingTasks = report.validTasks.filter { it.id in currentTaskIds }
        val newTasks = report.validTasks.filter { it.id !in currentTaskIds }

        val replaceMatching = strategy == ImportConflictStrategy.REPLACE_MATCHING

        val hasFinancePayload = report.validTransactions.isNotEmpty() ||
            report.accounts.isNotEmpty() ||
            report.persons.isNotEmpty() ||
            report.categories.isNotEmpty() ||
            report.receivables.isNotEmpty() ||
            report.payables.isNotEmpty() ||
            report.settlements.isNotEmpty()

        val hasTaskPayload = report.validTasks.isNotEmpty()
        if (hasTaskPayload && taskRepository == null) {
            throw IllegalStateException("Task repository is required to import task records")
        }

        val applyBlock: suspend () -> Unit = {
            if (hasFinancePayload) {
                transactionRepository.applyFullBackupImport(
                    transactions = report.validTransactions,
                    accounts = report.accounts,
                    persons = report.persons,
                    categories = report.categories,
                    receivables = report.receivables,
                    payables = report.payables,
                    settlements = report.settlements,
                    replaceMatching = replaceMatching
                )
            }
            if (hasTaskPayload) {
                val repo = requireNotNull(taskRepository)
                if (replaceMatching) {
                    repo.applyImport(
                        toUpsert = report.validTasks,
                        toInsertIgnore = emptyList()
                    )
                } else {
                    repo.applyImport(
                        toUpsert = emptyList(),
                        toInsertIgnore = newTasks
                    )
                }
            }
        }

        if (database != null) {
            database.withTransaction {
                applyBlock()
            }
        } else {
            applyBlock()
        }

        return if (replaceMatching) {
            ImportExecutionResult(
                insertedCount = newTx.size + newTasks.size,
                replacedCount = matchingTx.size + matchingTasks.size,
                skippedCount = 0
            )
        } else {
            ImportExecutionResult(
                insertedCount = newTx.size + newTasks.size,
                replacedCount = 0,
                skippedCount = matchingTx.size + matchingTasks.size
            )
        }
    }

    fun detectFormat(
        trimmedContent: String,
        fileName: String?,
        mimeType: String?
    ): BackupFileFormat? {
        if (trimmedContent.startsWith("{") || trimmedContent.startsWith("[")) {
            return BackupFileFormat.JSON
        }
        val lowerName = fileName?.lowercase().orEmpty()
        val lowerMime = mimeType?.lowercase().orEmpty()
        return when {
            lowerName.endsWith(".json") || lowerMime.contains("json") -> BackupFileFormat.JSON
            lowerName.endsWith(".csv") || lowerMime.contains("csv") -> BackupFileFormat.CSV
            trimmedContent.contains(",") && trimmedContent.lineSequence().firstOrNull()?.contains(",") == true ->
                BackupFileFormat.CSV
            else -> null
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            uri.lastPathSegment
        }
    }
}
