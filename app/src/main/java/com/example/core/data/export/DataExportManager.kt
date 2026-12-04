package com.example.core.data.export

import android.content.Context
import android.net.Uri
import com.example.core.data.repositories.TransactionDataSource
import com.example.core.data.validation.BackupFileFormat
import com.example.core.data.validation.BackupToolId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DataExportManager(
    private val transactionRepository: TransactionDataSource
) {

    suspend fun buildExportPayload(
        format: BackupFileFormat,
        exportAllTools: Boolean,
        selectedTool: BackupToolId
    ): String {
        val transactions = transactionRepository.getAllSnapshot()
        return when (format) {
            BackupFileFormat.JSON -> {
                val tools = if (exportAllTools) {
                    listOf(BackupToolId.INCOME_EXPENSE)
                } else {
                    listOf(selectedTool)
                }
                JsonExporter.export(
                    transactions = transactions,
                    includedTools = tools
                )
            }
            BackupFileFormat.CSV -> {
                CsvExporter.exportTransactions(transactions)
            }
        }
    }

    suspend fun writeToUri(
        context: Context,
        uri: Uri,
        format: BackupFileFormat,
        exportAllTools: Boolean,
        selectedTool: BackupToolId
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val transactions = transactionRepository.getAllSnapshot()
            val content = when (format) {
                BackupFileFormat.JSON -> {
                    val tools = if (exportAllTools) {
                        listOf(BackupToolId.INCOME_EXPENSE)
                    } else {
                        listOf(selectedTool)
                    }
                    JsonExporter.export(transactions = transactions, includedTools = tools)
                }
                BackupFileFormat.CSV -> CsvExporter.exportTransactions(transactions)
            }
            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Cannot open selected destination")
            outputStream.use { stream ->
                stream.write(content.toByteArray(StandardCharsets.UTF_8))
                stream.flush()
            }
            transactions.size
        }
    }

    companion object {
        fun suggestedFileName(format: BackupFileFormat, exportAllTools: Boolean): String {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val prefix = if (exportAllTools && format == BackupFileFormat.JSON) {
                "mydaily_backup"
            } else {
                "mydaily_income_expense"
            }
            val ext = if (format == BackupFileFormat.JSON) "json" else "csv"
            return "${prefix}_$stamp.$ext"
        }
    }
}
