package de.wellenreiter.radio.data

import kotlinx.serialization.Serializable

/**
 * A single radio station. Used both for the bundled seed list and for stations
 * discovered through radio-browser.info, and persisted as JSON for favorites.
 */
@Serializable
data class Station(
    val id: String,
    val name: String,
    val streamUrl: String,
    val faviconUrl: String? = null,
    val countryCode: String = "",
    val tags: List<String> = emptyList(),
    val codec: String = "",
    val bitrate: Int = 0,
    val isSeed: Boolean = false,
) {
    val isHttps: Boolean
        get() = streamUrl.startsWith("https://", ignoreCase = true)

    /** First tag, used as a short genre label in the UI. */
    val primaryTag: String?
        get() = tags.firstOrNull()
}
