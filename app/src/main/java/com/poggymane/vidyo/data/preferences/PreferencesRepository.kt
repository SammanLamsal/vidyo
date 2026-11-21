package com.poggymane.vidyo.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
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

    // A stored value that no longer matches FolderLocation's shape is dropped rather than crashing.
    private fun decodeFolderOrNull(json: String): FolderLocation? =
        try {
            Json.decodeFromString<FolderLocation>(json)
        } catch (_: SerializationException) {
            null
        }

    companion object {
        const val DEFAULT_WATCHED_THRESHOLD_PERCENT = 95
        val WATCHED_THRESHOLD_RANGE = 50..100

        private val WATCHED_THRESHOLD_PERCENT_KEY = intPreferencesKey("watched_threshold_percent")
        private val LAST_OPENED_FOLDER_KEY = stringPreferencesKey("last_opened_folder")
    }
}
