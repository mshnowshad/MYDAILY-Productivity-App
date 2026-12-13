package com.example.screens.tools.flip_clock.domain

/**
 * Selectable typeface presets for Flip Clock digits.
 *
 * Each option defines a calibrated [digitHeightRatio] relative to card height so
 * wide heavy fonts, condensed tall fonts, and standard modern sans-serif fonts all
 * stay centered and unclipped inside both upper and lower split-flap panels.
 */
enum class ClockFontStyle(
    val storageKey: String,
    val digitHeightRatio: Float
) {
    ARIAL_BLACK(
        storageKey = "arial_black",
        digitHeightRatio = 0.80f
    ),
    OSWALD_BEBAS(
        storageKey = "oswald_bebas",
        digitHeightRatio = 0.96f
    ),
    ROBOTO_INTER(
        storageKey = "roboto_inter",
        digitHeightRatio = 0.90f
    );

    companion object {
        val DEFAULT: ClockFontStyle = ROBOTO_INTER

        fun fromStorageKey(key: String?): ClockFontStyle {
            return entries.firstOrNull { it.storageKey == key } ?: DEFAULT
        }
    }
}
