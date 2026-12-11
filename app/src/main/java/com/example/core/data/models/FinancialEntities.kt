package com.example.core.data.models

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val openingBalancePaisa: Long,
    val currencyCode: String,
    val isDefault: Boolean,
    val isArchived: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "persons")
data class PersonEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val phoneOrNote: String,
    val isArchived: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["type", "isArchived"])
    ]
)
data class CategoryEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val type: String,
    val iconKey: String,
    val isDefault: Boolean,
    val isArchived: Boolean,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "receivables",
    indices = [
        Index(value = ["originTransactionId"], unique = true),
        Index(value = ["personId"]),
        Index(value = ["status"])
    ]
)
data class ReceivableEntity(
    @PrimaryKey
    val id: String,
    val originTransactionId: String,
    val personId: String,
    val accountId: String,
    val originalAmountPaisa: Long,
    val totalCollectedPaisa: Long,
    val remainingDuePaisa: Long,
    val status: String,
    val note: String,
    val createdDateMillis: Long,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "payables",
    indices = [
        Index(value = ["originTransactionId"], unique = true),
        Index(value = ["personId"]),
        Index(value = ["status"])
    ]
)
data class PayableEntity(
    @PrimaryKey
    val id: String,
    val originTransactionId: String,
    val personId: String,
    val accountId: String,
    val originalAmountPaisa: Long,
    val totalRepaidPaisa: Long,
    val remainingDuePaisa: Long,
    val status: String,
    val note: String,
    val createdDateMillis: Long,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "settlements",
    indices = [
        Index(value = ["dueRecordId"]),
        Index(value = ["transactionId"], unique = true)
    ]
)
data class SettlementEntity(
    @PrimaryKey
    val id: String,
    val dueRecordId: String,
    val settlementType: String,
    val transactionId: String,
    val amountPaisa: Long,
    val settlementDateMillis: Long,
    val accountId: String,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long
)
