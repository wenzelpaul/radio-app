package de.wellenreiter.radio.ui

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import de.wellenreiter.radio.data.RadioBrowserApi
import de.wellenreiter.radio.data.SeedStations
import de.wellenreiter.radio.data.Station
import de.wellenreiter.radio.data.StationCatalog
import de.wellenreiter.radio.data.StationSection
import de.wellenreiter.radio.data.StationSettings
import de.wellenreiter.radio.data.UpdateChecker
import de.wellenreiter.radio.playback.RadioPlaybackService
import de.wellenreiter.radio.playback.toMediaItem
import de.wellenreiter.radio.playback.toStation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private data class SearchTrigger(
    val query: String,
    val countryCode: String?,
    val favoritesOnly: Boolean,
    val retryToken: Int,
)

private data class RemoteSearchState(
    val isLoading: Boolean = false,
    val results: List<Station> = emptyList(),
    val failed: Boolean = false,
)

private data class CatalogUiState(
    val query: String = "",
    val countryFilter: String? = null,
    val favoritesOnly: Boolean = false,
    val sections: List<StationSection> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val hasFavorites: Boolean = false,
    val isSearchingRemote: Boolean = false,
    val remoteSearchFailed: Boolean = false,
)

@OptIn(FlowPreview::class)
class RadioViewModel(application: Application) : AndroidViewModel(application) {

    private val settings = StationSettings(application)
    private val api = RadioBrowserApi()
    private val updateChecker = UpdateChecker()
    private val seeds: List<Station> = SeedStations.load(application)

    private val currentVersion: String = runCatching {
        val info = application.packageManager.getPackageInfo(
            application.packageName,
            PackageManager.PackageInfoFlags.of(0),
        )
        info.versionName.orEmpty()
    }.getOrDefault("")

    private val query = MutableStateFlow("")
    private val countryFilter = MutableStateFlow<String?>(null)
    private val favoritesOnly = MutableStateFlow(false)
    private val searchRetry = MutableStateFlow(0)
    private val remoteState = MutableStateFlow(RemoteSearchState())
    private val playbackState = MutableStateFlow(PlaybackUiState())
    private val updateState = MutableStateFlow(UpdateUiState(currentVersion = currentVersion))

    private val favorites: StateFlow<List<Station>> = settings.favorites
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val recentStations: StateFlow<List<Station>> = settings.recentStations
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val stationLists = combine(favorites, recentStations) { favorites, recent ->
        favorites to recent
    }

    private val catalogState: StateFlow<CatalogUiState> = combine(
        stationLists,
        query,
        countryFilter,
        favoritesOnly,
        remoteState,
    ) { (favorites, recent), query, country, favoritesOnly, remote ->
        CatalogUiState(
            query = query,
            countryFilter = country,
            favoritesOnly = favoritesOnly,
            sections = StationCatalog.buildSections(
                favorites = favorites,
                seeds = seeds,
                remoteResults = remote.results,
                query = query,
                countryCode = country,
                favoritesOnly = favoritesOnly,
                recent = recent,
            ),
            favoriteIds = favorites.mapTo(HashSet()) { it.id },
            hasFavorites = favorites.isNotEmpty(),
            isSearchingRemote = remote.isLoading,
            remoteSearchFailed = remote.failed,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        CatalogUiState(sections = initialSections()),
    )

    val uiState: StateFlow<RadioUiState> = combine(
        catalogState,
        playbackState,
        updateState,
    ) { catalog, playback, update ->
        RadioUiState(
            query = catalog.query,
            countryFilter = catalog.countryFilter,
            favoritesOnly = catalog.favoritesOnly,
            sections = catalog.sections,
            favoriteIds = catalog.favoriteIds,
            hasFavorites = catalog.hasFavorites,
            isSearchingRemote = catalog.isSearchingRemote,
            remoteSearchFailed = catalog.remoteSearchFailed,
            playback = playback,
            update = update,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        RadioUiState(sections = initialSections()),
    )

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var pendingStation: Station? = null
    private var restoreAttempted = false
    private var userStartedPlayback = false
    private var updateCheckRunning = false
    private var manualUpdateCheck = false

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            playbackState.value = readPlaybackState(player)
        }
    }

    private val controllerListener = object : MediaController.Listener {
        override fun onExtrasChanged(controller: MediaController, extras: Bundle) {
            playbackState.value = readPlaybackState(controller)
        }
    }

    init {
        observeSearch()
        connectToPlaybackService()
        autoCheckForUpdates()
    }

    private fun initialSections(): List<StationSection> = StationCatalog.buildSections(
        favorites = emptyList(),
        seeds = seeds,
        remoteResults = emptyList(),
        query = "",
        countryCode = null,
        favoritesOnly = false,
    )

    private fun observeSearch() {
        viewModelScope.launch {
            combine(query, countryFilter, favoritesOnly, searchRetry) { q, country, favoritesOnly, retryToken ->
                SearchTrigger(q.trim(), country, favoritesOnly, retryToken)
            }
                .distinctUntilChanged()
                .debounce { trigger -> if (trigger.query.isEmpty()) 0L else SEARCH_DEBOUNCE_MS }
                .collectLatest { trigger ->
                    if (trigger.query.isEmpty() || trigger.favoritesOnly) {
                        remoteState.value = RemoteSearchState()
                        return@collectLatest
                    }
                    remoteState.value = RemoteSearchState(isLoading = true)
                    remoteState.value = try {
                        RemoteSearchState(results = api.searchStations(trigger.query, trigger.countryCode))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Remote station search failed", e)
                        RemoteSearchState(failed = true)
                    }
                }
        }
    }

    private fun connectToPlaybackService() {
        val app = getApplication<Application>()
        val sessionToken = SessionToken(app, ComponentName(app, RadioPlaybackService::class.java))
        val future = MediaController.Builder(app, sessionToken)
            .setListener(controllerListener)
            .buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val mediaController = future.get()
                    controller = mediaController
                    mediaController.addListener(playerListener)
                    playbackState.value = readPlaybackState(mediaController)
                    pendingStation?.let { station ->
                        pendingStation = null
                        playStation(station)
                    }
                    if (!userStartedPlayback && mediaController.currentMediaItem == null) {
                        restoreLastStation(mediaController)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Could not connect to playback service", e)
                }
            },
            ContextCompat.getMainExecutor(app),
        )
    }

    /** Shows the last played station paused in the player bar if nothing is playing. */
    private fun restoreLastStation(mediaController: MediaController) {
        if (restoreAttempted) return
        restoreAttempted = true
        viewModelScope.launch {
            val lastStation = settings.recentStations.first().firstOrNull() ?: return@launch
            if (userStartedPlayback || mediaController.currentMediaItem != null) return@launch
            mediaController.setMediaItem(lastStation.toMediaItem())
            playbackState.value = readPlaybackState(mediaController)
        }
    }

    private fun readPlaybackState(player: Player): PlaybackUiState {
        val item: MediaItem = player.currentMediaItem ?: return PlaybackUiState(isConnected = true)
        val status = when {
            player.playerError != null -> PlaybackStatus.ERROR
            player.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
            player.playbackState == Player.STATE_READY && player.playWhenReady -> PlaybackStatus.PLAYING
            player.playbackState == Player.STATE_READY -> PlaybackStatus.PAUSED
            player.playbackState == Player.STATE_ENDED -> PlaybackStatus.STOPPED
            player.playWhenReady -> PlaybackStatus.BUFFERING
            else -> PlaybackStatus.PAUSED
        }
        return PlaybackUiState(
            station = item.toStation(),
            status = status,
            isConnected = true,
            nowPlaying = if (status == PlaybackStatus.ERROR) null else readNowPlaying(player),
        )
    }

    private fun readNowPlaying(player: Player): String? {
        val controller = player as? MediaController ?: return null
        return controller.sessionExtras.getString(RadioPlaybackService.EXTRA_NOW_PLAYING)
            ?.takeIf { it.isNotBlank() }
    }

    // --- Updates ---

    /** User-initiated check: shows progress and errors in the update dialog. */
    fun onCheckForUpdates() {
        if (updateCheckRunning) {
            // An automatic check is already in flight: show its result in the dialog.
            manualUpdateCheck = true
            updateState.value = updateState.value.copy(status = UpdateStatus.CHECKING)
            return
        }
        checkForUpdates(manual = true)
    }

    /** Silent check on app start, at most once per [AUTO_UPDATE_CHECK_INTERVAL_MS]. */
    private fun autoCheckForUpdates() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (now - settings.lastUpdateCheck() < AUTO_UPDATE_CHECK_INTERVAL_MS) return@launch
            checkForUpdates(manual = false)
        }
    }

    private fun checkForUpdates(manual: Boolean) {
        if (updateCheckRunning) return
        updateCheckRunning = true
        manualUpdateCheck = manual
        if (manual) {
            updateState.value = updateState.value.copy(status = UpdateStatus.CHECKING)
        }
        viewModelScope.launch {
            try {
                val release = updateChecker.fetchLatestRelease()
                settings.recordUpdateCheck(System.currentTimeMillis())
                val newer = UpdateChecker.isNewer(release.version, currentVersion)
                val showResult = manualUpdateCheck
                when {
                    newer -> updateState.value = UpdateUiState(
                        status = UpdateStatus.AVAILABLE,
                        currentVersion = currentVersion,
                        latestVersion = release.version,
                        releaseUrl = release.releaseUrl,
                    )
                    showResult || updateState.value.status == UpdateStatus.AVAILABLE ->
                        updateState.value = UpdateUiState(
                            status = UpdateStatus.UP_TO_DATE,
                            currentVersion = currentVersion,
                        )
                    // Automatic check without a newer version: stay silent.
                    else -> updateState.value = UpdateUiState(currentVersion = currentVersion)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Update check failed", e)
                if (manualUpdateCheck) {
                    updateState.value = UpdateUiState(
                        status = UpdateStatus.FAILED,
                        currentVersion = currentVersion,
                    )
                }
                // Automatic check failures are ignored; the next start tries again.
            } finally {
                updateCheckRunning = false
                manualUpdateCheck = false
            }
        }
    }

    // --- Search & filters ---

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onCountryFilterChange(countryCode: String?) {
        countryFilter.value = countryCode
    }

    fun onFavoritesOnlyChange(enabled: Boolean) {
        favoritesOnly.value = enabled
    }

    fun onResetFilters() {
        query.value = ""
        countryFilter.value = null
        favoritesOnly.value = false
    }

    fun onRetrySearch() {
        searchRetry.value += 1
    }

    // --- Favorites ---

    fun onToggleFavorite(station: Station) {
        viewModelScope.launch { settings.toggleFavorite(station) }
    }

    // --- Playback ---

    fun onStationClick(station: Station) {
        val mediaController = controller
        if (mediaController == null) {
            pendingStation = station
            return
        }
        val current = mediaController.currentMediaItem
        if (current != null && current.mediaId == station.id) {
            when {
                needsRestart(mediaController) -> playStation(station)
                mediaController.isPlaying -> mediaController.pause()
                else -> mediaController.play()
            }
        } else {
            playStation(station)
        }
    }

    fun onPlayPauseClick() {
        val mediaController = controller ?: return
        val item = mediaController.currentMediaItem ?: return
        when {
            needsRestart(mediaController) -> restart(mediaController, item)
            mediaController.isPlaying -> mediaController.pause()
            else -> mediaController.play()
        }
    }

    fun onRetryClick() {
        val mediaController = controller ?: return
        val item = mediaController.currentMediaItem ?: return
        restart(mediaController, item)
    }

    fun onStopClick() {
        val mediaController = controller ?: return
        mediaController.stop()
        mediaController.clearMediaItems()
        playbackState.value = PlaybackUiState(isConnected = true)
    }

    private fun needsRestart(player: Player): Boolean =
        player.playerError != null ||
            player.playbackState == Player.STATE_IDLE ||
            player.playbackState == Player.STATE_ENDED

    private fun restart(mediaController: MediaController, item: MediaItem) {
        mediaController.setMediaItem(item)
        mediaController.prepare()
        mediaController.play()
    }

    private fun playStation(station: Station) {
        val mediaController = controller
        if (mediaController == null) {
            pendingStation = station
            return
        }
        userStartedPlayback = true
        viewModelScope.launch { settings.recordPlayed(station) }
        mediaController.setMediaItem(station.toMediaItem())
        mediaController.prepare()
        mediaController.play()
    }

    override fun onCleared() {
        controller?.removeListener(playerListener)
        controller = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        super.onCleared()
    }

    companion object {
        private const val TAG = "RadioViewModel"
        private const val SEARCH_DEBOUNCE_MS = 350L
        private const val AUTO_UPDATE_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
    }
}
