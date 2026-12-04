package com.example.core.data.export

import com.example.core.data.validation.BackupToolId
import com.example.screens.tools.income_expense.TransactionUiItem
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
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val includeFinance = BackupToolId.INCOME_EXPENSE in includedTools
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
                    updatedAt = item.updatedAt
                )
            }
        } else {
            null
        }

        val envelope = MydailyBackupEnvelope(
            app = "MYDAILY",
            schemaVersion = 1,
            exportedAtMillis = exportedAtMillis,
            exportedAtIso = formatIsoUtc(exportedAtMillis),
            includedTools = includedTools.map { it.jsonKey },
            incomeExpense = records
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
