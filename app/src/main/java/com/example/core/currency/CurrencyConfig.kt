package com.example.core.currency

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.R
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

enum class AppCurrency(
    val code: String,
    val symbol: String,
    @StringRes val displayNameRes: Int
) {
    BDT(
        code = "BDT",
        symbol = "৳",
        displayNameRes = R.string.currency_bdt
    ),
    USD(
        code = "USD",
        symbol = "$",
        displayNameRes = R.string.currency_usd
    ),
    EUR(
        code = "EUR",
        symbol = "€",
        displayNameRes = R.string.currency_eur
    ),
    GBP(
        code = "GBP",
        symbol = "£",
        displayNameRes = R.string.currency_gbp
    ),
    INR(
        code = "INR",
        symbol = "₹",
        displayNameRes = R.string.currency_inr
    );

    companion object {
        fun fromCode(code: String?): AppCurrency {
            return entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: BDT
        }
    }
}

val LocalAppCurrency = staticCompositionLocalOf { AppCurrency.BDT }

@Composable
fun ProvideAppCurrency(
    currency: AppCurrency,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalAppCurrency provides currency, content = content)
}

object CurrencyFormatter {
    private val decimalSymbols = DecimalFormatSymbols(Locale.US)

    fun formatPaisa(
        amountPaisa: Long,
        currency: AppCurrency = AppCurrency.BDT,
        includePlusSign: Boolean = false
    ): String {
        val isNegative = amountPaisa < 0L
        val absPaisa = abs(amountPaisa)
        val major = absPaisa / 100L
        val minor = absPaisa % 100L

        val pattern = if (minor == 0L) "#,##0" else "#,##0.00"
        val formatter = DecimalFormat(pattern, decimalSymbols)
        val value = BigDecimal.valueOf(absPaisa, 2)
        val numberText = if (minor == 0L) {
            formatter.format(major)
        } else {
            formatter.format(value)
        }

        val prefix = when {
            isNegative -> "-"
            includePlusSign && amountPaisa > 0L -> "+"
            else -> ""
        }
        return "$prefix${currency.symbol}$numberText"
    }

    fun parseToPaisa(rawInput: String): Long? {
        val normalized = normalizeDigits(rawInput)
            .replace(",", "")
            .replace("৳", "")
            .replace("$", "")
            .replace("€", "")
            .replace("£", "")
            .replace("₹", "")
            .trim()
        if (normalized.isEmpty()) return null
        return try {
            val decimal = BigDecimal(normalized)
            if (decimal <= BigDecimal.ZERO) return null
            if (decimal.scale() > 2) return null
            decimal.movePointRight(2)
                .setScale(0, RoundingMode.UNNECESSARY)
                .longValueExact()
        } catch (_: ArithmeticException) {
            null
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun paisaToInputText(amountPaisa: Long): String {
        val value = BigDecimal.valueOf(abs(amountPaisa), 2)
        return if (amountPaisa % 100L == 0L) {
            (abs(amountPaisa) / 100L).toString()
        } else {
            value.toPlainString()
        }
    }

    fun normalizeDigits(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '০' -> sb.append('0')
                '১' -> sb.append('1')
                '২' -> sb.append('2')
                '৩' -> sb.append('3')
                '৪' -> sb.append('4')
                '৫' -> sb.append('5')
                '৬' -> sb.append('6')
                '৭' -> sb.append('7')
                '৮' -> sb.append('8')
                '৯' -> sb.append('9')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
