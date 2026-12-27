package com.example.screens.tools.tasbih

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.screens.tools.tasbih.data.TasbihDataSource
import com.example.screens.tools.tasbih.data.TasbihDateUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import java.util.TimeZone

class TasbihHistoryViewModel(
    private val repository: TasbihDataSource,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() }
) : ViewModel() {

    private val modeFlow = MutableStateFlow(TasbihHistoryMode.DAILY)
    private val selectedDateFlow = MutableStateFlow<String?>(null)
    private val todayDateKeyFlow = MutableStateFlow(
        TasbihDateUtils.todayDateKey(clock(), timeZoneProvider())
    )

    private val _uiState = MutableStateFlow(
        TasbihHistoryUiState(
            isLoading = true,
            todayDateKey = todayDateKeyFlow.value
        )
    )
    val uiState: StateFlow<TasbihHistoryUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        startObserving()
    }

    private fun startObserving() {
        observeJob?.cancel()
        _uiState.update { it.copy(isLoading = true, errorRes = null) }

        observeJob = combine(
            repository.observeAllSessions(),
            repository.observeDailySummaries(),
            modeFlow,
            selectedDateFlow,
            todayDateKeyFlow
        ) { sessions, summaries, mode, selectedDate, todayKey ->
            val groups = TasbihHistoryHelper.buildDailyHistoryGroups(
                sessions = sessions,
                dbSummaries = summaries
            )
            val orderedSessions = sessions.sortedWith(
                compareByDescending<com.example.screens.tools.tasbih.data.TasbihSessionEntity> { it.startedAt }
                    .thenByDescending { it.id }
            )
            val validSelectedDate = selectedDate?.takeIf { key ->
                groups.any { it.sessionDate == key }
            }
            TasbihHistoryUiState(
                isLoading = false,
                errorRes = null,
                todayDateKey = todayKey,
                mode = mode,
                selectedDateKey = validSelectedDate,
                dailyGroups = groups,
                allSessions = orderedSessions
            )
        }
            .catch {
                _uiState.update { state ->
                    state.copy(isLoading = false, errorRes = R.string.tasbih_error_load)
                }
            }
            .onEach { next -> _uiState.value = next }
            .launchIn(viewModelScope)
    }

    fun retry() {
        refreshDay()
        startObserving()
    }

    fun refreshDay() {
        val current = TasbihDateUtils.todayDateKey(clock(), timeZoneProvider())
        if (todayDateKeyFlow.value != current) {
            todayDateKeyFlow.value = current
        }
    }

    fun setMode(mode: TasbihHistoryMode) {
        modeFlow.value = mode
        if (mode == TasbihHistoryMode.SESSIONS) {
            selectedDateFlow.value = null
        }
    }

    fun selectDate(dateKey: String) {
        selectedDateFlow.value = dateKey
    }

    fun clearSelectedDate() {
        selectedDateFlow.value = null
    }

    companion object {
        fun factory(
            repository: TasbihDataSource,
            clock: () -> Long = { System.currentTimeMillis() },
            timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() }
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TasbihHistoryViewModel(
                    repository = repository,
                    clock = clock,
                    timeZoneProvider = timeZoneProvider
                ) as T
            }
        }
    }
}
