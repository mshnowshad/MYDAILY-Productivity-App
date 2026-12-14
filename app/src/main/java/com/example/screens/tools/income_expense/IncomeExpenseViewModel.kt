package com.example.screens.tools.income_expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.currency.AppCurrency
import com.example.core.data.database.DatabaseMigrations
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

    private data class RepositorySnapshot(
        val transactions: List<TransactionUiItem> = emptyList(),
        val categories: List<CategoryUiItem> = emptyList(),
        val accounts: List<AccountUiItem> = emptyList(),
        val persons: List<PersonUiItem> = emptyList(),
        val receivables: List<ReceivableUiItem> = emptyList(),
        val payables: List<PayableUiItem> = emptyList(),
        val settlements: List<SettlementUiItem> = emptyList()
    )

    private val filterState = MutableStateFlow(FilterState())
    private val feedbackErrorState = MutableStateFlow<FinancialActionResult.Error?>(null)

    init {
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
        }
    }

    private val repoSnapshotFlow = combine(
        combine(
            repository.observeAll(),
            repository.observeCategories(),
            repository.observeAccounts(),
            repository.observePersons()
        ) { transactions, categories, accounts, persons ->
            RepositorySnapshot(
                transactions = transactions,
                categories = categories,
                accounts = accounts,
                persons = persons
            )
        },
        combine(
            repository.observeReceivables(),
            repository.observePayables(),
            repository.observeSettlements()
        ) { receivables, payables, settlements ->
            RepositorySnapshot(
                receivables = receivables,
                payables = payables,
                settlements = settlements
            )
        }
    ) { base, duePart ->
        base.copy(
            receivables = duePart.receivables,
            payables = duePart.payables,
            settlements = duePart.settlements
        )
    }

    val uiState: StateFlow<IncomeExpenseUiState> = combine(
        repoSnapshotFlow,
        filterState,
        feedbackErrorState
    ) { snapshot, filters, error ->
        IncomeExpenseUiState(
            transactions = snapshot.transactions,
            categories = snapshot.categories,
            accounts = snapshot.accounts,
            persons = snapshot.persons,
            receivables = snapshot.receivables,
            payables = snapshot.payables,
            settlements = snapshot.settlements,
            searchQuery = filters.searchQuery,
            selectedHistoryFilter = filters.selectedHistoryFilter,
            selectedDateFilter = filters.selectedDateFilter,
            customStartMillis = filters.customStartMillis,
            customEndMillis = filters.customEndMillis,
            selectedCategoryFilter = filters.selectedCategoryFilter,
            feedbackError = error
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

    fun consumeFeedback() {
        feedbackErrorState.value = null
    }

    fun addTransaction(
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long,
        currency: AppCurrency = AppCurrency.BDT,
        accountId: String = DatabaseMigrations.DEFAULT_ACCOUNT_ID,
        personId: String? = null,
        personName: String? = null,
        addToExpense: Boolean = false
    ) {
        viewModelScope.launch {
            val result = repository.createTransaction(
                type = type,
                amountPaisa = amountPaisa,
                categoryKey = categoryKey,
                customCategoryName = customCategoryName,
                note = note,
                transactionDateMillis = transactionDateMillis,
                currency = currency,
                accountId = accountId,
                personId = personId,
                personName = personName,
                addToExpense = addToExpense
            )
            if (result is FinancialActionResult.Error) {
                feedbackErrorState.value = result
            }
        }
    }

    fun updateTransaction(
        original: TransactionUiItem,
        type: TransactionType,
        amountPaisa: Long,
        categoryKey: String,
        customCategoryName: String?,
        note: String,
        transactionDateMillis: Long,
        accountId: String = original.accountId,
        personId: String? = original.personId,
        personName: String? = null,
        addToExpense: Boolean? = null
    ) {
        viewModelScope.launch {
            val result = repository.editTransaction(
                transactionId = original.id,
                type = type,
                amountPaisa = amountPaisa,
                categoryKey = categoryKey,
                customCategoryName = customCategoryName,
                note = note,
                transactionDateMillis = transactionDateMillis,
                accountId = accountId,
                personId = personId,
                personName = personName,
                addToExpense = addToExpense
            )
            if (result is FinancialActionResult.Error) {
                feedbackErrorState.value = result
            }
        }
    }

    fun deleteTransaction(item: TransactionUiItem) {
        viewModelScope.launch {
            val result = repository.deleteTransactionSafe(item.id)
            if (result is FinancialActionResult.Error) {
                feedbackErrorState.value = result
            }
        }
    }

    fun recordSettlement(
        dueRecordId: String,
        settlementType: TransactionType,
        amountPaisa: Long,
        accountId: String = DatabaseMigrations.DEFAULT_ACCOUNT_ID,
        settlementDateMillis: Long,
        note: String = "",
        currency: AppCurrency = AppCurrency.BDT
    ) {
        viewModelScope.launch {
            val result = repository.recordSettlement(
                dueRecordId = dueRecordId,
                settlementType = settlementType,
                amountPaisa = amountPaisa,
                accountId = accountId,
                settlementDateMillis = settlementDateMillis,
                note = note,
                currency = currency
            )
            if (result is FinancialActionResult.Error) {
                feedbackErrorState.value = result
            }
        }
    }

    fun editSettlement(
        settlementId: String,
        amountPaisa: Long,
        accountId: String = DatabaseMigrations.DEFAULT_ACCOUNT_ID,
        settlementDateMillis: Long,
        note: String = ""
    ) {
        viewModelScope.launch {
            val result = repository.editSettlement(
                settlementId = settlementId,
                amountPaisa = amountPaisa,
                accountId = accountId,
                settlementDateMillis = settlementDateMillis,
                note = note
            )
            if (result is FinancialActionResult.Error) {
                feedbackErrorState.value = result
            }
        }
    }

    fun deleteSettlement(settlementId: String) {
        viewModelScope.launch {
            val result = repository.deleteSettlement(settlementId)
            if (result is FinancialActionResult.Error) {
                feedbackErrorState.value = result
            }
        }
    }

    fun addCustomCategory(
        name: String,
        type: TransactionType,
        iconKey: String
    ) {
        viewModelScope.launch {
            val result = repository.addCustomCategory(name, type, iconKey)
            if (result is FinancialActionResult.Error) {
                feedbackErrorState.value = result
            }
        }
    }

    fun updateCustomCategory(
        id: String,
        name: String,
        iconKey: String
    ) {
        viewModelScope.launch {
            val result = repository.updateCustomCategory(id, name, iconKey)
            if (result is FinancialActionResult.Error) {
                feedbackErrorState.value = result
            }
        }
    }

    fun setCategoryArchived(id: String, archived: Boolean) {
        viewModelScope.launch {
            val result = repository.setCategoryArchived(id, archived)
            if (result is FinancialActionResult.Error) {
                feedbackErrorState.value = result
            }
        }
    }

    fun deleteOrReassignCategory(id: String, reassignToCategoryId: String?) {
        viewModelScope.launch {
            val result = repository.deleteOrReassignCategory(id, reassignToCategoryId)
            if (result is FinancialActionResult.Error) {
                feedbackErrorState.value = result
            }
        }
    }

    suspend fun getCategoryUsageCount(id: String): Int =
        repository.getCategoryUsageCount(id)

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
