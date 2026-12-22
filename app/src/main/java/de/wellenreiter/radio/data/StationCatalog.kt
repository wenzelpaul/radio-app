package de.wellenreiter.radio.data

enum class StationSectionTitle { FAVORITES, RECENT, STATIONS, MORE_RESULTS }

data class StationSection(
    val title: StationSectionTitle,
    val stations: List<Station>,
)

/**
 * Pure search, filter and de-duplication logic. Kept free of Android
 * dependencies so it can be covered by plain JVM unit tests.
 */
object StationCatalog {
    private val whitespace = Regex("\\s+")

    fun matchesQuery(station: Station, query: String): Boolean {
        val tokens = query.trim().lowercase().split(whitespace).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        val haystack = buildString {
            append(station.name.lowercase())
            append(' ')
            station.tags.forEach { tag ->
                append(tag.lowercase())
                append(' ')
            }
            append(station.countryCode.lowercase())
        }
        return tokens.all { haystack.contains(it) }
    }

    fun matchesCountry(station: Station, countryCode: String?): Boolean =
        countryCode == null || station.countryCode.equals(countryCode, ignoreCase = true)

    /** Removes stations that share a normalized stream URL or a normalized name. */
    fun dedupe(stations: List<Station>): List<Station> {
        val seenUrls = HashSet<String>()
        val seenNames = HashSet<String>()
        val result = ArrayList<Station>(stations.size)
        for (station in stations) {
            val urlKey = normalizeUrl(station.streamUrl)
            val nameKey = normalizeName(station.name)
            if (urlKey in seenUrls || nameKey in seenNames) continue
            seenUrls += urlKey
            seenNames += nameKey
            result += station
        }
        return result
    }

    /** Drops candidates that duplicate any of the [existing] stations. */
    fun excludeDuplicates(candidates: List<Station>, existing: List<Station>): List<Station> {
        val existingUrls = existing.mapTo(HashSet()) { normalizeUrl(it.streamUrl) }
        val existingNames = existing.mapTo(HashSet()) { normalizeName(it.name) }
        return candidates.filter { station ->
            normalizeUrl(station.streamUrl) !in existingUrls && normalizeName(station.name) !in existingNames
        }
    }

    /**
     * Builds the sections shown on the home screen:
     * - favorites that match the query/country
     * - recently played stations (excluding favorites) that match the query/country
     * - bundled seed stations that match the query/country, excluding favorites and recent
     * - remote radio-browser results (only while searching) without duplicates
     */
    fun buildSections(
        favorites: List<Station>,
        seeds: List<Station>,
        remoteResults: List<Station>,
        query: String,
        countryCode: String?,
        favoritesOnly: Boolean,
        recent: List<Station> = emptyList(),
    ): List<StationSection> {
        val favoriteMatches = dedupe(
            favorites.filter { matchesQuery(it, query) && matchesCountry(it, countryCode) },
        )
        if (favoritesOnly) {
            return listOfNotNull(
                favoriteMatches.takeIf { it.isNotEmpty() }
                    ?.let { StationSection(StationSectionTitle.FAVORITES, it) },
            )
        }

        val recentMatches = excludeDuplicates(
            dedupe(recent.filter { matchesQuery(it, query) && matchesCountry(it, countryCode) }),
            favoriteMatches,
        )
        val seedMatches = excludeDuplicates(
            dedupe(seeds.filter { matchesQuery(it, query) && matchesCountry(it, countryCode) }),
            favoriteMatches + recentMatches,
        )

        val sections = ArrayList<StationSection>(4)
        if (favoriteMatches.isNotEmpty()) {
            sections += StationSection(StationSectionTitle.FAVORITES, favoriteMatches)
        }
        if (recentMatches.isNotEmpty()) {
            sections += StationSection(StationSectionTitle.RECENT, recentMatches)
        }
        if (seedMatches.isNotEmpty()) {
            sections += StationSection(StationSectionTitle.STATIONS, seedMatches)
        }
        if (query.isNotBlank()) {
            val more = excludeDuplicates(dedupe(remoteResults), favoriteMatches + recentMatches + seedMatches)
                .filter { matchesCountry(it, countryCode) }
            if (more.isNotEmpty()) {
                sections += StationSection(StationSectionTitle.MORE_RESULTS, more)
            }
        }
        return sections
    }

    private fun normalizeUrl(url: String): String =
        url.trim().lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .trimEnd('/')

    private fun normalizeName(name: String): String =
        name.lowercase().filter { it.isLetterOrDigit() }
}
