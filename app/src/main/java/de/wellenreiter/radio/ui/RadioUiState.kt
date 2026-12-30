package de.wellenreiter.radio.ui

import de.wellenreiter.radio.data.Station
import de.wellenreiter.radio.data.StationSection

enum class PlaybackStatus { PLAYING, BUFFERING, PAUSED, STOPPED, ERROR }

data class PlaybackUiState(
    val station: Station? = null,
    val status: PlaybackStatus = PlaybackStatus.STOPPED,
    val isConnected: Boolean = false,
    val nowPlaying: String? = null,
)

enum class UpdateStatus { IDLE, CHECKING, UP_TO_DATE, AVAILABLE, FAILED }

data class UpdateUiState(
    val status: UpdateStatus = UpdateStatus.IDLE,
    val currentVersion: String = "",
    val latestVersion: String? = null,
    val releaseUrl: String? = null,
)

data class RadioUiState(
    val query: String = "",
    val countryFilter: String? = null,
    val favoritesOnly: Boolean = false,
    val sections: List<StationSection> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val hasFavorites: Boolean = false,
    val isSearchingRemote: Boolean = false,
    val remoteSearchFailed: Boolean = false,
    val playback: PlaybackUiState = PlaybackUiState(),
    val update: UpdateUiState = UpdateUiState(),
)
