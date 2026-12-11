package com.example.core.data.export

import com.example.core.data.validation.BackupToolId
import com.example.screens.tools.income_expense.AccountUiItem
import com.example.screens.tools.income_expense.CategoryUiItem
import com.example.screens.tools.income_expense.PayableUiItem
import com.example.screens.tools.income_expense.PersonUiItem
import com.example.screens.tools.income_expense.ReceivableUiItem
import com.example.screens.tools.income_expense.SettlementUiItem
import com.example.screens.tools.income_expense.TransactionUiItem
import com.example.screens.tools.task_manager.TaskUiItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object JsonExporter {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(MydailyBackupEnvelope::class.java).indent("  ")

    fun export(
        transactions: List<TransactionUiItem>,
        includedTools: List<BackupToolId>,
        exportedAtMillis: Long = System.currentTimeMillis(),
        accounts: List<AccountUiItem> = emptyList(),
        persons: List<PersonUiItem> = emptyList(),
        categories: List<CategoryUiItem> = emptyList(),
        receivables: List<ReceivableUiItem> = emptyList(),
        payables: List<PayableUiItem> = emptyList(),
        settlements: List<SettlementUiItem> = emptyList(),
        tasks: List<TaskUiItem> = emptyList()
    ): String {
        val includeFinance = BackupToolId.INCOME_EXPENSE in includedTools
        val includeTasks = BackupToolId.TASK_MANAGER in includedTools
        val records = if (includeFinance) {
            transactions.map { item ->
                JsonTransactionRecord(
                    id = item.id,
                    type = item.type.name,
                    amount = BigDecimal.valueOf(item.amountPaisa, 2).toPlainString(),
                    currency = item.currency.code,
                    categoryKey = item.categoryKey,
                    customCategoryName = item.customCategoryName,
                    note = item.note,
                    transactionDateMillis = item.transactionDateMillis,
                    transactionDateIso = formatIsoUtc(item.transactionDateMillis),
                    createdAt = item.createdAt,
                    updatedAt = item.updatedAt,
                    accountId = item.accountId,
                    personId = item.personId,
                    relatedDueId = item.relatedDueId,
                    relatedSettlementId = item.relatedSettlementId
                )
            }
        } else {
            null
        }

        val envelope = MydailyBackupEnvelope(
            app = "MYDAILY",
            schemaVersion = 2,
            exportedAtMillis = exportedAtMillis,
            exportedAtIso = formatIsoUtc(exportedAtMillis),
            includedTools = includedTools.map { it.jsonKey },
            incomeExpense = records,
            accounts = if (includeFinance && accounts.isNotEmpty()) {
                accounts.map { acc ->
                    JsonAccountRecord(
                        id = acc.id,
                        name = acc.name,
                        openingBalance = BigDecimal.valueOf(acc.openingBalancePaisa, 2).toPlainString(),
                        currency = acc.currency.code,
                        isDefault = acc.isDefault,
                        isArchived = acc.isArchived
                    )
                }
            } else null,
            persons = if (includeFinance && persons.isNotEmpty()) {
                persons.map { p ->
                    JsonPersonRecord(
                        id = p.id,
                        name = p.name,
                        phoneOrNote = p.phoneOrNote,
                        isArchived = p.isArchived
                    )
                }
            } else null,
            categories = if (includeFinance && categories.isNotEmpty()) {
                categories.map { c ->
                    JsonCategoryRecord(
                        id = c.id,
                        name = c.name,
                        type = c.type.name,
                        iconKey = c.iconKey,
                        isDefault = c.isDefault,
                        isArchived = c.isArchived,
                        sortOrder = c.sortOrder
                    )
                }
            } else null,
            receivables = if (includeFinance && receivables.isNotEmpty()) {
                receivables.map { r ->
                    JsonReceivableRecord(
                        id = r.id,
                        originTransactionId = r.originTransactionId,
                        personId = r.personId,
                        accountId = r.accountId,
                        originalAmount = BigDecimal.valueOf(r.originalAmountPaisa, 2).toPlainString(),
                        totalCollected = BigDecimal.valueOf(r.totalCollectedPaisa, 2).toPlainString(),
                        remainingDue = BigDecimal.valueOf(r.remainingDuePaisa, 2).toPlainString(),
                        status = r.status.name,
                        note = r.note,
                        createdDateMillis = r.createdDateMillis,
                        createdAt = r.createdAt,
                        updatedAt = r.updatedAt
                    )
                }
            } else null,
            payables = if (includeFinance && payables.isNotEmpty()) {
                payables.map { p ->
                    JsonPayableRecord(
                        id = p.id,
                        originTransactionId = p.originTransactionId,
                        personId = p.personId,
                        accountId = p.accountId,
                        originalAmount = BigDecimal.valueOf(p.originalAmountPaisa, 2).toPlainString(),
                        totalRepaid = BigDecimal.valueOf(p.totalRepaidPaisa, 2).toPlainString(),
                        remainingDue = BigDecimal.valueOf(p.remainingDuePaisa, 2).toPlainString(),
                        status = p.status.name,
                        note = p.note,
                        createdDateMillis = p.createdDateMillis,
                        createdAt = p.createdAt,
                        updatedAt = p.updatedAt
                    )
                }
            } else null,
            settlements = if (includeFinance && settlements.isNotEmpty()) {
                settlements.map { s ->
                    JsonSettlementRecord(
                        id = s.id,
                        dueRecordId = s.dueRecordId,
                        settlementType = s.settlementType.name,
                        transactionId = s.transactionId,
                        amount = BigDecimal.valueOf(s.amountPaisa, 2).toPlainString(),
                        settlementDateMillis = s.settlementDateMillis,
                        accountId = s.accountId,
                        note = s.note,
                        createdAt = s.createdAt,
                        updatedAt = s.updatedAt
                    )
                }
            } else null,
            tasks = if (includeTasks) {
                tasks.map { task ->
                    JsonTaskRecord(
                        id = task.id,
                        title = task.title,
                        note = task.note,
                        dueDateMillis = task.dueDateMillis,
                        dueDateIso = formatIsoUtc(task.dueDateMillis),
                        priority = task.priority?.name,
                        isCompleted = task.isCompleted,
                        completedAtMillis = task.completedAtMillis,
                        createdAt = task.createdAt,
                        updatedAt = task.updatedAt
                    )
                }
            } else null
        )
        return adapter.toJson(envelope)
    }

    private fun formatIsoUtc(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(millis))
    }
}
