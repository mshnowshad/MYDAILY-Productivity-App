package com.example.screens.tools.flip_clock.data

import android.content.Context
import android.provider.Settings
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.screens.tools.flip_clock.domain.StopwatchPersistedState
import com.example.screens.tools.flip_clock.domain.StopwatchStatus
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.stopwatchDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mydaily_flip_stopwatch_state"
)

interface StopwatchStateDataSource {
    suspend fun loadState(): StopwatchPersistedState
    suspend fun saveState(state: StopwatchPersistedState)
}

/**
 * Persists Flip Clock Stopwatch state in DataStore so timing survives configuration
 * changes, leaving/re-entering the Flip Clock screen, and app process recreation.
 */
class StopwatchStateRepository internal constructor(
    private val dataStore: DataStore<Preferences>
) : StopwatchStateDataSource {

    constructor(context: Context) : this(context.applicationContext.stopwatchDataStore)

    private object Keys {
        val STATUS = stringPreferencesKey("stopwatch_status")
        val ACCUMULATED_ELAPSED_MILLIS = longPreferencesKey("accumulated_elapsed_millis")
        val START_ELAPSED_REALTIME_MILLIS = longPreferencesKey("start_elapsed_realtime_millis")
        val SAVED_BOOT_COUNT = intPreferencesKey("saved_boot_count")
    }

    override suspend fun loadState(): StopwatchPersistedState {
        val prefs = dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .first()

        val statusName = prefs[Keys.STATUS]
        val status = StopwatchStatus.entries.firstOrNull { it.name == statusName }
            ?: StopwatchStatus.IDLE

        return StopwatchPersistedState(
            status = status,
            accumulatedElapsedMillis = prefs[Keys.ACCUMULATED_ELAPSED_MILLIS] ?: 0L,
            startElapsedRealtimeMillis = prefs[Keys.START_ELAPSED_REALTIME_MILLIS],
            savedBootCount = prefs[Keys.SAVED_BOOT_COUNT]
        )
    }

    override suspend fun saveState(state: StopwatchPersistedState) {
        withContext(NonCancellable) {
            dataStore.edit { prefs ->
                prefs[Keys.STATUS] = state.status.name
                prefs[Keys.ACCUMULATED_ELAPSED_MILLIS] = state.accumulatedElapsedMillis.coerceAtLeast(0L)
                if (state.startElapsedRealtimeMillis != null) {
                    prefs[Keys.START_ELAPSED_REALTIME_MILLIS] = state.startElapsedRealtimeMillis
                } else {
                    prefs.remove(Keys.START_ELAPSED_REALTIME_MILLIS)
                }
                if (state.savedBootCount != null) {
                    prefs[Keys.SAVED_BOOT_COUNT] = state.savedBootCount
                } else {
                    prefs.remove(Keys.SAVED_BOOT_COUNT)
                }
            }
        }
    }
}

/**
 * Safely reads the system boot count so a reboot between process death and relaunch
 * can be detected even if the new elapsedRealtime later exceeds the old reference.
 */
fun readDeviceBootCount(context: Context): Int? {
    return try {
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT)
    } catch (_: Exception) {
        null
    }
}
