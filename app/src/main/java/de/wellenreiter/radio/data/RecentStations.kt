package de.wellenreiter.radio.data

/** Pure ordering/capping logic for the recently played stations list. */
object RecentStations {
    const val MAX_ENTRIES = 10

    /** Moves [station] to the front and keeps at most [MAX_ENTRIES] entries. */
    fun add(stations: List<Station>, station: Station): List<Station> =
        (listOf(station) + stations.filterNot { it.id == station.id }).take(MAX_ENTRIES)
}
