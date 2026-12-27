package com.example.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.currency.AppCurrency
import com.example.core.localization.AppLanguage
import com.example.screens.home.DashboardWidgetConfig
import com.example.screens.home.DashboardWidgetId
import com.example.screens.home.defaultWidgetConfigs
import com.example.screens.settings.AppThemeMode
import com.example.screens.tools.MydailyToolId
import com.example.screens.tools.defaultPinnedTools
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mydaily_user_preferences"
)

data class UserPreferencesState(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val currency: AppCurrency = AppCurrency.BDT,
    val pinnedTools: List<MydailyToolId> = defaultPinnedTools(),
    val widgetConfigs: List<DashboardWidgetConfig> = defaultWidgetConfigs(),
    val tasbihHapticEnabled: Boolean = true,
    val tasbihSoundEnabled: Boolean = true,
    val isLoaded: Boolean = false
)

class UserPreferencesRepository internal constructor(
    private val dataStore: DataStore<Preferences>
) {

    constructor(context: Context) : this(context.applicationContext.userPrefsDataStore)

    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_CURRENCY = stringPreferencesKey("app_currency")
        val PINNED_TOOL_IDS = stringPreferencesKey("pinned_tool_ids")
        val HOME_WIDGET_CONFIGS = stringPreferencesKey("home_widget_configs")
        val TASBIH_HAPTIC_ENABLED = booleanPreferencesKey("tasbih_haptic_enabled")
        val TASBIH_SOUND_ENABLED = booleanPreferencesKey("tasbih_sound_enabled")
    }

    val preferencesFlow: Flow<UserPreferencesState> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val language = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE])
            val themeName = prefs[Keys.THEME_MODE]
            val themeMode = AppThemeMode.entries.firstOrNull { it.name == themeName } ?: AppThemeMode.SYSTEM
            val currency = AppCurrency.fromCode(prefs[Keys.APP_CURRENCY])
            val pinnedTools = decodePinnedTools(
                hasSavedKey = prefs.contains(Keys.PINNED_TOOL_IDS),
                rawValue = prefs[Keys.PINNED_TOOL_IDS]
            )
            val widgetConfigs = decodeWidgetConfigs(prefs[Keys.HOME_WIDGET_CONFIGS])
            val tasbihHapticEnabled = prefs[Keys.TASBIH_HAPTIC_ENABLED] ?: true
            val tasbihSoundEnabled = prefs[Keys.TASBIH_SOUND_ENABLED] ?: true
            UserPreferencesState(
                language = language,
                themeMode = themeMode,
                currency = currency,
                pinnedTools = pinnedTools,
                widgetConfigs = widgetConfigs,
                tasbihHapticEnabled = tasbihHapticEnabled,
                tasbihSoundEnabled = tasbihSoundEnabled,
                isLoaded = true
            )
        }
        .distinctUntilChanged()

    suspend fun setLanguage(language: AppLanguage) {
        withContext(NonCancellable) {
            dataStore.edit { prefs ->
                prefs[Keys.APP_LANGUAGE] = language.code
            }
        }
    }

    suspend fun setThemeMode(themeMode: AppThemeMode) {
        withContext(NonCancellable) {
            dataStore.edit { prefs ->
                prefs[Keys.THEME_MODE] = themeMode.name
            }
        }
    }

    suspend fun setCurrency(currency: AppCurrency) {
        withContext(NonCancellable) {
            dataStore.edit { prefs ->
                prefs[Keys.APP_CURRENCY] = currency.code
            }
        }
    }

    suspend fun setPinnedTools(tools: List<MydailyToolId>) {
        val encoded = encodePinnedTools(tools)
        withContext(NonCancellable) {
            dataStore.edit { prefs ->
                prefs[Keys.PINNED_TOOL_IDS] = encoded
            }
        }
    }

    suspend fun setWidgetConfigs(configs: List<DashboardWidgetConfig>) {
        val encoded = encodeWidgetConfigs(configs)
        withContext(NonCancellable) {
            dataStore.edit { prefs ->
                prefs[Keys.HOME_WIDGET_CONFIGS] = encoded
            }
        }
    }

    suspend fun setTasbihHapticEnabled(enabled: Boolean) {
        withContext(NonCancellable) {
            dataStore.edit { prefs ->
                prefs[Keys.TASBIH_HAPTIC_ENABLED] = enabled
            }
        }
    }

    suspend fun setTasbihSoundEnabled(enabled: Boolean) {
        withContext(NonCancellable) {
            dataStore.edit { prefs ->
                prefs[Keys.TASBIH_SOUND_ENABLED] = enabled
            }
        }
    }

    companion object {
        const val MAX_PINNED_TOOLS = 2

        fun encodePinnedTools(tools: List<MydailyToolId>): String {
            return tools
                .distinct()
                .take(MAX_PINNED_TOOLS)
                .joinToString(separator = ",") { it.name }
        }

        fun decodePinnedTools(
            hasSavedKey: Boolean,
            rawValue: String?
        ): List<MydailyToolId> {
            if (!hasSavedKey || rawValue == null) {
                return defaultPinnedTools()
            }
            if (rawValue.isBlank()) {
                return emptyList()
            }
            val parsed = rawValue
                .split(',')
                .mapNotNull { token ->
                    val normalized = token.trim()
                    if (normalized.isEmpty()) null
                    else MydailyToolId.entries.firstOrNull { it.name == normalized }
                }
                .distinct()
                .take(MAX_PINNED_TOOLS)

            // If all saved tokens were corrupted/unknown, recover safely to defaults.
            return if (parsed.isEmpty()) defaultPinnedTools() else parsed
        }

        fun encodeWidgetConfigs(configs: List<DashboardWidgetConfig>): String {
            val normalized = normalizeWidgetConfigs(configs)
            return normalized.joinToString(separator = ",") { config ->
                val flag = if (config.isVisible) "1" else "0"
                "${config.id.name}:$flag"
            }
        }

        fun decodeWidgetConfigs(rawValue: String?): List<DashboardWidgetConfig> {
            if (rawValue.isNullOrBlank()) {
                return defaultWidgetConfigs()
            }
            val parsed = mutableListOf<DashboardWidgetConfig>()
            val seenIds = mutableSetOf<DashboardWidgetId>()

            rawValue.split(',').forEach { entry ->
                val trimmed = entry.trim()
                if (trimmed.isEmpty()) return@forEach
                val parts = trimmed.split(':', limit = 2)
                val id = DashboardWidgetId.entries.firstOrNull { it.name == parts[0].trim() }
                    ?: return@forEach
                if (!seenIds.add(id)) return@forEach

                val isVisible = when (parts.getOrNull(1)?.trim()?.lowercase()) {
                    "0", "false" -> false
                    else -> true
                }
                parsed.add(DashboardWidgetConfig(id = id, isVisible = isVisible))
            }

            if (parsed.isEmpty()) {
                return defaultWidgetConfigs()
            }

            // Append any missing widgets cleanly so all dashboard widgets remain available.
            for (defaultConfig in defaultWidgetConfigs()) {
                if (seenIds.add(defaultConfig.id)) {
                    parsed.add(defaultConfig)
                }
            }
            return parsed
        }

        fun normalizeWidgetConfigs(configs: List<DashboardWidgetConfig>): List<DashboardWidgetConfig> {
            val unique = mutableListOf<DashboardWidgetConfig>()
            val seenIds = mutableSetOf<DashboardWidgetId>()
            for (config in configs) {
                if (seenIds.add(config.id)) {
                    unique.add(config)
                }
            }
            for (defaultConfig in defaultWidgetConfigs()) {
                if (seenIds.add(defaultConfig.id)) {
                    unique.add(defaultConfig)
                }
            }
            return unique
        }
    }
}
