package de.wellenreiter.radio.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoritesCodecTest {

    @Test
    fun encodeDecode_roundTripsStations() {
        val stations = listOf(
            Station(
                id = "seed-dlf",
                name = "Deutschlandfunk",
                streamUrl = "https://example.com/dlf",
                countryCode = "DE",
                tags = listOf("Nachrichten", "News"),
                codec = "MP3",
                bitrate = 128,
                isSeed = true,
            ),
            Station(
                id = "uuid-1",
                name = "France Inter",
                streamUrl = "http://example.com/inter",
                faviconUrl = "https://example.com/icon.png",
                countryCode = "FR",
                tags = listOf("Actualités"),
            ),
        )

        val decoded = FavoritesCodec.decode(FavoritesCodec.encode(stations))

        assertEquals(stations, decoded)
    }

    @Test
    fun decode_returnsEmptyListForMissingOrBrokenInput() {
        assertTrue(FavoritesCodec.decode(null).isEmpty())
        assertTrue(FavoritesCodec.decode("").isEmpty())
        assertTrue(FavoritesCodec.decode("not json").isEmpty())
        assertTrue(FavoritesCodec.decode("{\"unexpected\":true}").isEmpty())
    }
}
