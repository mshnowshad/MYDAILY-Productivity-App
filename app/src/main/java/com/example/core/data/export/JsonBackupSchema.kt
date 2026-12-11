package com.example.core.data.export

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MydailyBackupEnvelope(
    val app: String = "MYDAILY",
    val schemaVersion: Int = 2,
    val exportedAtMillis: Long,
    val exportedAtIso: String,
    val includedTools: List<String>,
    val incomeExpense: List<JsonTransactionRecord>? = null,
    val accounts: List<JsonAccountRecord>? = null,
    val persons: List<JsonPersonRecord>? = null,
    val categories: List<JsonCategoryRecord>? = null,
    val receivables: List<JsonReceivableRecord>? = null,
    val payables: List<JsonPayableRecord>? = null,
    val settlements: List<JsonSettlementRecord>? = null,
    val tasks: List<JsonTaskRecord>? = null
)

@JsonClass(generateAdapter = true)
data class JsonTransactionRecord(
    val id: String,
    val type: String,
    val amount: String,
    val currency: String,
    val categoryKey: String,
    val customCategoryName: String? = null,
    val note: String = "",
    val transactionDateMillis: Long,
    val transactionDateIso: String,
    val createdAt: Long,
    val updatedAt: Long,
    val accountId: String = "account_main",
    val personId: String? = null,
    val relatedDueId: String? = null,
    val relatedSettlementId: String? = null
)

@JsonClass(generateAdapter = true)
data class JsonAccountRecord(
    val id: String,
    val name: String,
    val openingBalance: String,
    val currency: String = "BDT",
    val isDefault: Boolean = false,
    val isArchived: Boolean = false
)

@JsonClass(generateAdapter = true)
data class JsonPersonRecord(
    val id: String,
    val name: String,
    val phoneOrNote: String = "",
    val isArchived: Boolean = false
)

@JsonClass(generateAdapter = true)
data class JsonCategoryRecord(
    val id: String,
    val name: String,
    val type: String,
    val iconKey: String = "category",
    val isDefault: Boolean = false,
    val isArchived: Boolean = false,
    val sortOrder: Int = 100
)

@JsonClass(generateAdapter = true)
data class JsonReceivableRecord(
    val id: String,
    val originTransactionId: String,
    val personId: String,
    val accountId: String = "account_main",
    val originalAmount: String,
    val totalCollected: String,
    val remainingDue: String,
    val status: String,
    val note: String = "",
    val createdDateMillis: Long,
    val createdAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class JsonPayableRecord(
    val id: String,
    val originTransactionId: String,
    val personId: String,
    val accountId: String = "account_main",
    val originalAmount: String,
    val totalRepaid: String,
    val remainingDue: String,
    val status: String,
    val note: String = "",
    val createdDateMillis: Long,
    val createdAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class JsonSettlementRecord(
    val id: String,
    val dueRecordId: String,
    val settlementType: String,
    val transactionId: String,
    val amount: String,
    val settlementDateMillis: Long,
    val accountId: String = "account_main",
    val note: String = "",
    val createdAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class JsonTaskRecord(
    val id: String,
    val title: String,
    val note: String = "",
    val dueDateMillis: Long,
    val dueDateIso: String? = null,
    val priority: String? = null,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)
