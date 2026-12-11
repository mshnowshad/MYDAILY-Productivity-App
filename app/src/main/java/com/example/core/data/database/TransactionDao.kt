package com.example.core.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.core.data.models.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions ORDER BY transactionDateMillis DESC, createdAt DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY transactionDateMillis DESC, createdAt DESC")
    suspend fun getAllSnapshot(): List<TransactionEntity>

    @Query("SELECT id FROM transactions")
    suspend fun getAllIds(): List<String>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TransactionEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE LOWER(categoryKey) = LOWER(:categoryKey)")
    suspend fun countByCategoryKey(categoryKey: String): Int

    @Query(
        "UPDATE transactions " +
            "SET categoryKey = :newCategoryKey, customCategoryName = :newCustomName, updatedAt = :updatedAt " +
            "WHERE LOWER(categoryKey) = LOWER(:oldCategoryKey) AND UPPER(type) = UPPER(:type)"
    )
    suspend fun reassignCategory(
        oldCategoryKey: String,
        type: String,
        newCategoryKey: String,
        newCustomName: String?,
        updatedAt: Long
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TransactionEntity)

    @Update
    suspend fun update(entity: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreDuplicates(entities: List<TransactionEntity>)

    @Transaction
    suspend fun applyImport(
        toUpsert: List<TransactionEntity>,
        toInsertIgnore: List<TransactionEntity>
    ) {
        if (toUpsert.isNotEmpty()) {
            upsertAll(toUpsert)
        }
        if (toInsertIgnore.isNotEmpty()) {
            insertIgnoreDuplicates(toInsertIgnore)
        }
    }
}
