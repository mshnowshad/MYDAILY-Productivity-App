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
import com.example.screens.tools.income_expense.FinancialErrorReason
import com.example.screens.tools.income_expense.SettlementStatus
import com.example.screens.tools.income_expense.TransactionCategoryPreset
import com.example.screens.tools.income_expense.TransactionFilterEngine
import com.example.screens.tools.income_expense.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class InMemoryDatabaseBacking {
    val transactions = MutableStateFlow<List<TransactionEntity>>(emptyList())
    val accounts = MutableStateFlow<List<AccountEntity>>(emptyList())
    val persons = MutableStateFlow<List<PersonEntity>>(emptyList())
    val categories = MutableStateFlow<List<CategoryEntity>>(emptyList())
    val receivables = MutableStateFlow<List<ReceivableEntity>>(emptyList())
    val payables = MutableStateFlow<List<PayableEntity>>(emptyList())
    val settlements = MutableStateFlow<List<SettlementEntity>>(emptyList())
}

private class FakeTransactionDao(private val backing: InMemoryDatabaseBacking) : TransactionDao {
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
        val toAdd = entities.filter { it.id !in ids }
        backing.transactions.value = backing.transactions.value + toAdd
    }
}

private class FakeAccountDao(private val backing: InMemoryDatabaseBacking) : AccountDao {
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

private class FakePersonDao(private val backing: InMemoryDatabaseBacking) : PersonDao {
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

private class FakeCategoryDao(private val backing: InMemoryDatabaseBacking) : CategoryDao {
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

private class FakeReceivableDao(private val backing: InMemoryDatabaseBacking) : ReceivableDao {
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

private class FakePayableDao(private val backing: InMemoryDatabaseBacking) : PayableDao {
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

private class FakeSettlementDao(private val backing: InMemoryDatabaseBacking) : SettlementDao {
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

private fun createRepository(backing: InMemoryDatabaseBacking = InMemoryDatabaseBacking()): TransactionRepository {
    return TransactionRepository(
        dao = FakeTransactionDao(backing),
        accountDao = FakeAccountDao(backing),
        personDao = FakePersonDao(backing),
        categoryDao = FakeCategoryDao(backing),
        receivableDao = FakeReceivableDao(backing),
        payableDao = FakePayableDao(backing),
        settlementDao = FakeSettlementDao(backing)
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
class FinancialSystemUpgradeTest {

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
    fun defaultCategories_exactTwelve_strictSeparation_andIdempotentSeeding() = runTest(testDispatcher) {
        val backing = InMemoryDatabaseBacking()
        val repo = createRepository(backing)

        repo.ensureDefaultsSeeded()
        repo.ensureDefaultsSeeded() // repeated seeding never duplicates defaults

        val categories = repo.getCategoriesSnapshot()
        val incomeCats = categories.filter { it.type == TransactionType.INCOME }
        val expenseCats = categories.filter { it.type == TransactionType.EXPENSE }

        assertEquals(
            setOf("tutoring", "freelance", "salary", "business", "gift", "other_income"),
            incomeCats.map { it.id }.toSet()
        )
        assertEquals(
            setOf("education", "food", "transport", "shopping", "bills", "other_expense"),
            expenseCats.map { it.id }.toSet()
        )
        assertEquals(12, categories.size)
        assertEquals(1, repo.getAccountsSnapshot().size)

        // Reject using Expense category for Income and vice versa
        val wrongIncome = repo.createTransaction(
            type = TransactionType.INCOME,
            amountPaisa = 10_000L,
            categoryKey = TransactionCategoryPreset.FOOD.key,
            customCategoryName = null,
            note = "Cross type",
            transactionDateMillis = 1_765_000_000_000L
        )
        assertTrue(wrongIncome is FinancialActionResult.Error)
        assertEquals(FinancialErrorReason.INVALID_CATEGORY, (wrongIncome as FinancialActionResult.Error).reason)

        val wrongExpense = repo.createTransaction(
            type = TransactionType.EXPENSE,
            amountPaisa = 10_000L,
            categoryKey = TransactionCategoryPreset.TUTORING.key,
            customCategoryName = null,
            note = "Cross type",
            transactionDateMillis = 1_765_000_000_000L
        )
        assertTrue(wrongExpense is FinancialActionResult.Error)
        assertEquals(FinancialErrorReason.INVALID_CATEGORY, (wrongExpense as FinancialActionResult.Error).reason)
    }

    @Test
    fun customCategoryLifecycle_addEditArchiveSafeDeleteAndReassign() = runTest(testDispatcher) {
        val backing = InMemoryDatabaseBacking()
        val repo = createRepository(backing)

        val addedRes = repo.addCustomCategory("Design Bonus", TransactionType.INCOME, "laptop")
        assertTrue(addedRes is FinancialActionResult.Success)
        val customCat = (addedRes as FinancialActionResult.Success).data

        // Reject duplicate in same type
        val dupRes = repo.addCustomCategory("design bonus", TransactionType.INCOME, "laptop")
        assertEquals(FinancialErrorReason.DUPLICATE_CATEGORY, (dupRes as FinancialActionResult.Error).reason)

        // Edit custom category
        val editRes = repo.updateCustomCategory(customCat.id, "UI Consulting", "work")
        assertTrue(editRes is FinancialActionResult.Success)
        assertEquals("UI Consulting", (editRes as FinancialActionResult.Success).data.name)

        // Use custom category in an income transaction
        val txRes = repo.createTransaction(
            type = TransactionType.INCOME,
            amountPaisa = 150_000L,
            categoryKey = customCat.id,
            customCategoryName = null,
            note = "Landing page",
            transactionDateMillis = 1_765_000_000_000L
        )
        assertTrue(txRes is FinancialActionResult.Success)

        // Unsafe direct delete blocked when used
        val unsafeDelete = repo.deleteOrReassignCategory(customCat.id, reassignToCategoryId = null)
        assertEquals(FinancialErrorReason.CATEGORY_IN_USE, (unsafeDelete as FinancialActionResult.Error).reason)

        // Cross-type reassignment blocked (cannot reassign Income tx to Expense category 'food')
        val crossTypeReassign = repo.deleteOrReassignCategory(customCat.id, reassignToCategoryId = "food")
        assertEquals(FinancialErrorReason.INVALID_CATEGORY, (crossTypeReassign as FinancialActionResult.Error).reason)

        // Safe reassignment to 'freelance' (same type) + delete succeeds
        val safeReassign = repo.deleteOrReassignCategory(customCat.id, reassignToCategoryId = "freelance")
        assertTrue(safeReassign is FinancialActionResult.Success)
        val reassignedTx = repo.getAllSnapshot().first()
        assertEquals("freelance", reassignedTx.categoryKey)

        // Archive unused custom category keeps list clean, deleting unused succeeds
        val unusedRes = repo.addCustomCategory("Hobby", TransactionType.EXPENSE, "fitness")
        val unusedCat = (unusedRes as FinancialActionResult.Success).data
        assertTrue(repo.setCategoryArchived(unusedCat.id, true) is FinancialActionResult.Success)
        assertTrue(repo.getCategoriesSnapshot().first { it.id == unusedCat.id }.isArchived)
        assertTrue(repo.deleteOrReassignCategory(unusedCat.id, null) is FinancialActionResult.Success)
        assertFalse(repo.getCategoriesSnapshot().any { it.id == unusedCat.id })
    }

    @Test
    fun borrowAndPartialRepayments_enforceOverpaymentAndUpdateStatus() = runTest(testDispatcher) {
        val repo = createRepository()
        val now = 1_765_000_000_000L

        // Reject missing person
        val noPerson = repo.createTransaction(
            type = TransactionType.BORROW,
            amountPaisa = 500_000L,
            categoryKey = "",
            customCategoryName = null,
            note = "Need cash",
            transactionDateMillis = now,
            personName = "   "
        )
        assertEquals(FinancialErrorReason.EMPTY_PERSON, (noPerson as FinancialActionResult.Error).reason)

        // Borrow 5,000 from Rahim
        val borrowRes = repo.createTransaction(
            type = TransactionType.BORROW,
            amountPaisa = 500_000L,
            categoryKey = "",
            customCategoryName = null,
            note = "Emergency loan",
            transactionDateMillis = now,
            personName = "Rahim"
        )
        assertTrue(borrowRes is FinancialActionResult.Success)
        val borrowTx = (borrowRes as FinancialActionResult.Success).data
        val payableId = borrowTx.relatedDueId!!

        var summary = TransactionFilterEngine.calculateSummary(
            repo.getAllSnapshot(),
            repo.getAccountsSnapshot(),
            repo.getReceivablesSnapshot(),
            repo.getPayablesSnapshot()
        )
        assertEquals(500_000L, summary.accountBalancePaisa)
        assertEquals(0L, summary.totalIncomePaisa)
        assertEquals(0L, summary.totalExpensePaisa)
        assertEquals(500_000L, summary.totalPayableDuePaisa)
        assertEquals(SettlementStatus.UNSETTLED, repo.getPayablesSnapshot().first().status)

        // Partial repayment 2,000
        val repay1 = repo.recordSettlement(
            dueRecordId = payableId,
            settlementType = TransactionType.PAYABLE_REPAYMENT,
            amountPaisa = 200_000L,
            settlementDateMillis = now + 1000,
            note = "1st installment"
        )
        assertTrue(repay1 is FinancialActionResult.Success)
        val payableMid = repo.getPayablesSnapshot().first()
        assertEquals(200_000L, payableMid.totalRepaidPaisa)
        assertEquals(300_000L, payableMid.remainingDuePaisa)
        assertEquals(SettlementStatus.PARTIALLY_SETTLED, payableMid.status)

        // Overpayment rejected (4,000 when 3,000 remains)
        val overpay = repo.recordSettlement(
            dueRecordId = payableId,
            settlementType = TransactionType.PAYABLE_REPAYMENT,
            amountPaisa = 400_000L,
            settlementDateMillis = now + 2000,
            note = "Too much"
        )
        assertEquals(FinancialErrorReason.OVER_SETTLEMENT, (overpay as FinancialActionResult.Error).reason)
        assertEquals(300_000L, overpay.contextAmountPaisa)

        // Final repayment 3,000 -> FULLY_SETTLED
        val repay2 = repo.recordSettlement(
            dueRecordId = payableId,
            settlementType = TransactionType.PAYABLE_REPAYMENT,
            amountPaisa = 300_000L,
            settlementDateMillis = now + 3000,
            note = "Final installment"
        )
        assertTrue(repay2 is FinancialActionResult.Success)

        val payableFinal = repo.getPayablesSnapshot().first()
        assertEquals(500_000L, payableFinal.totalRepaidPaisa)
        assertEquals(0L, payableFinal.remainingDuePaisa)
        assertEquals(SettlementStatus.FULLY_SETTLED, payableFinal.status)

        summary = TransactionFilterEngine.calculateSummary(
            repo.getAllSnapshot(),
            repo.getAccountsSnapshot(),
            repo.getReceivablesSnapshot(),
            repo.getPayablesSnapshot()
        )
        assertEquals(0L, summary.accountBalancePaisa)
        assertEquals(0L, summary.totalExpensePaisa)
        assertEquals(0L, summary.totalPayableDuePaisa)
    }

    @Test
    fun lendAndPartialCollections_andCombinedAccountBalanceFormula() = runTest(testDispatcher) {
        val backing = InMemoryDatabaseBacking()
        val repo = createRepository(backing)
        val homeViewModel = HomeViewModel(repo)
        val now = 1_765_000_000_000L

        repo.ensureDefaultsSeeded()
        repo.updateAccountOpeningBalance(DatabaseMigrations.DEFAULT_ACCOUNT_ID, 1_000_000L) // 10,000 opening

        // Income 20,000 + Expense 4,000
        repo.createTransaction(TransactionType.INCOME, 2_000_000L, "tutoring", null, "Tuition", now)
        repo.createTransaction(TransactionType.EXPENSE, 400_000L, "food", null, "Groceries", now)

        // Borrow 5,000 -> Repay 2,000 (Payable Due = 3,000)
        val borrowTx = (repo.createTransaction(TransactionType.BORROW, 500_000L, "", null, "Borrow", now, personName = "Karim")
            as FinancialActionResult.Success).data
        repo.recordSettlement(borrowTx.relatedDueId!!, TransactionType.PAYABLE_REPAYMENT, 200_000L, settlementDateMillis = now)

        // Lend 3,000 (no expense category!) -> Collect 1,500 (Receivable Due = 1,500)
        val lendTx = (repo.createTransaction(TransactionType.LEND, 300_000L, "", null, "Lend to Sajib", now, personName = "Sajib")
            as FinancialActionResult.Success).data
        val receivableId = lendTx.relatedDueId!!

        val overCollect = repo.recordSettlement(
            dueRecordId = receivableId,
            settlementType = TransactionType.RECEIVABLE_COLLECTION,
            amountPaisa = 350_000L,
            settlementDateMillis = now
        )
        assertEquals(FinancialErrorReason.OVER_SETTLEMENT, (overCollect as FinancialActionResult.Error).reason)

        repo.recordSettlement(receivableId, TransactionType.RECEIVABLE_COLLECTION, 150_000L, settlementDateMillis = now)

        advanceUntilIdle()

        // Formula: 10,000 + 20,000 + 5,000 + 1,500 - 4,000 - 3,000 - 2,000 = 27,500
        val summary = TransactionFilterEngine.calculateSummary(
            repo.getAllSnapshot(),
            repo.getAccountsSnapshot(),
            repo.getReceivablesSnapshot(),
            repo.getPayablesSnapshot()
        )
        assertEquals(1_000_000L, summary.openingBalancePaisa)
        assertEquals(2_000_000L, summary.totalIncomePaisa)
        assertEquals(400_000L, summary.totalExpensePaisa)
        assertEquals(150_000L, summary.totalReceivableDuePaisa)
        assertEquals(300_000L, summary.totalPayableDuePaisa)
        assertEquals(2_750_000L, summary.accountBalancePaisa)

        assertEquals("৳27,500", homeViewModel.uiState.value.currentBalanceFormatted)
        assertEquals("৳20,000", homeViewModel.uiState.value.allIncomeFormatted)
        assertEquals("৳4,000", homeViewModel.uiState.value.allExpenseFormatted)
        assertEquals("৳3,000", homeViewModel.uiState.value.allDueFormatted)
        assertEquals("৳1,500", homeViewModel.uiState.value.allReceivableFormatted)
    }

    @Test
    fun editAndDeleteSafety_andPersistenceAcrossSimulatedRestart() = runTest(testDispatcher) {
        val backing = InMemoryDatabaseBacking()
        val repo = createRepository(backing)
        val now = 1_765_000_000_000L

        val lendTx = (repo.createTransaction(TransactionType.LEND, 400_000L, "", null, "Lend", now, personName = "Nadia")
            as FinancialActionResult.Success).data
        val receivableId = lendTx.relatedDueId!!
        val settlement = (repo.recordSettlement(
            dueRecordId = receivableId,
            settlementType = TransactionType.RECEIVABLE_COLLECTION,
            amountPaisa = 250_000L,
            settlementDateMillis = now
        ) as FinancialActionResult.Success).data

        // Edit lend below already-collected 2,500 -> rejected
        val invalidEdit = repo.editTransaction(
            transactionId = lendTx.id,
            type = TransactionType.LEND,
            amountPaisa = 200_000L,
            categoryKey = "",
            customCategoryName = null,
            note = "Lend",
            transactionDateMillis = now,
            personId = lendTx.personId
        )
        assertEquals(FinancialErrorReason.AMOUNT_BELOW_SETTLED, (invalidEdit as FinancialActionResult.Error).reason)

        // Delete lend while settlement exists -> blocked
        val blockedDelete = repo.deleteTransactionSafe(lendTx.id)
        assertEquals(FinancialErrorReason.CANNOT_DELETE_DUE_WITH_SETTLEMENTS, (blockedDelete as FinancialActionResult.Error).reason)

        // Edit settlement to full 4,000 -> status becomes FULLY_SETTLED
        val editSettlement = repo.editSettlement(settlement.id, 400_000L, DatabaseMigrations.DEFAULT_ACCOUNT_ID, now, "Full collection")
        assertTrue(editSettlement is FinancialActionResult.Success)
        assertEquals(SettlementStatus.FULLY_SETTLED, repo.getReceivablesSnapshot().first().status)

        // Delete settlement -> remaining increases back to 4,000 and status reverts to UNSETTLED
        assertTrue(repo.deleteSettlement(settlement.id) is FinancialActionResult.Success)
        val afterDeleteSettlement = repo.getReceivablesSnapshot().first()
        assertEquals(400_000L, afterDeleteSettlement.remainingDuePaisa)
        assertEquals(SettlementStatus.UNSETTLED, afterDeleteSettlement.status)

        // Simulated restart with fresh Repository instance reading same backing DB
        val restartedRepo = createRepository(backing)
        restartedRepo.ensureDefaultsSeeded()
        assertEquals(1, restartedRepo.getReceivablesSnapshot().size)
        assertEquals(12, restartedRepo.getCategoriesSnapshot().size)

        // Now that no settlements exist, deleting original lend succeeds cleanly
        assertTrue(restartedRepo.deleteTransactionSafe(lendTx.id) is FinancialActionResult.Success)
        assertTrue(restartedRepo.getReceivablesSnapshot().isEmpty())
        assertTrue(restartedRepo.getAllSnapshot().isEmpty())
    }
}
