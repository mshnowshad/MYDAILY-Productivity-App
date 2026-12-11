package com.example.core.data.importdata

import com.example.core.currency.AppCurrency
import com.example.core.currency.CurrencyFormatter
import com.example.core.data.export.MydailyBackupEnvelope
import com.example.core.data.validation.BackupFileFormat
import com.example.core.data.validation.BackupToolId
import com.example.core.data.validation.ImportIssueReason
import com.example.core.data.validation.ImportPreviewReport
import com.example.core.data.validation.ImportValidator
import com.example.core.data.validation.RawImportTaskRow
import com.example.core.data.validation.RawImportTransactionRow
import com.example.screens.tools.income_expense.AccountUiItem
import com.example.screens.tools.income_expense.CategoryUiItem
import com.example.screens.tools.income_expense.PayableUiItem
import com.example.screens.tools.income_expense.PersonUiItem
import com.example.screens.tools.income_expense.ReceivableUiItem
import com.example.screens.tools.income_expense.SettlementStatus
import com.example.screens.tools.income_expense.SettlementUiItem
import com.example.screens.tools.income_expense.TransactionType
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object JsonImporter {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(MydailyBackupEnvelope::class.java)

    fun parseAndValidate(
        rawJson: String,
        existingDbIds: Set<String>,
        existingTaskIds: Set<String> = emptySet()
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
            if (envelope.tasks != null && BackupToolId.TASK_MANAGER !in this) {
                add(BackupToolId.TASK_MANAGER)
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
                updatedAt = record.updatedAt.toString(),
                accountId = record.accountId,
                personId = record.personId,
                relatedDueId = record.relatedDueId,
                relatedSettlementId = record.relatedSettlementId
            )
        }

        val baseReport = ImportValidator.validateTransactions(
            rows = rows,
            existingDbIds = existingDbIds,
            detectedFormat = BackupFileFormat.JSON,
            detectedTools = detectedTools
        )

        val taskRows = envelope.tasks.orEmpty().mapIndexed { idx, record ->
            RawImportTaskRow(
                rowNumber = idx + 1,
                id = record.id,
                title = record.title,
                note = record.note,
                dueDateMillis = record.dueDateMillis.toString(),
                dueDateIso = record.dueDateIso,
                priority = record.priority,
                isCompleted = record.isCompleted.toString(),
                completedAtMillis = record.completedAtMillis?.toString(),
                createdAt = record.createdAt.toString(),
                updatedAt = record.updatedAt.toString()
            )
        }
        val taskOutcome = ImportValidator.validateTasks(
            rows = taskRows,
            existingTaskIds = existingTaskIds
        )

        val accounts = envelope.accounts.orEmpty().map { acc ->
            AccountUiItem(
                id = acc.id,
                name = acc.name,
                openingBalancePaisa = parseSignedOrZeroPaisa(acc.openingBalance),
                currency = AppCurrency.fromCode(acc.currency),
                isDefault = acc.isDefault,
                isArchived = acc.isArchived
            )
        }
        val persons = envelope.persons.orEmpty().map { p ->
            PersonUiItem(
                id = p.id,
                name = p.name,
                phoneOrNote = p.phoneOrNote,
                isArchived = p.isArchived
            )
        }
        val categories = envelope.categories.orEmpty().mapNotNull { c ->
            val catType = when {
                c.type.equals(TransactionType.INCOME.name, ignoreCase = true) -> TransactionType.INCOME
                c.type.equals(TransactionType.EXPENSE.name, ignoreCase = true) -> TransactionType.EXPENSE
                else -> null
            } ?: return@mapNotNull null
            CategoryUiItem(
                id = c.id,
                name = c.name,
                type = catType,
                iconKey = c.iconKey,
                isDefault = c.isDefault,
                isArchived = c.isArchived,
                sortOrder = c.sortOrder
            )
        }
        val receivables = envelope.receivables.orEmpty().map { r ->
            ReceivableUiItem(
                id = r.id,
                originTransactionId = r.originTransactionId,
                personId = r.personId,
                accountId = r.accountId,
                originalAmountPaisa = CurrencyFormatter.parseToPaisa(r.originalAmount) ?: 0L,
                totalCollectedPaisa = parseSignedOrZeroPaisa(r.totalCollected),
                remainingDuePaisa = parseSignedOrZeroPaisa(r.remainingDue),
                status = SettlementStatus.fromName(r.status),
                note = r.note,
                createdDateMillis = r.createdDateMillis,
                createdAt = r.createdAt,
                updatedAt = r.updatedAt
            )
        }
        val payables = envelope.payables.orEmpty().map { p ->
            PayableUiItem(
                id = p.id,
                originTransactionId = p.originTransactionId,
                personId = p.personId,
                accountId = p.accountId,
                originalAmountPaisa = CurrencyFormatter.parseToPaisa(p.originalAmount) ?: 0L,
                totalRepaidPaisa = parseSignedOrZeroPaisa(p.totalRepaid),
                remainingDuePaisa = parseSignedOrZeroPaisa(p.remainingDue),
                status = SettlementStatus.fromName(p.status),
                note = p.note,
                createdDateMillis = p.createdDateMillis,
                createdAt = p.createdAt,
                updatedAt = p.updatedAt
            )
        }
        val settlements = envelope.settlements.orEmpty().mapNotNull { s ->
            val st = if (s.settlementType.equals(TransactionType.PAYABLE_REPAYMENT.name, ignoreCase = true)) {
                TransactionType.PAYABLE_REPAYMENT
            } else if (s.settlementType.equals(TransactionType.RECEIVABLE_COLLECTION.name, ignoreCase = true)) {
                TransactionType.RECEIVABLE_COLLECTION
            } else {
                null
            } ?: return@mapNotNull null
            SettlementUiItem(
                id = s.id,
                dueRecordId = s.dueRecordId,
                settlementType = st,
                transactionId = s.transactionId,
                amountPaisa = CurrencyFormatter.parseToPaisa(s.amount) ?: 0L,
                settlementDateMillis = s.settlementDateMillis,
                accountId = s.accountId,
                note = s.note,
                createdAt = s.createdAt,
                updatedAt = s.updatedAt
            )
        }

        return baseReport.copy(
            totalRecordsScanned = rows.size + taskRows.size,
            invalidRows = baseReport.invalidRows + taskOutcome.issues,
            accounts = accounts,
            persons = persons,
            categories = categories,
            receivables = receivables,
            payables = payables,
            settlements = settlements,
            validTasks = taskOutcome.validTasks,
            existingDuplicateTaskIds = taskOutcome.existingDuplicateTaskIds
        )
    }

    private fun parseSignedOrZeroPaisa(raw: String): Long {
        return try {
            raw.trim().toBigDecimal().movePointRight(2).toLong()
        } catch (_: Exception) {
            0L
        }
    }
}
