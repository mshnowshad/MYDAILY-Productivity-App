package com.example

import com.example.core.currency.AppCurrency
import com.example.core.currency.CurrencyFormatter
import com.example.core.data.export.CsvExporter
import com.example.core.data.export.DataExportManager
import com.example.core.data.export.JsonExporter
import com.example.core.data.importdata.CsvImporter
import com.example.core.data.importdata.DataImportManager
import com.example.core.data.importdata.JsonImporter
import com.example.core.data.repositories.TransactionDataSource
import com.example.core.data.validation.BackupFileFormat
import com.example.core.data.validation.BackupToolId
import com.example.core.data.validation.ImportConflictStrategy
import com.example.core.data.validation.ImportIssueReason
import com.example.core.localization.AppLanguage
import com.example.screens.settings.AppThemeMode
import com.example.screens.tools.income_expense.TransactionCategoryPreset
import com.example.screens.tools.income_expense.TransactionFilterEngine
import com.example.screens.tools.income_expense.TransactionType
import com.example.screens.tools.income_expense.TransactionUiItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

private class InMemoryTransactionStore(
    initial: List<TransactionUiItem> = emptyList()
) : TransactionDataSource {

    private val items = MutableStateFlow(initial)

    override fun observeAll(): Flow<List<TransactionUiItem>> =
        items.map { list -> list.sortedByDescending { it.transactionDateMillis } }

    override suspend fun getAllSnapshot(): List<TransactionUiItem> = items.value

    override suspend fun getExistingIds(): Set<String> = items.value.map { it.id }.toSet()

    override suspend fun addTransaction(
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long,
        currency: AppCurrency
    ): TransactionUiItem {
        val now = 1_765_000_000_000L
        val item = TransactionUiItem(
            id = UUID.randomUUID().toString(),
            type = type,
            amountPaisa = amountPaisa,
            currency = currency,
            categoryKey = categoryKey,
            customCategoryName = customCategoryName,
            note = note.trim(),
            transactionDateMillis = transactionDateMillis,
            createdAt = now,
            updatedAt = now
        )
        items.value = items.value + item
        return item
    }

    override suspend fun updateTransaction(
        original: TransactionUiItem,
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long
    ): TransactionUiItem {
        val updated = original.copy(
            type = type,
            amountPaisa = amountPaisa,
            categoryKey = categoryKey,
            customCategoryName = customCategoryName,
            note = note.trim(),
            transactionDateMillis = transactionDateMillis
        )
        items.value = items.value.map { if (it.id == original.id) updated else it }
        return updated
    }

    override suspend fun deleteTransaction(id: String) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun applyImport(
        toUpsert: List<TransactionUiItem>,
        toInsertIgnore: List<TransactionUiItem>
    ) {
        val map = items.value.associateBy { it.id }.toMutableMap()
        for (item in toInsertIgnore) {
            if (!map.containsKey(item.id)) {
                map[item.id] = item
            }
        }
        for (item in toUpsert) {
            map[item.id] = item
        }
        items.value = map.values.toList()
    }
}

class ExportImportAndPreferencesTest {

    private val sampleRecords = listOf(
        TransactionUiItem(
            id = "tx-1001",
            type = TransactionType.INCOME,
            amountPaisa = 1_250_000L, // ৳12,500.00
            currency = AppCurrency.BDT,
            categoryKey = "salary",
            customCategoryName = null,
            note = "মাসিক বেতন",
            transactionDateMillis = 1_765_000_000_000L,
            createdAt = 1_765_000_000_001L,
            updatedAt = 1_765_000_000_002L
        ),
        TransactionUiItem(
            id = "tx-1002",
            type = TransactionType.EXPENSE,
            amountPaisa = 45_050L, // ৳450.50
            currency = AppCurrency.BDT,
            categoryKey = "food",
            customCategoryName = null,
            note = "দুপুরের খাবার, কফি & \"স্ন্যাকস\"\nবন্ধুদের সাথে",
            transactionDateMillis = 1_765_010_000_000L,
            createdAt = 1_765_010_000_001L,
            updatedAt = 1_765_010_000_002L
        )
    )

    @Test
    fun jsonExportImportRoundtrip_preservesEnvelopeBanglaAndExactAmounts() = runTest {
        val store = InMemoryTransactionStore(sampleRecords)
        val exportManager = DataExportManager(store)

        val payload = exportManager.buildExportPayload(
            format = BackupFileFormat.JSON,
            exportAllTools = true,
            selectedTool = BackupToolId.INCOME_EXPENSE
        )
        assertTrue(payload.contains("\"app\": \"MYDAILY\""))
        assertTrue(payload.contains("\"schemaVersion\": 2"))
        assertTrue(payload.contains("income_expense"))
        assertTrue(payload.contains("450.50"))
        assertTrue(payload.contains("মাসিক বেতন"))

        val targetStore = InMemoryTransactionStore()
        val importManager = DataImportManager(targetStore)
        val report = importManager.inspectContent(payload, fileName = "backup.json")

        assertEquals(BackupFileFormat.JSON, report.detectedFormat)
        assertEquals(listOf(BackupToolId.INCOME_EXPENSE), report.detectedTools)
        assertEquals(2, report.validTransactions.size)
        assertEquals(0, report.invalidRows.size)
        assertEquals(2, report.newRecordsCount)
        assertEquals(0, report.duplicateCount)

        val exec = importManager.executeImport(report, ImportConflictStrategy.SKIP_DUPLICATES)
        assertEquals(2, exec.insertedCount)
        assertEquals(0, exec.replacedCount)
        assertEquals(0, exec.skippedCount)

        val restored = targetStore.getAllSnapshot().associateBy { it.id }
        assertEquals(1_250_000L, restored["tx-1001"]?.amountPaisa)
        assertEquals("মাসিক বেতন", restored["tx-1001"]?.note)
        assertEquals(1_765_000_000_001L, restored["tx-1001"]?.createdAt)
        assertEquals(45_050L, restored["tx-1002"]?.amountPaisa)
        assertEquals(sampleRecords[1].note, restored["tx-1002"]?.note)
    }

    @Test
    fun csvExportImportRoundtrip_handlesCommasQuotesNewlinesBomAndBangla() = runTest {
        val csvPayload = "\uFEFF" + CsvExporter.exportTransactions(sampleRecords)
        val targetStore = InMemoryTransactionStore()
        val importManager = DataImportManager(targetStore)

        val report = importManager.inspectContent(csvPayload, fileName = "transactions.csv")

        assertEquals(BackupFileFormat.CSV, report.detectedFormat)
        assertEquals(listOf(BackupToolId.INCOME_EXPENSE), report.detectedTools)
        assertEquals(2, report.validTransactions.size)
        assertEquals(0, report.invalidRows.size)

        val imported = report.validTransactions.associateBy { it.id }
        assertEquals("মাসিক বেতন", imported["tx-1001"]?.note)
        assertEquals(45_050L, imported["tx-1002"]?.amountPaisa)
        assertEquals(sampleRecords[1].note, imported["tx-1002"]?.note)
    }

    @Test
    fun validation_rejectsMalformedFilesAndReportsRowIssues() = runTest {
        val store = InMemoryTransactionStore()
        val importManager = DataImportManager(store)

        val emptyReport = importManager.inspectContent("   ", fileName = "empty.json")
        assertEquals(ImportIssueReason.EMPTY_FILE, emptyReport.fileFailureReason)
        assertFalse(emptyReport.hasValidRecords)

        val unsupportedReport = importManager.inspectContent("hello world without commas", fileName = "notes.txt")
        assertEquals(ImportIssueReason.UNSUPPORTED_FORMAT, unsupportedReport.fileFailureReason)

        val wrongAppJson = """{"app":"OTHER_APP","schemaVersion":1,"exportedAtMillis":1,"exportedAtIso":"2026-01-01T00:00:00Z","includedTools":["income_expense"],"incomeExpense":[]}"""
        val wrongAppReport = JsonImporter.parseAndValidate(wrongAppJson, emptySet())
        assertEquals(ImportIssueReason.INVALID_JSON_STRUCTURE, wrongAppReport.fileFailureReason)

        val invalidJsonReport = JsonImporter.parseAndValidate("{broken json", emptySet())
        assertEquals(ImportIssueReason.INVALID_JSON_STRUCTURE, invalidJsonReport.fileFailureReason)

        val missingHeaderCsv = "note,value\nlunch,500"
        val missingHeaderReport = CsvImporter.parseAndValidate(missingHeaderCsv, emptySet())
        assertEquals(ImportIssueReason.MISSING_CSV_HEADER, missingHeaderReport.fileFailureReason)

        val mixedCsv = """
            id,type,amount,currency,categoryKey,customCategoryName,note,transactionDateMillis
            ,INCOME,500,BDT,salary,,Missing id,1765000000000
            id-1,WRONG,500,BDT,salary,,Bad type,1765000000000
            id-2,EXPENSE,0,BDT,food,,Zero amount,1765000000000
            id-3,EXPENSE,250.50,BDT,,,Missing category,1765000000000
            id-4,EXPENSE,250.50,BDT,food,,Bad date,not-a-date
            id-5,INCOME,1000,BDT,salary,,Valid row,1765000000000
            id-5,INCOME,2000,BDT,salary,,Duplicate in file,1765000000000
        """.trimIndent()

        val mixedReport = CsvImporter.parseAndValidate(mixedCsv, emptySet())
        assertEquals(1, mixedReport.validTransactions.size)
        assertEquals("id-5", mixedReport.validTransactions.first().id)
        assertEquals(
            listOf(
                ImportIssueReason.MISSING_ID,
                ImportIssueReason.INVALID_TYPE,
                ImportIssueReason.INVALID_AMOUNT,
                ImportIssueReason.MISSING_CATEGORY,
                ImportIssueReason.INVALID_DATE,
                ImportIssueReason.DUPLICATE_IN_FILE
            ),
            mixedReport.invalidRows.map { it.reason }
        )
    }

    @Test
    fun duplicateConflictStrategies_neverOverwriteUnlessReplaceSelected() = runTest {
        val existingTx = sampleRecords[0].copy(note = "Existing Note", amountPaisa = 99_900L)
        val store = InMemoryTransactionStore(listOf(existingTx))
        val importManager = DataImportManager(store)

        val incomingJson = JsonExporter.export(
            transactions = listOf(
                sampleRecords[0].copy(note = "Updated From Backup", amountPaisa = 1_250_000L),
                sampleRecords[1]
            ),
            includedTools = listOf(BackupToolId.INCOME_EXPENSE)
        )

        val preview = importManager.inspectContent(incomingJson, fileName = "backup.json")
        assertEquals(1, preview.duplicateCount)
        assertEquals(1, preview.newRecordsCount)

        // 1. SKIP_DUPLICATES preserves existing record and inserts only the new record
        val skipResult = importManager.executeImport(preview, ImportConflictStrategy.SKIP_DUPLICATES)
        assertEquals(1, skipResult.insertedCount)
        assertEquals(0, skipResult.replacedCount)
        assertEquals(1, skipResult.skippedCount)
        assertEquals("Existing Note", store.getAllSnapshot().first { it.id == "tx-1001" }.note)
        assertEquals(2, store.getAllSnapshot().size)

        // Reset store and test IMPORT_NEW_ONLY
        val storeNewOnly = InMemoryTransactionStore(listOf(existingTx))
        val importNewOnlyManager = DataImportManager(storeNewOnly)
        val newOnlyPreview = importNewOnlyManager.inspectContent(incomingJson, fileName = "backup.json")
        val newOnlyResult = importNewOnlyManager.executeImport(newOnlyPreview, ImportConflictStrategy.IMPORT_NEW_ONLY)
        assertEquals(1, newOnlyResult.insertedCount)
        assertEquals(0, newOnlyResult.replacedCount)
        assertEquals(1, newOnlyResult.skippedCount)
        assertEquals("Existing Note", storeNewOnly.getAllSnapshot().first { it.id == "tx-1001" }.note)

        // 3. REPLACE_MATCHING overwrites duplicate and inserts new record
        val storeReplace = InMemoryTransactionStore(listOf(existingTx))
        val importReplaceManager = DataImportManager(storeReplace)
        val replacePreview = importReplaceManager.inspectContent(incomingJson, fileName = "backup.json")
        val replaceResult = importReplaceManager.executeImport(replacePreview, ImportConflictStrategy.REPLACE_MATCHING)
        assertEquals(1, replaceResult.insertedCount)
        assertEquals(1, replaceResult.replacedCount)
        assertEquals(0, replaceResult.skippedCount)
        val replaced = storeReplace.getAllSnapshot().first { it.id == "tx-1001" }
        assertEquals("Updated From Backup", replaced.note)
        assertEquals(1_250_000L, replaced.amountPaisa)
    }

    @Test
    fun languageThemeAndCurrencyPreferences_resolveCodesCorrectly() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.BANGLA, AppLanguage.fromCode("bn"))
        assertEquals(AppLanguage.BANGLA, AppLanguage.fromCode("BN"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode(null))

        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.entries.first { it.name == "SYSTEM" })
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.entries.first { it.name == "LIGHT" })
        assertEquals(AppThemeMode.DARK, AppThemeMode.entries.first { it.name == "DARK" })

        assertEquals(AppCurrency.BDT, AppCurrency.fromCode(null))
        assertEquals(AppCurrency.BDT, AppCurrency.fromCode("unknown"))
        assertEquals(AppCurrency.USD, AppCurrency.fromCode("usd"))
        assertEquals(AppCurrency.EUR, AppCurrency.fromCode("EUR"))
        assertEquals(AppCurrency.GBP, AppCurrency.fromCode("gbp"))
        assertEquals(AppCurrency.INR, AppCurrency.fromCode("INR"))

        assertEquals(50_000L, CurrencyFormatter.parseToPaisa("$500"))
        assertEquals(50_050L, CurrencyFormatter.parseToPaisa("€500.50"))
        assertEquals(12_500L, CurrencyFormatter.parseToPaisa("£125"))
        assertEquals(75_000L, CurrencyFormatter.parseToPaisa("₹750"))
    }

    @Test
    fun dueRecord_roundTripsInJsonAndCsvAndFollowsCalculationRules() = runTest {
        val recordsWithDue = listOf(
            TransactionUiItem(
                id = "tx-sal",
                type = TransactionType.INCOME,
                amountPaisa = 700_000L,
                currency = AppCurrency.BDT,
                categoryKey = TransactionCategoryPreset.SALARY.key,
                note = "Salary",
                transactionDateMillis = 1_765_000_000_000L
            ),
            TransactionUiItem(
                id = "tx-due",
                type = TransactionType.INCOME,
                amountPaisa = 500_000L,
                currency = AppCurrency.USD,
                categoryKey = "due",
                note = "ধার নেওয়া",
                transactionDateMillis = 1_765_005_000_000L
            ),
            TransactionUiItem(
                id = "tx-exp",
                type = TransactionType.EXPENSE,
                amountPaisa = 300_000L,
                currency = AppCurrency.BDT,
                categoryKey = TransactionCategoryPreset.FOOD.key,
                note = "Lunch",
                transactionDateMillis = 1_765_010_000_000L
            )
        )

        // JSON roundtrip (legacy INCOME + categoryKey='due' upgrades cleanly to BORROW)
        val jsonPayload = JsonExporter.export(recordsWithDue, listOf(BackupToolId.INCOME_EXPENSE))
        val jsonTarget = InMemoryTransactionStore()
        val jsonImportManager = DataImportManager(jsonTarget)
        val jsonPreview = jsonImportManager.inspectContent(jsonPayload, fileName = "due_backup.json")
        jsonImportManager.executeImport(jsonPreview, ImportConflictStrategy.SKIP_DUPLICATES)

        val jsonRestored = jsonTarget.getAllSnapshot()
        assertEquals(3, jsonRestored.size)
        val restoredDueJson = jsonRestored.first { it.id == "tx-due" }
        assertEquals(TransactionType.BORROW, restoredDueJson.type)
        assertTrue(restoredDueJson.isDue)
        assertEquals(AppCurrency.USD, restoredDueJson.currency)
        val jsonSummary = TransactionFilterEngine.calculateSummary(jsonRestored)
        assertEquals(700_000L, jsonSummary.totalIncomePaisa)
        assertEquals(300_000L, jsonSummary.totalExpensePaisa)
        assertEquals(500_000L, jsonSummary.totalPayableDuePaisa)
        assertEquals(900_000L, jsonSummary.accountBalancePaisa)

        // CSV roundtrip
        val csvPayload = CsvExporter.exportTransactions(recordsWithDue)
        val csvTarget = InMemoryTransactionStore()
        val csvImportManager = DataImportManager(csvTarget)
        val csvPreview = csvImportManager.inspectContent(csvPayload, fileName = "due_backup.csv")
        csvImportManager.executeImport(csvPreview, ImportConflictStrategy.SKIP_DUPLICATES)

        val csvRestored = csvTarget.getAllSnapshot()
        assertEquals(3, csvRestored.size)
        val restoredDueCsv = csvRestored.first { it.id == "tx-due" }
        assertEquals(TransactionType.BORROW, restoredDueCsv.type)
        assertTrue(restoredDueCsv.isDue)
        assertEquals(AppCurrency.USD, restoredDueCsv.currency)
        val csvSummary = TransactionFilterEngine.calculateSummary(csvRestored)
        assertEquals(700_000L, csvSummary.totalIncomePaisa)
        assertEquals(300_000L, csvSummary.totalExpensePaisa)
        assertEquals(500_000L, csvSummary.totalPayableDuePaisa)
        assertEquals(900_000L, csvSummary.accountBalancePaisa)
    }
}
