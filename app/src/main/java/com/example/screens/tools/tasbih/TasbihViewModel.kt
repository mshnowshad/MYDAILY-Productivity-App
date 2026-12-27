package com.example.screens.tools.tasbih

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.screens.tools.tasbih.data.TasbihActionResult
import com.example.screens.tools.tasbih.data.TasbihDataSource
import com.example.screens.tools.tasbih.data.TasbihDateUtils
import com.example.screens.tools.tasbih.data.TasbihEntity
import com.example.screens.tools.tasbih.data.TasbihErrorReason
import com.example.screens.tools.tasbih.data.TasbihSessionEntity
import com.example.screens.tools.tasbih.data.TasbihSessionStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.TimeZone

class TasbihViewModel(
    private val repository: TasbihDataSource,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() }
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val todayDateKeyFlow = MutableStateFlow(
        TasbihDateUtils.todayDateKey(clock(), timeZoneProvider())
    )
    private val feedbackErrorResFlow = MutableStateFlow<Int?>(null)

    private val _uiState = MutableStateFlow(
        TasbihDashboardUiState(
            isLoading = true,
            todayDateKey = todayDateKeyFlow.value
        )
    )
    val uiState: StateFlow<TasbihDashboardUiState> = _uiState.asStateFlow()

    private val _sessionsById = MutableStateFlow<Map<String, TasbihSessionEntity>>(emptyMap())
    val sessionsById: StateFlow<Map<String, TasbihSessionEntity>> = _sessionsById.asStateFlow()

    private var observeJob: Job? = null

    init {
        startObserving()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun startObserving() {
        observeJob?.cancel()
        _uiState.update { it.copy(isLoading = true, loadErrorRes = null) }

        viewModelScope.launch {
            runCatching {
                repository.ensurePresetsSeeded()
            }.onFailure {
                _uiState.update { state ->
                    state.copy(isLoading = false, loadErrorRes = R.string.tasbih_error_load)
                }
            }
        }

        val todaySummaryFlow = todayDateKeyFlow.flatMapLatest { dateKey ->
            repository.observeTodaySummary(dateKey)
        }

        observeJob = combine(
            repository.observeAllTasbihs(),
            repository.observeAllSessions(),
            todaySummaryFlow,
            repository.observeDailySummaries(),
            combine(searchQueryFlow, todayDateKeyFlow, feedbackErrorResFlow) { query, dateKey, err ->
                Triple(query, dateKey, err)
            }
        ) { tasbihList, sessions, todaySummary, dailySummaries, meta ->
            val (query, dateKey, feedbackErr) = meta
            _sessionsById.value = sessions.associateBy { it.id }

            val activeByTasbihId = sessions
                .filter { it.status == TasbihSessionStatus.ACTIVE.name && it.tasbihId != null }
                .associateBy { it.tasbihId!! }

            val todaySessions = sessions.filter { it.sessionDate == dateKey }
            val todayCountsByTasbihId = todaySessions
                .filter { it.tasbihId != null }
                .groupBy { it.tasbihId!! }
                .mapValues { (_, list) -> list.sumOf { it.currentCount.toLong() } }
            val todayCompletedByTasbihId = todaySessions
                .filter { it.tasbihId != null && it.status == TasbihSessionStatus.COMPLETED.name }
                .groupBy { it.tasbihId!! }
                .mapValues { (_, list) -> list.size }

            val models = tasbihList
                .sortedWith(
                    compareByDescending<TasbihEntity> { it.lastUsedAt != null }
                        .thenByDescending { it.lastUsedAt ?: Long.MIN_VALUE }
                        .thenByDescending { it.isPreset }
                        .thenBy { it.createdAt }
                )
                .map { entity ->
                    TasbihItemUiModel(
                        entity = entity,
                        todayCount = todayCountsByTasbihId[entity.id] ?: 0L,
                        todayCompletedCount = todayCompletedByTasbihId[entity.id] ?: 0,
                        activeSession = activeByTasbihId[entity.id]
                    )
                }

            val trimmed = query.trim()
            val filtered = if (trimmed.isEmpty()) {
                models
            } else {
                models.filter { item ->
                    val e = item.entity
                    e.name.contains(trimmed, ignoreCase = true) ||
                        (e.arabicText?.contains(trimmed) == true) ||
                        (e.translation?.contains(trimmed, ignoreCase = true) == true)
                }
            }

            TasbihDashboardUiState(
                isLoading = false,
                loadErrorRes = null,
                feedbackErrorRes = feedbackErr,
                searchQuery = query,
                todayDateKey = dateKey,
                todayTotalCounts = todaySummary.totalCounts,
                todayCompletedSessions = todaySummary.completedSessions,
                todaySessionCount = todaySessions.size,
                activeSessionsCount = activeByTasbihId.size,
                recentDailySummaries = dailySummaries.take(7),
                allItems = models,
                favoriteItems = models.filter { it.entity.isFavorite },
                filteredItems = filtered
            )
        }
            .catch {
                _uiState.update { state ->
                    state.copy(isLoading = false, loadErrorRes = R.string.tasbih_error_load)
                }
            }
            .onEach { newState ->
                _uiState.value = newState
            }
            .launchIn(viewModelScope)
    }

    fun retryLoad() {
        refreshDay()
        startObserving()
    }

    fun refreshDay() {
        val currentKey = TasbihDateUtils.todayDateKey(clock(), timeZoneProvider())
        if (todayDateKeyFlow.value != currentKey) {
            todayDateKeyFlow.value = currentKey
        }
    }

    fun setSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun consumeError() {
        feedbackErrorResFlow.value = null
    }

    fun toggleFavorite(tasbihId: String) {
        viewModelScope.launch {
            val result = repository.toggleFavorite(tasbihId)
            if (result is TasbihActionResult.Error) {
                feedbackErrorResFlow.value = mapErrorToStringRes(result.reason)
            }
        }
    }

    fun createTasbih(
        name: String,
        arabicText: String?,
        pronunciation: String?,
        translation: String?,
        description: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            when (
                val result = repository.insertTasbih(
                    name = name,
                    arabicText = arabicText,
                    pronunciation = pronunciation,
                    translation = translation,
                    description = description,
                    targetCount = null
                )
            ) {
                is TasbihActionResult.Success -> onSuccess()
                is TasbihActionResult.Error -> {
                    feedbackErrorResFlow.value = mapErrorToStringRes(result.reason)
                }
            }
        }
    }

    fun updateTasbih(
        existing: TasbihEntity,
        name: String,
        arabicText: String?,
        pronunciation: String?,
        translation: String?,
        description: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            when (
                val result = repository.updateTasbih(
                    id = existing.id,
                    name = name,
                    arabicText = arabicText,
                    pronunciation = pronunciation,
                    translation = translation,
                    description = description,
                    targetCount = existing.targetCount
                )
            ) {
                is TasbihActionResult.Success -> onSuccess()
                is TasbihActionResult.Error -> {
                    feedbackErrorResFlow.value = mapErrorToStringRes(result.reason)
                }
            }
        }
    }

    fun deleteTasbih(id: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (val result = repository.deleteTasbih(id)) {
                is TasbihActionResult.Success -> onSuccess()
                is TasbihActionResult.Error -> {
                    feedbackErrorResFlow.value = mapErrorToStringRes(result.reason)
                }
            }
        }
    }

    fun resetPresetToDefault(id: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (val result = repository.resetPresetToDefault(id)) {
                is TasbihActionResult.Success -> onSuccess()
                is TasbihActionResult.Error -> {
                    feedbackErrorResFlow.value = mapErrorToStringRes(result.reason)
                }
            }
        }
    }

    fun markTasbihUsed(tasbihId: String) {
        viewModelScope.launch {
            runCatching { repository.markTasbihUsed(tasbihId) }
        }
    }

    /**
     * Checks whether an ACTIVE session already exists for [tasbihId].
     * If yes, marks it recently used and routes directly to it without creating a duplicate.
     * Otherwise creates a new ACTIVE session with the locked [selectedTarget].
     */
    fun startOrContinueSession(
        tasbihId: String,
        selectedTarget: Int,
        onSessionReady: (sessionId: String) -> Unit
    ) {
        viewModelScope.launch {
            val existingActive = repository.getActiveSession(tasbihId)
            if (existingActive != null) {
                runCatching { repository.markTasbihUsed(tasbihId) }
                onSessionReady(existingActive.id)
                return@launch
            }
            when (val result = repository.createSession(tasbihId, selectedTarget)) {
                is TasbihActionResult.Success -> onSessionReady(result.data.id)
                is TasbihActionResult.Error -> {
                    if (result.reason == TasbihErrorReason.ACTIVE_SESSION_ALREADY_EXISTS) {
                        val active = repository.getActiveSession(tasbihId)
                        if (active != null) {
                            runCatching { repository.markTasbihUsed(tasbihId) }
                            onSessionReady(active.id)
                            return@launch
                        }
                    }
                    feedbackErrorResFlow.value = mapErrorToStringRes(result.reason)
                }
            }
        }
    }

    private fun mapErrorToStringRes(reason: TasbihErrorReason): Int = when (reason) {
        TasbihErrorReason.EMPTY_NAME -> R.string.tasbih_form_error_empty_name
        TasbihErrorReason.INVALID_TARGET -> R.string.tasbih_target_error_min
        TasbihErrorReason.CANNOT_DELETE_PRESET -> R.string.tasbih_error_cannot_delete_preset
        TasbihErrorReason.NOT_A_PRESET -> R.string.tasbih_error_not_preset
        TasbihErrorReason.ACTIVE_SESSION_ALREADY_EXISTS -> R.string.tasbih_error_active_exists
        TasbihErrorReason.TASBIH_NOT_FOUND,
        TasbihErrorReason.SESSION_NOT_FOUND,
        TasbihErrorReason.SESSION_NOT_ACTIVE,
        TasbihErrorReason.TARGET_ALREADY_REACHED -> R.string.tasbih_error_generic
    }

    companion object {
        fun factory(
            repository: TasbihDataSource,
            clock: () -> Long = { System.currentTimeMillis() },
            timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() }
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TasbihViewModel(
                    repository = repository,
                    clock = clock,
                    timeZoneProvider = timeZoneProvider
                ) as T
            }
        }
    }
}
