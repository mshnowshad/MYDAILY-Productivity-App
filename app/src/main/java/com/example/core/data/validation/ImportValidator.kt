package com.example.core.data.validation

import com.example.core.currency.AppCurrency
import com.example.core.currency.CurrencyFormatter
import com.example.core.data.database.DatabaseMigrations
import com.example.screens.tools.income_expense.TransactionType
import com.example.screens.tools.income_expense.TransactionUiItem
import com.example.screens.tools.task_manager.TaskDateBucketer
import com.example.screens.tools.task_manager.TaskPriority
import com.example.screens.tools.task_manager.TaskUiItem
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
    val updatedAt: String? = null,
    val accountId: String? = null,
    val personId: String? = null,
    val relatedDueId: String? = null,
    val relatedSettlementId: String? = null
)

data class RawImportTaskRow(
    val rowNumber: Int,
    val id: String?,
    val title: String?,
    val note: String?,
    val dueDateMillis: String?,
    val dueDateIso: String? = null,
    val priority: String? = null,
    val isCompleted: String? = null,
    val completedAtMillis: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

data class TaskValidationOutcome(
    val validTasks: List<TaskUiItem>,
    val issues: List<ImportRowIssue>,
    val existingDuplicateTaskIds: Set<String>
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
                "BORROW" -> TransactionType.BORROW
                "PAYABLE_REPAYMENT" -> TransactionType.PAYABLE_REPAYMENT
                "LEND" -> TransactionType.LEND
                "RECEIVABLE_COLLECTION" -> TransactionType.RECEIVABLE_COLLECTION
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

            val isLegacyDue = parsedType == TransactionType.INCOME && categoryKey.equals("due", ignoreCase = true)
            val effectiveType = if (isLegacyDue) TransactionType.BORROW else parsedType

            if (effectiveType.requiresCategory && categoryKey.isEmpty() && customCategory == null) {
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
            val accountId = row.accountId?.trim()?.takeIf { it.isNotEmpty() }
                ?: DatabaseMigrations.DEFAULT_ACCOUNT_ID

            val effectiveCategoryKey = when {
                !effectiveType.requiresCategory -> ""
                categoryKey.isNotEmpty() -> categoryKey
                else -> customCategory.orEmpty()
            }

            validItems.add(
                TransactionUiItem(
                    id = id,
                    type = effectiveType,
                    amountPaisa = amountPaisa,
                    currency = currency,
                    categoryKey = effectiveCategoryKey,
                    customCategoryName = if (effectiveType.requiresCategory) customCategory else null,
                    note = row.note?.trim().orEmpty(),
                    transactionDateMillis = resolvedDateMillis,
                    createdAt = created,
                    updatedAt = updated,
                    accountId = accountId,
                    personId = row.personId?.trim()?.takeIf { it.isNotEmpty() }
                        ?: if (isLegacyDue) DatabaseMigrations.LEGACY_PERSON_ID else null,
                    relatedDueId = row.relatedDueId?.trim()?.takeIf { it.isNotEmpty() }
                        ?: if (isLegacyDue) "payable_$id" else null,
                    relatedSettlementId = row.relatedSettlementId?.trim()?.takeIf { it.isNotEmpty() }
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

    fun validateTasks(
        rows: List<RawImportTaskRow>,
        existingTaskIds: Set<String>,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): TaskValidationOutcome {
        val validItems = mutableListOf<TaskUiItem>()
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

            val title = row.title?.trim().orEmpty()
            if (title.isEmpty()) {
                issues.add(ImportRowIssue(row.rowNumber, ImportIssueReason.MISSING_TASK_TITLE))
                continue
            }

            val resolvedDueMillis = parseDateMillis(
                millisRaw = row.dueDateMillis,
                isoRaw = row.dueDateIso
            )
            if (resolvedDueMillis == null) {
                issues.add(
                    ImportRowIssue(
                        row.rowNumber,
                        ImportIssueReason.INVALID_DATE,
                        row.dueDateMillis ?: row.dueDateIso.orEmpty()
                    )
                )
                continue
            }

            val normalizedDueMillis = TaskDateBucketer.startOfDayMillis(resolvedDueMillis, timeZone)
            val created = row.createdAt?.trim()?.toLongOrNull()?.takeIf { it > 0L } ?: nowMillis
            val updated = row.updatedAt?.trim()?.toLongOrNull()?.takeIf { it > 0L } ?: nowMillis
            val completed = when (row.isCompleted?.trim()?.lowercase(Locale.US)) {
                "true", "1", "yes" -> true
                else -> false
            }
            val completedAt = if (completed) {
                row.completedAtMillis?.trim()?.toLongOrNull()?.takeIf { it > 0L } ?: updated
            } else {
                null
            }

            validItems.add(
                TaskUiItem(
                    id = id,
                    title = title,
                    note = row.note?.trim().orEmpty(),
                    dueDateMillis = normalizedDueMillis,
                    priority = TaskPriority.fromName(row.priority),
                    isCompleted = completed,
                    completedAtMillis = completedAt,
                    createdAt = created,
                    updatedAt = updated
                )
            )
        }

        val duplicateIds = validItems.map { it.id }.filterTo(HashSet()) { it in existingTaskIds }
        return TaskValidationOutcome(
            validTasks = validItems,
            issues = issues,
            existingDuplicateTaskIds = duplicateIds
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
