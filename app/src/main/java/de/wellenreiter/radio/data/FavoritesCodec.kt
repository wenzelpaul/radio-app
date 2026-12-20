package de.wellenreiter.radio.data

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** JSON (de)serialization of the favorite stations stored in DataStore. */
object FavoritesCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(stations: List<Station>): String = json.encodeToString(stations)

    fun decode(raw: String?): List<Station> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<Station>>(raw) }.getOrDefault(emptyList())
    }
}
