package com.example.screens.tools.flip_clock.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.screens.tools.flip_clock.domain.ClockFontStyle
import com.example.screens.tools.flip_clock.domain.ClockTimeFormat
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.flipClockDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mydaily_flip_clock_preferences"
)

@Immutable
data class FlipClockSettings(
    val timeFormat: ClockTimeFormat = ClockTimeFormat.HOUR_12,
    val showSeconds: Boolean = true,
    val fontStyle: ClockFontStyle = ClockFontStyle.DEFAULT
)

interface FlipClockSettingsDataSource {
    val settingsFlow: Flow<FlipClockSettings>
    suspend fun setTimeFormat(format: ClockTimeFormat)
    suspend fun setShowSeconds(showSeconds: Boolean)
    suspend fun setFontStyle(fontStyle: ClockFontStyle)
}

class FlipClockSettingsRepository internal constructor(
    private val dataStore: DataStore<Preferences>
) : FlipClockSettingsDataSource {

    constructor(context: Context) : this(context.applicationContext.flipClockDataStore)

    private object Keys {
        val USE_24_HOUR_FORMAT = booleanPreferencesKey("use_24_hour_format")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val FONT_STYLE = stringPreferencesKey("clock_font_style")
    }

    override val settingsFlow: Flow<FlipClockSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val use24Hour = prefs[Keys.USE_24_HOUR_FORMAT] ?: false
            val showSeconds = prefs[Keys.SHOW_SECONDS] ?: true
            val fontStyle = ClockFontStyle.fromStorageKey(prefs[Keys.FONT_STYLE])
            FlipClockSettings(
                timeFormat = if (use24Hour) ClockTimeFormat.HOUR_24 else ClockTimeFormat.HOUR_12,
                showSeconds = showSeconds,
                fontStyle = fontStyle
            )
        }
        .distinctUntilChanged()

    override suspend fun setTimeFormat(format: ClockTimeFormat) {
        withContext(NonCancellable) {
            dataStore.edit { prefs ->
                prefs[Keys.USE_24_HOUR_FORMAT] = (format == ClockTimeFormat.HOUR_24)
            }
        }
    }

    override suspend fun setShowSeconds(showSeconds: Boolean) {
        withContext(NonCancellable) {
            dataStore.edit { prefs ->
                prefs[Keys.SHOW_SECONDS] = showSeconds
            }
        }
    }

    override suspend fun setFontStyle(fontStyle: ClockFontStyle) {
        withContext(NonCancellable) {
            dataStore.edit { prefs ->
                prefs[Keys.FONT_STYLE] = fontStyle.storageKey
            }
        }
    }
}
