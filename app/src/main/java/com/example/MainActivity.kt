package com.example

import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.core.currency.ProvideAppCurrency
import com.example.core.data.preferences.UserPreferencesRepository
import com.example.core.data.preferences.UserPreferencesState
import com.example.core.localization.ProvideAppLanguage
import com.example.navigation.AppNavigation
import com.example.screens.settings.AppThemeMode
import com.example.theme.MydailyTheme
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefsRepository = remember { UserPreferencesRepository(applicationContext) }
            val prefsState by prefsRepository.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = UserPreferencesState()
            )
            val darkTheme = when (prefsState.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            val view = LocalView.current
            DisposableEffect(darkTheme) {
                val lightScrim = AndroidColor.argb(0xe6, 0xFF, 0xFF, 0xFF)
                val darkScrim = AndroidColor.argb(0x80, 0x1b, 0x1b, 0x1b)
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, darkScrim)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(darkScrim)
                    } else {
                        SystemBarStyle.light(lightScrim, darkScrim)
                    }
                )
                val insetsController = WindowCompat.getInsetsController(this@MainActivity.window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
                onDispose {}
            }

            LaunchedEffect(prefsState.language) {
                Locale.setDefault(prefsState.language.locale)
                val updatedConfig = Configuration(resources.configuration).apply {
                    setLocale(prefsState.language.locale)
                    setLayoutDirection(prefsState.language.locale)
                }
                @Suppress("DEPRECATION")
                resources.updateConfiguration(updatedConfig, resources.displayMetrics)
            }

            ProvideAppLanguage(language = prefsState.language) {
                ProvideAppCurrency(currency = prefsState.currency) {
                    MydailyTheme(darkTheme = darkTheme) {
                        if (prefsState.isLoaded) {
                            AppNavigation(
                                themeMode = prefsState.themeMode,
                                selectedLanguage = prefsState.language,
                                selectedCurrency = prefsState.currency,
                                pinnedTools = prefsState.pinnedTools,
                                widgetConfigs = prefsState.widgetConfigs,
                                preferencesRepository = prefsRepository,
                                onSelectThemeMode = { mode ->
                                    lifecycleScope.launch { prefsRepository.setThemeMode(mode) }
                                },
                                onSelectLanguage = { language ->
                                    lifecycleScope.launch { prefsRepository.setLanguage(language) }
                                },
                                onSelectCurrency = { currency ->
                                    lifecycleScope.launch { prefsRepository.setCurrency(currency) }
                                },
                                onSelectPinnedTools = { tools ->
                                    lifecycleScope.launch { prefsRepository.setPinnedTools(tools) }
                                }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background)
                            )
                        }
                    }
                }
            }
        }
    }
}
