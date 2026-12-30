package de.wellenreiter.radio.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "wellenreiter_settings")

/** Persists favorite and recently played stations as JSON in a Preferences DataStore. */
class StationSettings(private val context: Context) {
    private val favoritesKey = stringPreferencesKey("favorites_json")
    private val recentKey = stringPreferencesKey("recent_stations_json")
    private val updateCheckKey = longPreferencesKey("last_update_check_ms")

    val favorites: Flow<List<Station>> =
        context.dataStore.data.map { preferences ->
            FavoritesCodec.decode(preferences[favoritesKey])
        }

    val recentStations: Flow<List<Station>> =
        context.dataStore.data.map { preferences ->
            FavoritesCodec.decode(preferences[recentKey]).take(RecentStations.MAX_ENTRIES)
        }

    suspend fun toggleFavorite(station: Station) {
        context.dataStore.edit { preferences ->
            val current = FavoritesCodec.decode(preferences[favoritesKey])
            val updated = if (current.any { it.id == station.id }) {
                current.filterNot { it.id == station.id }
            } else {
                current + station
            }
            preferences[favoritesKey] = FavoritesCodec.encode(updated)
        }
    }

    suspend fun recordPlayed(station: Station) {
        context.dataStore.edit { preferences ->
            val current = FavoritesCodec.decode(preferences[recentKey])
            preferences[recentKey] = FavoritesCodec.encode(RecentStations.add(current, station))
        }
    }

    /** Timestamp (epoch millis) of the last successful update check, or 0 if never checked. */
    suspend fun lastUpdateCheck(): Long =
        context.dataStore.data.first()[updateCheckKey] ?: 0L

    suspend fun recordUpdateCheck(timestamp: Long) {
        context.dataStore.edit { preferences ->
            preferences[updateCheckKey] = timestamp
        }
    }
}
