package com.example.core.data.export

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MydailyBackupEnvelope(
    val app: String = "MYDAILY",
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long,
    val exportedAtIso: String,
    val includedTools: List<String>,
    val incomeExpense: List<JsonTransactionRecord>? = null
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
    val updatedAt: Long
)
