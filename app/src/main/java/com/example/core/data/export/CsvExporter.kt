package com.example.core.data.export

import com.example.screens.tools.income_expense.TransactionUiItem
import java.math.BigDecimal

object CsvExporter {

    val HEADERS: List<String> = listOf(
        "id",
        "type",
        "amount",
        "currency",
        "categoryKey",
        "customCategoryName",
        "note",
        "transactionDateMillis",
        "createdAt",
        "updatedAt"
    )

    fun exportTransactions(transactions: List<TransactionUiItem>): String {
        val sb = StringBuilder()
        sb.append(HEADERS.joinToString(",")).append("\r\n")

        for (item in transactions) {
            val row = listOf(
                item.id,
                item.type.name,
                BigDecimal.valueOf(item.amountPaisa, 2).toPlainString(),
                item.currency.code,
                item.categoryKey,
                item.customCategoryName.orEmpty(),
                item.note,
                item.transactionDateMillis.toString(),
                item.createdAt.toString(),
                item.updatedAt.toString()
            )
            sb.append(row.joinToString(",") { escapeCsvCell(it) }).append("\r\n")
        }
        return sb.toString()
    }

    fun escapeCsvCell(value: String): String {
        val needsQuotes = value.contains(',') ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        if (!needsQuotes) return value
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
