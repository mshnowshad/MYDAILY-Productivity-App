package com.example.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.currency.AppCurrency
import com.example.core.currency.CurrencyFormatter
import com.example.core.data.preferences.UserPreferencesRepository
import com.example.core.data.repositories.TransactionDataSource
import com.example.screens.tools.income_expense.TransactionFilterEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    transactionRepository: TransactionDataSource? = null,
    currencyFlow: Flow<AppCurrency> = flowOf(AppCurrency.BDT),
    private val preferencesRepository: UserPreferencesRepository? = null,
    initialWidgetConfigs: List<DashboardWidgetConfig> = defaultWidgetConfigs()
) : ViewModel() {

    private var pendingConfigWrites = 0

    private val _uiState = MutableStateFlow(
        if (transactionRepository == null) {
            HomeDashboardUiState(widgetConfigs = initialWidgetConfigs)
        } else {
            HomeDashboardUiState(
                currentBalanceFormatted = CurrencyFormatter.formatPaisa(0L),
                allIncomeFormatted = CurrencyFormatter.formatPaisa(0L),
                allExpenseFormatted = CurrencyFormatter.formatPaisa(0L),
                allDueFormatted = CurrencyFormatter.formatPaisa(0L),
                widgetConfigs = initialWidgetConfigs
            )
        }
    )
    val uiState: StateFlow<HomeDashboardUiState> = _uiState.asStateFlow()

    init {
        if (preferencesRepository != null) {
            preferencesRepository.preferencesFlow
                .map { it.widgetConfigs }
                .distinctUntilChanged()
                .onEach { savedConfigs ->
                    if (pendingConfigWrites == 0) {
                        _uiState.update { state ->
                            if (state.widgetConfigs != savedConfigs) {
                                state.copy(widgetConfigs = savedConfigs)
                            } else {
                                state
                            }
                        }
                    }
                }
                .launchIn(viewModelScope)
        }

        if (transactionRepository != null) {
            val effectiveCurrencyFlow = preferencesRepository?.preferencesFlow
                ?.map { it.currency }
                ?.distinctUntilChanged()
                ?: currencyFlow.distinctUntilChanged()

            combine(
                transactionRepository.observeAll(),
                effectiveCurrencyFlow
            ) { transactions, currency ->
                transactions to currency
            }.onEach { (transactions, currency) ->
                val summary = TransactionFilterEngine.calculateSummary(transactions)
                _uiState.update { state ->
                    state.copy(
                        currentBalanceFormatted = CurrencyFormatter.formatPaisa(
                            summary.netBalancePaisa,
                            currency = currency
                        ),
                        allIncomeFormatted = CurrencyFormatter.formatPaisa(
                            summary.totalIncomePaisa,
                            currency = currency
                        ),
                        allExpenseFormatted = CurrencyFormatter.formatPaisa(
                            summary.totalExpensePaisa,
                            currency = currency
                        ),
                        allDueFormatted = CurrencyFormatter.formatPaisa(
                            summary.totalDuePaisa,
                            currency = currency
                        )
                    )
                }
            }.launchIn(viewModelScope)
        }
    }

    fun toggleHabitCompletion(habitId: String) {
        _uiState.update { state ->
            state.copy(
                sampleHabits = state.sampleHabits.map { item ->
                    if (item.id == habitId) item.copy(isCompleted = !item.isCompleted) else item
                }
            )
        }
    }

    fun toggleBlockerMaster(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(blockerMasterEnabled = enabled)
        }
    }

    fun openCustomizeSheet() {
        _uiState.update { it.copy(isCustomizeSheetOpen = true) }
    }

    fun dismissCustomizeSheet() {
        _uiState.update { it.copy(isCustomizeSheetOpen = false) }
    }

    fun toggleWidgetVisibility(widgetId: DashboardWidgetId) {
        updateWidgetConfigs { current ->
            current.map { config ->
                if (config.id == widgetId) config.copy(isVisible = !config.isVisible) else config
            }
        }
    }

    fun moveWidgetUp(widgetId: DashboardWidgetId) {
        updateWidgetConfigs { current ->
            val mutable = current.toMutableList()
            val index = mutable.indexOfFirst { it.id == widgetId }
            if (index > 0) {
                val item = mutable.removeAt(index)
                mutable.add(index - 1, item)
            }
            mutable
        }
    }

    fun moveWidgetDown(widgetId: DashboardWidgetId) {
        updateWidgetConfigs { current ->
            val mutable = current.toMutableList()
            val index = mutable.indexOfFirst { it.id == widgetId }
            if (index in 0 until mutable.lastIndex) {
                val item = mutable.removeAt(index)
                mutable.add(index + 1, item)
            }
            mutable
        }
    }

    fun resetWidgetDefaults() {
        val defaults = defaultWidgetConfigs()
        _uiState.update { state ->
            state.copy(widgetConfigs = defaults)
        }
        persistWidgetConfigs(defaults)
    }

    private fun updateWidgetConfigs(
        transform: (List<DashboardWidgetConfig>) -> List<DashboardWidgetConfig>
    ) {
        var updatedConfigs: List<DashboardWidgetConfig>? = null
        _uiState.update { state ->
            val next = transform(state.widgetConfigs)
            if (next != state.widgetConfigs) {
                updatedConfigs = next
                state.copy(widgetConfigs = next)
            } else {
                state
            }
        }
        updatedConfigs?.let(::persistWidgetConfigs)
    }

    private fun persistWidgetConfigs(configs: List<DashboardWidgetConfig>) {
        val repo = preferencesRepository ?: return
        pendingConfigWrites += 1
        viewModelScope.launch {
            try {
                repo.setWidgetConfigs(configs)
            } finally {
                pendingConfigWrites = (pendingConfigWrites - 1).coerceAtLeast(0)
            }
        }
    }

    companion object {
        fun factory(
            transactionRepository: TransactionDataSource,
            currencyFlow: Flow<AppCurrency> = flowOf(AppCurrency.BDT),
            preferencesRepository: UserPreferencesRepository? = null,
            initialWidgetConfigs: List<DashboardWidgetConfig> = defaultWidgetConfigs()
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(
                        transactionRepository = transactionRepository,
                        currencyFlow = currencyFlow,
                        preferencesRepository = preferencesRepository,
                        initialWidgetConfigs = initialWidgetConfigs
                    ) as T
                }
            }
        }
    }
}
