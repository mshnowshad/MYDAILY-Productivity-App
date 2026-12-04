package com.example.core.data.validation

import com.example.core.currency.AppCurrency
import com.example.core.currency.CurrencyFormatter
import com.example.screens.tools.income_expense.TransactionType
import com.example.screens.tools.income_expense.TransactionUiItem
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class RawImportTransactionRow(
    val rowNumber: Int,
    val id: String?,
    val type: String?,
    val amount: String?,
    val currency: String?,
    val categoryKey: String?,
    val customCategoryName: String?,
    val note: String?,
    val transactionDateMillis: String?,
    val transactionDateIso: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

object ImportValidator {

    fun validateTransactions(
        rows: List<RawImportTransactionRow>,
        existingDbIds: Set<String>,
        detectedFormat: BackupFileFormat,
        detectedTools: List<BackupToolId>,
        nowMillis: Long = System.currentTimeMillis()
    ): ImportPreviewReport {
        val validItems = mutableListOf<TransactionUiItem>()
        val issues = mutableListOf<ImportRowIssue>()
        val seenIdsInFile = HashSet<String>()

        for (row in rows) {
            val id = row.id?.trim().orEmpty()
            if (id.isEmpty()) {
                issues.add(ImportRowIssue(row.rowNumber, ImportIssueReason.MISSING_ID))
                continue
            }
            if (!seenIdsInFile.add(id)) {
                issues.add(ImportRowIssue(row.rowNumber, ImportIssueReason.DUPLICATE_IN_FILE, id))
                continue
            }

            val parsedType = when (row.type?.trim()?.uppercase(Locale.US)) {
                "INCOME" -> TransactionType.INCOME
                "EXPENSE" -> TransactionType.EXPENSE
                else -> null
            }
            if (parsedType == null) {
                issues.add(ImportRowIssue(row.rowNumber, ImportIssueReason.INVALID_TYPE, row.type.orEmpty()))
                continue
            }

            val amountPaisa = CurrencyFormatter.parseToPaisa(row.amount.orEmpty())
            if (amountPaisa == null) {
                issues.add(ImportRowIssue(row.rowNumber, ImportIssueReason.INVALID_AMOUNT, row.amount.orEmpty()))
                continue
            }

            val categoryKey = row.categoryKey?.trim().orEmpty()
            val customCategory = row.customCategoryName?.trim()?.takeIf { it.isNotEmpty() }
            if (categoryKey.isEmpty() && customCategory == null) {
                issues.add(ImportRowIssue(row.rowNumber, ImportIssueReason.MISSING_CATEGORY))
                continue
            }

            val resolvedDateMillis = parseDateMillis(
                millisRaw = row.transactionDateMillis,
                isoRaw = row.transactionDateIso
            )
            if (resolvedDateMillis == null) {
                issues.add(
                    ImportRowIssue(
                        row.rowNumber,
                        ImportIssueReason.INVALID_DATE,
                        row.transactionDateMillis ?: row.transactionDateIso.orEmpty()
                    )
                )
                continue
            }

            val currency = AppCurrency.fromCode(row.currency)

            val created = row.createdAt?.trim()?.toLongOrNull()?.takeIf { it > 0L } ?: nowMillis
            val updated = row.updatedAt?.trim()?.toLongOrNull()?.takeIf { it > 0L } ?: nowMillis

            validItems.add(
                TransactionUiItem(
                    id = id,
                    type = parsedType,
                    amountPaisa = amountPaisa,
                    currency = currency,
                    categoryKey = if (categoryKey.isNotEmpty()) categoryKey else customCategory!!,
                    customCategoryName = customCategory,
                    note = row.note?.trim().orEmpty(),
                    transactionDateMillis = resolvedDateMillis,
                    createdAt = created,
                    updatedAt = updated
                )
            )
        }

        val duplicateIds = validItems.map { it.id }.filterTo(HashSet()) { it in existingDbIds }

        return ImportPreviewReport(
            detectedFormat = detectedFormat,
            detectedTools = detectedTools,
            totalRecordsScanned = rows.size,
            validTransactions = validItems,
            invalidRows = issues,
            existingDuplicateIds = duplicateIds
        )
    }

    private fun parseDateMillis(millisRaw: String?, isoRaw: String?): Long? {
        val millis = millisRaw?.trim()?.toLongOrNull()
        if (millis != null && millis > 0L) return millis

        val iso = isoRaw?.trim().orEmpty()
        if (iso.isEmpty()) return null

        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd"
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = false
                }
                val parsed = sdf.parse(iso)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return null
    }
}
