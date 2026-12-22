package de.wellenreiter.radio.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentStationsTest {

    private fun station(id: String) = Station(
        id = id,
        name = "Station $id",
        streamUrl = "https://example.com/$id",
    )

    @Test
    fun add_putsNewestFirstAndMovesExistingStationToFront() {
        val a = station("a")
        val b = station("b")
        val c = station("c")

        val first = RecentStations.add(listOf(a, b), c)
        assertEquals(listOf("c", "a", "b"), first.map { it.id })

        val moved = RecentStations.add(first, b)
        assertEquals(listOf("b", "c", "a"), moved.map { it.id })
        assertEquals(3, moved.size)
    }

    @Test
    fun add_keepsAtMostMaxEntries() {
        val existing = (1..RecentStations.MAX_ENTRIES).map { station("s$it") }

        val result = RecentStations.add(existing, station("new"))

        assertEquals(RecentStations.MAX_ENTRIES, result.size)
        assertEquals("new", result.first().id)
        assertEquals("s${RecentStations.MAX_ENTRIES - 1}", result.last().id)
    }
}
