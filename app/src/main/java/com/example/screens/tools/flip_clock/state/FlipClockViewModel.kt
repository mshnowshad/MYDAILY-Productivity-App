package com.example.screens.tools.flip_clock.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.screens.tools.flip_clock.data.FlipClockSettings
import com.example.screens.tools.flip_clock.data.FlipClockSettingsDataSource
import com.example.screens.tools.flip_clock.domain.ClockFontStyle
import com.example.screens.tools.flip_clock.domain.ClockTimeCalculator
import com.example.screens.tools.flip_clock.domain.ClockTimeFormat
import com.example.screens.tools.flip_clock.system.BatteryStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.TimeZone

class FlipClockViewModel(
    private val settingsRepository: FlipClockSettingsDataSource,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() },
    private val localeProvider: () -> Locale = { Locale.getDefault() },
    private val controlsAutoHideMillis: Long = DEFAULT_CONTROLS_AUTO_HIDE_MS
) : ViewModel() {

    private val isClockActive = MutableStateFlow(true)
    private val resyncSignal = MutableStateFlow(0L)
    private val activeLocale = MutableStateFlow(localeProvider())

    private val _uiState = MutableStateFlow(
        FlipClockUiState(
            timeSnapshot = ClockTimeCalculator.createSnapshot(
                nowMillis = clockMillis(),
                timeFormat = ClockTimeFormat.HOUR_12,
                showSeconds = true,
                timeZone = timeZoneProvider(),
                locale = activeLocale.value
            )
        )
    )
    val uiState: StateFlow<FlipClockUiState> = _uiState.asStateFlow()

    private var autoHideJob: Job? = null

    private data class TickerConfig(
        val isActive: Boolean,
        val settings: FlipClockSettings,
        val locale: Locale,
        val resyncTick: Long
    )

    init {
        viewModelScope.launch {
            combine(
                isClockActive,
                settingsRepository.settingsFlow,
                activeLocale,
                resyncSignal
            ) { active, settings, locale, resyncTick ->
                TickerConfig(
                    isActive = active,
                    settings = settings,
                    locale = locale,
                    resyncTick = resyncTick
                )
            }.collectLatest { config ->
                _uiState.update { current ->
                    current.copy(
                        timeFormat = config.settings.timeFormat,
                        showSeconds = config.settings.showSeconds,
                        fontStyle = config.settings.fontStyle
                    )
                }

                if (!config.isActive) return@collectLatest

                while (currentCoroutineContext().isActive) {
                    val now = clockMillis()
                    val snapshot = ClockTimeCalculator.createSnapshot(
                        nowMillis = now,
                        timeFormat = config.settings.timeFormat,
                        showSeconds = config.settings.showSeconds,
                        timeZone = timeZoneProvider(),
                        locale = config.locale
                    )
                    _uiState.update { current ->
                        if (current.timeSnapshot == snapshot) {
                            current
                        } else {
                            current.copy(timeSnapshot = snapshot)
                        }
                    }

                    val delayMs = if (config.settings.showSeconds) {
                        ClockTimeCalculator.millisUntilNextSecond(now)
                    } else {
                        ClockTimeCalculator.millisUntilNextMinute(now)
                    }
                    delay(delayMs)
                }
            }
        }
    }

    fun setClockActive(active: Boolean) {
        isClockActive.value = active
    }

    fun syncNow() {
        resyncSignal.update { it + 1L }
    }

    fun updateLocale(locale: Locale) {
        if (activeLocale.value != locale) {
            activeLocale.value = locale
        }
    }

    fun onBatteryStatusChanged(status: BatteryStatus) {
        _uiState.update { current ->
            if (current.batteryStatus == status) current else current.copy(batteryStatus = status)
        }
    }

    fun onScreenTapped() {
        if (_uiState.value.isSettingsSheetOpen) return
        val shouldShow = !_uiState.value.isControlsVisible
        _uiState.update { it.copy(isControlsVisible = shouldShow) }
        if (shouldShow) {
            scheduleControlsAutoHide()
        } else {
            cancelAutoHide()
        }
    }

    fun onOpenSettings() {
        cancelAutoHide()
        _uiState.update {
            it.copy(
                isControlsVisible = true,
                isSettingsSheetOpen = true
            )
        }
    }

    fun onDismissSettings() {
        _uiState.update { it.copy(isSettingsSheetOpen = false) }
        if (_uiState.value.isControlsVisible) {
            scheduleControlsAutoHide()
        }
    }

    fun onSelectTimeFormat(format: ClockTimeFormat) {
        viewModelScope.launch {
            settingsRepository.setTimeFormat(format)
        }
    }

    fun onToggleShowSeconds(showSeconds: Boolean) {
        viewModelScope.launch {
            settingsRepository.setShowSeconds(showSeconds)
        }
    }

    fun onSelectFontStyle(fontStyle: ClockFontStyle) {
        viewModelScope.launch {
            settingsRepository.setFontStyle(fontStyle)
        }
    }

    fun onPrepareExit() {
        cancelAutoHide()
        _uiState.update {
            it.copy(
                isControlsVisible = false,
                isSettingsSheetOpen = false
            )
        }
    }

    private fun scheduleControlsAutoHide() {
        cancelAutoHide()
        autoHideJob = viewModelScope.launch {
            delay(controlsAutoHideMillis)
            _uiState.update { current ->
                if (current.isSettingsSheetOpen) current else current.copy(isControlsVisible = false)
            }
        }
    }

    private fun cancelAutoHide() {
        autoHideJob?.cancel()
        autoHideJob = null
    }

    override fun onCleared() {
        cancelAutoHide()
        super.onCleared()
    }

    companion object {
        const val DEFAULT_CONTROLS_AUTO_HIDE_MS = 3_500L

        fun factory(
            settingsRepository: FlipClockSettingsDataSource,
            clockMillis: () -> Long = { System.currentTimeMillis() },
            timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() },
            localeProvider: () -> Locale = { Locale.getDefault() }
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return FlipClockViewModel(
                    settingsRepository = settingsRepository,
                    clockMillis = clockMillis,
                    timeZoneProvider = timeZoneProvider,
                    localeProvider = localeProvider
                ) as T
            }
        }
    }
}
