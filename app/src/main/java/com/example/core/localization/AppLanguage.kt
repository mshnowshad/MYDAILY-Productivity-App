package com.example.core.localization

import android.content.Context
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.example.R
import java.util.Locale

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val locale: Locale
) {
    ENGLISH(
        code = "en",
        nativeLabel = "English",
        locale = Locale.ENGLISH
    ),
    BANGLA(
        code = "bn",
        nativeLabel = "বাংলা",
        locale = Locale.Builder().setLanguage("bn").setRegion("BD").build()
    );

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
        }
    }
}

private class LocalizedContextThemeWrapper(
    base: Context,
    themeResId: Int
) : ContextThemeWrapper(base, themeResId)

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

@Composable
fun ProvideAppLanguage(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val currentContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val isInspection = LocalInspectionMode.current

    val rawBaseContext = remember(currentContext) {
        var ctx = currentContext
        while (ctx is LocalizedContextThemeWrapper && ctx.baseContext != null) {
            ctx = ctx.baseContext
        }
        ctx
    }

    if (!isInspection) {
        SideEffect {
            if (Locale.getDefault() != language.locale) {
                Locale.setDefault(language.locale)
            }
        }
    }

    val localizedContext = remember(rawBaseContext, language, isInspection) {
        if (isInspection) {
            rawBaseContext
        } else {
            Locale.setDefault(language.locale)
            val overrideConfig = Configuration(rawBaseContext.resources.configuration).apply {
                setLocale(language.locale)
                setLayoutDirection(language.locale)
            }
            LocalizedContextThemeWrapper(rawBaseContext, R.style.Theme_MyApplication).apply {
                applyOverrideConfiguration(overrideConfig)
            }
        }
    }

    val localizedConfig = remember(localizedContext, baseConfiguration, language, isInspection) {
        if (isInspection) {
            Configuration(baseConfiguration).apply {
                setLocale(language.locale)
                setLayoutDirection(language.locale)
            }
        } else {
            localizedContext.resources.configuration
        }
    }

    CompositionLocalProvider(
        LocalAppLanguage provides language,
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig,
        content = content
    )
}

@Composable
fun WithActiveAppLanguage(content: @Composable () -> Unit) {
    ProvideAppLanguage(
        language = LocalAppLanguage.current,
        content = content
    )
}
