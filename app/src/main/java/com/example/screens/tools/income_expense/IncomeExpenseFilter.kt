package com.example.screens.tools.income_expense

import java.util.Calendar

data class FinancialSummary(
    val totalIncomePaisa: Long,
    val totalExpensePaisa: Long,
    val totalDuePaisa: Long,
    val netBalancePaisa: Long
)

object TransactionFilterEngine {

    fun calculateSummary(transactions: List<TransactionUiItem>): FinancialSummary {
        var totalIncome = 0L
        var totalExpense = 0L
        var totalDue = 0L
        for (item in transactions) {
            if (item.type == TransactionType.INCOME) {
                if (item.isDue) {
                    totalDue += item.amountPaisa
                } else {
                    totalIncome += item.amountPaisa
                }
            } else {
                totalExpense += item.amountPaisa
            }
        }
        return FinancialSummary(
            totalIncomePaisa = totalIncome,
            totalExpensePaisa = totalExpense,
            totalDuePaisa = totalDue,
            netBalancePaisa = totalIncome - totalExpense
        )
    }

    fun filter(
        uiState: IncomeExpenseUiState,
        applyHistoryType: Boolean = true,
        nowMillis: Long = System.currentTimeMillis(),
        categoryLabelResolver: (TransactionUiItem) -> String = { item ->
            item.customCategoryName?.takeIf { it.isNotBlank() } ?: item.categoryKey
        }
    ): List<TransactionUiItem> {
        val query = uiState.searchQuery.trim().lowercase()
        val startEndRange: Pair<Long, Long>? = when (uiState.selectedDateFilter) {
            DateFilterOption.ALL -> null
            DateFilterOption.TODAY -> startOfDay(nowMillis) to endOfDay(nowMillis)
            DateFilterOption.THIS_WEEK -> {
                val weekCal = Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
                }
                startOfDay(weekCal.timeInMillis) to endOfDay(nowMillis)
            }
            DateFilterOption.THIS_MONTH -> {
                val monthCal = Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                startOfDay(monthCal.timeInMillis) to endOfDay(nowMillis)
            }
            DateFilterOption.CUSTOM -> {
                val s = uiState.customStartMillis
                val e = uiState.customEndMillis
                if (s != null && e != null) {
                    startOfDay(minOf(s, e)) to endOfDay(maxOf(s, e))
                } else {
                    null
                }
            }
        }

        return uiState.transactions
            .filter { item ->
                val matchesHistoryType = if (!applyHistoryType) {
                    true
                } else {
                    when (uiState.selectedHistoryFilter) {
                        TransactionHistoryFilter.ALL -> true
                        TransactionHistoryFilter.INCOME -> item.type == TransactionType.INCOME
                        TransactionHistoryFilter.EXPENSE -> item.type == TransactionType.EXPENSE
                    }
                }

                val matchesDate = startEndRange == null ||
                    item.transactionDateMillis in startEndRange.first..startEndRange.second

                val matchesCategory = uiState.selectedCategoryFilter == null ||
                    item.categoryKey.equals(uiState.selectedCategoryFilter, ignoreCase = true)

                val matchesQuery = if (query.isEmpty()) {
                    true
                } else {
                    val categoryText = categoryLabelResolver(item).lowercase()
                    val noteText = item.note.lowercase()
                    val keyText = item.categoryKey.lowercase()
                    categoryText.contains(query) || noteText.contains(query) || keyText.contains(query)
                }

                matchesHistoryType && matchesDate && matchesCategory && matchesQuery
            }
            .sortedWith(
                compareByDescending<TransactionUiItem> { it.transactionDateMillis }
                    .thenByDescending { it.createdAt }
            )
    }

    private fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun endOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}
