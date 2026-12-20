package de.wellenreiter.radio.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioBrowserMapperTest {

    private val sampleJson = """
        [
          {
            "stationuuid": "uuid-1",
            "name": "  France Inter  ",
            "url": "http://fallback.example/inter",
            "url_resolved": "https://icecast.radiofrance.fr/franceinter-midfi.mp3",
            "favicon": "https://example.com/favicon.png",
            "countrycode": "fr",
            "tags": "news, talk, , news",
            "codec": "MP3",
            "bitrate": 128,
            "lastcheckok": 1,
            "unknown_field": "ignored"
          },
          {
            "stationuuid": "uuid-2",
            "name": "Broken Station",
            "url_resolved": "https://example.com/broken",
            "countrycode": "DE",
            "lastcheckok": 0
          },
          {
            "stationuuid": "",
            "name": "No UUID",
            "url": "http://example.com/stream",
            "url_resolved": "",
            "favicon": "not a url",
            "countrycode": "DE",
            "tags": "",
            "bitrate": -5,
            "lastcheckok": 1
          },
          {
            "stationuuid": "uuid-4",
            "name": "   ",
            "url_resolved": "https://example.com/empty-name"
          },
          {
            "stationuuid": "uuid-5",
            "name": "Bad URL",
            "url_resolved": "ftp://example.com/stream"
          }
        ]
    """.trimIndent()

    @Test
    fun parseAndMap_filtersInvalidStationsAndNormalizesFields() {
        val stations = RadioBrowserMapper.toStations(RadioBrowserMapper.parseStations(sampleJson))

        assertEquals(
            listOf("uuid-1", "remote-${"http://example.com/stream".hashCode()}"),
            stations.map { it.id },
        )

        val first = stations[0]
        assertEquals("France Inter", first.name)
        assertEquals("https://icecast.radiofrance.fr/franceinter-midfi.mp3", first.streamUrl)
        assertEquals("https://example.com/favicon.png", first.faviconUrl)
        assertEquals("FR", first.countryCode)
        assertEquals(listOf("news", "talk"), first.tags)
        assertEquals("MP3", first.codec)
        assertEquals(128, first.bitrate)

        val second = stations[1]
        assertEquals("No UUID", second.name)
        assertEquals("http://example.com/stream", second.streamUrl)
        assertNull(second.faviconUrl)
        assertEquals(0, second.bitrate)
        assertTrue(second.tags.isEmpty())
    }

    @Test
    fun parseStations_returnsEmptyListForInvalidJson() {
        assertTrue(RadioBrowserMapper.parseStations("<html>error</html>").isEmpty())
        assertTrue(RadioBrowserMapper.parseStations("").isEmpty())
    }
}
