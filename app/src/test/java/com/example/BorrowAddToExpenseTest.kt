package com.example

import com.example.core.currency.AppCurrency
import com.example.core.data.database.AccountDao
import com.example.core.data.database.CategoryDao
import com.example.core.data.database.DatabaseMigrations
import com.example.core.data.database.PayableDao
import com.example.core.data.database.PersonDao
import com.example.core.data.database.ReceivableDao
import com.example.core.data.database.SettlementDao
import com.example.core.data.database.TransactionDao
import com.example.core.data.models.AccountEntity
import com.example.core.data.models.CategoryEntity
import com.example.core.data.models.PayableEntity
import com.example.core.data.models.PersonEntity
import com.example.core.data.models.ReceivableEntity
import com.example.core.data.models.SettlementEntity
import com.example.core.data.models.TransactionEntity
import com.example.core.data.repositories.TransactionRepository
import com.example.screens.home.HomeViewModel
import com.example.screens.tools.income_expense.FinancialActionResult
import com.example.screens.tools.income_expense.IncomeExpenseViewModel
import com.example.screens.tools.income_expense.SettlementStatus
import com.example.screens.tools.income_expense.TransactionCategoryPreset
import com.example.screens.tools.income_expense.TransactionFilterEngine
import com.example.screens.tools.income_expense.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class BorrowTestBacking {
    val transactions = MutableStateFlow<List<TransactionEntity>>(emptyList())
    val accounts = MutableStateFlow<List<AccountEntity>>(emptyList())
    val persons = MutableStateFlow<List<PersonEntity>>(emptyList())
    val categories = MutableStateFlow<List<CategoryEntity>>(emptyList())
    val receivables = MutableStateFlow<List<ReceivableEntity>>(emptyList())
    val payables = MutableStateFlow<List<PayableEntity>>(emptyList())
    val settlements = MutableStateFlow<List<SettlementEntity>>(emptyList())
}

private class BorrowFakeTransactionDao(private val backing: BorrowTestBacking) : TransactionDao {
    override fun observeAll(): Flow<List<TransactionEntity>> = backing.transactions
    override suspend fun getAllSnapshot(): List<TransactionEntity> = backing.transactions.value
    override suspend fun getAllIds(): List<String> = backing.transactions.value.map { it.id }
    override suspend fun getById(id: String): TransactionEntity? = backing.transactions.value.firstOrNull { it.id == id }
    override suspend fun countByCategoryKey(categoryKey: String): Int =
        backing.transactions.value.count { it.categoryKey.equals(categoryKey, ignoreCase = true) }

    override suspend fun reassignCategory(
        oldCategoryKey: String,
        type: String,
        newCategoryKey: String,
        newCustomName: String?,
        updatedAt: Long
    ) {
        backing.transactions.value = backing.transactions.value.map { tx ->
            if (tx.categoryKey.equals(oldCategoryKey, ignoreCase = true) && tx.type.equals(type, ignoreCase = true)) {
                tx.copy(categoryKey = newCategoryKey, customCategoryName = newCustomName, updatedAt = updatedAt)
            } else tx
        }
    }

    override suspend fun insert(entity: TransactionEntity) {
        backing.transactions.value = backing.transactions.value.filterNot { it.id == entity.id } + entity
    }

    override suspend fun update(entity: TransactionEntity) {
        backing.transactions.value = backing.transactions.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun deleteById(id: String) {
        backing.transactions.value = backing.transactions.value.filterNot { it.id == id }
    }

    override suspend fun upsertAll(entities: List<TransactionEntity>) {
        entities.forEach { insert(it) }
    }

    override suspend fun insertIgnoreDuplicates(entities: List<TransactionEntity>) {
        val ids = backing.transactions.value.mapTo(HashSet()) { it.id }
        backing.transactions.value = backing.transactions.value + entities.filter { it.id !in ids }
    }
}

private class BorrowFakeAccountDao(private val backing: BorrowTestBacking) : AccountDao {
    override fun observeAll(): Flow<List<AccountEntity>> = backing.accounts
    override suspend fun getAllSnapshot(): List<AccountEntity> = backing.accounts.value
    override suspend fun getById(id: String): AccountEntity? = backing.accounts.value.firstOrNull { it.id == id }
    override suspend fun insertIgnore(entity: AccountEntity) {
        if (getById(entity.id) == null) backing.accounts.value = backing.accounts.value + entity
    }
    override suspend fun upsert(entity: AccountEntity) {
        backing.accounts.value = backing.accounts.value.filterNot { it.id == entity.id } + entity
    }
    override suspend fun upsertAll(entities: List<AccountEntity>) { entities.forEach { upsert(it) } }
    override suspend fun insertIgnoreAll(entities: List<AccountEntity>) { entities.forEach { insertIgnore(it) } }
}

private class BorrowFakePersonDao(private val backing: BorrowTestBacking) : PersonDao {
    override fun observeAll(): Flow<List<PersonEntity>> = backing.persons
    override suspend fun getAllSnapshot(): List<PersonEntity> = backing.persons.value
    override suspend fun getById(id: String): PersonEntity? = backing.persons.value.firstOrNull { it.id == id }
    override suspend fun findByNameIgnoreCase(name: String): PersonEntity? =
        backing.persons.value.firstOrNull { it.name.trim().equals(name.trim(), ignoreCase = true) }
    override suspend fun upsert(entity: PersonEntity) {
        backing.persons.value = backing.persons.value.filterNot { it.id == entity.id } + entity
    }
    override suspend fun insertIgnore(entity: PersonEntity) {
        if (getById(entity.id) == null) backing.persons.value = backing.persons.value + entity
    }
    override suspend fun upsertAll(entities: List<PersonEntity>) { entities.forEach { upsert(it) } }
    override suspend fun insertIgnoreAll(entities: List<PersonEntity>) { entities.forEach { insertIgnore(it) } }
}

private class BorrowFakeCategoryDao(private val backing: BorrowTestBacking) : CategoryDao {
    override fun observeAll(): Flow<List<CategoryEntity>> = backing.categories
    override suspend fun getAllSnapshot(): List<CategoryEntity> = backing.categories.value
    override suspend fun getById(id: String): CategoryEntity? = backing.categories.value.firstOrNull { it.id == id }
    override suspend fun findByTypeAndName(type: String, name: String): CategoryEntity? =
        backing.categories.value.firstOrNull {
            it.type.equals(type, ignoreCase = true) && it.name.trim().equals(name.trim(), ignoreCase = true)
        }
    override suspend fun insertIgnoreAll(entities: List<CategoryEntity>) { entities.forEach { insertIgnore(it) } }
    override suspend fun insertIgnore(entity: CategoryEntity) {
        if (getById(entity.id) == null) backing.categories.value = backing.categories.value + entity
    }
    override suspend fun upsert(entity: CategoryEntity) {
        backing.categories.value = backing.categories.value.filterNot { it.id == entity.id } + entity
    }
    override suspend fun upsertAll(entities: List<CategoryEntity>) { entities.forEach { upsert(it) } }
    override suspend fun update(entity: CategoryEntity) { upsert(entity) }
    override suspend fun setArchived(id: String, archived: Boolean, updatedAt: Long) {
        backing.categories.value = backing.categories.value.map {
            if (it.id == id) it.copy(isArchived = archived, updatedAt = updatedAt) else it
        }
    }
    override suspend fun deleteById(id: String) {
        backing.categories.value = backing.categories.value.filterNot { it.id == id }
    }
}

private class BorrowFakeReceivableDao(private val backing: BorrowTestBacking) : ReceivableDao {
    override fun observeAll(): Flow<List<ReceivableEntity>> = backing.receivables
    override suspend fun getAllSnapshot(): List<ReceivableEntity> = backing.receivables.value
    override suspend fun getById(id: String): ReceivableEntity? = backing.receivables.value.firstOrNull { it.id == id }
    override suspend fun getByOriginTransactionId(txId: String): ReceivableEntity? =
        backing.receivables.value.firstOrNull { it.originTransactionId == txId }
    override suspend fun upsert(entity: ReceivableEntity) {
        backing.receivables.value = backing.receivables.value.filterNot { it.id == entity.id } + entity
    }
    override suspend fun upsertAll(entities: List<ReceivableEntity>) { entities.forEach { upsert(it) } }
    override suspend fun insertIgnoreAll(entities: List<ReceivableEntity>) {
        entities.forEach { if (getById(it.id) == null) upsert(it) }
    }
    override suspend fun deleteById(id: String) {
        backing.receivables.value = backing.receivables.value.filterNot { it.id == id }
    }
}

private class BorrowFakePayableDao(private val backing: BorrowTestBacking) : PayableDao {
    override fun observeAll(): Flow<List<PayableEntity>> = backing.payables
    override suspend fun getAllSnapshot(): List<PayableEntity> = backing.payables.value
    override suspend fun getById(id: String): PayableEntity? = backing.payables.value.firstOrNull { it.id == id }
    override suspend fun getByOriginTransactionId(txId: String): PayableEntity? =
        backing.payables.value.firstOrNull { it.originTransactionId == txId }
    override suspend fun upsert(entity: PayableEntity) {
        backing.payables.value = backing.payables.value.filterNot { it.id == entity.id } + entity
    }
    override suspend fun upsertAll(entities: List<PayableEntity>) { entities.forEach { upsert(it) } }
    override suspend fun insertIgnoreAll(entities: List<PayableEntity>) {
        entities.forEach { if (getById(it.id) == null) upsert(it) }
    }
    override suspend fun deleteById(id: String) {
        backing.payables.value = backing.payables.value.filterNot { it.id == id }
    }
}

private class BorrowFakeSettlementDao(private val backing: BorrowTestBacking) : SettlementDao {
    override fun observeAll(): Flow<List<SettlementEntity>> = backing.settlements
    override suspend fun getAllSnapshot(): List<SettlementEntity> = backing.settlements.value
    override suspend fun getForDueRecord(dueRecordId: String): List<SettlementEntity> =
        backing.settlements.value.filter { it.dueRecordId == dueRecordId }
    override suspend fun getById(id: String): SettlementEntity? = backing.settlements.value.firstOrNull { it.id == id }
    override suspend fun getByTransactionId(txId: String): SettlementEntity? =
        backing.settlements.value.firstOrNull { it.transactionId == txId }
    override suspend fun upsert(entity: SettlementEntity) {
        backing.settlements.value = backing.settlements.value.filterNot { it.id == entity.id } + entity
    }
    override suspend fun upsertAll(entities: List<SettlementEntity>) { entities.forEach { upsert(it) } }
    override suspend fun insertIgnoreAll(entities: List<SettlementEntity>) {
        entities.forEach { if (getById(it.id) == null) upsert(it) }
    }
    override suspend fun deleteById(id: String) {
        backing.settlements.value = backing.settlements.value.filterNot { it.id == id }
    }
}

private fun buildBorrowRepo(backing: BorrowTestBacking = BorrowTestBacking()): TransactionRepository {
    return TransactionRepository(
        dao = BorrowFakeTransactionDao(backing),
        accountDao = BorrowFakeAccountDao(backing),
        personDao = BorrowFakePersonDao(backing),
        categoryDao = BorrowFakeCategoryDao(backing),
        receivableDao = BorrowFakeReceivableDao(backing),
        payableDao = BorrowFakePayableDao(backing),
        settlementDao = BorrowFakeSettlementDao(backing)
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
class BorrowAddToExpenseTest {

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
    fun borrowWithToggleOff_savesBorrowOnly_andNeverAffectsExpenseReports() = runTest(testDispatcher) {
        val repo = buildBorrowRepo()
        val borrowDate = 1_765_000_000_000L

        val result = repo.createTransaction(
            type = TransactionType.BORROW,
            amountPaisa = 100_000L, // ৳1,000
            categoryKey = "",
            customCategoryName = null,
            note = "Emergency loan from friend",
            transactionDateMillis = borrowDate,
            currency = AppCurrency.BDT,
            accountId = DatabaseMigrations.DEFAULT_ACCOUNT_ID,
            personId = null,
            personName = "Rafiq",
            addToExpense = false
        )
        assertTrue(result is FinancialActionResult.Success)
        val borrowTx = (result as FinancialActionResult.Success).data

        val allTx = repo.getAllSnapshot()
        assertEquals(1, allTx.size)
        assertEquals(TransactionType.BORROW, allTx.first().type)
        assertNull(allTx.firstOrNull { it.type == TransactionType.EXPENSE })

        val payables = repo.getPayablesSnapshot()
        assertEquals(1, payables.size)
        assertEquals(100_000L, payables.first().remainingDuePaisa)
        assertEquals(SettlementStatus.UNSETTLED, payables.first().status)

        val summaryBefore = TransactionFilterEngine.calculateSummary(
            transactions = allTx,
            accounts = repo.getAccountsSnapshot(),
            receivables = repo.getReceivablesSnapshot(),
            payables = payables
        )
        assertEquals(0L, summaryBefore.totalExpensePaisa)
        assertEquals(100_000L, summaryBefore.totalPayableDuePaisa)
        assertEquals(100_000L, summaryBefore.accountBalancePaisa)

        // Repaying the borrow must not create any Expense
        val repayResult = repo.recordSettlement(
            dueRecordId = payables.first().id,
            settlementType = TransactionType.PAYABLE_REPAYMENT,
            amountPaisa = 100_000L,
            accountId = DatabaseMigrations.DEFAULT_ACCOUNT_ID,
            settlementDateMillis = borrowDate + 86_400_000L,
            note = "Paid back Rafiq"
        )
        assertTrue(repayResult is FinancialActionResult.Success)

        val afterAllTx = repo.getAllSnapshot()
        assertEquals(0, afterAllTx.count { it.type == TransactionType.EXPENSE })
        assertEquals(SettlementStatus.FULLY_SETTLED, repo.getPayablesSnapshot().first().status)
        assertEquals(0L, repo.getPayablesSnapshot().first().remainingDuePaisa)

        val summaryAfter = TransactionFilterEngine.calculateSummary(
            transactions = afterAllTx,
            accounts = repo.getAccountsSnapshot(),
            receivables = repo.getReceivablesSnapshot(),
            payables = repo.getPayablesSnapshot()
        )
        assertEquals(0L, summaryAfter.totalExpensePaisa)
        assertEquals(0L, summaryAfter.totalPayableDuePaisa)
        assertEquals(0L, summaryAfter.accountBalancePaisa)
        assertEquals(borrowTx.id, repo.getPayablesSnapshot().first().originTransactionId)
    }

    @Test
    fun borrowWithToggleOn_createsSingleLinkedOtherExpense_andRepaymentNeverDoubleCounts() = runTest(testDispatcher) {
        val repo = buildBorrowRepo()
        val borrowDate = 1_765_100_000_000L

        // Start with ৳500 cash income so we can verify cash balance math accurately
        repo.createTransaction(
            type = TransactionType.INCOME,
            amountPaisa = 50_000L,
            categoryKey = TransactionCategoryPreset.SALARY.key,
            customCategoryName = null,
            note = "Pocket cash",
            transactionDateMillis = borrowDate - 10_000L
        )

        // Buy tea on credit (৳20): Borrow with Add to Expense = ON
        val borrowRes = repo.createTransaction(
            type = TransactionType.BORROW,
            amountPaisa = 2_000L, // ৳20
            categoryKey = "",
            customCategoryName = null,
            note = "Tea from local shop",
            transactionDateMillis = borrowDate,
            currency = AppCurrency.BDT,
            accountId = DatabaseMigrations.DEFAULT_ACCOUNT_ID,
            personId = null,
            personName = "Karim Tea Stall",
            addToExpense = true
        )
        assertTrue(borrowRes is FinancialActionResult.Success)
        val borrowTx = (borrowRes as FinancialActionResult.Success).data

        val allTx = repo.getAllSnapshot()
        val expenses = allTx.filter { it.type == TransactionType.EXPENSE }
        val borrows = allTx.filter { it.type == TransactionType.BORROW }
        assertEquals(1, borrows.size)
        assertEquals(1, expenses.size)

        val linkedExpense = expenses.first()
        val payable = repo.getPayablesSnapshot().first()
        assertEquals(TransactionRepository.linkedExpenseIdForBorrow(borrowTx.id), linkedExpense.id)
        assertEquals(2_000L, linkedExpense.amountPaisa)
        assertEquals(TransactionCategoryPreset.OTHER_EXPENSE.key, linkedExpense.categoryKey)
        assertEquals(borrowDate, linkedExpense.transactionDateMillis)
        assertEquals("Tea from local shop", linkedExpense.note)
        assertEquals(payable.id, linkedExpense.relatedDueId)
        assertEquals(borrowTx.personId, linkedExpense.personId)

        // Expense report counts ৳20 strictly once; cash stays ৳500 (+20 borrow -20 expense); payable due = ৳20
        val summaryUnpaid = TransactionFilterEngine.calculateSummary(
            transactions = allTx,
            accounts = repo.getAccountsSnapshot(),
            receivables = repo.getReceivablesSnapshot(),
            payables = repo.getPayablesSnapshot()
        )
        assertEquals(2_000L, summaryUnpaid.totalExpensePaisa)
        assertEquals(2_000L, summaryUnpaid.totalPayableDuePaisa)
        assertEquals(50_000L, summaryUnpaid.accountBalancePaisa)

        // Partial repayment of ৳8
        val partialRepay = repo.recordSettlement(
            dueRecordId = payable.id,
            settlementType = TransactionType.PAYABLE_REPAYMENT,
            amountPaisa = 800L,
            accountId = DatabaseMigrations.DEFAULT_ACCOUNT_ID,
            settlementDateMillis = borrowDate + 3_600_000L,
            note = "Partial tea payment"
        )
        assertTrue(partialRepay is FinancialActionResult.Success)

        val afterPartialTx = repo.getAllSnapshot()
        assertEquals(1, afterPartialTx.count { it.type == TransactionType.EXPENSE })
        val summaryPartial = TransactionFilterEngine.calculateSummary(
            transactions = afterPartialTx,
            accounts = repo.getAccountsSnapshot(),
            receivables = repo.getReceivablesSnapshot(),
            payables = repo.getPayablesSnapshot()
        )
        assertEquals(2_000L, summaryPartial.totalExpensePaisa) // still counted strictly once!
        assertEquals(1_200L, summaryPartial.totalPayableDuePaisa)
        assertEquals(49_200L, summaryPartial.accountBalancePaisa)
        assertEquals(SettlementStatus.PARTIALLY_SETTLED, repo.getPayablesSnapshot().first().status)

        // Full repayment of remaining ৳12
        val finalRepay = repo.recordSettlement(
            dueRecordId = payable.id,
            settlementType = TransactionType.PAYABLE_REPAYMENT,
            amountPaisa = 1_200L,
            accountId = DatabaseMigrations.DEFAULT_ACCOUNT_ID,
            settlementDateMillis = borrowDate + 7_200_000L,
            note = "Final tea payment"
        )
        assertTrue(finalRepay is FinancialActionResult.Success)

        val afterFullTx = repo.getAllSnapshot()
        assertEquals(1, afterFullTx.count { it.type == TransactionType.EXPENSE })
        val summaryPaid = TransactionFilterEngine.calculateSummary(
            transactions = afterFullTx,
            accounts = repo.getAccountsSnapshot(),
            receivables = repo.getReceivablesSnapshot(),
            payables = repo.getPayablesSnapshot()
        )
        assertEquals(2_000L, summaryPaid.totalExpensePaisa) // NEVER double-counted on repayment
        assertEquals(0L, summaryPaid.totalPayableDuePaisa)
        assertEquals(48_000L, summaryPaid.accountBalancePaisa) // ৳500 - ৳20 paid
        assertEquals(SettlementStatus.FULLY_SETTLED, repo.getPayablesSnapshot().first().status)
    }

    @Test
    fun editAndDeleteBorrow_syncsLinkedExpenseWithoutDuplicates() = runTest(testDispatcher) {
        val repo = buildBorrowRepo()
        val date1 = 1_765_200_000_000L
        val date2 = 1_765_300_000_000L

        // Create Borrow with toggle ON
        val borrowTx = (repo.createTransaction(
            type = TransactionType.BORROW,
            amountPaisa = 5_000L,
            categoryKey = "",
            customCategoryName = null,
            note = "Snacks on credit",
            transactionDateMillis = date1,
            personName = "Shop A",
            addToExpense = true
        ) as FinancialActionResult.Success).data

        val linkedId = TransactionRepository.linkedExpenseIdForBorrow(borrowTx.id)
        assertNotNull(repo.getAllSnapshot().firstOrNull { it.id == linkedId })

        // Edit amount, date, and note while toggle stays ON -> updates in place, no duplicate
        val editOnRes = repo.editTransaction(
            transactionId = borrowTx.id,
            type = TransactionType.BORROW,
            amountPaisa = 7_500L,
            categoryKey = "",
            customCategoryName = null,
            note = "Snacks & tea on credit",
            transactionDateMillis = date2,
            accountId = borrowTx.accountId,
            personId = borrowTx.personId,
            personName = null,
            addToExpense = true
        )
        assertTrue(editOnRes is FinancialActionResult.Success)

        val expensesAfterEditOn = repo.getAllSnapshot().filter { it.type == TransactionType.EXPENSE }
        assertEquals(1, expensesAfterEditOn.size)
        assertEquals(linkedId, expensesAfterEditOn.first().id)
        assertEquals(7_500L, expensesAfterEditOn.first().amountPaisa)
        assertEquals(date2, expensesAfterEditOn.first().transactionDateMillis)
        assertEquals("Snacks & tea on credit", expensesAfterEditOn.first().note)
        assertEquals(TransactionCategoryPreset.OTHER_EXPENSE.key, expensesAfterEditOn.first().categoryKey)

        // Toggle OFF on edit -> removes linked Expense
        val editOffRes = repo.editTransaction(
            transactionId = borrowTx.id,
            type = TransactionType.BORROW,
            amountPaisa = 7_500L,
            categoryKey = "",
            customCategoryName = null,
            note = "Just a loan",
            transactionDateMillis = date2,
            accountId = borrowTx.accountId,
            personId = borrowTx.personId,
            personName = null,
            addToExpense = false
        )
        assertTrue(editOffRes is FinancialActionResult.Success)
        assertEquals(0, repo.getAllSnapshot().count { it.type == TransactionType.EXPENSE })

        // Toggle back ON on edit -> creates exactly one linked Expense again
        val editBackOnRes = repo.editTransaction(
            transactionId = borrowTx.id,
            type = TransactionType.BORROW,
            amountPaisa = 7_500L,
            categoryKey = "",
            customCategoryName = null,
            note = "Back to expense",
            transactionDateMillis = date2,
            accountId = borrowTx.accountId,
            personId = borrowTx.personId,
            personName = null,
            addToExpense = true
        )
        assertTrue(editBackOnRes is FinancialActionResult.Success)
        assertEquals(1, repo.getAllSnapshot().count { it.type == TransactionType.EXPENSE })

        // Deleting unsettled Borrow also removes its linked Expense
        val deleteRes = repo.deleteTransactionSafe(borrowTx.id)
        assertTrue(deleteRes is FinancialActionResult.Success)
        assertTrue(repo.getAllSnapshot().isEmpty())
        assertTrue(repo.getPayablesSnapshot().isEmpty())
    }

    @Test
    fun viewModelsReflectBorrowAddToExpenseInReportsAndHomeSummary() = runTest(testDispatcher) {
        val repo = buildBorrowRepo()
        val ieViewModel = IncomeExpenseViewModel(repo)
        val homeViewModel = HomeViewModel(repo)
        val collectJob = backgroundScope.launch { ieViewModel.uiState.collect {} }
        advanceUntilIdle()

        val now = System.currentTimeMillis()
        ieViewModel.addTransaction(
            type = TransactionType.BORROW,
            amountPaisa = 3_500L,
            categoryKey = "",
            customCategoryName = null,
            note = "Groceries on credit",
            transactionDateMillis = now,
            accountId = DatabaseMigrations.DEFAULT_ACCOUNT_ID,
            personId = null,
            personName = "Bazar Store",
            addToExpense = true
        )
        advanceUntilIdle()

        val ieState = ieViewModel.uiState.value
        assertEquals(1, ieState.transactions.count { it.type == TransactionType.BORROW })
        collectJob.cancel()
        assertEquals(1, ieState.transactions.count { it.type == TransactionType.EXPENSE })
        val summary = TransactionFilterEngine.calculateSummary(
            transactions = ieState.transactions,
            accounts = ieState.accounts,
            receivables = ieState.receivables,
            payables = ieState.payables
        )
        assertEquals(3_500L, summary.totalExpensePaisa)
        assertEquals(3_500L, summary.totalPayableDuePaisa)

        val homeState = homeViewModel.uiState.value
        assertEquals(com.example.core.currency.CurrencyFormatter.formatPaisa(3_500L), homeState.allExpenseFormatted)
        assertEquals(com.example.core.currency.CurrencyFormatter.formatPaisa(3_500L), homeState.allDueFormatted)
    }
}
