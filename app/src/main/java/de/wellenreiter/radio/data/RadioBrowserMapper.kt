package de.wellenreiter.radio.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

/** Subset of the station object returned by the radio-browser.info API. */
@Serializable
data class RadioBrowserStationDto(
    val stationuuid: String = "",
    val name: String = "",
    val url: String = "",
    @SerialName("url_resolved") val urlResolved: String = "",
    val favicon: String = "",
    val countrycode: String = "",
    val tags: String = "",
    val codec: String = "",
    val bitrate: Int = 0,
    val lastcheckok: Int = 1,
)

/** Maps radio-browser.info JSON responses to [Station] objects. */
object RadioBrowserMapper {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun parseStations(raw: String): List<RadioBrowserStationDto> =
        runCatching { json.decodeFromString<List<RadioBrowserStationDto>>(raw) }
            .getOrDefault(emptyList())

    fun toStations(dtos: List<RadioBrowserStationDto>): List<Station> =
        dtos.mapNotNull(::toStation)

    fun toStation(dto: RadioBrowserStationDto): Station? {
        if (dto.lastcheckok == 0) return null
        val name = dto.name.trim()
        if (name.isEmpty()) return null
        val streamUrl = dto.urlResolved.trim().ifEmpty { dto.url.trim() }
        if (!isHttpUrl(streamUrl)) return null
        return Station(
            id = dto.stationuuid.trim().ifEmpty { "remote-${streamUrl.hashCode()}" },
            name = name,
            streamUrl = streamUrl,
            faviconUrl = dto.favicon.trim().takeIf(::isHttpUrl),
            countryCode = dto.countrycode.trim().uppercase(),
            tags = dto.tags.split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct(),
            codec = dto.codec.trim(),
            bitrate = dto.bitrate.coerceAtLeast(0),
            isSeed = false,
        )
    }

    private fun isHttpUrl(url: String): Boolean =
        url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)
}
