package com.example.screens.tools.income_expense

import java.util.Calendar

data class FinancialSummary(
    val openingBalancePaisa: Long = 0L,
    val totalIncomePaisa: Long = 0L,
    val totalExpensePaisa: Long = 0L,
    val totalBorrowedPaisa: Long = 0L,
    val totalPayableRepaidPaisa: Long = 0L,
    val totalLentPaisa: Long = 0L,
    val totalReceivableCollectedPaisa: Long = 0L,
    val totalReceivableDuePaisa: Long = 0L,
    val totalPayableDuePaisa: Long = 0L,
    val accountBalancePaisa: Long = 0L
) {
    /**
     * Backward-compatible alias for legacy callers:
     * Account Balance = Opening + Income + Borrowed + Receivable Collections
     *                   - Expense - Lent - Payable Repayments
     */
    val netBalancePaisa: Long
        get() = accountBalancePaisa

    /** Combined active due when needed for compact summary display */
    val totalDuePaisa: Long
        get() = totalPayableDuePaisa
}

object TransactionFilterEngine {

    /**
     * Authoritative financial summary computed directly from transactions, accounts,
     * receivables, and payables with zero floating-point math.
     */
    fun calculateSummary(
        transactions: List<TransactionUiItem>,
        accounts: List<AccountUiItem> = emptyList(),
        receivables: List<ReceivableUiItem> = emptyList(),
        payables: List<PayableUiItem> = emptyList()
    ): FinancialSummary {
        val openingBalance = accounts
            .filterNot { it.isArchived }
            .sumOf { it.openingBalancePaisa }

        var totalIncome = 0L
        var totalExpense = 0L
        var totalBorrowed = 0L
        var totalRepaid = 0L
        var totalLent = 0L
        var totalCollected = 0L

        for (item in transactions) {
            if (item.amountPaisa <= 0L) continue
            when (item.type) {
                TransactionType.INCOME -> {
                    // Legacy safety: if an unmigrated 'due' income ever appears, treat as Borrowed
                    if (item.categoryKey.equals("due", ignoreCase = true)) {
                        totalBorrowed += item.amountPaisa
                    } else {
                        totalIncome += item.amountPaisa
                    }
                }
                TransactionType.EXPENSE -> totalExpense += item.amountPaisa
                TransactionType.BORROW -> totalBorrowed += item.amountPaisa
                TransactionType.PAYABLE_REPAYMENT -> totalRepaid += item.amountPaisa
                TransactionType.LEND -> totalLent += item.amountPaisa
                TransactionType.RECEIVABLE_COLLECTION -> totalCollected += item.amountPaisa
            }
        }

        val totalReceivableDue = if (receivables.isNotEmpty()) {
            receivables.sumOf { it.remainingDuePaisa.coerceAtLeast(0L) }
        } else {
            (totalLent - totalCollected).coerceAtLeast(0L)
        }

        val totalPayableDue = if (payables.isNotEmpty()) {
            payables.sumOf { it.remainingDuePaisa.coerceAtLeast(0L) }
        } else {
            (totalBorrowed - totalRepaid).coerceAtLeast(0L)
        }

        val accountBalance = openingBalance +
            totalIncome +
            totalBorrowed +
            totalCollected -
            totalExpense -
            totalLent -
            totalRepaid

        return FinancialSummary(
            openingBalancePaisa = openingBalance,
            totalIncomePaisa = totalIncome,
            totalExpensePaisa = totalExpense,
            totalBorrowedPaisa = totalBorrowed,
            totalPayableRepaidPaisa = totalRepaid,
            totalLentPaisa = totalLent,
            totalReceivableCollectedPaisa = totalCollected,
            totalReceivableDuePaisa = totalReceivableDue,
            totalPayableDuePaisa = totalPayableDue,
            accountBalancePaisa = accountBalance
        )
    }

    fun filter(
        uiState: IncomeExpenseUiState,
        applyHistoryType: Boolean = true,
        nowMillis: Long = System.currentTimeMillis(),
        categoryLabelResolver: (TransactionUiItem) -> String = { item ->
            val cat = uiState.categories.firstOrNull {
                it.id.equals(item.categoryKey, ignoreCase = true)
            }
            cat?.name
                ?: item.customCategoryName?.takeIf { it.isNotBlank() }
                ?: item.categoryKey
        },
        personNameResolver: (TransactionUiItem) -> String = { item ->
            uiState.persons.firstOrNull { it.id == item.personId }?.name.orEmpty()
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
                        TransactionHistoryFilter.BORROW ->
                            item.type == TransactionType.BORROW || item.type == TransactionType.PAYABLE_REPAYMENT
                        TransactionHistoryFilter.LEND ->
                            item.type == TransactionType.LEND || item.type == TransactionType.RECEIVABLE_COLLECTION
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
                    val personText = personNameResolver(item).lowercase()
                    val noteText = item.note.lowercase()
                    val keyText = item.categoryKey.lowercase()
                    categoryText.contains(query) ||
                        personText.contains(query) ||
                        noteText.contains(query) ||
                        keyText.contains(query)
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
