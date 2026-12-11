package com.example.core.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.core.data.models.AccountEntity
import com.example.core.data.models.CategoryEntity
import com.example.core.data.models.PayableEntity
import com.example.core.data.models.PersonEntity
import com.example.core.data.models.ReceivableEntity
import com.example.core.data.models.SettlementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY isDefault DESC, createdAt ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY isDefault DESC, createdAt ASC")
    suspend fun getAllSnapshot(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AccountEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreAll(entities: List<AccountEntity>)
}

@Dao
interface PersonDao {
    @Query("SELECT * FROM persons ORDER BY isArchived ASC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM persons ORDER BY isArchived ASC, name COLLATE NOCASE ASC")
    suspend fun getAllSnapshot(): List<PersonEntity>

    @Query("SELECT * FROM persons WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PersonEntity?

    @Query("SELECT * FROM persons WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findByNameIgnoreCase(name: String): PersonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PersonEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: PersonEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<PersonEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreAll(entities: List<PersonEntity>)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAllSnapshot(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CategoryEntity?

    @Query("SELECT * FROM categories WHERE type = :type AND LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findByTypeAndName(type: String, name: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreAll(entities: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CategoryEntity>)

    @Update
    suspend fun update(entity: CategoryEntity)

    @Query("UPDATE categories SET isArchived = :archived, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, updatedAt: Long)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ReceivableDao {
    @Query("SELECT * FROM receivables ORDER BY createdDateMillis DESC, createdAt DESC")
    fun observeAll(): Flow<List<ReceivableEntity>>

    @Query("SELECT * FROM receivables ORDER BY createdDateMillis DESC, createdAt DESC")
    suspend fun getAllSnapshot(): List<ReceivableEntity>

    @Query("SELECT * FROM receivables WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ReceivableEntity?

    @Query("SELECT * FROM receivables WHERE originTransactionId = :txId LIMIT 1")
    suspend fun getByOriginTransactionId(txId: String): ReceivableEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ReceivableEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ReceivableEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreAll(entities: List<ReceivableEntity>)

    @Query("DELETE FROM receivables WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PayableDao {
    @Query("SELECT * FROM payables ORDER BY createdDateMillis DESC, createdAt DESC")
    fun observeAll(): Flow<List<PayableEntity>>

    @Query("SELECT * FROM payables ORDER BY createdDateMillis DESC, createdAt DESC")
    suspend fun getAllSnapshot(): List<PayableEntity>

    @Query("SELECT * FROM payables WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PayableEntity?

    @Query("SELECT * FROM payables WHERE originTransactionId = :txId LIMIT 1")
    suspend fun getByOriginTransactionId(txId: String): PayableEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PayableEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<PayableEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreAll(entities: List<PayableEntity>)

    @Query("DELETE FROM payables WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface SettlementDao {
    @Query("SELECT * FROM settlements ORDER BY settlementDateMillis DESC, createdAt DESC")
    fun observeAll(): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM settlements ORDER BY settlementDateMillis DESC, createdAt DESC")
    suspend fun getAllSnapshot(): List<SettlementEntity>

    @Query("SELECT * FROM settlements WHERE dueRecordId = :dueRecordId ORDER BY settlementDateMillis ASC, createdAt ASC")
    suspend fun getForDueRecord(dueRecordId: String): List<SettlementEntity>

    @Query("SELECT * FROM settlements WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SettlementEntity?

    @Query("SELECT * FROM settlements WHERE transactionId = :txId LIMIT 1")
    suspend fun getByTransactionId(txId: String): SettlementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SettlementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SettlementEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreAll(entities: List<SettlementEntity>)

    @Query("DELETE FROM settlements WHERE id = :id")
    suspend fun deleteById(id: String)
}
