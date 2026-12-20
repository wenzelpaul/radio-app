package de.wellenreiter.radio.data

import android.content.Context
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

/**
 * Loads the curated list of public German and French radio streams that ships
 * with the app (assets/stations.json). Works offline.
 */
object SeedStations {
    private const val ASSET_NAME = "stations.json"
    private val json = Json { ignoreUnknownKeys = true }

    fun load(context: Context): List<Station> =
        runCatching {
            context.assets.open(ASSET_NAME).bufferedReader().use { reader ->
                parse(reader.readText())
            }
        }.getOrDefault(emptyList())

    fun parse(raw: String): List<Station> =
        runCatching { json.decodeFromString<List<Station>>(raw) }.getOrDefault(emptyList())
}
