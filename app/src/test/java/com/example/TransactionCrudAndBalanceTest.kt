package com.example

import com.example.core.currency.AppCurrency
import com.example.core.currency.CurrencyFormatter
import com.example.core.data.repositories.TransactionDataSource
import com.example.screens.home.HomeViewModel
import com.example.screens.tools.income_expense.DateFilterOption
import com.example.screens.tools.income_expense.IncomeExpenseUiState
import com.example.screens.tools.income_expense.TransactionCategoryPreset
import com.example.screens.tools.income_expense.TransactionFilterEngine
import com.example.screens.tools.income_expense.TransactionHistoryFilter
import com.example.screens.tools.income_expense.TransactionType
import com.example.screens.tools.income_expense.TransactionUiItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.UUID

private class FakeTransactionDataSource(
    private var currentTimeMillis: Long = 1_765_000_000_000L
) : TransactionDataSource {
    private val items = MutableStateFlow<List<TransactionUiItem>>(emptyList())

    fun advanceTime(deltaMillis: Long) {
        currentTimeMillis += deltaMillis
    }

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
        val item = TransactionUiItem(
            id = UUID.randomUUID().toString(),
            type = type,
            amountPaisa = amountPaisa,
            currency = currency,
            categoryKey = categoryKey,
            customCategoryName = customCategoryName,
            note = note.trim(),
            transactionDateMillis = transactionDateMillis,
            createdAt = currentTimeMillis,
            updatedAt = currentTimeMillis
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
            transactionDateMillis = transactionDateMillis,
            updatedAt = currentTimeMillis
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

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionCrudAndBalanceTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun exactCurrencyParsing_handlesEnglishBanglaAndRejectsInvalid() {
        assertEquals(45_050L, CurrencyFormatter.parseToPaisa("450.50"))
        assertEquals(125_000L, CurrencyFormatter.parseToPaisa("1,250"))
        assertEquals(50_025L, CurrencyFormatter.parseToPaisa("৫০০.২৫"))
        assertNull(CurrencyFormatter.parseToPaisa("0"))
        assertNull(CurrencyFormatter.parseToPaisa("-100"))
        assertNull(CurrencyFormatter.parseToPaisa("12.345"))
        assertNull(CurrencyFormatter.parseToPaisa("abc"))

        assertEquals("৳1,250", CurrencyFormatter.formatPaisa(125_000L))
        assertEquals("+৳450.50", CurrencyFormatter.formatPaisa(45_050L, includePlusSign = true))
        assertEquals("-৳500", CurrencyFormatter.formatPaisa(-50_000L))
    }

    @Test
    fun addEditDelete_preservesIdAndCreatedAtAndUpdatesTotals() = runTest(testDispatcher) {
        val repo = FakeTransactionDataSource(currentTimeMillis = 1_765_000_000_000L)
        val homeViewModel = HomeViewModel(repo)
        val now = System.currentTimeMillis()

        val salary = repo.addTransaction(
            type = TransactionType.INCOME,
            amountPaisa = 2_000_000L,
            categoryKey = "salary",
            customCategoryName = null,
            note = "মাসিক বেতন",
            transactionDateMillis = now
        )
        val lunch = repo.addTransaction(
            type = TransactionType.EXPENSE,
            amountPaisa = 50_000L,
            categoryKey = "food",
            customCategoryName = null,
            note = "Lunch with friends",
            transactionDateMillis = now
        )
        advanceUntilIdle()

        val summaryAfterAdd = TransactionFilterEngine.calculateSummary(repo.getAllSnapshot())
        assertEquals(2_000_000L, summaryAfterAdd.totalIncomePaisa)
        assertEquals(50_000L, summaryAfterAdd.totalExpensePaisa)
        assertEquals(1_950_000L, summaryAfterAdd.netBalancePaisa)
        assertEquals("৳19,500", homeViewModel.uiState.value.currentBalanceFormatted)
        assertEquals("৳20,000", homeViewModel.uiState.value.allIncomeFormatted)
        assertEquals("৳500", homeViewModel.uiState.value.allExpenseFormatted)
        assertEquals("৳0", homeViewModel.uiState.value.allDueFormatted)

        repo.advanceTime(60_000L)
        val edited = repo.updateTransaction(
            original = lunch,
            type = TransactionType.EXPENSE,
            amountPaisa = 75_050L,
            categoryKey = "food",
            customCategoryName = null,
            note = "দুপুরের খাবার ও কফি",
            transactionDateMillis = now
        )
        assertEquals(lunch.id, edited.id)
        assertEquals(lunch.createdAt, edited.createdAt)
        assertNotEquals(lunch.updatedAt, edited.updatedAt)

        advanceUntilIdle()
        val summaryAfterEdit = TransactionFilterEngine.calculateSummary(repo.getAllSnapshot())
        assertEquals(1_924_950L, summaryAfterEdit.netBalancePaisa)
        assertEquals("৳19,249.50", homeViewModel.uiState.value.currentBalanceFormatted)

        repo.deleteTransaction(salary.id)
        advanceUntilIdle()
        val summaryAfterDelete = TransactionFilterEngine.calculateSummary(repo.getAllSnapshot())
        assertEquals(0L, summaryAfterDelete.totalIncomePaisa)
        assertEquals(75_050L, summaryAfterDelete.totalExpensePaisa)
        assertEquals(-75_050L, summaryAfterDelete.netBalancePaisa)
    }

    @Test
    fun searchAndFilters_supportBanglaEnglishTypeDateAndCategory() {
        val day = 86_400_000L
        val today = 1_765_000_000_000L
        val list = listOf(
            TransactionUiItem(
                id = "1",
                type = TransactionType.INCOME,
                amountPaisa = 500_000L,
                categoryKey = "salary",
                note = "Monthly salary",
                transactionDateMillis = today
            ),
            TransactionUiItem(
                id = "2",
                type = TransactionType.EXPENSE,
                amountPaisa = 45_000L,
                categoryKey = "food",
                note = "দুপুরের খাবার",
                transactionDateMillis = today
            ),
            TransactionUiItem(
                id = "3",
                type = TransactionType.EXPENSE,
                amountPaisa = 20_000L,
                categoryKey = "transport",
                note = "Rickshaw ride",
                transactionDateMillis = today - (day * 40)
            )
        )

        val banglaMatches = TransactionFilterEngine.filter(
            uiState = IncomeExpenseUiState(transactions = list, searchQuery = "খাবার"),
            nowMillis = today
        )
        assertEquals(1, banglaMatches.size)
        assertEquals("2", banglaMatches.first().id)

        val incomeOnly = TransactionFilterEngine.filter(
            uiState = IncomeExpenseUiState(
                transactions = list,
                selectedHistoryFilter = TransactionHistoryFilter.INCOME
            ),
            nowMillis = today
        )
        assertEquals(1, incomeOnly.size)
        assertEquals("1", incomeOnly.first().id)

        val todayOnly = TransactionFilterEngine.filter(
            uiState = IncomeExpenseUiState(
                transactions = list,
                selectedDateFilter = DateFilterOption.TODAY
            ),
            nowMillis = today
        )
        assertEquals(2, todayOnly.size)
        assertTrue(todayOnly.none { it.id == "3" })

        val transportOnly = TransactionFilterEngine.filter(
            uiState = IncomeExpenseUiState(
                transactions = list,
                selectedCategoryFilter = "transport"
            ),
            nowMillis = today
        )
        assertEquals(1, transportOnly.size)
        assertEquals("3", transportOnly.first().id)
    }

    @Test
    fun dueCategory_excludedFromAllIncomeAndNetBalance_andDisplayCurrencyChangeDoesNotMutateData() =
        runTest(testDispatcher) {
            assertEquals(6, TransactionCategoryPreset.forType(TransactionType.INCOME).size)
            assertEquals(6, TransactionCategoryPreset.forType(TransactionType.EXPENSE).size)
            assertTrue(TransactionCategoryPreset.findByKey("due") == null)

            val repo = FakeTransactionDataSource()
            val currencyFlow = MutableStateFlow(AppCurrency.BDT)
            val homeViewModel = HomeViewModel(repo, currencyFlow)
            val now = 1_765_000_000_000L

            repo.addTransaction(
                type = TransactionType.INCOME,
                amountPaisa = 700_000L, // ৳7,000 Salary
                categoryKey = TransactionCategoryPreset.SALARY.key,
                customCategoryName = null,
                note = "Salary",
                transactionDateMillis = now
            )
            repo.addTransaction(
                type = TransactionType.INCOME,
                amountPaisa = 300_000L, // ৳3,000 Gift
                categoryKey = TransactionCategoryPreset.GIFT.key,
                customCategoryName = null,
                note = "Gift",
                transactionDateMillis = now
            )
            val borrowTx = repo.addTransaction(
                type = TransactionType.BORROW,
                amountPaisa = 500_000L, // ৳5,000 Borrowed
                categoryKey = "",
                customCategoryName = null,
                note = "Loan from Rahim",
                transactionDateMillis = now
            )
            repo.addTransaction(
                type = TransactionType.EXPENSE,
                amountPaisa = 300_000L, // ৳3,000 Expense
                categoryKey = TransactionCategoryPreset.FOOD.key,
                customCategoryName = null,
                note = "Groceries",
                transactionDateMillis = now
            )
            advanceUntilIdle()

            assertTrue(borrowTx.isDue)

            val summary = TransactionFilterEngine.calculateSummary(repo.getAllSnapshot())
            assertEquals(1_000_000L, summary.totalIncomePaisa)
            assertEquals(300_000L, summary.totalExpensePaisa)
            assertEquals(500_000L, summary.totalPayableDuePaisa)
            assertEquals(1_200_000L, summary.accountBalancePaisa)

            assertEquals("৳12,000", homeViewModel.uiState.value.currentBalanceFormatted)
            assertEquals("৳10,000", homeViewModel.uiState.value.allIncomeFormatted)
            assertEquals("৳3,000", homeViewModel.uiState.value.allExpenseFormatted)
            assertEquals("৳5,000", homeViewModel.uiState.value.allDueFormatted)

            val borrowHistory = TransactionFilterEngine.filter(
                uiState = IncomeExpenseUiState(
                    transactions = repo.getAllSnapshot(),
                    selectedHistoryFilter = TransactionHistoryFilter.BORROW
                )
            )
            assertEquals(1, borrowHistory.size)
            assertEquals(borrowTx.id, borrowHistory.first().id)

            // Currency switch is DISPLAY-ONLY: symbol updates, stored amounts and currencyCode never mutate
            currencyFlow.value = AppCurrency.USD
            advanceUntilIdle()

            assertEquals("$12,000", homeViewModel.uiState.value.currentBalanceFormatted)
            assertEquals("$10,000", homeViewModel.uiState.value.allIncomeFormatted)
            assertEquals("$3,000", homeViewModel.uiState.value.allExpenseFormatted)
            assertEquals("$5,000", homeViewModel.uiState.value.allDueFormatted)

            val storedAfterCurrencyChange = repo.getAllSnapshot()
            assertTrue(storedAfterCurrencyChange.all { it.currency == AppCurrency.BDT })
            assertEquals(500_000L, storedAfterCurrencyChange.first { it.id == borrowTx.id }.amountPaisa)
        }
}
