package com.example.core.data.importdata

import com.example.core.data.export.MydailyBackupEnvelope
import com.example.core.data.validation.BackupFileFormat
import com.example.core.data.validation.BackupToolId
import com.example.core.data.validation.ImportIssueReason
import com.example.core.data.validation.ImportPreviewReport
import com.example.core.data.validation.ImportValidator
import com.example.core.data.validation.RawImportTransactionRow
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object JsonImporter {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(MydailyBackupEnvelope::class.java)

    fun parseAndValidate(
        rawJson: String,
        existingDbIds: Set<String>
    ): ImportPreviewReport {
        val cleaned = rawJson.removePrefix("\uFEFF").trim()
        if (cleaned.isEmpty()) {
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

        val envelope = try {
            adapter.fromJson(cleaned)
        } catch (_: Exception) {
            null
        }

        if (envelope == null ||
            !envelope.app.equals("MYDAILY", ignoreCase = true) ||
            envelope.schemaVersion < 1
        ) {
            return ImportPreviewReport(
                detectedFormat = BackupFileFormat.JSON,
                detectedTools = emptyList(),
                totalRecordsScanned = 0,
                validTransactions = emptyList(),
                invalidRows = emptyList(),
                existingDuplicateIds = emptySet(),
                fileFailureReason = ImportIssueReason.INVALID_JSON_STRUCTURE
            )
        }

        val detectedTools = buildList {
            envelope.includedTools.forEach { key ->
                BackupToolId.fromKey(key)?.let { if (it !in this) add(it) }
            }
            if (envelope.incomeExpense != null && BackupToolId.INCOME_EXPENSE !in this) {
                add(BackupToolId.INCOME_EXPENSE)
            }
        }

        val rows = envelope.incomeExpense.orEmpty().mapIndexed { idx, record ->
            RawImportTransactionRow(
                rowNumber = idx + 1,
                id = record.id,
                type = record.type,
                amount = record.amount,
                currency = record.currency,
                categoryKey = record.categoryKey,
                customCategoryName = record.customCategoryName,
                note = record.note,
                transactionDateMillis = record.transactionDateMillis.toString(),
                transactionDateIso = record.transactionDateIso,
                createdAt = record.createdAt.toString(),
                updatedAt = record.updatedAt.toString()
            )
        }

        return ImportValidator.validateTransactions(
            rows = rows,
            existingDbIds = existingDbIds,
            detectedFormat = BackupFileFormat.JSON,
            detectedTools = detectedTools
        )
    }
}
