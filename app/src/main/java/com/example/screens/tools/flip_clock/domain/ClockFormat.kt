package com.example.screens.tools.flip_clock.domain

/**
 * Supported display hour formats for the Flip Clock module.
 */
enum class ClockTimeFormat {
    HOUR_12,
    HOUR_24
}

/**
 * Extensible mode identifier for the Clock & Time Tools suite.
 * Phase 1 implements [DESK_CLOCK] only; future Countdown Timer and Stopwatch
 * modules can plug in cleanly without changing existing clock state or UI.
 */
enum class ClockModuleMode {
    DESK_CLOCK
}

/**
 * Extensible visual style token for future clock style variations.
 */
enum class FlipClockStyle {
    CLASSIC_SPLIT_FLAP
}
