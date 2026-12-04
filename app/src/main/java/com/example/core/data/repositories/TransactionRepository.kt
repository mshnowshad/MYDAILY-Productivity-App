package com.example.core.data.repositories

import com.example.core.currency.AppCurrency
import com.example.core.data.database.TransactionDao
import com.example.core.data.models.TransactionEntity
import com.example.screens.tools.income_expense.TransactionType
import com.example.screens.tools.income_expense.TransactionUiItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

interface TransactionDataSource {
    fun observeAll(): Flow<List<TransactionUiItem>>
    suspend fun getAllSnapshot(): List<TransactionUiItem>
    suspend fun getExistingIds(): Set<String>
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
    suspend fun applyImport(
        toUpsert: List<TransactionUiItem>,
        toInsertIgnore: List<TransactionUiItem>
    )
}

class TransactionRepository(
    private val dao: TransactionDao,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : TransactionDataSource {

    override fun observeAll(): Flow<List<TransactionUiItem>> {
        return dao.observeAll().map { entities ->
            entities.map { it.toUiItem() }
        }
    }

    override suspend fun getAllSnapshot(): List<TransactionUiItem> {
        return dao.getAllSnapshot().map { it.toUiItem() }
    }

    override suspend fun getExistingIds(): Set<String> {
        return dao.getAllIds().toHashSet()
    }

    override suspend fun addTransaction(
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long,
        currency: AppCurrency
    ): TransactionUiItem {
        require(amountPaisa > 0L) { "Amount must be greater than zero" }
        val now = clock()
        val item = TransactionUiItem(
            id = UUID.randomUUID().toString(),
            type = type,
            amountPaisa = amountPaisa,
            currency = currency,
            categoryKey = categoryKey,
            customCategoryName = customCategoryName?.takeIf { it.isNotBlank() },
            note = note.trim(),
            transactionDateMillis = transactionDateMillis,
            createdAt = now,
            updatedAt = now
        )
        dao.insert(item.toEntity())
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
        require(amountPaisa > 0L) { "Amount must be greater than zero" }
        val updated = original.copy(
            type = type,
            amountPaisa = amountPaisa,
            categoryKey = categoryKey,
            customCategoryName = customCategoryName?.takeIf { it.isNotBlank() },
            note = note.trim(),
            transactionDateMillis = transactionDateMillis,
            updatedAt = clock()
        )
        dao.update(updated.toEntity())
        return updated
    }

    override suspend fun deleteTransaction(id: String) {
        dao.deleteById(id)
    }

    override suspend fun applyImport(
        toUpsert: List<TransactionUiItem>,
        toInsertIgnore: List<TransactionUiItem>
    ) {
        dao.applyImport(
            toUpsert = toUpsert.map { it.toEntity() },
            toInsertIgnore = toInsertIgnore.map { it.toEntity() }
        )
    }
}

fun TransactionEntity.toUiItem(): TransactionUiItem {
    val parsedType = if (type.equals(TransactionType.INCOME.name, ignoreCase = true)) {
        TransactionType.INCOME
    } else {
        TransactionType.EXPENSE
    }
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
        updatedAt = updatedAt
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
        updatedAt = updatedAt
    )
}
