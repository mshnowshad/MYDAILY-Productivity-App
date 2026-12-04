package com.example.screens.tools.income_expense

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import com.example.core.currency.AppCurrency
import java.util.Calendar
import java.util.UUID

enum class TransactionType {
    INCOME,
    EXPENSE
}

enum class TransactionHistoryFilter(@StringRes val labelRes: Int) {
    ALL(R.string.ie_history_all),
    INCOME(R.string.ie_history_income),
    EXPENSE(R.string.ie_history_expense)
}

enum class DateFilterOption(@StringRes val labelRes: Int) {
    ALL(R.string.ie_filter_all),
    TODAY(R.string.ie_filter_today),
    THIS_WEEK(R.string.ie_filter_week),
    THIS_MONTH(R.string.ie_filter_month),
    CUSTOM(R.string.ie_filter_custom)
}

enum class TransactionCategoryPreset(
    val key: String,
    @StringRes val labelRes: Int,
    val type: TransactionType,
    val icon: ImageVector
) {
    SALARY("salary", R.string.ie_cat_salary, TransactionType.INCOME, Icons.Outlined.AccountBalance),
    FREELANCE("freelance", R.string.ie_cat_freelance, TransactionType.INCOME, Icons.Outlined.WorkOutline),
    GIFT("gift", R.string.ie_cat_gift, TransactionType.INCOME, Icons.Outlined.CardGiftcard),
    DUE("due", R.string.ie_cat_due, TransactionType.INCOME, Icons.Outlined.AccountBalanceWallet),
    OTHER_INCOME("other_income", R.string.ie_cat_other_income, TransactionType.INCOME, Icons.Outlined.Payments),
    FOOD("food", R.string.ie_cat_food, TransactionType.EXPENSE, Icons.Outlined.Restaurant),
    TRANSPORT("transport", R.string.ie_cat_transport, TransactionType.EXPENSE, Icons.Outlined.DirectionsBus),
    SHOPPING("shopping", R.string.ie_cat_shopping, TransactionType.EXPENSE, Icons.Outlined.ShoppingBag),
    BILLS("bills", R.string.ie_cat_bills, TransactionType.EXPENSE, Icons.AutoMirrored.Outlined.ReceiptLong),
    HEALTH("health", R.string.ie_cat_health, TransactionType.EXPENSE, Icons.Outlined.FavoriteBorder),
    EDUCATION("education", R.string.ie_cat_education, TransactionType.EXPENSE, Icons.Outlined.School),
    OTHER_EXPENSE("other_expense", R.string.ie_cat_other_expense, TransactionType.EXPENSE, Icons.Outlined.Category);

    companion object {
        fun forType(type: TransactionType): List<TransactionCategoryPreset> =
            entries.filter { it.type == type }

        fun findByKey(key: String): TransactionCategoryPreset? =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}

@Immutable
data class TransactionUiItem(
    val id: String = UUID.randomUUID().toString(),
    val type: TransactionType,
    val amountPaisa: Long,
    val currency: AppCurrency = AppCurrency.BDT,
    val categoryKey: String,
    val customCategoryName: String? = null,
    val note: String = "",
    val transactionDateMillis: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun resolveCategoryLabel(context: Context): String {
        if (!customCategoryName.isNullOrBlank()) return customCategoryName
        val preset = TransactionCategoryPreset.findByKey(categoryKey)
        return if (preset != null) {
            context.getString(preset.labelRes)
        } else {
            categoryKey
        }
    }

    val isDue: Boolean
        get() = type == TransactionType.INCOME &&
            categoryKey.equals(TransactionCategoryPreset.DUE.key, ignoreCase = true)

    fun resolveIcon(): ImageVector {
        return TransactionCategoryPreset.findByKey(categoryKey)?.icon
            ?: if (type == TransactionType.INCOME) Icons.Outlined.Payments else Icons.Outlined.Category
    }
}

@Immutable
data class IncomeExpenseUiState(
    val transactions: List<TransactionUiItem> = emptyList(),
    val searchQuery: String = "",
    val selectedHistoryFilter: TransactionHistoryFilter = TransactionHistoryFilter.ALL,
    val selectedDateFilter: DateFilterOption = DateFilterOption.ALL,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null,
    val selectedCategoryFilter: String? = null
)

fun defaultPreviewTransactions(): List<TransactionUiItem> {
    val now = System.currentTimeMillis()
    val dayMillis = 24L * 60L * 60L * 1000L
    val todayMidnight = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, 10)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    return listOf(
        TransactionUiItem(
            id = "preview_tx_1",
            type = TransactionType.INCOME,
            amountPaisa = 25_000_00L,
            categoryKey = TransactionCategoryPreset.SALARY.key,
            note = "Monthly allowance & stipend",
            transactionDateMillis = todayMidnight - dayMillis * 2,
            createdAt = now - dayMillis * 2,
            updatedAt = now - dayMillis * 2
        ),
        TransactionUiItem(
            id = "preview_tx_2",
            type = TransactionType.EXPENSE,
            amountPaisa = 450_00L,
            categoryKey = TransactionCategoryPreset.FOOD.key,
            note = "দুপুরের খাবার · Lunch with friends",
            transactionDateMillis = todayMidnight,
            createdAt = now - 7_200_000L,
            updatedAt = now - 7_200_000L
        ),
        TransactionUiItem(
            id = "preview_tx_3",
            type = TransactionType.EXPENSE,
            amountPaisa = 180_50L,
            categoryKey = TransactionCategoryPreset.TRANSPORT.key,
            note = "মেট্রোরেল ও রিকশা ভাড়া",
            transactionDateMillis = todayMidnight,
            createdAt = now - 3_600_000L,
            updatedAt = now - 3_600_000L
        ),
        TransactionUiItem(
            id = "preview_tx_4",
            type = TransactionType.INCOME,
            amountPaisa = 4_500_00L,
            categoryKey = TransactionCategoryPreset.FREELANCE.key,
            note = "UI design task",
            transactionDateMillis = todayMidnight - dayMillis,
            createdAt = now - dayMillis,
            updatedAt = now - dayMillis
        ),
        TransactionUiItem(
            id = "preview_tx_5",
            type = TransactionType.EXPENSE,
            amountPaisa = 1_250_00L,
            categoryKey = TransactionCategoryPreset.EDUCATION.key,
            note = "নোটবুক ও বই কেনা",
            transactionDateMillis = todayMidnight - dayMillis * 4,
            createdAt = now - dayMillis * 4,
            updatedAt = now - dayMillis * 4
        ),
        TransactionUiItem(
            id = "preview_tx_6",
            type = TransactionType.INCOME,
            amountPaisa = 5_000_00L,
            categoryKey = TransactionCategoryPreset.DUE.key,
            note = "বন্ধুর কাছ থেকে ধার নেওয়া",
            transactionDateMillis = todayMidnight - dayMillis,
            createdAt = now - dayMillis,
            updatedAt = now - dayMillis
        )
    )
}
