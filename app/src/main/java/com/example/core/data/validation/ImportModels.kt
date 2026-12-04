package com.example.core.data.validation

import androidx.annotation.StringRes
import com.example.R
import com.example.screens.tools.income_expense.TransactionUiItem

enum class BackupFileFormat {
    JSON,
    CSV
}

enum class BackupToolId(
    val jsonKey: String,
    @StringRes val titleRes: Int,
    val isImplemented: Boolean
) {
    INCOME_EXPENSE("income_expense", R.string.tool_money_name, true),
    HABIT_TRACKER("habit_tracker", R.string.tool_habits_name, false),
    CLOCK_TOOLS("clock_tools", R.string.tool_clock_name, false),
    SHORTS_BLOCKER("shorts_blocker", R.string.tool_blocker_name, false),
    WATER_REMINDER("water_reminder", R.string.tool_water_name, false);

    companion object {
        fun fromKey(key: String?): BackupToolId? =
            entries.firstOrNull { it.jsonKey.equals(key?.trim(), ignoreCase = true) }
    }
}

enum class ImportConflictStrategy {
    SKIP_DUPLICATES,
    REPLACE_MATCHING,
    IMPORT_NEW_ONLY
}

enum class ImportIssueReason {
    EMPTY_FILE,
    UNSUPPORTED_FORMAT,
    INVALID_JSON_STRUCTURE,
    MISSING_CSV_HEADER,
    MISSING_ID,
    INVALID_TYPE,
    INVALID_AMOUNT,
    MISSING_CATEGORY,
    INVALID_DATE,
    DUPLICATE_IN_FILE
}

data class ImportRowIssue(
    val rowNumber: Int,
    val reason: ImportIssueReason,
    val detail: String = ""
)

data class ImportPreviewReport(
    val detectedFormat: BackupFileFormat,
    val detectedTools: List<BackupToolId>,
    val totalRecordsScanned: Int,
    val validTransactions: List<TransactionUiItem>,
    val invalidRows: List<ImportRowIssue>,
    val existingDuplicateIds: Set<String>,
    val fileFailureReason: ImportIssueReason? = null
) {
    val newRecordsCount: Int
        get() = validTransactions.count { it.id !in existingDuplicateIds }

    val duplicateCount: Int
        get() = validTransactions.count { it.id in existingDuplicateIds }

    val hasValidRecords: Boolean
        get() = validTransactions.isNotEmpty() && fileFailureReason == null
}

data class ImportExecutionResult(
    val insertedCount: Int,
    val replacedCount: Int,
    val skippedCount: Int
)
