package com.example.core.data.importdata

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.core.data.repositories.TransactionDataSource
import com.example.core.data.validation.BackupFileFormat
import com.example.core.data.validation.ImportConflictStrategy
import com.example.core.data.validation.ImportExecutionResult
import com.example.core.data.validation.ImportIssueReason
import com.example.core.data.validation.ImportPreviewReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

class DataImportManager(
    private val transactionRepository: TransactionDataSource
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
        return when (format) {
            BackupFileFormat.JSON -> JsonImporter.parseAndValidate(trimmed, existingIds)
            BackupFileFormat.CSV -> CsvImporter.parseAndValidate(trimmed, existingIds)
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
        val matching = report.validTransactions.filter { it.id in currentIds }
        val newOnly = report.validTransactions.filter { it.id !in currentIds }

        return when (strategy) {
            ImportConflictStrategy.SKIP_DUPLICATES,
            ImportConflictStrategy.IMPORT_NEW_ONLY -> {
                transactionRepository.applyImport(
                    toUpsert = emptyList(),
                    toInsertIgnore = newOnly
                )
                ImportExecutionResult(
                    insertedCount = newOnly.size,
                    replacedCount = 0,
                    skippedCount = matching.size
                )
            }
            ImportConflictStrategy.REPLACE_MATCHING -> {
                transactionRepository.applyImport(
                    toUpsert = matching,
                    toInsertIgnore = newOnly
                )
                ImportExecutionResult(
                    insertedCount = newOnly.size,
                    replacedCount = matching.size,
                    skippedCount = 0
                )
            }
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
