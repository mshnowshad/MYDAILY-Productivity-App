package com.example.screens.tools.income_expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.currency.AppCurrency
import com.example.core.data.repositories.TransactionDataSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class IncomeExpenseViewModel(
    private val repository: TransactionDataSource
) : ViewModel() {

    private data class FilterState(
        val searchQuery: String = "",
        val selectedHistoryFilter: TransactionHistoryFilter = TransactionHistoryFilter.ALL,
        val selectedDateFilter: DateFilterOption = DateFilterOption.ALL,
        val customStartMillis: Long? = null,
        val customEndMillis: Long? = null,
        val selectedCategoryFilter: String? = null
    )

    private val filterState = MutableStateFlow(FilterState())

    val uiState: StateFlow<IncomeExpenseUiState> = combine(
        repository.observeAll(),
        filterState
    ) { transactions, filters ->
        IncomeExpenseUiState(
            transactions = transactions,
            searchQuery = filters.searchQuery,
            selectedHistoryFilter = filters.selectedHistoryFilter,
            selectedDateFilter = filters.selectedDateFilter,
            customStartMillis = filters.customStartMillis,
            customEndMillis = filters.customEndMillis,
            selectedCategoryFilter = filters.selectedCategoryFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = IncomeExpenseUiState()
    )

    fun setSearchQuery(query: String) {
        filterState.update { it.copy(searchQuery = query) }
    }

    fun setHistoryFilter(filter: TransactionHistoryFilter) {
        filterState.update { it.copy(selectedHistoryFilter = filter) }
    }

    fun setDateFilter(filter: DateFilterOption) {
        filterState.update { it.copy(selectedDateFilter = filter) }
    }

    fun setCustomDateRange(startMillis: Long, endMillis: Long) {
        filterState.update {
            it.copy(
                selectedDateFilter = DateFilterOption.CUSTOM,
                customStartMillis = startMillis,
                customEndMillis = endMillis
            )
        }
    }

    fun setCategoryFilter(categoryKey: String?) {
        filterState.update { it.copy(selectedCategoryFilter = categoryKey) }
    }

    fun addTransaction(
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long,
        currency: AppCurrency = AppCurrency.BDT
    ) {
        viewModelScope.launch {
            repository.addTransaction(
                type = type,
                amountPaisa = amountPaisa,
                categoryKey = categoryKey,
                customCategoryName = customCategoryName,
                note = note,
                transactionDateMillis = transactionDateMillis,
                currency = currency
            )
        }
    }

    fun updateTransaction(
        original: TransactionUiItem,
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long
    ) {
        viewModelScope.launch {
            repository.updateTransaction(
                original = original,
                type = type,
                amountPaisa = amountPaisa,
                categoryKey = categoryKey,
                customCategoryName = customCategoryName,
                note = note,
                transactionDateMillis = transactionDateMillis
            )
        }
    }

    fun deleteTransaction(item: TransactionUiItem) {
        viewModelScope.launch {
            repository.deleteTransaction(item.id)
        }
    }

    companion object {
        fun factory(repository: TransactionDataSource): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return IncomeExpenseViewModel(repository) as T
                }
            }
        }
    }
}
