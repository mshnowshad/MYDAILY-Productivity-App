package com.example.core.data.models

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["transactionDateMillis"]),
        Index(value = ["type"]),
        Index(value = ["categoryKey"]),
        Index(value = ["accountId"]),
        Index(value = ["personId"]),
        Index(value = ["relatedDueId"])
    ]
)
data class TransactionEntity(
    @PrimaryKey
    val id: String,
    val type: String,
    val amountPaisa: Long,
    val currencyCode: String,
    val categoryKey: String,
    val customCategoryName: String?,
    val note: String,
    val transactionDateMillis: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val accountId: String = "account_main",
    val personId: String? = null,
    val relatedDueId: String? = null,
    val relatedSettlementId: String? = null
)
