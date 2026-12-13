package com.example.screens.tools.flip_clock.state

import androidx.compose.runtime.Immutable
import com.example.screens.tools.flip_clock.domain.ClockFontStyle
import com.example.screens.tools.flip_clock.domain.ClockModuleMode
import com.example.screens.tools.flip_clock.domain.ClockTimeFormat
import com.example.screens.tools.flip_clock.domain.ClockTimeSnapshot
import com.example.screens.tools.flip_clock.domain.FlipClockStyle
import com.example.screens.tools.flip_clock.system.BatteryStatus

@Immutable
data class FlipClockUiState(
    val mode: ClockModuleMode = ClockModuleMode.DESK_CLOCK,
    val style: FlipClockStyle = FlipClockStyle.CLASSIC_SPLIT_FLAP,
    val timeSnapshot: ClockTimeSnapshot = ClockTimeSnapshot(),
    val timeFormat: ClockTimeFormat = ClockTimeFormat.HOUR_12,
    val showSeconds: Boolean = true,
    val fontStyle: ClockFontStyle = ClockFontStyle.DEFAULT,
    val batteryStatus: BatteryStatus = BatteryStatus(),
    val isControlsVisible: Boolean = false,
    val isSettingsSheetOpen: Boolean = false
)
