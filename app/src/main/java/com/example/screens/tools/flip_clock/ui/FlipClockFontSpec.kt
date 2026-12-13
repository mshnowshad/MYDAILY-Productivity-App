package com.example.screens.tools.flip_clock.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.screens.tools.flip_clock.domain.ClockFontStyle

/**
 * Concrete Android font specification backing each [ClockFontStyle] option.
 * Uses locally bundled static TTF fonts for heavy/condensed styles and native
 * Android sans-serif Bold (Roboto Bold) for the default style so every device
 * renders reliable, authentic typography offline.
 */
@Immutable
data class FlipClockDigitFontSpec(
    val fontFamily: FontFamily,
    val fontWeight: FontWeight,
    val letterSpacing: TextUnit,
    @StringRes val labelRes: Int,
    @StringRes val subtitleRes: Int
)

private val ArchivoBlackFontFamily = FontFamily(
    Font(R.font.archivo_black, FontWeight.Normal)
)

private val BebasNeueFontFamily = FontFamily(
    Font(R.font.bebas_neue, FontWeight.Normal)
)

fun ClockFontStyle.toDigitFontSpec(): FlipClockDigitFontSpec = when (this) {
    ClockFontStyle.ARIAL_BLACK -> FlipClockDigitFontSpec(
        fontFamily = ArchivoBlackFontFamily,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-0.5).sp,
        labelRes = R.string.fc_font_arial_black_title,
        subtitleRes = R.string.fc_font_arial_black_subtitle
    )
    ClockFontStyle.OSWALD_BEBAS -> FlipClockDigitFontSpec(
        fontFamily = BebasNeueFontFamily,
        fontWeight = FontWeight.Normal,
        letterSpacing = 1.sp,
        labelRes = R.string.fc_font_oswald_bebas_title,
        subtitleRes = R.string.fc_font_oswald_bebas_subtitle
    )
    ClockFontStyle.ROBOTO_INTER -> FlipClockDigitFontSpec(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.sp,
        labelRes = R.string.fc_font_roboto_inter_title,
        subtitleRes = R.string.fc_font_roboto_inter_subtitle
    )
}
