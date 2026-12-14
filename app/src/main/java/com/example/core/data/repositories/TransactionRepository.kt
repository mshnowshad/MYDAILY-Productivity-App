package com.example.core.data.repositories

import androidx.room.withTransaction
import com.example.core.currency.AppCurrency
import com.example.core.data.database.AccountDao
import com.example.core.data.database.AppDatabase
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
import com.example.screens.tools.income_expense.AccountUiItem
import com.example.screens.tools.income_expense.CategoryUiItem
import com.example.screens.tools.income_expense.FinancialActionResult
import com.example.screens.tools.income_expense.FinancialErrorReason
import com.example.screens.tools.income_expense.PayableUiItem
import com.example.screens.tools.income_expense.PersonUiItem
import com.example.screens.tools.income_expense.ReceivableUiItem
import com.example.screens.tools.income_expense.SettlementStatus
import com.example.screens.tools.income_expense.SettlementUiItem
import com.example.screens.tools.income_expense.TransactionCategoryPreset
import com.example.screens.tools.income_expense.TransactionType
import com.example.screens.tools.income_expense.TransactionUiItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

interface TransactionDataSource {
    fun observeAll(): Flow<List<TransactionUiItem>>
    fun observeCategories(): Flow<List<CategoryUiItem>> = flowOf(defaultCategoryUiItems())
    fun observeAccounts(): Flow<List<AccountUiItem>> = flowOf(listOf(AccountUiItem()))
    fun observePersons(): Flow<List<PersonUiItem>> = flowOf(emptyList())
    fun observeReceivables(): Flow<List<ReceivableUiItem>> = flowOf(emptyList())
    fun observePayables(): Flow<List<PayableUiItem>> = flowOf(emptyList())
    fun observeSettlements(): Flow<List<SettlementUiItem>> = flowOf(emptyList())

    suspend fun ensureDefaultsSeeded() {}

    suspend fun getAllSnapshot(): List<TransactionUiItem>
    suspend fun getExistingIds(): Set<String>
    suspend fun getCategoriesSnapshot(): List<CategoryUiItem> = defaultCategoryUiItems()
    suspend fun getAccountsSnapshot(): List<AccountUiItem> = listOf(AccountUiItem())
    suspend fun getPersonsSnapshot(): List<PersonUiItem> = emptyList()
    suspend fun getReceivablesSnapshot(): List<ReceivableUiItem> = emptyList()
    suspend fun getPayablesSnapshot(): List<PayableUiItem> = emptyList()
    suspend fun getSettlementsSnapshot(): List<SettlementUiItem> = emptyList()

    suspend fun addTransaction(
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long,
        currency: AppCurrency = AppCurrency.BDT
    ): TransactionUiItem

    suspend fun updateTransaction(
        original: TransactionUiItem,
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long
    ): TransactionUiItem

    suspend fun deleteTransaction(id: String)

    suspend fun createTransaction(
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long,
        currency: AppCurrency = AppCurrency.BDT,
        accountId: String = DatabaseMigrations.DEFAULT_ACCOUNT_ID,
        personId: String? = null,
        personName: String? = null,
        addToExpense: Boolean = false
    ): FinancialActionResult<TransactionUiItem> {
        val created = addTransaction(
            type = type,
            amountPaisa = amountPaisa,
            categoryKey = categoryKey,
            customCategoryName = customCategoryName,
            note = note,
            transactionDateMillis = transactionDateMillis,
            currency = currency
        )
        return FinancialActionResult.Success(created)
    }

    suspend fun editTransaction(
        transactionId: String,
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long,
        accountId: String = DatabaseMigrations.DEFAULT_ACCOUNT_ID,
        personId: String? = null,
        personName: String? = null,
        addToExpense: Boolean? = null
    ): FinancialActionResult<TransactionUiItem> =
        FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)

    suspend fun deleteTransactionSafe(id: String): FinancialActionResult<Unit> {
        deleteTransaction(id)
        return FinancialActionResult.Success(Unit)
    }

    suspend fun recordSettlement(
        dueRecordId: String,
        settlementType: TransactionType,
        amountPaisa: Long,
        accountId: String = DatabaseMigrations.DEFAULT_ACCOUNT_ID,
        settlementDateMillis: Long,
        note: String = "",
        currency: AppCurrency = AppCurrency.BDT
    ): FinancialActionResult<SettlementUiItem> =
        FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)

    suspend fun editSettlement(
        settlementId: String,
        amountPaisa: Long,
        accountId: String = DatabaseMigrations.DEFAULT_ACCOUNT_ID,
        settlementDateMillis: Long,
        note: String = ""
    ): FinancialActionResult<SettlementUiItem> =
        FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)

    suspend fun deleteSettlement(settlementId: String): FinancialActionResult<Unit> =
        FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)

    suspend fun addCustomCategory(
        name: String,
        type: TransactionType,
        iconKey: String = "category"
    ): FinancialActionResult<CategoryUiItem> =
        FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)

    suspend fun updateCustomCategory(
        id: String,
        name: String,
        iconKey: String
    ): FinancialActionResult<CategoryUiItem> =
        FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)

    suspend fun setCategoryArchived(
        id: String,
        archived: Boolean
    ): FinancialActionResult<Unit> =
        FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)

    suspend fun deleteOrReassignCategory(
        id: String,
        reassignToCategoryId: String? = null
    ): FinancialActionResult<Unit> =
        FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)

    suspend fun getCategoryUsageCount(id: String): Int = 0

    suspend fun addOrGetPerson(
        name: String,
        phoneOrNote: String = ""
    ): FinancialActionResult<PersonUiItem> =
        FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)

    suspend fun updateAccountOpeningBalance(
        accountId: String,
        openingBalancePaisa: Long
    ): FinancialActionResult<AccountUiItem> =
        FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)

    suspend fun applyImport(
        toUpsert: List<TransactionUiItem>,
        toInsertIgnore: List<TransactionUiItem>
    )

    suspend fun applyFullBackupImport(
        transactions: List<TransactionUiItem>,
        accounts: List<AccountUiItem> = emptyList(),
        persons: List<PersonUiItem> = emptyList(),
        categories: List<CategoryUiItem> = emptyList(),
        receivables: List<ReceivableUiItem> = emptyList(),
        payables: List<PayableUiItem> = emptyList(),
        settlements: List<SettlementUiItem> = emptyList(),
        replaceMatching: Boolean = false
    ) {
        val existingIds = getExistingIds()
        val matching = transactions.filter { it.id in existingIds }
        val newOnly = transactions.filter { it.id !in existingIds }
        applyImport(
            toUpsert = if (replaceMatching) matching else emptyList(),
            toInsertIgnore = newOnly
        )
    }
}

class TransactionRepository(
    private val dao: TransactionDao,
    private val accountDao: AccountDao? = null,
    private val personDao: PersonDao? = null,
    private val categoryDao: CategoryDao? = null,
    private val receivableDao: ReceivableDao? = null,
    private val payableDao: PayableDao? = null,
    private val settlementDao: SettlementDao? = null,
    private val atomicRunner: suspend (suspend () -> Any?) -> Any? = { block -> block() },
    private val clock: () -> Long = { System.currentTimeMillis() }
) : TransactionDataSource {

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T> runAtomic(block: suspend () -> T): T {
        return atomicRunner { block() } as T
    }

    override fun observeAll(): Flow<List<TransactionUiItem>> {
        return dao.observeAll().map { entities -> entities.map { it.toUiItem() } }
    }

    override fun observeCategories(): Flow<List<CategoryUiItem>> {
        val cDao = categoryDao ?: return flowOf(defaultCategoryUiItems())
        return cDao.observeAll().map { entities ->
            if (entities.isEmpty()) defaultCategoryUiItems() else entities.map { it.toUiItem() }
        }
    }

    override fun observeAccounts(): Flow<List<AccountUiItem>> {
        val aDao = accountDao ?: return flowOf(listOf(AccountUiItem()))
        return aDao.observeAll().map { entities ->
            if (entities.isEmpty()) listOf(AccountUiItem()) else entities.map { it.toUiItem() }
        }
    }

    override fun observePersons(): Flow<List<PersonUiItem>> {
        val pDao = personDao ?: return flowOf(emptyList())
        return pDao.observeAll().map { entities -> entities.map { it.toUiItem() } }
    }

    override fun observeReceivables(): Flow<List<ReceivableUiItem>> {
        val rDao = receivableDao ?: return flowOf(emptyList())
        return rDao.observeAll().map { entities -> entities.map { it.toUiItem() } }
    }

    override fun observePayables(): Flow<List<PayableUiItem>> {
        val pDao = payableDao ?: return flowOf(emptyList())
        return pDao.observeAll().map { entities -> entities.map { it.toUiItem() } }
    }

    override fun observeSettlements(): Flow<List<SettlementUiItem>> {
        val sDao = settlementDao ?: return flowOf(emptyList())
        return sDao.observeAll().map { entities -> entities.map { it.toUiItem() } }
    }

    override suspend fun ensureDefaultsSeeded() {
        val now = clock()
        accountDao?.insertIgnore(
            AccountEntity(
                id = DatabaseMigrations.DEFAULT_ACCOUNT_ID,
                name = "Main Account",
                openingBalancePaisa = 0L,
                currencyCode = AppCurrency.BDT.code,
                isDefault = true,
                isArchived = false,
                createdAt = now,
                updatedAt = now
            )
        )
        categoryDao?.insertIgnoreAll(
            defaultCategoryUiItems(now).map { it.toEntity(now) }
        )
    }

    override suspend fun getAllSnapshot(): List<TransactionUiItem> =
        dao.getAllSnapshot().map { it.toUiItem() }

    override suspend fun getExistingIds(): Set<String> =
        dao.getAllIds().toHashSet()

    override suspend fun getCategoriesSnapshot(): List<CategoryUiItem> {
        val stored = categoryDao?.getAllSnapshot()?.map { it.toUiItem() }.orEmpty()
        return if (stored.isEmpty()) defaultCategoryUiItems() else stored
    }

    override suspend fun getAccountsSnapshot(): List<AccountUiItem> {
        val stored = accountDao?.getAllSnapshot()?.map { it.toUiItem() }.orEmpty()
        return if (stored.isEmpty()) listOf(AccountUiItem()) else stored
    }

    override suspend fun getPersonsSnapshot(): List<PersonUiItem> =
        personDao?.getAllSnapshot()?.map { it.toUiItem() }.orEmpty()

    override suspend fun getReceivablesSnapshot(): List<ReceivableUiItem> =
        receivableDao?.getAllSnapshot()?.map { it.toUiItem() }.orEmpty()

    override suspend fun getPayablesSnapshot(): List<PayableUiItem> =
        payableDao?.getAllSnapshot()?.map { it.toUiItem() }.orEmpty()

    override suspend fun getSettlementsSnapshot(): List<SettlementUiItem> =
        settlementDao?.getAllSnapshot()?.map { it.toUiItem() }.orEmpty()

    override suspend fun addTransaction(
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long,
        currency: AppCurrency
    ): TransactionUiItem {
        val result = createTransaction(
            type = type,
            amountPaisa = amountPaisa,
            categoryKey = categoryKey,
            customCategoryName = customCategoryName,
            note = note,
            transactionDateMillis = transactionDateMillis,
            currency = currency
        )
        return when (result) {
            is FinancialActionResult.Success -> result.data
            is FinancialActionResult.Error -> throw IllegalArgumentException("Failed to add transaction: ${result.reason}")
        }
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
        val result = editTransaction(
            transactionId = original.id,
            type = type,
            amountPaisa = amountPaisa,
            categoryKey = categoryKey,
            customCategoryName = customCategoryName,
            note = note,
            transactionDateMillis = transactionDateMillis,
            accountId = original.accountId,
            personId = original.personId,
            personName = null
        )
        return when (result) {
            is FinancialActionResult.Success -> result.data
            is FinancialActionResult.Error -> throw IllegalArgumentException("Failed to update transaction: ${result.reason}")
        }
    }

    override suspend fun deleteTransaction(id: String) {
        val result = deleteTransactionSafe(id)
        if (result is FinancialActionResult.Error && result.reason != FinancialErrorReason.RECORD_NOT_FOUND) {
            throw IllegalStateException("Cannot delete transaction: ${result.reason}")
        }
    }

    override suspend fun createTransaction(
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long,
        currency: AppCurrency,
        accountId: String,
        personId: String?,
        personName: String?,
        addToExpense: Boolean
    ): FinancialActionResult<TransactionUiItem> {
        if (amountPaisa <= 0L) {
            return FinancialActionResult.Error(FinancialErrorReason.INVALID_AMOUNT)
        }
        if (type.isSettlement) {
            return FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
        }

        ensureDefaultsSeeded()

        return runAtomic {
            val now = clock()
            val resolvedAccountId = resolveValidAccountId(accountId, now)
                ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_ACCOUNT)

            when (type) {
                TransactionType.INCOME, TransactionType.EXPENSE -> {
                    val resolvedCategory = resolveOrCreateCategoryForTransaction(
                        type = type,
                        categoryKey = categoryKey,
                        customCategoryName = customCategoryName,
                        allowArchived = false,
                        now = now
                    ) ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_CATEGORY)

                    val item = TransactionUiItem(
                        id = UUID.randomUUID().toString(),
                        type = type,
                        amountPaisa = amountPaisa,
                        currency = currency,
                        categoryKey = resolvedCategory.first,
                        customCategoryName = resolvedCategory.second,
                        note = note.trim(),
                        transactionDateMillis = transactionDateMillis,
                        createdAt = now,
                        updatedAt = now,
                        accountId = resolvedAccountId
                    )
                    dao.insert(item.toEntity())
                    FinancialActionResult.Success(item)
                }

                TransactionType.BORROW -> {
                    val resolvedPerson = resolveOrCreatePerson(personId, personName, now)
                        ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.EMPTY_PERSON)

                    val txId = UUID.randomUUID().toString()
                    val payableId = "payable_$txId"
                    val trimmedNote = note.trim()

                    val payable = PayableEntity(
                        id = payableId,
                        originTransactionId = txId,
                        personId = resolvedPerson.id,
                        accountId = resolvedAccountId,
                        originalAmountPaisa = amountPaisa,
                        totalRepaidPaisa = 0L,
                        remainingDuePaisa = amountPaisa,
                        status = SettlementStatus.UNSETTLED.name,
                        note = trimmedNote,
                        createdDateMillis = transactionDateMillis,
                        createdAt = now,
                        updatedAt = now
                    )
                    val tx = TransactionUiItem(
                        id = txId,
                        type = TransactionType.BORROW,
                        amountPaisa = amountPaisa,
                        currency = currency,
                        categoryKey = "",
                        customCategoryName = null,
                        note = trimmedNote,
                        transactionDateMillis = transactionDateMillis,
                        createdAt = now,
                        updatedAt = now,
                        accountId = resolvedAccountId,
                        personId = resolvedPerson.id,
                        relatedDueId = payableId
                    )
                    payableDao?.upsert(payable)
                    dao.insert(tx.toEntity())
                    if (addToExpense) {
                        val linkedExpenseId = linkedExpenseIdForBorrow(txId)
                        if (dao.getById(linkedExpenseId) == null) {
                            val linkedExpense = TransactionEntity(
                                id = linkedExpenseId,
                                type = TransactionType.EXPENSE.name,
                                amountPaisa = amountPaisa,
                                currencyCode = currency.code,
                                categoryKey = TransactionCategoryPreset.OTHER_EXPENSE.key,
                                customCategoryName = null,
                                note = trimmedNote,
                                transactionDateMillis = transactionDateMillis,
                                createdAt = now,
                                updatedAt = now,
                                accountId = resolvedAccountId,
                                personId = resolvedPerson.id,
                                relatedDueId = payableId,
                                relatedSettlementId = null
                            )
                            dao.insert(linkedExpense)
                        }
                    }
                    FinancialActionResult.Success(tx)
                }

                TransactionType.LEND -> {
                    val resolvedPerson = resolveOrCreatePerson(personId, personName, now)
                        ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.EMPTY_PERSON)

                    val txId = UUID.randomUUID().toString()
                    val receivableId = "receivable_$txId"
                    val trimmedNote = note.trim()

                    val receivable = ReceivableEntity(
                        id = receivableId,
                        originTransactionId = txId,
                        personId = resolvedPerson.id,
                        accountId = resolvedAccountId,
                        originalAmountPaisa = amountPaisa,
                        totalCollectedPaisa = 0L,
                        remainingDuePaisa = amountPaisa,
                        status = SettlementStatus.UNSETTLED.name,
                        note = trimmedNote,
                        createdDateMillis = transactionDateMillis,
                        createdAt = now,
                        updatedAt = now
                    )
                    val tx = TransactionUiItem(
                        id = txId,
                        type = TransactionType.LEND,
                        amountPaisa = amountPaisa,
                        currency = currency,
                        categoryKey = "",
                        customCategoryName = null,
                        note = trimmedNote,
                        transactionDateMillis = transactionDateMillis,
                        createdAt = now,
                        updatedAt = now,
                        accountId = resolvedAccountId,
                        personId = resolvedPerson.id,
                        relatedDueId = receivableId
                    )
                    receivableDao?.upsert(receivable)
                    dao.insert(tx.toEntity())
                    FinancialActionResult.Success(tx)
                }

                TransactionType.PAYABLE_REPAYMENT, TransactionType.RECEIVABLE_COLLECTION ->
                    FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
            }
        }
    }

    override suspend fun recordSettlement(
        dueRecordId: String,
        settlementType: TransactionType,
        amountPaisa: Long,
        accountId: String,
        settlementDateMillis: Long,
        note: String,
        currency: AppCurrency
    ): FinancialActionResult<SettlementUiItem> {
        if (amountPaisa <= 0L) {
            return FinancialActionResult.Error(FinancialErrorReason.INVALID_AMOUNT)
        }
        if (!settlementType.isSettlement) {
            return FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
        }

        ensureDefaultsSeeded()

        return runAtomic {
            val now = clock()
            val resolvedAccountId = resolveValidAccountId(accountId, now)
                ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_ACCOUNT)
            val trimmedNote = note.trim()
            val settlementId = UUID.randomUUID().toString()
            val txId = UUID.randomUUID().toString()

            when (settlementType) {
                TransactionType.PAYABLE_REPAYMENT -> {
                    val pDao = payableDao
                        ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
                    val sDao = settlementDao
                        ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
                    val payable = pDao.getById(dueRecordId)
                        ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.RECORD_NOT_FOUND)

                    val existingSettled = sDao.getForDueRecord(dueRecordId).sumOf { it.amountPaisa }
                    val remaining = (payable.originalAmountPaisa - existingSettled).coerceAtLeast(0L)
                    if (amountPaisa > remaining) {
                        return@runAtomic FinancialActionResult.Error(
                            FinancialErrorReason.OVER_SETTLEMENT,
                            remaining
                        )
                    }

                    val tx = TransactionEntity(
                        id = txId,
                        type = TransactionType.PAYABLE_REPAYMENT.name,
                        amountPaisa = amountPaisa,
                        currencyCode = currency.code,
                        categoryKey = "",
                        customCategoryName = null,
                        note = trimmedNote,
                        transactionDateMillis = settlementDateMillis,
                        createdAt = now,
                        updatedAt = now,
                        accountId = resolvedAccountId,
                        personId = payable.personId,
                        relatedDueId = payable.id,
                        relatedSettlementId = settlementId
                    )
                    val settlement = SettlementEntity(
                        id = settlementId,
                        dueRecordId = payable.id,
                        settlementType = TransactionType.PAYABLE_REPAYMENT.name,
                        transactionId = txId,
                        amountPaisa = amountPaisa,
                        settlementDateMillis = settlementDateMillis,
                        accountId = resolvedAccountId,
                        note = trimmedNote,
                        createdAt = now,
                        updatedAt = now
                    )
                    val newTotalRepaid = existingSettled + amountPaisa
                    val newRemaining = payable.originalAmountPaisa - newTotalRepaid
                    val updatedPayable = payable.copy(
                        totalRepaidPaisa = newTotalRepaid,
                        remainingDuePaisa = newRemaining,
                        status = computeSettlementStatus(payable.originalAmountPaisa, newTotalRepaid).name,
                        updatedAt = now
                    )
                    dao.insert(tx)
                    sDao.upsert(settlement)
                    pDao.upsert(updatedPayable)
                    FinancialActionResult.Success(settlement.toUiItem())
                }

                TransactionType.RECEIVABLE_COLLECTION -> {
                    val rDao = receivableDao
                        ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
                    val sDao = settlementDao
                        ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
                    val receivable = rDao.getById(dueRecordId)
                        ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.RECORD_NOT_FOUND)

                    val existingCollected = sDao.getForDueRecord(dueRecordId).sumOf { it.amountPaisa }
                    val remaining = (receivable.originalAmountPaisa - existingCollected).coerceAtLeast(0L)
                    if (amountPaisa > remaining) {
                        return@runAtomic FinancialActionResult.Error(
                            FinancialErrorReason.OVER_SETTLEMENT,
                            remaining
                        )
                    }

                    val tx = TransactionEntity(
                        id = txId,
                        type = TransactionType.RECEIVABLE_COLLECTION.name,
                        amountPaisa = amountPaisa,
                        currencyCode = currency.code,
                        categoryKey = "",
                        customCategoryName = null,
                        note = trimmedNote,
                        transactionDateMillis = settlementDateMillis,
                        createdAt = now,
                        updatedAt = now,
                        accountId = resolvedAccountId,
                        personId = receivable.personId,
                        relatedDueId = receivable.id,
                        relatedSettlementId = settlementId
                    )
                    val settlement = SettlementEntity(
                        id = settlementId,
                        dueRecordId = receivable.id,
                        settlementType = TransactionType.RECEIVABLE_COLLECTION.name,
                        transactionId = txId,
                        amountPaisa = amountPaisa,
                        settlementDateMillis = settlementDateMillis,
                        accountId = resolvedAccountId,
                        note = trimmedNote,
                        createdAt = now,
                        updatedAt = now
                    )
                    val newTotalCollected = existingCollected + amountPaisa
                    val newRemaining = receivable.originalAmountPaisa - newTotalCollected
                    val updatedReceivable = receivable.copy(
                        totalCollectedPaisa = newTotalCollected,
                        remainingDuePaisa = newRemaining,
                        status = computeSettlementStatus(receivable.originalAmountPaisa, newTotalCollected).name,
                        updatedAt = now
                    )
                    dao.insert(tx)
                    sDao.upsert(settlement)
                    rDao.upsert(updatedReceivable)
                    FinancialActionResult.Success(settlement.toUiItem())
                }

                else -> FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
            }
        }
    }

    override suspend fun editTransaction(
        transactionId: String,
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long,
        accountId: String,
        personId: String?,
        personName: String?,
        addToExpense: Boolean?
    ): FinancialActionResult<TransactionUiItem> {
        if (amountPaisa <= 0L) {
            return FinancialActionResult.Error(FinancialErrorReason.INVALID_AMOUNT)
        }
        ensureDefaultsSeeded()

        return runAtomic {
            val existing = dao.getById(transactionId)?.toUiItem()
                ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.RECORD_NOT_FOUND)
            val now = clock()
            val resolvedAccountId = resolveValidAccountId(accountId, now)
                ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_ACCOUNT)

            // If editing a settlement transaction, delegate to settlement validation & recalculation
            if (existing.type.isSettlement) {
                val settlementId = existing.relatedSettlementId
                    ?: settlementDao?.getByTransactionId(existing.id)?.id
                    ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.RECORD_NOT_FOUND)
                if (type != existing.type) {
                    return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
                }
                return@runAtomic when (
                    val sRes = editSettlementInternal(
                        settlementId = settlementId,
                        amountPaisa = amountPaisa,
                        accountId = resolvedAccountId,
                        settlementDateMillis = transactionDateMillis,
                        note = note,
                        now = now
                    )
                ) {
                    is FinancialActionResult.Success -> {
                        val refreshed = dao.getById(existing.id)?.toUiItem()
                            ?: existing.copy(
                                amountPaisa = amountPaisa,
                                note = note.trim(),
                                transactionDateMillis = transactionDateMillis,
                                accountId = resolvedAccountId,
                                updatedAt = now
                            )
                        FinancialActionResult.Success(refreshed)
                    }
                    is FinancialActionResult.Error -> sRes
                }
            }

            // Cannot mutate a BORROW or LEND into another type if it has dependent settlements, or arbitrarily change origin role
            if (existing.type.isDueOrigin && type != existing.type) {
                return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
            }
            if (!existing.type.isDueOrigin && (type.isDueOrigin || type.isSettlement)) {
                return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
            }

            when (type) {
                TransactionType.INCOME, TransactionType.EXPENSE -> {
                    val resolvedCategory = resolveOrCreateCategoryForTransaction(
                        type = type,
                        categoryKey = categoryKey,
                        customCategoryName = customCategoryName,
                        allowArchived = categoryKey.equals(existing.categoryKey, ignoreCase = true),
                        now = now
                    ) ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_CATEGORY)

                    val updated = existing.copy(
                        type = type,
                        amountPaisa = amountPaisa,
                        categoryKey = resolvedCategory.first,
                        customCategoryName = resolvedCategory.second,
                        note = note.trim(),
                        transactionDateMillis = transactionDateMillis,
                        updatedAt = now,
                        accountId = resolvedAccountId
                    )
                    dao.update(updated.toEntity())
                    FinancialActionResult.Success(updated)
                }

                TransactionType.BORROW -> {
                    val pDao = payableDao
                        ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
                    val payable = existing.relatedDueId?.let { pDao.getById(it) }
                        ?: pDao.getByOriginTransactionId(existing.id)
                        ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.RECORD_NOT_FOUND)

                    val settledSum = settlementDao?.getForDueRecord(payable.id)?.sumOf { it.amountPaisa }
                        ?: payable.totalRepaidPaisa
                    if (amountPaisa < settledSum) {
                        return@runAtomic FinancialActionResult.Error(
                            FinancialErrorReason.AMOUNT_BELOW_SETTLED,
                            settledSum
                        )
                    }

                    val resolvedPerson = resolveOrCreatePerson(
                        personId = personId ?: payable.personId,
                        personName = personName,
                        now = now
                    ) ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.EMPTY_PERSON)

                    val trimmedNote = note.trim()
                    val newRemaining = amountPaisa - settledSum
                    val updatedPayable = payable.copy(
                        personId = resolvedPerson.id,
                        accountId = resolvedAccountId,
                        originalAmountPaisa = amountPaisa,
                        totalRepaidPaisa = settledSum,
                        remainingDuePaisa = newRemaining,
                        status = computeSettlementStatus(amountPaisa, settledSum).name,
                        note = trimmedNote,
                        createdDateMillis = transactionDateMillis,
                        updatedAt = now
                    )
                    val updatedTx = existing.copy(
                        amountPaisa = amountPaisa,
                        categoryKey = "",
                        customCategoryName = null,
                        note = trimmedNote,
                        transactionDateMillis = transactionDateMillis,
                        updatedAt = now,
                        accountId = resolvedAccountId,
                        personId = resolvedPerson.id,
                        relatedDueId = payable.id
                    )
                    pDao.upsert(updatedPayable)
                    dao.update(updatedTx.toEntity())

                    val linkedExpenseId = linkedExpenseIdForBorrow(existing.id)
                    val existingLinkedExpense = dao.getById(linkedExpenseId)
                    when {
                        addToExpense == false -> {
                            if (existingLinkedExpense != null) {
                                dao.deleteById(linkedExpenseId)
                            }
                        }
                        addToExpense == true || (addToExpense == null && existingLinkedExpense != null) -> {
                            if (existingLinkedExpense != null) {
                                dao.update(
                                    existingLinkedExpense.copy(
                                        amountPaisa = amountPaisa,
                                        note = trimmedNote,
                                        transactionDateMillis = transactionDateMillis,
                                        accountId = resolvedAccountId,
                                        personId = resolvedPerson.id,
                                        relatedDueId = payable.id,
                                        updatedAt = now
                                    )
                                )
                            } else {
                                dao.insert(
                                    TransactionEntity(
                                        id = linkedExpenseId,
                                        type = TransactionType.EXPENSE.name,
                                        amountPaisa = amountPaisa,
                                        currencyCode = existing.currency.code,
                                        categoryKey = TransactionCategoryPreset.OTHER_EXPENSE.key,
                                        customCategoryName = null,
                                        note = trimmedNote,
                                        transactionDateMillis = transactionDateMillis,
                                        createdAt = now,
                                        updatedAt = now,
                                        accountId = resolvedAccountId,
                                        personId = resolvedPerson.id,
                                        relatedDueId = payable.id,
                                        relatedSettlementId = null
                                    )
                                )
                            }
                        }
                    }

                    FinancialActionResult.Success(updatedTx)
                }

                TransactionType.LEND -> {
                    val rDao = receivableDao
                        ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
                    val receivable = existing.relatedDueId?.let { rDao.getById(it) }
                        ?: rDao.getByOriginTransactionId(existing.id)
                        ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.RECORD_NOT_FOUND)

                    val collectedSum = settlementDao?.getForDueRecord(receivable.id)?.sumOf { it.amountPaisa }
                        ?: receivable.totalCollectedPaisa
                    if (amountPaisa < collectedSum) {
                        return@runAtomic FinancialActionResult.Error(
                            FinancialErrorReason.AMOUNT_BELOW_SETTLED,
                            collectedSum
                        )
                    }

                    val resolvedPerson = resolveOrCreatePerson(
                        personId = personId ?: receivable.personId,
                        personName = personName,
                        now = now
                    ) ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.EMPTY_PERSON)

                    val trimmedNote = note.trim()
                    val newRemaining = amountPaisa - collectedSum
                    val updatedReceivable = receivable.copy(
                        personId = resolvedPerson.id,
                        accountId = resolvedAccountId,
                        originalAmountPaisa = amountPaisa,
                        totalCollectedPaisa = collectedSum,
                        remainingDuePaisa = newRemaining,
                        status = computeSettlementStatus(amountPaisa, collectedSum).name,
                        note = trimmedNote,
                        createdDateMillis = transactionDateMillis,
                        updatedAt = now
                    )
                    val updatedTx = existing.copy(
                        amountPaisa = amountPaisa,
                        categoryKey = "",
                        customCategoryName = null,
                        note = trimmedNote,
                        transactionDateMillis = transactionDateMillis,
                        updatedAt = now,
                        accountId = resolvedAccountId,
                        personId = resolvedPerson.id,
                        relatedDueId = receivable.id
                    )
                    rDao.upsert(updatedReceivable)
                    dao.update(updatedTx.toEntity())
                    FinancialActionResult.Success(updatedTx)
                }

                TransactionType.PAYABLE_REPAYMENT, TransactionType.RECEIVABLE_COLLECTION ->
                    FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
            }
        }
    }

    override suspend fun editSettlement(
        settlementId: String,
        amountPaisa: Long,
        accountId: String,
        settlementDateMillis: Long,
        note: String
    ): FinancialActionResult<SettlementUiItem> {
        if (amountPaisa <= 0L) {
            return FinancialActionResult.Error(FinancialErrorReason.INVALID_AMOUNT)
        }
        ensureDefaultsSeeded()
        return runAtomic {
            val now = clock()
            val resolvedAccountId = resolveValidAccountId(accountId, now)
                ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_ACCOUNT)
            editSettlementInternal(
                settlementId = settlementId,
                amountPaisa = amountPaisa,
                accountId = resolvedAccountId,
                settlementDateMillis = settlementDateMillis,
                note = note,
                now = now
            )
        }
    }

    private suspend fun editSettlementInternal(
        settlementId: String,
        amountPaisa: Long,
        accountId: String,
        settlementDateMillis: Long,
        note: String,
        now: Long
    ): FinancialActionResult<SettlementUiItem> {
        val sDao = settlementDao
            ?: return FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
        val existingSettlement = sDao.getById(settlementId)
            ?: return FinancialActionResult.Error(FinancialErrorReason.RECORD_NOT_FOUND)
        val trimmedNote = note.trim()

        val otherSettled = sDao.getForDueRecord(existingSettlement.dueRecordId)
            .filterNot { it.id == settlementId }
            .sumOf { it.amountPaisa }

        when (existingSettlement.settlementType) {
            TransactionType.PAYABLE_REPAYMENT.name -> {
                val pDao = payableDao
                    ?: return FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
                val payable = pDao.getById(existingSettlement.dueRecordId)
                    ?: return FinancialActionResult.Error(FinancialErrorReason.RECORD_NOT_FOUND)

                val maxAllowed = (payable.originalAmountPaisa - otherSettled).coerceAtLeast(0L)
                if (amountPaisa > maxAllowed) {
                    return FinancialActionResult.Error(
                        FinancialErrorReason.OVER_SETTLEMENT,
                        maxAllowed
                    )
                }

                val updatedSettlement = existingSettlement.copy(
                    amountPaisa = amountPaisa,
                    accountId = accountId,
                    settlementDateMillis = settlementDateMillis,
                    note = trimmedNote,
                    updatedAt = now
                )
                val newTotalRepaid = otherSettled + amountPaisa
                val updatedPayable = payable.copy(
                    totalRepaidPaisa = newTotalRepaid,
                    remainingDuePaisa = payable.originalAmountPaisa - newTotalRepaid,
                    status = computeSettlementStatus(payable.originalAmountPaisa, newTotalRepaid).name,
                    updatedAt = now
                )
                sDao.upsert(updatedSettlement)
                pDao.upsert(updatedPayable)
                dao.getById(existingSettlement.transactionId)?.let { existingTx ->
                    dao.update(
                        existingTx.copy(
                            amountPaisa = amountPaisa,
                            accountId = accountId,
                            transactionDateMillis = settlementDateMillis,
                            note = trimmedNote,
                            updatedAt = now
                        )
                    )
                }
                return FinancialActionResult.Success(updatedSettlement.toUiItem())
            }

            TransactionType.RECEIVABLE_COLLECTION.name -> {
                val rDao = receivableDao
                    ?: return FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
                val receivable = rDao.getById(existingSettlement.dueRecordId)
                    ?: return FinancialActionResult.Error(FinancialErrorReason.RECORD_NOT_FOUND)

                val maxAllowed = (receivable.originalAmountPaisa - otherSettled).coerceAtLeast(0L)
                if (amountPaisa > maxAllowed) {
                    return FinancialActionResult.Error(
                        FinancialErrorReason.OVER_SETTLEMENT,
                        maxAllowed
                    )
                }

                val updatedSettlement = existingSettlement.copy(
                    amountPaisa = amountPaisa,
                    accountId = accountId,
                    settlementDateMillis = settlementDateMillis,
                    note = trimmedNote,
                    updatedAt = now
                )
                val newTotalCollected = otherSettled + amountPaisa
                val updatedReceivable = receivable.copy(
                    totalCollectedPaisa = newTotalCollected,
                    remainingDuePaisa = receivable.originalAmountPaisa - newTotalCollected,
                    status = computeSettlementStatus(receivable.originalAmountPaisa, newTotalCollected).name,
                    updatedAt = now
                )
                sDao.upsert(updatedSettlement)
                rDao.upsert(updatedReceivable)
                dao.getById(existingSettlement.transactionId)?.let { existingTx ->
                    dao.update(
                        existingTx.copy(
                            amountPaisa = amountPaisa,
                            accountId = accountId,
                            transactionDateMillis = settlementDateMillis,
                            note = trimmedNote,
                            updatedAt = now
                        )
                    )
                }
                return FinancialActionResult.Success(updatedSettlement.toUiItem())
            }

            else -> return FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
        }
    }

    override suspend fun deleteTransactionSafe(id: String): FinancialActionResult<Unit> {
        return runAtomic {
            val existing = dao.getById(id)?.toUiItem()
                ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.RECORD_NOT_FOUND)

            when (existing.type) {
                TransactionType.INCOME, TransactionType.EXPENSE -> {
                    dao.deleteById(id)
                    FinancialActionResult.Success(Unit)
                }

                TransactionType.BORROW -> {
                    val pDao = payableDao
                    val payable = existing.relatedDueId?.let { pDao?.getById(it) }
                        ?: pDao?.getByOriginTransactionId(existing.id)
                    if (payable != null) {
                        val dependentSettlements = settlementDao?.getForDueRecord(payable.id).orEmpty()
                        if (dependentSettlements.isNotEmpty()) {
                            return@runAtomic FinancialActionResult.Error(
                                FinancialErrorReason.CANNOT_DELETE_DUE_WITH_SETTLEMENTS,
                                dependentSettlements.size.toLong()
                            )
                        }
                        pDao?.deleteById(payable.id)
                    }
                    val linkedExpenseId = linkedExpenseIdForBorrow(existing.id)
                    if (dao.getById(linkedExpenseId) != null) {
                        dao.deleteById(linkedExpenseId)
                    }
                    dao.deleteById(id)
                    FinancialActionResult.Success(Unit)
                }

                TransactionType.LEND -> {
                    val rDao = receivableDao
                    val receivable = existing.relatedDueId?.let { rDao?.getById(it) }
                        ?: rDao?.getByOriginTransactionId(existing.id)
                    if (receivable != null) {
                        val dependentSettlements = settlementDao?.getForDueRecord(receivable.id).orEmpty()
                        if (dependentSettlements.isNotEmpty()) {
                            return@runAtomic FinancialActionResult.Error(
                                FinancialErrorReason.CANNOT_DELETE_DUE_WITH_SETTLEMENTS,
                                dependentSettlements.size.toLong()
                            )
                        }
                        rDao?.deleteById(receivable.id)
                    }
                    dao.deleteById(id)
                    FinancialActionResult.Success(Unit)
                }

                TransactionType.PAYABLE_REPAYMENT, TransactionType.RECEIVABLE_COLLECTION -> {
                    val settlement = existing.relatedSettlementId?.let { settlementDao?.getById(it) }
                        ?: settlementDao?.getByTransactionId(existing.id)
                    if (settlement != null) {
                        deleteSettlementInternal(settlement)
                    } else {
                        dao.deleteById(id)
                    }
                    FinancialActionResult.Success(Unit)
                }
            }
        }
    }

    override suspend fun deleteSettlement(settlementId: String): FinancialActionResult<Unit> {
        return runAtomic {
            val sDao = settlementDao
                ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
            val settlement = sDao.getById(settlementId)
                ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.RECORD_NOT_FOUND)
            deleteSettlementInternal(settlement)
            FinancialActionResult.Success(Unit)
        }
    }

    private suspend fun deleteSettlementInternal(settlement: SettlementEntity) {
        val now = clock()
        settlementDao?.deleteById(settlement.id)
        dao.deleteById(settlement.transactionId)

        val remainingSettled = settlementDao?.getForDueRecord(settlement.dueRecordId)
            ?.sumOf { it.amountPaisa } ?: 0L

        when (settlement.settlementType) {
            TransactionType.PAYABLE_REPAYMENT.name -> {
                val pDao = payableDao ?: return
                val payable = pDao.getById(settlement.dueRecordId) ?: return
                pDao.upsert(
                    payable.copy(
                        totalRepaidPaisa = remainingSettled,
                        remainingDuePaisa = (payable.originalAmountPaisa - remainingSettled).coerceAtLeast(0L),
                        status = computeSettlementStatus(payable.originalAmountPaisa, remainingSettled).name,
                        updatedAt = now
                    )
                )
            }

            TransactionType.RECEIVABLE_COLLECTION.name -> {
                val rDao = receivableDao ?: return
                val receivable = rDao.getById(settlement.dueRecordId) ?: return
                rDao.upsert(
                    receivable.copy(
                        totalCollectedPaisa = remainingSettled,
                        remainingDuePaisa = (receivable.originalAmountPaisa - remainingSettled).coerceAtLeast(0L),
                        status = computeSettlementStatus(receivable.originalAmountPaisa, remainingSettled).name,
                        updatedAt = now
                    )
                )
            }
        }
    }

    override suspend fun addCustomCategory(
        name: String,
        type: TransactionType,
        iconKey: String
    ): FinancialActionResult<CategoryUiItem> {
        if (!type.requiresCategory) {
            return FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
        }
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return FinancialActionResult.Error(FinancialErrorReason.INVALID_CATEGORY)
        }
        val cDao = categoryDao
            ?: return FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)

        ensureDefaultsSeeded()

        return runAtomic {
            val now = clock()
            val existingByName = cDao.findByTypeAndName(type.name, trimmed)
            if (existingByName != null) {
                if (!existingByName.isArchived) {
                    return@runAtomic FinancialActionResult.Error(FinancialErrorReason.DUPLICATE_CATEGORY)
                }
                val restored = existingByName.copy(
                    name = trimmed,
                    iconKey = iconKey,
                    isArchived = false,
                    updatedAt = now
                )
                cDao.upsert(restored)
                return@runAtomic FinancialActionResult.Success(restored.toUiItem())
            }

            val id = "cat_${type.name.lowercase()}_${UUID.randomUUID().toString().take(8)}"
            val entity = CategoryEntity(
                id = id,
                name = trimmed,
                type = type.name,
                iconKey = iconKey,
                isDefault = false,
                isArchived = false,
                sortOrder = 100,
                createdAt = now,
                updatedAt = now
            )
            cDao.upsert(entity)
            FinancialActionResult.Success(entity.toUiItem())
        }
    }

    override suspend fun updateCustomCategory(
        id: String,
        name: String,
        iconKey: String
    ): FinancialActionResult<CategoryUiItem> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return FinancialActionResult.Error(FinancialErrorReason.INVALID_CATEGORY)
        }
        val cDao = categoryDao
            ?: return FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)

        return runAtomic {
            val existing = cDao.getById(id)
                ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.RECORD_NOT_FOUND)
            val conflict = cDao.findByTypeAndName(existing.type, trimmed)
            if (conflict != null && conflict.id != existing.id) {
                return@runAtomic FinancialActionResult.Error(FinancialErrorReason.DUPLICATE_CATEGORY)
            }
            val now = clock()
            val updated = existing.copy(
                name = trimmed,
                iconKey = iconKey,
                updatedAt = now
            )
            cDao.update(updated)
            FinancialActionResult.Success(updated.toUiItem())
        }
    }

    override suspend fun setCategoryArchived(
        id: String,
        archived: Boolean
    ): FinancialActionResult<Unit> {
        val cDao = categoryDao
            ?: return FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
        return runAtomic {
            val existing = cDao.getById(id)
                ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.RECORD_NOT_FOUND)
            if (existing.isDefault && archived) {
                return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
            }
            cDao.setArchived(id, archived, clock())
            FinancialActionResult.Success(Unit)
        }
    }

    override suspend fun getCategoryUsageCount(id: String): Int =
        dao.countByCategoryKey(id)

    override suspend fun deleteOrReassignCategory(
        id: String,
        reassignToCategoryId: String?
    ): FinancialActionResult<Unit> {
        val cDao = categoryDao
            ?: return FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
        return runAtomic {
            val existing = cDao.getById(id)
                ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.RECORD_NOT_FOUND)
            if (existing.isDefault) {
                return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
            }

            val usageCount = dao.countByCategoryKey(existing.id)
            if (usageCount > 0) {
                val targetId = reassignToCategoryId?.trim().orEmpty()
                if (targetId.isEmpty() || targetId == existing.id) {
                    return@runAtomic FinancialActionResult.Error(
                        FinancialErrorReason.CATEGORY_IN_USE,
                        usageCount.toLong()
                    )
                }
                val targetCategory = cDao.getById(targetId)
                    ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_CATEGORY)
                if (targetCategory.type != existing.type || targetCategory.isArchived) {
                    return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_CATEGORY)
                }
                dao.reassignCategory(
                    oldCategoryKey = existing.id,
                    type = existing.type,
                    newCategoryKey = targetCategory.id,
                    newCustomName = if (targetCategory.isDefault) null else targetCategory.name,
                    updatedAt = clock()
                )
            }

            cDao.deleteById(existing.id)
            FinancialActionResult.Success(Unit)
        }
    }

    override suspend fun addOrGetPerson(
        name: String,
        phoneOrNote: String
    ): FinancialActionResult<PersonUiItem> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return FinancialActionResult.Error(FinancialErrorReason.EMPTY_PERSON)
        }
        val pDao = personDao
            ?: return FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
        return runAtomic {
            val existing = pDao.findByNameIgnoreCase(trimmed)
            if (existing != null) {
                return@runAtomic FinancialActionResult.Success(existing.toUiItem())
            }
            val now = clock()
            val entity = PersonEntity(
                id = "person_${UUID.randomUUID().toString().take(8)}",
                name = trimmed,
                phoneOrNote = phoneOrNote.trim(),
                isArchived = false,
                createdAt = now,
                updatedAt = now
            )
            pDao.upsert(entity)
            FinancialActionResult.Success(entity.toUiItem())
        }
    }

    override suspend fun updateAccountOpeningBalance(
        accountId: String,
        openingBalancePaisa: Long
    ): FinancialActionResult<AccountUiItem> {
        val aDao = accountDao
            ?: return FinancialActionResult.Error(FinancialErrorReason.INVALID_OPERATION)
        ensureDefaultsSeeded()
        return runAtomic {
            val existing = aDao.getById(accountId)
                ?: return@runAtomic FinancialActionResult.Error(FinancialErrorReason.INVALID_ACCOUNT)
            val updated = existing.copy(
                openingBalancePaisa = openingBalancePaisa,
                updatedAt = clock()
            )
            aDao.upsert(updated)
            FinancialActionResult.Success(updated.toUiItem())
        }
    }

    override suspend fun applyImport(
        toUpsert: List<TransactionUiItem>,
        toInsertIgnore: List<TransactionUiItem>
    ) {
        ensureDefaultsSeeded()
        runAtomic {
            val now = clock()
            val existingIds = dao.getAllIds().toHashSet()
            val convertedUpsert = toUpsert.map { normalizeImportedTransaction(it) }
            val convertedInsert = toInsertIgnore.filter { it.id !in existingIds }.map { normalizeImportedTransaction(it) }
            val allApplied = convertedUpsert + convertedInsert

            for (tx in allApplied) {
                ensureImportedSupportingRecords(tx, now)
            }

            dao.applyImport(
                toUpsert = convertedUpsert.map { it.toEntity() },
                toInsertIgnore = convertedInsert.map { it.toEntity() }
            )
        }
    }

    override suspend fun applyFullBackupImport(
        transactions: List<TransactionUiItem>,
        accounts: List<AccountUiItem>,
        persons: List<PersonUiItem>,
        categories: List<CategoryUiItem>,
        receivables: List<ReceivableUiItem>,
        payables: List<PayableUiItem>,
        settlements: List<SettlementUiItem>,
        replaceMatching: Boolean
    ) {
        ensureDefaultsSeeded()
        runAtomic {
            val now = clock()
            if (replaceMatching) {
                accountDao?.upsertAll(accounts.map { it.toEntity(now) })
                personDao?.upsertAll(persons.map { it.toEntity(now) })
                categoryDao?.upsertAll(categories.map { it.toEntity(now) })
                receivableDao?.upsertAll(receivables.map { it.toEntity() })
                payableDao?.upsertAll(payables.map { it.toEntity() })
                settlementDao?.upsertAll(settlements.map { it.toEntity() })
            } else {
                accountDao?.insertIgnoreAll(accounts.map { it.toEntity(now) })
                personDao?.insertIgnoreAll(persons.map { it.toEntity(now) })
                categoryDao?.insertIgnoreAll(categories.map { it.toEntity(now) })
                receivableDao?.insertIgnoreAll(receivables.map { it.toEntity() })
                payableDao?.insertIgnoreAll(payables.map { it.toEntity() })
                settlementDao?.insertIgnoreAll(settlements.map { it.toEntity() })
            }

            val existingIds = dao.getAllIds().toHashSet()
            val normalized = transactions.map { normalizeImportedTransaction(it) }
            val toUpsert = if (replaceMatching) normalized.filter { it.id in existingIds } else emptyList()
            val toInsert = normalized.filter { it.id !in existingIds }

            val explicitReceivableTxIds = receivables.mapTo(HashSet()) { it.originTransactionId }
            val explicitPayableTxIds = payables.mapTo(HashSet()) { it.originTransactionId }

            for (tx in toUpsert + toInsert) {
                ensureImportedSupportingRecords(
                    tx = tx,
                    now = now,
                    skipDueCreationIfOriginIn = explicitReceivableTxIds + explicitPayableTxIds
                )
            }

            dao.applyImport(
                toUpsert = toUpsert.map { it.toEntity() },
                toInsertIgnore = toInsert.map { it.toEntity() }
            )
        }
    }

    private fun normalizeImportedTransaction(item: TransactionUiItem): TransactionUiItem {
        // Legacy v1 compatibility: INCOME + categoryKey='due' upgrades cleanly to BORROW
        return if (item.type == TransactionType.INCOME && item.categoryKey.equals("due", ignoreCase = true)) {
            item.copy(
                type = TransactionType.BORROW,
                categoryKey = "",
                customCategoryName = null,
                personId = item.personId ?: DatabaseMigrations.LEGACY_PERSON_ID,
                relatedDueId = item.relatedDueId ?: "payable_${item.id}"
            )
        } else {
            item
        }
    }

    private suspend fun ensureImportedSupportingRecords(
        tx: TransactionUiItem,
        now: Long,
        skipDueCreationIfOriginIn: Set<String> = emptySet()
    ) {
        if (tx.type.requiresCategory && tx.categoryKey.isNotBlank()) {
            val cDao = categoryDao
            val isDefault = TransactionCategoryPreset.findByKey(tx.categoryKey) != null
            if (!isDefault && cDao != null && cDao.getById(tx.categoryKey) == null) {
                val displayName = tx.customCategoryName?.takeIf { it.isNotBlank() } ?: tx.categoryKey
                cDao.insertIgnore(
                    CategoryEntity(
                        id = tx.categoryKey,
                        name = displayName,
                        type = tx.type.name,
                        iconKey = if (tx.type == TransactionType.INCOME) "payments" else "category",
                        isDefault = false,
                        isArchived = false,
                        sortOrder = 100,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        }
        if (tx.type == TransactionType.BORROW && tx.id !in skipDueCreationIfOriginIn) {
            val pId = tx.personId ?: DatabaseMigrations.LEGACY_PERSON_ID
            ensurePersonExists(pId, "Personal Contact", now)
            val payableId = tx.relatedDueId ?: "payable_${tx.id}"
            payableDao?.insertIgnoreAll(
                listOf(
                    PayableEntity(
                        id = payableId,
                        originTransactionId = tx.id,
                        personId = pId,
                        accountId = tx.accountId,
                        originalAmountPaisa = tx.amountPaisa,
                        totalRepaidPaisa = 0L,
                        remainingDuePaisa = tx.amountPaisa,
                        status = SettlementStatus.UNSETTLED.name,
                        note = tx.note,
                        createdDateMillis = tx.transactionDateMillis,
                        createdAt = tx.createdAt,
                        updatedAt = tx.updatedAt
                    )
                )
            )
        } else if (tx.type == TransactionType.LEND && tx.id !in skipDueCreationIfOriginIn) {
            val pId = tx.personId ?: DatabaseMigrations.LEGACY_PERSON_ID
            ensurePersonExists(pId, "Personal Contact", now)
            val receivableId = tx.relatedDueId ?: "receivable_${tx.id}"
            receivableDao?.insertIgnoreAll(
                listOf(
                    ReceivableEntity(
                        id = receivableId,
                        originTransactionId = tx.id,
                        personId = pId,
                        accountId = tx.accountId,
                        originalAmountPaisa = tx.amountPaisa,
                        totalCollectedPaisa = 0L,
                        remainingDuePaisa = tx.amountPaisa,
                        status = SettlementStatus.UNSETTLED.name,
                        note = tx.note,
                        createdDateMillis = tx.transactionDateMillis,
                        createdAt = tx.createdAt,
                        updatedAt = tx.updatedAt
                    )
                )
            )
        }
    }

    private suspend fun ensurePersonExists(personId: String, fallbackName: String, now: Long) {
        val pDao = personDao ?: return
        if (pDao.getById(personId) == null) {
            pDao.insertIgnore(
                PersonEntity(
                    id = personId,
                    name = fallbackName,
                    phoneOrNote = "",
                    isArchived = false,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }

    private suspend fun resolveValidAccountId(accountId: String, now: Long): String? {
        val aDao = accountDao ?: return DatabaseMigrations.DEFAULT_ACCOUNT_ID
        val targetId = accountId.ifBlank { DatabaseMigrations.DEFAULT_ACCOUNT_ID }
        val existing = aDao.getById(targetId)
        if (existing != null && !existing.isArchived) return existing.id
        if (targetId == DatabaseMigrations.DEFAULT_ACCOUNT_ID) {
            aDao.insertIgnore(
                AccountEntity(
                    id = DatabaseMigrations.DEFAULT_ACCOUNT_ID,
                    name = "Main Account",
                    openingBalancePaisa = 0L,
                    currencyCode = AppCurrency.BDT.code,
                    isDefault = true,
                    isArchived = false,
                    createdAt = now,
                    updatedAt = now
                )
            )
            return DatabaseMigrations.DEFAULT_ACCOUNT_ID
        }
        return null
    }

    private suspend fun resolveOrCreatePerson(
        personId: String?,
        personName: String?,
        now: Long
    ): PersonEntity? {
        val pDao = personDao ?: run {
            val trimmed = personName?.trim().orEmpty()
            return if (!personId.isNullOrBlank()) {
                PersonEntity(personId, trimmed.ifBlank { "Contact" }, "", false, now, now)
            } else if (trimmed.isNotBlank()) {
                PersonEntity("person_${trimmed.lowercase()}", trimmed, "", false, now, now)
            } else {
                null
            }
        }
        if (!personId.isNullOrBlank()) {
            val byId = pDao.getById(personId)
            if (byId != null) return byId
        }
        val trimmedName = personName?.trim().orEmpty()
        if (trimmedName.isEmpty()) return null

        val byName = pDao.findByNameIgnoreCase(trimmedName)
        if (byName != null) return byName

        val created = PersonEntity(
            id = "person_${UUID.randomUUID().toString().take(8)}",
            name = trimmedName,
            phoneOrNote = "",
            isArchived = false,
            createdAt = now,
            updatedAt = now
        )
        pDao.upsert(created)
        return created
    }

    private suspend fun resolveOrCreateCategoryForTransaction(
        type: TransactionType,
        categoryKey: String,
        customCategoryName: String?,
        allowArchived: Boolean,
        now: Long
    ): Pair<String, String?>? {
        val cDao = categoryDao
        val trimmedKey = categoryKey.trim()
        val trimmedCustom = customCategoryName?.trim()?.takeIf { it.isNotEmpty() }

        if (cDao == null) {
            val preset = TransactionCategoryPreset.findByKey(trimmedKey)
            if (preset != null) {
                return if (preset.type == type) preset.key to null else null
            }
            val effectiveKey = trimmedKey.ifBlank { trimmedCustom.orEmpty() }
            return if (effectiveKey.isEmpty()) null else effectiveKey to (trimmedCustom ?: effectiveKey)
        }

        // First look up by key/id
        if (trimmedKey.isNotEmpty()) {
            val byId = cDao.getById(trimmedKey)
            if (byId != null) {
                if (byId.type != type.name) return null
                if (byId.isArchived && !allowArchived) return null
                val customLabel = if (byId.isDefault) null else byId.name
                return byId.id to customLabel
            }
        }

        // If custom name provided (e.g. inline custom category), match by type + name or create
        val candidateName = trimmedCustom ?: trimmedKey
        if (candidateName.isEmpty()) return null

        val byName = cDao.findByTypeAndName(type.name, candidateName)
        if (byName != null) {
            if (byName.isArchived) {
                cDao.upsert(byName.copy(isArchived = false, updatedAt = now))
            }
            return byName.id to if (byName.isDefault) null else byName.name
        }

        // Verify candidateKey does not belong to the OTHER transaction type!
        val crossType = cDao.getById(trimmedKey)
        if (crossType != null && crossType.type != type.name) {
            return null
        }

        val newId = "cat_${type.name.lowercase()}_${UUID.randomUUID().toString().take(8)}"
        val created = CategoryEntity(
            id = newId,
            name = candidateName,
            type = type.name,
            iconKey = if (type == TransactionType.INCOME) "payments" else "category",
            isDefault = false,
            isArchived = false,
            sortOrder = 100,
            createdAt = now,
            updatedAt = now
        )
        cDao.upsert(created)
        return created.id to created.name
    }

    companion object {
        fun linkedExpenseIdForBorrow(borrowTransactionId: String): String =
            "expense_for_$borrowTransactionId"

        fun fromDatabase(db: AppDatabase, clock: () -> Long = { System.currentTimeMillis() }): TransactionRepository {
            return TransactionRepository(
                dao = db.transactionDao(),
                accountDao = db.accountDao(),
                personDao = db.personDao(),
                categoryDao = db.categoryDao(),
                receivableDao = db.receivableDao(),
                payableDao = db.payableDao(),
                settlementDao = db.settlementDao(),
                atomicRunner = { block -> db.withTransaction { block() } },
                clock = clock
            )
        }

        fun computeSettlementStatus(originalAmountPaisa: Long, settledAmountPaisa: Long): SettlementStatus {
            return when {
                settledAmountPaisa <= 0L -> SettlementStatus.UNSETTLED
                settledAmountPaisa >= originalAmountPaisa -> SettlementStatus.FULLY_SETTLED
                else -> SettlementStatus.PARTIALLY_SETTLED
            }
        }
    }
}

fun defaultCategoryUiItems(now: Long = 0L): List<CategoryUiItem> {
    val income = TransactionCategoryPreset.forType(TransactionType.INCOME).mapIndexed { index, preset ->
        CategoryUiItem(
            id = preset.key,
            name = when (preset) {
                TransactionCategoryPreset.TUTORING -> "Tutoring"
                TransactionCategoryPreset.FREELANCE -> "Freelancing"
                TransactionCategoryPreset.SALARY -> "Job / Salary"
                TransactionCategoryPreset.BUSINESS -> "Business"
                TransactionCategoryPreset.GIFT -> "Gift"
                else -> "Others"
            },
            type = TransactionType.INCOME,
            iconKey = preset.iconKey,
            isDefault = true,
            isArchived = false,
            sortOrder = index
        )
    }
    val expense = TransactionCategoryPreset.forType(TransactionType.EXPENSE).mapIndexed { index, preset ->
        CategoryUiItem(
            id = preset.key,
            name = when (preset) {
                TransactionCategoryPreset.EDUCATION -> "Education"
                TransactionCategoryPreset.FOOD -> "Food"
                TransactionCategoryPreset.TRANSPORT -> "Transport"
                TransactionCategoryPreset.SHOPPING -> "Shopping"
                TransactionCategoryPreset.BILLS -> "Bills & Utilities"
                else -> "Others"
            },
            type = TransactionType.EXPENSE,
            iconKey = preset.iconKey,
            isDefault = true,
            isArchived = false,
            sortOrder = index
        )
    }
    return income + expense
}

fun TransactionEntity.toUiItem(): TransactionUiItem {
    val parsedType = TransactionType.entries.firstOrNull {
        it.name.equals(type, ignoreCase = true)
    } ?: TransactionType.EXPENSE
    return TransactionUiItem(
        id = id,
        type = parsedType,
        amountPaisa = amountPaisa,
        currency = AppCurrency.fromCode(currencyCode),
        categoryKey = categoryKey,
        customCategoryName = customCategoryName,
        note = note,
        transactionDateMillis = transactionDateMillis,
        createdAt = createdAt,
        updatedAt = updatedAt,
        accountId = accountId,
        personId = personId,
        relatedDueId = relatedDueId,
        relatedSettlementId = relatedSettlementId
    )
}

fun TransactionUiItem.toEntity(): TransactionEntity {
    return TransactionEntity(
        id = id,
        type = type.name,
        amountPaisa = amountPaisa,
        currencyCode = currency.code,
        categoryKey = categoryKey,
        customCategoryName = customCategoryName,
        note = note,
        transactionDateMillis = transactionDateMillis,
        createdAt = createdAt,
        updatedAt = updatedAt,
        accountId = accountId,
        personId = personId,
        relatedDueId = relatedDueId,
        relatedSettlementId = relatedSettlementId
    )
}

fun AccountEntity.toUiItem(): AccountUiItem = AccountUiItem(
    id = id,
    name = name,
    openingBalancePaisa = openingBalancePaisa,
    currency = AppCurrency.fromCode(currencyCode),
    isDefault = isDefault,
    isArchived = isArchived
)

fun AccountUiItem.toEntity(now: Long): AccountEntity = AccountEntity(
    id = id,
    name = name,
    openingBalancePaisa = openingBalancePaisa,
    currencyCode = currency.code,
    isDefault = isDefault,
    isArchived = isArchived,
    createdAt = now,
    updatedAt = now
)

fun PersonEntity.toUiItem(): PersonUiItem = PersonUiItem(
    id = id,
    name = name,
    phoneOrNote = phoneOrNote,
    isArchived = isArchived
)

fun PersonUiItem.toEntity(now: Long): PersonEntity = PersonEntity(
    id = id,
    name = name,
    phoneOrNote = phoneOrNote,
    isArchived = isArchived,
    createdAt = now,
    updatedAt = now
)

fun CategoryEntity.toUiItem(): CategoryUiItem {
    val parsedType = if (type.equals(TransactionType.INCOME.name, ignoreCase = true)) {
        TransactionType.INCOME
    } else {
        TransactionType.EXPENSE
    }
    return CategoryUiItem(
        id = id,
        name = name,
        type = parsedType,
        iconKey = iconKey,
        isDefault = isDefault,
        isArchived = isArchived,
        sortOrder = sortOrder
    )
}

fun CategoryUiItem.toEntity(now: Long): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    type = type.name,
    iconKey = iconKey,
    isDefault = isDefault,
    isArchived = isArchived,
    sortOrder = sortOrder,
    createdAt = now,
    updatedAt = now
)

fun ReceivableEntity.toUiItem(): ReceivableUiItem = ReceivableUiItem(
    id = id,
    originTransactionId = originTransactionId,
    personId = personId,
    accountId = accountId,
    originalAmountPaisa = originalAmountPaisa,
    totalCollectedPaisa = totalCollectedPaisa,
    remainingDuePaisa = remainingDuePaisa,
    status = SettlementStatus.fromName(status),
    note = note,
    createdDateMillis = createdDateMillis,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun ReceivableUiItem.toEntity(): ReceivableEntity = ReceivableEntity(
    id = id,
    originTransactionId = originTransactionId,
    personId = personId,
    accountId = accountId,
    originalAmountPaisa = originalAmountPaisa,
    totalCollectedPaisa = totalCollectedPaisa,
    remainingDuePaisa = remainingDuePaisa,
    status = status.name,
    note = note,
    createdDateMillis = createdDateMillis,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun PayableEntity.toUiItem(): PayableUiItem = PayableUiItem(
    id = id,
    originTransactionId = originTransactionId,
    personId = personId,
    accountId = accountId,
    originalAmountPaisa = originalAmountPaisa,
    totalRepaidPaisa = totalRepaidPaisa,
    remainingDuePaisa = remainingDuePaisa,
    status = SettlementStatus.fromName(status),
    note = note,
    createdDateMillis = createdDateMillis,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun PayableUiItem.toEntity(): PayableEntity = PayableEntity(
    id = id,
    originTransactionId = originTransactionId,
    personId = personId,
    accountId = accountId,
    originalAmountPaisa = originalAmountPaisa,
    totalRepaidPaisa = totalRepaidPaisa,
    remainingDuePaisa = remainingDuePaisa,
    status = status.name,
    note = note,
    createdDateMillis = createdDateMillis,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun SettlementEntity.toUiItem(): SettlementUiItem {
    val parsedType = if (settlementType.equals(TransactionType.PAYABLE_REPAYMENT.name, ignoreCase = true)) {
        TransactionType.PAYABLE_REPAYMENT
    } else {
        TransactionType.RECEIVABLE_COLLECTION
    }
    return SettlementUiItem(
        id = id,
        dueRecordId = dueRecordId,
        settlementType = parsedType,
        transactionId = transactionId,
        amountPaisa = amountPaisa,
        settlementDateMillis = settlementDateMillis,
        accountId = accountId,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun SettlementUiItem.toEntity(): SettlementEntity = SettlementEntity(
    id = id,
    dueRecordId = dueRecordId,
    settlementType = settlementType.name,
    transactionId = transactionId,
    amountPaisa = amountPaisa,
    settlementDateMillis = settlementDateMillis,
    accountId = accountId,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt
)
