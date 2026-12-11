package com.example.core.data.export

import android.content.Context
import android.net.Uri
import com.example.core.data.repositories.TransactionDataSource
import com.example.core.data.validation.BackupFileFormat
import com.example.core.data.validation.BackupToolId
import com.example.screens.tools.task_manager.data.TaskDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DataExportManager(
    private val transactionRepository: TransactionDataSource,
    private val taskRepository: TaskDataSource? = null
) {

    suspend fun buildExportPayload(
        format: BackupFileFormat,
        exportAllTools: Boolean,
        selectedTool: BackupToolId
    ): String {
        return buildExportPayloadAndCount(
            format = format,
            exportAllTools = exportAllTools,
            selectedTool = selectedTool
        ).first
    }

    private suspend fun buildExportPayloadAndCount(
        format: BackupFileFormat,
        exportAllTools: Boolean,
        selectedTool: BackupToolId
    ): Pair<String, Int> {
        return when (format) {
            BackupFileFormat.JSON -> {
                val tools = if (exportAllTools) {
                    buildList {
                        add(BackupToolId.INCOME_EXPENSE)
                        if (taskRepository != null) add(BackupToolId.TASK_MANAGER)
                    }
                } else {
                    listOf(selectedTool)
                }
                val includeFinance = BackupToolId.INCOME_EXPENSE in tools
                val includeTasks = BackupToolId.TASK_MANAGER in tools

                val transactions = if (includeFinance) transactionRepository.getAllSnapshot() else emptyList()
                val tasks = if (includeTasks) taskRepository?.getAllSnapshot().orEmpty() else emptyList()

                val json = JsonExporter.export(
                    transactions = transactions,
                    includedTools = tools,
                    accounts = if (includeFinance) transactionRepository.getAccountsSnapshot() else emptyList(),
                    persons = if (includeFinance) transactionRepository.getPersonsSnapshot() else emptyList(),
                    categories = if (includeFinance) transactionRepository.getCategoriesSnapshot() else emptyList(),
                    receivables = if (includeFinance) transactionRepository.getReceivablesSnapshot() else emptyList(),
                    payables = if (includeFinance) transactionRepository.getPayablesSnapshot() else emptyList(),
                    settlements = if (includeFinance) transactionRepository.getSettlementsSnapshot() else emptyList(),
                    tasks = tasks
                )
                json to (transactions.size + tasks.size)
            }
            BackupFileFormat.CSV -> {
                if (selectedTool == BackupToolId.TASK_MANAGER) {
                    val tasks = taskRepository?.getAllSnapshot().orEmpty()
                    CsvExporter.exportTasks(tasks) to tasks.size
                } else {
                    val transactions = transactionRepository.getAllSnapshot()
                    CsvExporter.exportTransactions(transactions) to transactions.size
                }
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
            val (content, exportedCount) = buildExportPayloadAndCount(
                format = format,
                exportAllTools = exportAllTools,
                selectedTool = selectedTool
            )
            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Cannot open selected destination")
            outputStream.use { stream ->
                stream.write(content.toByteArray(StandardCharsets.UTF_8))
                stream.flush()
            }
            exportedCount
        }
    }

    companion object {
        fun suggestedFileName(
            format: BackupFileFormat,
            exportAllTools: Boolean,
            selectedTool: BackupToolId = BackupToolId.INCOME_EXPENSE
        ): String {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val prefix = when {
                exportAllTools && format == BackupFileFormat.JSON -> "mydaily_backup"
                selectedTool == BackupToolId.TASK_MANAGER -> "mydaily_tasks"
                else -> "mydaily_income_expense"
            }
            val ext = if (format == BackupFileFormat.JSON) "json" else "csv"
            return "${prefix}_$stamp.$ext"
        }
    }
}
