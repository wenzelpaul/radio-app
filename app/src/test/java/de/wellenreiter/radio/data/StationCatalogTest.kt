package de.wellenreiter.radio.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StationCatalogTest {

    private fun station(
        id: String,
        name: String,
        url: String = "https://example.com/$id",
        country: String = "DE",
        tags: List<String> = emptyList(),
    ) = Station(id = id, name = name, streamUrl = url, countryCode = country, tags = tags)

    private val dlf = station("dlf", "Deutschlandfunk", tags = listOf("Nachrichten", "News"))
    private val dlfNova = station("nova", "Deutschlandfunk Nova", tags = listOf("Kultur"))
    private val fip = station("fip", "FIP", country = "FR", tags = listOf("Musique", "Jazz"))

    @Test
    fun matchesQuery_matchesNameTagsAndCountryIgnoringCase() {
        assertTrue(StationCatalog.matchesQuery(dlf, "deutschland"))
        assertTrue(StationCatalog.matchesQuery(dlf, "NACHRICHTEN"))
        assertTrue(StationCatalog.matchesQuery(fip, "jazz"))
        assertTrue(StationCatalog.matchesQuery(fip, "fr"))
        assertFalse(StationCatalog.matchesQuery(dlf, "frankreich"))
        assertTrue(StationCatalog.matchesQuery(dlf, "   "))
    }

    @Test
    fun matchesQuery_requiresAllTokens() {
        assertTrue(StationCatalog.matchesQuery(dlfNova, "deutschlandfunk nova"))
        assertTrue(StationCatalog.matchesQuery(dlfNova, "nova kultur"))
        assertFalse(StationCatalog.matchesQuery(dlfNova, "nova jazz"))
    }

    @Test
    fun matchesCountry_filtersByCountryCode() {
        assertTrue(StationCatalog.matchesCountry(fip, "FR"))
        assertTrue(StationCatalog.matchesCountry(fip, "fr"))
        assertTrue(StationCatalog.matchesCountry(dlf, null))
        assertFalse(StationCatalog.matchesCountry(dlf, "FR"))
    }

    @Test
    fun dedupe_removesStationsWithSameNormalizedNameOrUrl() {
        val a = station("a", "Radio X", url = "https://www.radio-x.de/stream/")
        val sameUrl = station("b", "Anderer Name", url = "http://radio-x.de/stream")
        val sameName = station("c", "radio x!", url = "https://other.example/stream")
        val unique = station("d", "Radio Y", url = "https://radio-y.de/stream")

        val result = StationCatalog.dedupe(listOf(a, sameUrl, sameName, unique))

        assertEquals(listOf("a", "d"), result.map { it.id })
    }

    @Test
    fun buildSections_putsFavoritesFirstAndExcludesThemFromSeeds() {
        val sections = StationCatalog.buildSections(
            favorites = listOf(dlf),
            seeds = listOf(dlf, dlfNova, fip),
            remoteResults = emptyList(),
            query = "",
            countryCode = null,
            favoritesOnly = false,
        )

        assertEquals(
            listOf(StationSectionTitle.FAVORITES, StationSectionTitle.STATIONS),
            sections.map { it.title },
        )
        assertEquals(listOf("dlf"), sections[0].stations.map { it.id })
        assertEquals(listOf("nova", "fip"), sections[1].stations.map { it.id })
    }

    @Test
    fun buildSections_addsRemoteResultsWhileSearchingWithoutDuplicates() {
        val remoteDuplicate = station("remote-dup", "Deutschlandfunk", url = "https://mirror.example/dlf")
        val remoteNew = station(
            id = "remote-new",
            name = "Deutschlandfunk Archiv",
            url = "https://remote.example/archiv",
            tags = listOf("Kultur"),
        )

        val sections = StationCatalog.buildSections(
            favorites = listOf(dlf),
            seeds = listOf(dlf, dlfNova, fip),
            remoteResults = listOf(remoteDuplicate, remoteNew),
            query = "deutschlandfunk",
            countryCode = null,
            favoritesOnly = false,
        )

        assertEquals(
            listOf(
                StationSectionTitle.FAVORITES,
                StationSectionTitle.STATIONS,
                StationSectionTitle.MORE_RESULTS,
            ),
            sections.map { it.title },
        )
        assertEquals(listOf("dlf"), sections[0].stations.map { it.id })
        assertEquals(listOf("nova"), sections[1].stations.map { it.id })
        assertEquals(listOf("remote-new"), sections[2].stations.map { it.id })
    }

    @Test
    fun buildSections_withFavoritesOnly_showsOnlyMatchingFavorites() {
        val sections = StationCatalog.buildSections(
            favorites = listOf(dlf, fip),
            seeds = listOf(dlf, dlfNova, fip),
            remoteResults = listOf(station("remote", "Deutschlandfunk Live", country = "DE")),
            query = "deutschlandfunk",
            countryCode = null,
            favoritesOnly = true,
        )

        assertEquals(listOf(StationSectionTitle.FAVORITES), sections.map { it.title })
        assertEquals(listOf("dlf"), sections[0].stations.map { it.id })
    }

    @Test
    fun buildSections_filtersByCountry() {
        val sections = StationCatalog.buildSections(
            favorites = emptyList(),
            seeds = listOf(dlf, dlfNova, fip),
            remoteResults = emptyList(),
            query = "",
            countryCode = "FR",
            favoritesOnly = false,
        )

        assertEquals(listOf(StationSectionTitle.STATIONS), sections.map { it.title })
        assertEquals(listOf("fip"), sections[0].stations.map { it.id })
    }

    @Test
    fun buildSections_putsRecentAfterFavoritesAndExcludesDuplicates() {
        val extra = station("extra", "Radio Extra")
        val sections = StationCatalog.buildSections(
            favorites = listOf(dlf),
            seeds = listOf(dlf, dlfNova, fip, extra),
            remoteResults = emptyList(),
            query = "",
            countryCode = null,
            favoritesOnly = false,
            recent = listOf(fip, dlf, dlfNova),
        )

        assertEquals(
            listOf(
                StationSectionTitle.FAVORITES,
                StationSectionTitle.RECENT,
                StationSectionTitle.STATIONS,
            ),
            sections.map { it.title },
        )
        assertEquals(listOf("dlf"), sections[0].stations.map { it.id })
        assertEquals(listOf("fip", "nova"), sections[1].stations.map { it.id })
        assertEquals(listOf("extra"), sections[2].stations.map { it.id })
    }

    @Test
    fun buildSections_findsMatchingRecentStationsAndHidesRemoteDuplicates() {
        val remoteDuplicate = station("remote-dup", "FIP", url = "https://mirror.example/fip")
        val remoteNew = station(
            id = "remote-new",
            name = "FIP Autre",
            url = "https://remote.example/fip-autre",
            country = "FR",
        )
        val sections = StationCatalog.buildSections(
            favorites = emptyList(),
            seeds = listOf(dlf, dlfNova, fip),
            remoteResults = listOf(remoteDuplicate, remoteNew),
            query = "fip",
            countryCode = null,
            favoritesOnly = false,
            recent = listOf(fip),
        )

        assertEquals(
            listOf(StationSectionTitle.RECENT, StationSectionTitle.MORE_RESULTS),
            sections.map { it.title },
        )
        assertEquals(listOf("fip"), sections[0].stations.map { it.id })
        assertEquals(listOf("remote-new"), sections[1].stations.map { it.id })
    }

    @Test
    fun buildSections_filtersRecentByCountry() {
        val sections = StationCatalog.buildSections(
            favorites = emptyList(),
            seeds = listOf(dlf, dlfNova, fip),
            remoteResults = emptyList(),
            query = "",
            countryCode = "DE",
            favoritesOnly = false,
            recent = listOf(fip, dlfNova),
        )

        assertEquals(
            listOf(StationSectionTitle.RECENT, StationSectionTitle.STATIONS),
            sections.map { it.title },
        )
        assertEquals(listOf("nova"), sections[0].stations.map { it.id })
        assertEquals(listOf("dlf"), sections[1].stations.map { it.id })
    }
}
