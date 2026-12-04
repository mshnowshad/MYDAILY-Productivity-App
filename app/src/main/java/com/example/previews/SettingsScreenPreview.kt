package com.example.previews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.core.localization.AppLanguage
import com.example.core.localization.ProvideAppLanguage
import com.example.screens.settings.AppThemeMode
import com.example.screens.settings.SettingsScreen
import com.example.screens.tools.defaultPinnedTools
import com.example.theme.MydailyTheme

@Preview(showBackground = true, name = "Settings - English Light", locale = "en")
@Composable
fun SettingsScreenLightPreview() {
    ProvideAppLanguage(AppLanguage.ENGLISH) {
        MydailyTheme(darkTheme = false) {
            SettingsScreen(
                themeMode = AppThemeMode.LIGHT,
                selectedLanguage = AppLanguage.ENGLISH,
                pinnedTools = defaultPinnedTools(),
                onSelectThemeMode = {},
                onSelectLanguage = {},
                onOpenCustomizeDashboard = {},
                onOpenPinTools = {},
                onSettingItemClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Settings - English Dark", locale = "en")
@Composable
fun SettingsScreenDarkPreview() {
    ProvideAppLanguage(AppLanguage.ENGLISH) {
        MydailyTheme(darkTheme = true) {
            SettingsScreen(
                themeMode = AppThemeMode.DARK,
                selectedLanguage = AppLanguage.ENGLISH,
                pinnedTools = defaultPinnedTools(),
                onSelectThemeMode = {},
                onSelectLanguage = {},
                onOpenCustomizeDashboard = {},
                onOpenPinTools = {},
                onSettingItemClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Settings - Bangla Light", locale = "bn")
@Composable
fun SettingsScreenBanglaLightPreview() {
    ProvideAppLanguage(AppLanguage.BANGLA) {
        MydailyTheme(darkTheme = false) {
            SettingsScreen(
                themeMode = AppThemeMode.LIGHT,
                selectedLanguage = AppLanguage.BANGLA,
                pinnedTools = defaultPinnedTools(),
                onSelectThemeMode = {},
                onSelectLanguage = {},
                onOpenCustomizeDashboard = {},
                onOpenPinTools = {},
                onSettingItemClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Settings - Bangla Dark", locale = "bn")
@Composable
fun SettingsScreenBanglaDarkPreview() {
    ProvideAppLanguage(AppLanguage.BANGLA) {
        MydailyTheme(darkTheme = true) {
            SettingsScreen(
                themeMode = AppThemeMode.DARK,
                selectedLanguage = AppLanguage.BANGLA,
                pinnedTools = defaultPinnedTools(),
                onSelectThemeMode = {},
                onSelectLanguage = {},
                onOpenCustomizeDashboard = {},
                onOpenPinTools = {},
                onSettingItemClick = {}
            )
        }
    }
}
