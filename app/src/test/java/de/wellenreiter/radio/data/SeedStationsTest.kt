package de.wellenreiter.radio.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SeedStationsTest {

    @Test
    fun bundledCatalog_containsGermanAndFrenchStationsWithHttpsStreams() {
        val file = File("src/main/assets/stations.json")
        assertTrue("stations.json missing at ${file.absolutePath}", file.exists())

        val stations = SeedStations.parse(file.readText())

        assertTrue("expected at least 20 stations", stations.size >= 20)
        assertTrue(stations.all { it.streamUrl.startsWith("https://") })
        assertTrue(stations.all { it.isSeed })
        assertEquals(stations.size, stations.map { it.id }.distinct().size)
        assertEquals(stations.size, stations.map { it.streamUrl }.distinct().size)
        assertTrue(stations.any { it.countryCode == "DE" })
        assertTrue(stations.any { it.countryCode == "FR" })
    }

    @Test
    fun parse_returnsEmptyListForBrokenJson() {
        assertTrue(SeedStations.parse("not json").isEmpty())
    }
}
