package com.example.core.data.importdata

import com.example.core.data.validation.BackupFileFormat
import com.example.core.data.validation.BackupToolId
import com.example.core.data.validation.ImportIssueReason
import com.example.core.data.validation.ImportPreviewReport
import com.example.core.data.validation.ImportValidator
import com.example.core.data.validation.RawImportTransactionRow

object CsvImporter {

    fun parseAndValidate(
        rawCsv: String,
        existingDbIds: Set<String>
    ): ImportPreviewReport {
        val cleaned = rawCsv.removePrefix("\uFEFF").trim()
        if (cleaned.isEmpty()) {
            return ImportPreviewReport(
                detectedFormat = BackupFileFormat.CSV,
                detectedTools = emptyList(),
                totalRecordsScanned = 0,
                validTransactions = emptyList(),
                invalidRows = emptyList(),
                existingDuplicateIds = emptySet(),
                fileFailureReason = ImportIssueReason.EMPTY_FILE
            )
        }

        val table = parseCsvTable(cleaned)
        if (table.isEmpty()) {
            return ImportPreviewReport(
                detectedFormat = BackupFileFormat.CSV,
                detectedTools = emptyList(),
                totalRecordsScanned = 0,
                validTransactions = emptyList(),
                invalidRows = emptyList(),
                existingDuplicateIds = emptySet(),
                fileFailureReason = ImportIssueReason.EMPTY_FILE
            )
        }

        val headerIndex = table.first().mapIndexed { index, name ->
            name.trim().lowercase() to index
        }.toMap()

        val idIdx = headerIndex["id"]
        val typeIdx = headerIndex["type"]
        val amountIdx = headerIndex["amount"]
        val currencyIdx = headerIndex["currency"]
        val categoryIdx = headerIndex["categorykey"] ?: headerIndex["category"]
        val customCatIdx = headerIndex["customcategoryname"]
        val noteIdx = headerIndex["note"]
        val dateMillisIdx = headerIndex["transactiondatemillis"] ?: headerIndex["date"]
        val dateIsoIdx = headerIndex["transactiondateiso"]
        val createdIdx = headerIndex["createdat"]
        val updatedIdx = headerIndex["updatedat"]

        val hasRequiredHeaders = idIdx != null &&
            typeIdx != null &&
            amountIdx != null &&
            (categoryIdx != null || customCatIdx != null) &&
            (dateMillisIdx != null || dateIsoIdx != null)

        if (!hasRequiredHeaders) {
            return ImportPreviewReport(
                detectedFormat = BackupFileFormat.CSV,
                detectedTools = emptyList(),
                totalRecordsScanned = 0,
                validTransactions = emptyList(),
                invalidRows = emptyList(),
                existingDuplicateIds = emptySet(),
                fileFailureReason = ImportIssueReason.MISSING_CSV_HEADER
            )
        }

        val dataRows = table.drop(1)
            .mapIndexedNotNull { idx, cells ->
                if (cells.all { it.isBlank() }) {
                    null
                } else {
                    RawImportTransactionRow(
                        rowNumber = idx + 2, // 1-based line number including header
                        id = cells.getOrNull(idIdx),
                        type = cells.getOrNull(typeIdx),
                        amount = cells.getOrNull(amountIdx),
                        currency = currencyIdx?.let { cells.getOrNull(it) },
                        categoryKey = categoryIdx?.let { cells.getOrNull(it) },
                        customCategoryName = customCatIdx?.let { cells.getOrNull(it) },
                        note = noteIdx?.let { cells.getOrNull(it) },
                        transactionDateMillis = dateMillisIdx?.let { cells.getOrNull(it) },
                        transactionDateIso = dateIsoIdx?.let { cells.getOrNull(it) },
                        createdAt = createdIdx?.let { cells.getOrNull(it) },
                        updatedAt = updatedIdx?.let { cells.getOrNull(it) }
                    )
                }
            }

        return ImportValidator.validateTransactions(
            rows = dataRows,
            existingDbIds = existingDbIds,
            detectedFormat = BackupFileFormat.CSV,
            detectedTools = listOf(BackupToolId.INCOME_EXPENSE)
        )
    }

    fun parseCsvTable(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val currentCell = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < input.length) {
            val ch = input[i]
            if (inQuotes) {
                if (ch == '"') {
                    val nextIsQuote = i + 1 < input.length && input[i + 1] == '"'
                    if (nextIsQuote) {
                        currentCell.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentCell.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(currentCell.toString())
                        currentCell.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < input.length && input[i + 1] == '\n') {
                            i++
                        }
                        currentRow.add(currentCell.toString())
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                        currentCell.setLength(0)
                    }
                    '\n' -> {
                        currentRow.add(currentCell.toString())
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                        currentCell.setLength(0)
                    }
                    else -> currentCell.append(ch)
                }
            }
            i++
        }

        if (currentCell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentCell.toString())
            rows.add(currentRow)
        }
        return rows
    }
}
