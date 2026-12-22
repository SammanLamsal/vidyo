package com.poggymane.vidyo.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.poggymane.vidyo.data.storage.FolderLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException
import kotlin.math.roundToInt

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "preferences")

class PreferencesRepository(context: Context) {

    private val dataStore = context.dataStore

    private val preferences: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val watchedThresholdPercent: Flow<Int> = preferences.map { stored ->
        stored[WATCHED_THRESHOLD_PERCENT_KEY] ?: DEFAULT_WATCHED_THRESHOLD_PERCENT
    }

    val lastOpenedFolder: Flow<FolderLocation?> = preferences.map { stored ->
        stored[LAST_OPENED_FOLDER_KEY]?.let(::decodeFolderOrNull)
    }

    val playerGestureSettings: Flow<PlayerGestureSettings> = preferences.map { stored ->
        val defaults = PlayerGestureSettings()
        PlayerGestureSettings(
            doubleTapSeekSeconds = stored[DOUBLE_TAP_SEEK_SECONDS_KEY] ?: defaults.doubleTapSeekSeconds,
            holdToSpeedUpEnabled = stored[HOLD_TO_SPEED_UP_ENABLED_KEY] ?: defaults.holdToSpeedUpEnabled,
            holdSpeed = stored[HOLD_SPEED_KEY] ?: defaults.holdSpeed,
            swipeToSeekEnabled = stored[SWIPE_TO_SEEK_ENABLED_KEY] ?: defaults.swipeToSeekEnabled,
            swipeSeekSecondsPerScreenWidth = stored[SWIPE_SEEK_SECONDS_PER_SCREEN_WIDTH_KEY]
                ?: defaults.swipeSeekSecondsPerScreenWidth,
            verticalSwipeAction = stored[VERTICAL_SWIPE_ACTION_KEY]?.let(::decodeVerticalSwipeActionOrNull)
                ?: defaults.verticalSwipeAction,
        )
    }

    suspend fun setWatchedThresholdPercent(percent: Int) {
        dataStore.edit { stored ->
            stored[WATCHED_THRESHOLD_PERCENT_KEY] = percent.coerceIn(WATCHED_THRESHOLD_RANGE)
        }
    }

    suspend fun setLastOpenedFolder(folder: FolderLocation) {
        dataStore.edit { stored ->
            stored[LAST_OPENED_FOLDER_KEY] = Json.encodeToString(folder)
        }
    }

    /** Forgets the last opened folder if it is inside the given document tree. */
    suspend fun clearLastOpenedFolderIn(treeUri: String) {
        dataStore.edit { stored ->
            val lastOpenedFolder = stored[LAST_OPENED_FOLDER_KEY]?.let(::decodeFolderOrNull)
            if (lastOpenedFolder?.treeUri == treeUri) {
                stored.remove(LAST_OPENED_FOLDER_KEY)
            }
        }
    }

    suspend fun setDoubleTapSeekSeconds(seconds: Int) {
        val snappedSeconds = snapToStep(seconds, DOUBLE_TAP_SEEK_STEP)
        dataStore.edit { stored ->
            stored[DOUBLE_TAP_SEEK_SECONDS_KEY] = snappedSeconds.coerceIn(DOUBLE_TAP_SEEK_RANGE)
        }
    }

    suspend fun setHoldToSpeedUpEnabled(enabled: Boolean) {
        dataStore.edit { stored ->
            stored[HOLD_TO_SPEED_UP_ENABLED_KEY] = enabled
        }
    }

    suspend fun setHoldSpeed(speed: Float) {
        val snappedSpeed = (speed / HOLD_SPEED_STEP).roundToInt() * HOLD_SPEED_STEP
        dataStore.edit { stored ->
            stored[HOLD_SPEED_KEY] = snappedSpeed.coerceIn(HOLD_SPEED_RANGE)
        }
    }

    suspend fun setSwipeToSeekEnabled(enabled: Boolean) {
        dataStore.edit { stored ->
            stored[SWIPE_TO_SEEK_ENABLED_KEY] = enabled
        }
    }

    suspend fun setSwipeSeekSecondsPerScreenWidth(seconds: Int) {
        val snappedSeconds = snapToStep(seconds, SWIPE_SEEK_DISTANCE_STEP)
        dataStore.edit { stored ->
            stored[SWIPE_SEEK_SECONDS_PER_SCREEN_WIDTH_KEY] = snappedSeconds.coerceIn(SWIPE_SEEK_DISTANCE_RANGE)
        }
    }

    suspend fun setVerticalSwipeAction(action: VerticalSwipeAction) {
        dataStore.edit { stored ->
            stored[VERTICAL_SWIPE_ACTION_KEY] = action.name
        }
    }

    private fun snapToStep(value: Int, step: Int): Int = (value.toFloat() / step).roundToInt() * step

    // A stored value that no longer matches FolderLocation's shape is dropped rather than crashing.
    private fun decodeFolderOrNull(json: String): FolderLocation? =
        try {
            Json.decodeFromString<FolderLocation>(json)
        } catch (_: SerializationException) {
            null
        }

    // A value written by a version with different options is dropped rather than crashing.
    private fun decodeVerticalSwipeActionOrNull(name: String): VerticalSwipeAction? =
        VerticalSwipeAction.entries.find { it.name == name }

    companion object {
        const val DEFAULT_WATCHED_THRESHOLD_PERCENT = 95
        val WATCHED_THRESHOLD_RANGE = 50..100
        val DOUBLE_TAP_SEEK_RANGE = 5..60
        const val DOUBLE_TAP_SEEK_STEP = 5
        val HOLD_SPEED_RANGE = 1.25f..4f
        const val HOLD_SPEED_STEP = 0.25f
        val SWIPE_SEEK_DISTANCE_RANGE = 30..300
        const val SWIPE_SEEK_DISTANCE_STEP = 10

        private val WATCHED_THRESHOLD_PERCENT_KEY = intPreferencesKey("watched_threshold_percent")
        private val LAST_OPENED_FOLDER_KEY = stringPreferencesKey("last_opened_folder")
        private val DOUBLE_TAP_SEEK_SECONDS_KEY = intPreferencesKey("double_tap_seek_seconds")
        private val HOLD_TO_SPEED_UP_ENABLED_KEY = booleanPreferencesKey("hold_to_speed_up_enabled")
        private val HOLD_SPEED_KEY = floatPreferencesKey("hold_speed")
        private val SWIPE_TO_SEEK_ENABLED_KEY = booleanPreferencesKey("swipe_to_seek_enabled")
        private val SWIPE_SEEK_SECONDS_PER_SCREEN_WIDTH_KEY = intPreferencesKey("swipe_seek_seconds_per_screen_width")
        private val VERTICAL_SWIPE_ACTION_KEY = stringPreferencesKey("vertical_swipe_action")
    }
}
