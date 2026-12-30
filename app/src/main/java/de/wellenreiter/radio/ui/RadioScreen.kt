package de.wellenreiter.radio.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.wellenreiter.radio.R
import de.wellenreiter.radio.data.StationSectionTitle

@Composable
fun RadioScreen(viewModel: RadioViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var showUpdateDialog by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val station = state.playback.station

    LaunchedEffect(station) {
        if (station == null) showNowPlaying = false
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            RadioTopBar(
                onCheckForUpdates = {
                    showUpdateDialog = true
                    viewModel.onCheckForUpdates()
                },
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = state.playback.station != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                PlayerBar(
                    playback = state.playback,
                    onPlayPauseClick = viewModel::onPlayPauseClick,
                    onStopClick = viewModel::onStopClick,
                    onRetryClick = viewModel::onRetryClick,
                    onOpenNowPlaying = { showNowPlaying = true },
                    modifier = Modifier.navigationBarsPadding(),
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.update.status == UpdateStatus.AVAILABLE) {
                item(key = "update-banner") {
                    UpdateBanner(
                        version = state.update.latestVersion.orEmpty(),
                        onOpenRelease = {
                            state.update.releaseUrl?.let { url ->
                                runCatching { uriHandler.openUri(url) }
                            }
                        },
                    )
                }
            }
            item(key = "search") {
                SearchField(query = state.query, onQueryChange = viewModel::onQueryChange)
            }
            item(key = "filters") {
                FilterRow(
                    countryFilter = state.countryFilter,
                    favoritesOnly = state.favoritesOnly,
                    onCountryFilterChange = viewModel::onCountryFilterChange,
                    onFavoritesOnlyChange = viewModel::onFavoritesOnlyChange,
                )
            }
            if (state.remoteSearchFailed) {
                item(key = "search-error") {
                    SearchErrorBanner(onRetry = viewModel::onRetrySearch)
                }
            }
            if (state.isSearchingRemote) {
                item(key = "search-loading") {
                    SearchLoadingRow()
                }
            }

            state.sections.forEach { section ->
                item(key = "header-${section.title}") {
                    SectionHeader(title = section.title)
                }
                items(
                    items = section.stations,
                    key = { station -> "${section.title}-${station.id}" },
                ) { station ->
                    val isCurrent = state.playback.station?.id == station.id
                    StationRow(
                        station = station,
                        isFavorite = station.id in state.favoriteIds,
                        isCurrent = isCurrent,
                        isPlaying = isCurrent && state.playback.status == PlaybackStatus.PLAYING,
                        onClick = { viewModel.onStationClick(station) },
                        onToggleFavorite = { viewModel.onToggleFavorite(station) },
                    )
                }
            }

            if (state.sections.isEmpty() && !state.isSearchingRemote) {
                item(key = "empty") {
                    EmptyState(
                        favoritesOnly = state.favoritesOnly,
                        hasFavorites = state.hasFavorites,
                        onResetFilters = viewModel::onResetFilters,
                    )
                }
            }
        }
    }

    if (showUpdateDialog) {
        UpdateDialog(
            update = state.update,
            onDismiss = { showUpdateDialog = false },
            onRetry = viewModel::onCheckForUpdates,
            onOpenRelease = { url -> runCatching { uriHandler.openUri(url) } },
        )
    }

    if (showNowPlaying && station != null) {
        NowPlayingSheet(
            playback = state.playback,
            isFavorite = station.id in state.favoriteIds,
            onDismiss = { showNowPlaying = false },
            onPlayPauseClick = viewModel::onPlayPauseClick,
            onStopClick = {
                showNowPlaying = false
                viewModel.onStopClick()
            },
            onRetryClick = viewModel::onRetryClick,
            onToggleFavorite = { viewModel.onToggleFavorite(station) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RadioTopBar(onCheckForUpdates: () -> Unit) {
    var menuExpanded by remember { mutableStateOf(false) }
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_graphic_eq),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        },
        actions = {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vert),
                    contentDescription = stringResource(R.string.more_options),
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.update_menu)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_refresh),
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onCheckForUpdates()
                    },
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
        ),
    )
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        placeholder = { Text(stringResource(R.string.search_placeholder)) },
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.search_clear),
                    )
                }
            }
        },
    )
}

@Composable
private fun FilterRow(
    countryFilter: String?,
    favoritesOnly: Boolean,
    onCountryFilterChange: (String?) -> Unit,
    onFavoritesOnlyChange: (Boolean) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
    ) {
        item(key = "favorites") {
            FilterChip(
                selected = favoritesOnly,
                onClick = { onFavoritesOnlyChange(!favoritesOnly) },
                label = { Text(stringResource(R.string.filter_favorites)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(
                            if (favoritesOnly) R.drawable.ic_star else R.drawable.ic_star_border,
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
            )
        }
        item(key = "all") {
            CountryChip(
                label = stringResource(R.string.filter_all),
                selected = countryFilter == null,
                onClick = { onCountryFilterChange(null) },
            )
        }
        item(key = "de") {
            CountryChip(
                label = stringResource(R.string.filter_germany),
                selected = countryFilter == "DE",
                onClick = { onCountryFilterChange("DE") },
            )
        }
        item(key = "fr") {
            CountryChip(
                label = stringResource(R.string.filter_france),
                selected = countryFilter == "FR",
                onClick = { onCountryFilterChange("FR") },
            )
        }
    }
}

@Composable
private fun CountryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
    )
}

@Composable
private fun SearchLoadingRow() {
    Row(
        modifier = Modifier.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.search_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SearchErrorBanner(onRetry: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_error),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.search_error),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry) {
                Text(
                    text = stringResource(R.string.retry),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: StationSectionTitle) {
    val text = when (title) {
        StationSectionTitle.FAVORITES -> stringResource(R.string.section_favorites)
        StationSectionTitle.RECENT -> stringResource(R.string.section_recent)
        StationSectionTitle.STATIONS -> stringResource(R.string.section_stations)
        StationSectionTitle.MORE_RESULTS -> stringResource(R.string.section_more_results)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
    )
}

@Composable
private fun EmptyState(
    favoritesOnly: Boolean,
    hasFavorites: Boolean,
    onResetFilters: () -> Unit,
) {
    val showNoFavorites = favoritesOnly && !hasFavorites
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(
                if (showNoFavorites) R.drawable.ic_star_border else R.drawable.ic_radio,
            ),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(
                if (showNoFavorites) R.string.empty_no_favorites_title else R.string.empty_no_results_title,
            ),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(
                if (showNoFavorites) R.string.empty_no_favorites_body else R.string.empty_no_results_body,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (!showNoFavorites) {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = onResetFilters) {
                Text(stringResource(R.string.reset_filters))
            }
        }
    }
}
