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
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import com.example.core.currency.AppCurrency
import java.util.Calendar
import java.util.UUID

enum class TransactionType {
    INCOME,
    EXPENSE,
    BORROW,
    PAYABLE_REPAYMENT,
    LEND,
    RECEIVABLE_COLLECTION;

    val isMoneyIn: Boolean
        get() = this == INCOME || this == BORROW || this == RECEIVABLE_COLLECTION

    val isMoneyOut: Boolean
        get() = this == EXPENSE || this == LEND || this == PAYABLE_REPAYMENT

    val requiresCategory: Boolean
        get() = this == INCOME || this == EXPENSE

    val isDueOrigin: Boolean
        get() = this == BORROW || this == LEND

    val isSettlement: Boolean
        get() = this == PAYABLE_REPAYMENT || this == RECEIVABLE_COLLECTION
}

enum class TransactionHistoryFilter(@StringRes val labelRes: Int) {
    ALL(R.string.ie_history_all),
    INCOME(R.string.ie_history_income),
    EXPENSE(R.string.ie_history_expense),
    BORROW(R.string.ie_history_borrow),
    LEND(R.string.ie_history_lend)
}

enum class DateFilterOption(@StringRes val labelRes: Int) {
    ALL(R.string.ie_filter_all),
    TODAY(R.string.ie_filter_today),
    THIS_WEEK(R.string.ie_filter_week),
    THIS_MONTH(R.string.ie_filter_month),
    CUSTOM(R.string.ie_filter_custom)
}

enum class SettlementStatus(@StringRes val labelRes: Int) {
    UNSETTLED(R.string.ie_status_unsettled),
    PARTIALLY_SETTLED(R.string.ie_status_partial),
    FULLY_SETTLED(R.string.ie_status_settled);

    companion object {
        fun fromName(raw: String?): SettlementStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNSETTLED
    }
}

enum class CategoryIconOption(
    val key: String,
    val icon: ImageVector,
    @StringRes val labelRes: Int
) {
    SCHOOL("school", Icons.Outlined.School, R.string.ie_icon_school),
    WORK("work", Icons.Outlined.WorkOutline, R.string.ie_icon_work),
    ACCOUNT_BALANCE("account_balance", Icons.Outlined.AccountBalance, R.string.ie_icon_account_balance),
    STOREFRONT("storefront", Icons.Outlined.Storefront, R.string.ie_icon_storefront),
    CARD_GIFTCARD("card_giftcard", Icons.Outlined.CardGiftcard, R.string.ie_icon_card_giftcard),
    PAYMENTS("payments", Icons.Outlined.Payments, R.string.ie_icon_payments),
    RESTAURANT("restaurant", Icons.Outlined.Restaurant, R.string.ie_icon_restaurant),
    DIRECTIONS_BUS("directions_bus", Icons.Outlined.DirectionsBus, R.string.ie_icon_directions_bus),
    SHOPPING_BAG("shopping_bag", Icons.Outlined.ShoppingBag, R.string.ie_icon_shopping_bag),
    RECEIPT_LONG("receipt_long", Icons.AutoMirrored.Outlined.ReceiptLong, R.string.ie_icon_receipt_long),
    CATEGORY("category", Icons.Outlined.Category, R.string.ie_icon_category),
    FAVORITE("favorite", Icons.Outlined.FavoriteBorder, R.string.ie_icon_favorite),
    HOME("home", Icons.Outlined.Home, R.string.ie_icon_home),
    PHONE("phone", Icons.Outlined.PhoneAndroid, R.string.ie_icon_phone),
    LAPTOP("laptop", Icons.Outlined.Laptop, R.string.ie_icon_laptop),
    FITNESS("fitness", Icons.Outlined.FitnessCenter, R.string.ie_icon_fitness);

    companion object {
        fun fromKey(key: String?): CategoryIconOption =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: CATEGORY
    }
}

enum class TransactionCategoryPreset(
    val key: String,
    @StringRes val labelRes: Int,
    val type: TransactionType,
    val iconKey: String,
    val icon: ImageVector
) {
    // Exact 6 default Income categories
    TUTORING("tutoring", R.string.ie_cat_tutoring, TransactionType.INCOME, "school", Icons.Outlined.School),
    FREELANCE("freelance", R.string.ie_cat_freelance, TransactionType.INCOME, "work", Icons.Outlined.WorkOutline),
    SALARY("salary", R.string.ie_cat_salary, TransactionType.INCOME, "account_balance", Icons.Outlined.AccountBalance),
    BUSINESS("business", R.string.ie_cat_business, TransactionType.INCOME, "storefront", Icons.Outlined.Storefront),
    GIFT("gift", R.string.ie_cat_gift, TransactionType.INCOME, "card_giftcard", Icons.Outlined.CardGiftcard),
    OTHER_INCOME("other_income", R.string.ie_cat_other_income, TransactionType.INCOME, "payments", Icons.Outlined.Payments),

    // Exact 6 default Expense categories
    EDUCATION("education", R.string.ie_cat_education, TransactionType.EXPENSE, "school", Icons.Outlined.School),
    FOOD("food", R.string.ie_cat_food, TransactionType.EXPENSE, "restaurant", Icons.Outlined.Restaurant),
    TRANSPORT("transport", R.string.ie_cat_transport, TransactionType.EXPENSE, "directions_bus", Icons.Outlined.DirectionsBus),
    SHOPPING("shopping", R.string.ie_cat_shopping, TransactionType.EXPENSE, "shopping_bag", Icons.Outlined.ShoppingBag),
    BILLS("bills", R.string.ie_cat_bills, TransactionType.EXPENSE, "receipt_long", Icons.AutoMirrored.Outlined.ReceiptLong),
    OTHER_EXPENSE("other_expense", R.string.ie_cat_other_expense, TransactionType.EXPENSE, "category", Icons.Outlined.Category);

    companion object {
        fun forType(type: TransactionType): List<TransactionCategoryPreset> =
            entries.filter { it.type == type }

        fun findByKey(key: String): TransactionCategoryPreset? =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) }

        fun legacyLabelRes(key: String): Int? = when {
            key.equals("health", ignoreCase = true) -> R.string.ie_cat_health
            key.equals("due", ignoreCase = true) -> R.string.ie_cat_due
            else -> null
        }

        fun legacyIcon(key: String): ImageVector? = when {
            key.equals("health", ignoreCase = true) -> Icons.Outlined.FavoriteBorder
            key.equals("due", ignoreCase = true) -> Icons.Outlined.AccountBalanceWallet
            else -> null
        }
    }
}

@Immutable
data class CategoryUiItem(
    val id: String,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val isDefault: Boolean = false,
    val isArchived: Boolean = false,
    val sortOrder: Int = 100
) {
    fun resolveName(context: Context): String {
        val preset = TransactionCategoryPreset.findByKey(id)
        return if (isDefault && preset != null) {
            context.getString(preset.labelRes)
        } else {
            name
        }
    }

    fun resolveIcon(): ImageVector =
        TransactionCategoryPreset.findByKey(id)?.icon ?: CategoryIconOption.fromKey(iconKey).icon
}

@Immutable
data class AccountUiItem(
    val id: String = "account_main",
    val name: String = "Main Account",
    val openingBalancePaisa: Long = 0L,
    val currency: AppCurrency = AppCurrency.BDT,
    val isDefault: Boolean = true,
    val isArchived: Boolean = false
) {
    fun resolveName(context: Context): String {
        return if (id == "account_main" || (isDefault && name.equals("Main Account", ignoreCase = true))) {
            context.getString(R.string.ie_account_main)
        } else {
            name
        }
    }
}

@Immutable
data class PersonUiItem(
    val id: String,
    val name: String,
    val phoneOrNote: String = "",
    val isArchived: Boolean = false
) {
    fun resolveName(context: Context): String {
        return if (
            id == "person_legacy" ||
            id == "person_legacy_contact" ||
            name.equals("Personal Contact", ignoreCase = true)
        ) {
            context.getString(R.string.ie_personal_contact)
        } else {
            name
        }
    }
}

@Immutable
data class ReceivableUiItem(
    val id: String,
    val originTransactionId: String,
    val personId: String,
    val accountId: String,
    val originalAmountPaisa: Long,
    val totalCollectedPaisa: Long,
    val remainingDuePaisa: Long,
    val status: SettlementStatus,
    val note: String,
    val createdDateMillis: Long,
    val createdAt: Long,
    val updatedAt: Long
)

@Immutable
data class PayableUiItem(
    val id: String,
    val originTransactionId: String,
    val personId: String,
    val accountId: String,
    val originalAmountPaisa: Long,
    val totalRepaidPaisa: Long,
    val remainingDuePaisa: Long,
    val status: SettlementStatus,
    val note: String,
    val createdDateMillis: Long,
    val createdAt: Long,
    val updatedAt: Long
)

@Immutable
data class SettlementUiItem(
    val id: String,
    val dueRecordId: String,
    val settlementType: TransactionType,
    val transactionId: String,
    val amountPaisa: Long,
    val settlementDateMillis: Long,
    val accountId: String,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long
)

enum class FinancialErrorReason {
    INVALID_AMOUNT,
    INVALID_CATEGORY,
    EMPTY_PERSON,
    INVALID_ACCOUNT,
    OVER_SETTLEMENT,
    AMOUNT_BELOW_SETTLED,
    CANNOT_DELETE_DUE_WITH_SETTLEMENTS,
    CATEGORY_IN_USE,
    DUPLICATE_CATEGORY,
    RECORD_NOT_FOUND,
    INVALID_OPERATION
}

sealed class FinancialActionResult<out T> {
    data class Success<T>(val data: T) : FinancialActionResult<T>()
    data class Error(
        val reason: FinancialErrorReason,
        val contextAmountPaisa: Long? = null
    ) : FinancialActionResult<Nothing>()
}

@Immutable
data class TransactionUiItem(
    val id: String = UUID.randomUUID().toString(),
    val type: TransactionType,
    val amountPaisa: Long,
    val currency: AppCurrency = AppCurrency.BDT,
    val categoryKey: String = "",
    val customCategoryName: String? = null,
    val note: String = "",
    val transactionDateMillis: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val accountId: String = "account_main",
    val personId: String? = null,
    val relatedDueId: String? = null,
    val relatedSettlementId: String? = null
) {
    fun resolveCategoryLabel(
        context: Context,
        categories: List<CategoryUiItem> = emptyList(),
        persons: List<PersonUiItem> = emptyList()
    ): String {
        return when (type) {
            TransactionType.BORROW -> {
                val person = persons.firstOrNull { it.id == personId }?.resolveName(context)
                val typeLabel = context.getString(R.string.ie_type_borrow)
                if (!person.isNullOrBlank()) "$typeLabel · $person" else typeLabel
            }
            TransactionType.PAYABLE_REPAYMENT -> {
                val person = persons.firstOrNull { it.id == personId }?.resolveName(context)
                val typeLabel = context.getString(R.string.ie_type_repayment)
                if (!person.isNullOrBlank()) "$typeLabel · $person" else typeLabel
            }
            TransactionType.LEND -> {
                val person = persons.firstOrNull { it.id == personId }?.resolveName(context)
                val typeLabel = context.getString(R.string.ie_type_lend)
                if (!person.isNullOrBlank()) "$typeLabel · $person" else typeLabel
            }
            TransactionType.RECEIVABLE_COLLECTION -> {
                val person = persons.firstOrNull { it.id == personId }?.resolveName(context)
                val typeLabel = context.getString(R.string.ie_type_collection)
                if (!person.isNullOrBlank()) "$typeLabel · $person" else typeLabel
            }
            TransactionType.INCOME, TransactionType.EXPENSE -> {
                val storedCategory = categories.firstOrNull {
                    it.id.equals(categoryKey, ignoreCase = true)
                }
                if (storedCategory != null) {
                    return storedCategory.resolveName(context)
                }
                if (!customCategoryName.isNullOrBlank()) return customCategoryName
                val preset = TransactionCategoryPreset.findByKey(categoryKey)
                if (preset != null) return context.getString(preset.labelRes)
                val legacyRes = TransactionCategoryPreset.legacyLabelRes(categoryKey)
                if (legacyRes != null) return context.getString(legacyRes)
                categoryKey.ifBlank { context.getString(R.string.ie_cat_other_expense) }
            }
        }
    }

    val isDue: Boolean
        get() = type == TransactionType.BORROW ||
            type == TransactionType.LEND ||
            type == TransactionType.PAYABLE_REPAYMENT ||
            type == TransactionType.RECEIVABLE_COLLECTION ||
            (type == TransactionType.INCOME && categoryKey.equals("due", ignoreCase = true))

    fun resolveIcon(categories: List<CategoryUiItem> = emptyList()): ImageVector {
        return when (type) {
            TransactionType.BORROW, TransactionType.PAYABLE_REPAYMENT,
            TransactionType.LEND, TransactionType.RECEIVABLE_COLLECTION ->
                Icons.Outlined.AccountBalanceWallet
            TransactionType.INCOME, TransactionType.EXPENSE -> {
                val storedCategory = categories.firstOrNull {
                    it.id.equals(categoryKey, ignoreCase = true)
                }
                storedCategory?.resolveIcon()
                    ?: TransactionCategoryPreset.findByKey(categoryKey)?.icon
                    ?: TransactionCategoryPreset.legacyIcon(categoryKey)
                    ?: if (type == TransactionType.INCOME) Icons.Outlined.Payments else Icons.Outlined.Category
            }
        }
    }
}

@Immutable
data class IncomeExpenseUiState(
    val transactions: List<TransactionUiItem> = emptyList(),
    val categories: List<CategoryUiItem> = emptyList(),
    val accounts: List<AccountUiItem> = emptyList(),
    val persons: List<PersonUiItem> = emptyList(),
    val receivables: List<ReceivableUiItem> = emptyList(),
    val payables: List<PayableUiItem> = emptyList(),
    val settlements: List<SettlementUiItem> = emptyList(),
    val searchQuery: String = "",
    val selectedHistoryFilter: TransactionHistoryFilter = TransactionHistoryFilter.ALL,
    val selectedDateFilter: DateFilterOption = DateFilterOption.ALL,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null,
    val selectedCategoryFilter: String? = null,
    val feedbackMessage: String? = null,
    val feedbackError: FinancialActionResult.Error? = null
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
            type = TransactionType.BORROW,
            amountPaisa = 5_000_00L,
            categoryKey = "",
            note = "বন্ধুর কাছ থেকে ধার নেওয়া",
            transactionDateMillis = todayMidnight - dayMillis,
            createdAt = now - dayMillis,
            updatedAt = now - dayMillis,
            personId = "person_preview_1",
            relatedDueId = "payable_preview_6"
        )
    )
}
