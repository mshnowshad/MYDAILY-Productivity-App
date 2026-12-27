package com.example.screens.tools.tasbih

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.screens.tools.tasbih.data.TasbihActionResult
import com.example.screens.tools.tasbih.data.TasbihDataSource
import com.example.screens.tools.tasbih.data.TasbihErrorReason
import com.example.screens.tools.tasbih.data.TasbihSessionEntity
import com.example.screens.tools.tasbih.data.TasbihSessionStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * ViewModel for the full-screen Tasbih Counter.
 *
 * The database is the single source of truth; ViewModel state is only a cache.
 * A [Mutex] serializes all write actions so rapid taps never drop or race.
 */
class TasbihCounterViewModel(
    private val repository: TasbihDataSource
) : ViewModel() {

    private val writeMutex = Mutex()
    private var activeSessionId: String? = null
    private var observeJob: Job? = null

    private val _uiState = MutableStateFlow(TasbihCounterUiState(isLoading = true))
    val uiState: StateFlow<TasbihCounterUiState> = _uiState.asStateFlow()

    private val _hapticEvents = MutableSharedFlow<TasbihHapticEvent>(extraBufferCapacity = 16)
    val hapticEvents: SharedFlow<TasbihHapticEvent> = _hapticEvents.asSharedFlow()

    /**
     * Loads a session by ID from the database and starts observing it for updates.
     * Reopening an already COMPLETED or RESET session opens in read-only mode
     * without popping up the completion dialog.
     */
    fun loadSession(sessionId: String) {
        if (activeSessionId == sessionId && _uiState.value.session?.id == sessionId) {
            return
        }
        activeSessionId = sessionId
        observeJob?.cancel()

        _uiState.value = TasbihCounterUiState(isLoading = true)

        viewModelScope.launch {
            val loaded = runCatching { repository.getSessionById(sessionId) }.getOrNull()
            if (loaded == null) {
                if (activeSessionId == sessionId) {
                    _uiState.value = TasbihCounterUiState(
                        isLoading = false,
                        isMissingSession = true,
                        errorRes = R.string.tasbih_counter_not_found
                    )
                }
                return@launch
            }

            val tasbihDetails = loaded.tasbihId?.let { id ->
                runCatching { repository.getTasbihById(id) }.getOrNull()
            }

            if (activeSessionId == sessionId) {
                _uiState.value = TasbihCounterUiState(
                    isLoading = false,
                    session = loaded,
                    pronunciation = tasbihDetails?.pronunciation,
                    translation = tasbihDetails?.translation,
                    saveState = TasbihSaveState.IDLE,
                    showCompletionDialog = false,
                    isMissingSession = false
                )
            }
        }

        observeSessionUpdates(sessionId)
    }

    private fun observeSessionUpdates(sessionId: String) {
        observeJob?.cancel()
        observeJob = repository.observeAllSessions()
            .map { list -> list.firstOrNull { it.id == sessionId } }
            .catch {
                _uiState.update { state ->
                    if (state.session == null) {
                        state.copy(isLoading = false, errorRes = R.string.tasbih_error_load)
                    } else {
                        state
                    }
                }
            }
            .let { flow ->
                viewModelScope.launch {
                    flow.collect { dbSession ->
                        if (activeSessionId != sessionId) return@collect
                        if (dbSession == null) {
                            _uiState.update { state ->
                                if (state.session != null) state else state.copy(
                                    isLoading = false,
                                    isMissingSession = true,
                                    errorRes = R.string.tasbih_counter_not_found
                                )
                            }
                            return@collect
                        }
                        val tasbihDetails = if (
                            _uiState.value.session?.tasbihId != dbSession.tasbihId &&
                            dbSession.tasbihId != null
                        ) {
                            runCatching { repository.getTasbihById(dbSession.tasbihId) }.getOrNull()
                        } else {
                            null
                        }
                        _uiState.update { current ->
                            current.copy(
                                isLoading = false,
                                session = dbSession,
                                pronunciation = tasbihDetails?.pronunciation ?: current.pronunciation,
                                translation = tasbihDetails?.translation ?: current.translation,
                                isMissingSession = false
                            )
                        }
                    }
                }
            }
    }

    /**
     * Adds exactly 1 to the current ACTIVE session and writes immediately to the database.
     * Stops automatically when `currentCount` reaches `selectedTarget`.
     */
    fun increment() {
        val currentSession = _uiState.value.session ?: return
        if (TasbihSessionStatus.fromName(currentSession.status) != TasbihSessionStatus.ACTIVE) return
        if (currentSession.currentCount >= currentSession.selectedTarget) return

        val sessionId = currentSession.id
        viewModelScope.launch {
            writeMutex.withLock {
                val cached = _uiState.value.session ?: return@withLock
                if (cached.id != sessionId) return@withLock
                if (TasbihSessionStatus.fromName(cached.status) != TasbihSessionStatus.ACTIVE) return@withLock
                if (cached.currentCount >= cached.selectedTarget) return@withLock

                _uiState.update { it.copy(saveState = TasbihSaveState.SAVING) }
                when (val result = repository.incrementSession(sessionId)) {
                    is TasbihActionResult.Success -> {
                        val updated = result.data
                        val reachedTarget =
                            TasbihSessionStatus.fromName(updated.status) == TasbihSessionStatus.COMPLETED &&
                                updated.currentCount >= updated.selectedTarget
                        _uiState.update { state ->
                            state.copy(
                                session = updated,
                                saveState = TasbihSaveState.SAVED,
                                showCompletionDialog = state.showCompletionDialog || reachedTarget
                            )
                        }
                        _hapticEvents.tryEmit(
                            if (reachedTarget) TasbihHapticEvent.COMPLETE else TasbihHapticEvent.TAP
                        )
                    }
                    is TasbihActionResult.Error -> {
                        handleWriteError(result.reason)
                    }
                }
            }
        }
    }

    /**
     * Decreases count by 1 in the database. Never goes below 0.
     */
    fun undo() {
        val currentSession = _uiState.value.session ?: return
        if (TasbihSessionStatus.fromName(currentSession.status) != TasbihSessionStatus.ACTIVE) return
        if (currentSession.currentCount <= 0) return

        val sessionId = currentSession.id
        viewModelScope.launch {
            writeMutex.withLock {
                val cached = _uiState.value.session ?: return@withLock
                if (cached.id != sessionId) return@withLock
                if (TasbihSessionStatus.fromName(cached.status) != TasbihSessionStatus.ACTIVE) return@withLock
                if (cached.currentCount <= 0) return@withLock

                _uiState.update { it.copy(saveState = TasbihSaveState.SAVING) }
                when (val result = repository.undoSession(sessionId)) {
                    is TasbihActionResult.Success -> {
                        _uiState.update { state ->
                            state.copy(
                                session = result.data,
                                saveState = TasbihSaveState.SAVED
                            )
                        }
                    }
                    is TasbihActionResult.Error -> {
                        handleWriteError(result.reason)
                    }
                }
            }
        }
    }

    fun requestReset() {
        if (!_uiState.value.canReset) return
        _uiState.update { it.copy(showResetDialog = true) }
    }

    fun dismissResetDialog() {
        _uiState.update { it.copy(showResetDialog = false) }
    }

    /**
     * Marks the current session as RESET (kept in history) and creates a new ACTIVE session
     * with count 0 and the same locked target inside one database transaction.
     */
    fun confirmReset(onNewSessionCreated: (String) -> Unit = {}) {
        val sessionId = _uiState.value.session?.id ?: return
        _uiState.update { it.copy(showResetDialog = false) }

        viewModelScope.launch {
            val newSessionId: String? = writeMutex.withLock {
                val cached = _uiState.value.session ?: return@withLock null
                if (cached.id != sessionId) return@withLock null
                if (TasbihSessionStatus.fromName(cached.status) != TasbihSessionStatus.ACTIVE) {
                    return@withLock null
                }

                _uiState.update { it.copy(saveState = TasbihSaveState.SAVING, isBusy = true) }
                when (val result = repository.resetSession(sessionId)) {
                    is TasbihActionResult.Success -> {
                        val freshSession = result.data
                        activeSessionId = freshSession.id
                        observeSessionUpdates(freshSession.id)
                        _uiState.update { state ->
                            state.copy(
                                session = freshSession,
                                saveState = TasbihSaveState.SAVED,
                                showCompletionDialog = false,
                                showFinishEarlyDialog = false,
                                isBusy = false
                            )
                        }
                        freshSession.id
                    }
                    is TasbihActionResult.Error -> {
                        _uiState.update { it.copy(isBusy = false) }
                        handleWriteError(result.reason)
                        null
                    }
                }
            }
            if (newSessionId != null) {
                onNewSessionCreated(newSessionId)
            }
        }
    }

    /**
     * Handles tapping Finish.
     * Shows a confirmation dialog if the current count is below the locked target.
     */
    fun requestFinish(onFinished: () -> Unit = {}) {
        val current = _uiState.value.session ?: return
        if (TasbihSessionStatus.fromName(current.status) != TasbihSessionStatus.ACTIVE) {
            onFinished()
            return
        }
        if (current.currentCount < current.selectedTarget) {
            _uiState.update { it.copy(showFinishEarlyDialog = true) }
        } else {
            confirmFinish(onFinished)
        }
    }

    fun dismissFinishEarlyDialog() {
        _uiState.update { it.copy(showFinishEarlyDialog = false) }
    }

    /**
     * Marks the active session COMPLETED with its current count and `completedAt`,
     * then invokes [onFinished].
     */
    fun confirmFinish(onFinished: () -> Unit = {}) {
        val sessionId = _uiState.value.session?.id ?: return
        _uiState.update { it.copy(showFinishEarlyDialog = false) }

        viewModelScope.launch {
            val finished = writeMutex.withLock {
                val cached = _uiState.value.session ?: return@withLock false
                if (cached.id != sessionId) return@withLock false
                if (TasbihSessionStatus.fromName(cached.status) != TasbihSessionStatus.ACTIVE) {
                    return@withLock true
                }

                _uiState.update { it.copy(saveState = TasbihSaveState.SAVING, isBusy = true) }
                when (val result = repository.finishSession(sessionId)) {
                    is TasbihActionResult.Success -> {
                        _uiState.update { state ->
                            state.copy(
                                session = result.data,
                                saveState = TasbihSaveState.SAVED,
                                isBusy = false
                            )
                        }
                        true
                    }
                    is TasbihActionResult.Error -> {
                        _uiState.update { it.copy(isBusy = false) }
                        handleWriteError(result.reason)
                        false
                    }
                }
            }
            if (finished) {
                onFinished()
            }
        }
    }

    fun dismissCompletionDialog() {
        _uiState.update { it.copy(showCompletionDialog = false) }
    }

    /**
     * Waits for any in-flight database write to finish before leaving the screen.
     * The session stays ACTIVE with its saved count.
     */
    fun prepareToLeave(onReady: () -> Unit) {
        viewModelScope.launch {
            writeMutex.withLock {
                // Acquiring the lock guarantees all queued writes have already persisted.
            }
            onReady()
        }
    }

    fun consumeError() {
        _uiState.update { it.copy(errorRes = null) }
    }

    private fun handleWriteError(reason: TasbihErrorReason) {
        when (reason) {
            TasbihErrorReason.TARGET_ALREADY_REACHED,
            TasbihErrorReason.SESSION_NOT_ACTIVE -> {
                // Keep UI aligned with the database without alarming the user.
                _uiState.update { it.copy(saveState = TasbihSaveState.SAVED) }
                val id = activeSessionId ?: return
                viewModelScope.launch {
                    val fresh = runCatching { repository.getSessionById(id) }.getOrNull() ?: return@launch
                    _uiState.update { it.copy(session = fresh) }
                }
            }
            else -> {
                _uiState.update { state ->
                    state.copy(
                        saveState = TasbihSaveState.ERROR,
                        errorRes = R.string.tasbih_error_generic
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: TasbihDataSource
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TasbihCounterViewModel(repository = repository) as T
            }
        }
    }
}
