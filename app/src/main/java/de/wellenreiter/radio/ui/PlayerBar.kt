package de.wellenreiter.radio.ui

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.wellenreiter.radio.R

@Composable
fun PlayerBar(
    playback: PlaybackUiState,
    onPlayPauseClick: () -> Unit,
    onStopClick: () -> Unit,
    onRetryClick: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val station = playback.station ?: return
    val statusText = playbackStatusText(playback.status)
    val showPause = playback.status == PlaybackStatus.PLAYING || playback.status == PlaybackStatus.BUFFERING
    val nowPlaying = playback.nowPlaying
    val secondaryText = if (playback.status == PlaybackStatus.PLAYING && !nowPlaying.isNullOrBlank()) {
        nowPlaying
    } else {
        statusText
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
    ) {
        Column {
            if (playback.status == PlaybackStatus.BUFFERING) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            onClickLabel = stringResource(R.string.now_playing_open),
                            onClick = onOpenNowPlaying,
                        )
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StationLogo(station = station, size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = station.name.ifBlank { stringResource(R.string.station_unknown) },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(
                                iterations = Int.MAX_VALUE,
                                velocity = 24.dp,
                            ),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (playback.status == PlaybackStatus.BUFFERING) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 1.5.dp,
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = secondaryText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (playback.status == PlaybackStatus.ERROR) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                modifier = Modifier.basicMarquee(
                                    iterations = Int.MAX_VALUE,
                                    velocity = 24.dp,
                                ),
                            )
                        }
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_expand_less),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(20.dp),
                    )
                }
                if (playback.status == PlaybackStatus.ERROR) {
                    IconButton(onClick = onRetryClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_refresh),
                            contentDescription = stringResource(R.string.retry),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else {
                    IconButton(onClick = onPlayPauseClick) {
                        Icon(
                            painter = painterResource(
                                if (showPause) R.drawable.ic_pause else R.drawable.ic_play_arrow,
                            ),
                            contentDescription = stringResource(if (showPause) R.string.pause else R.string.play),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                IconButton(onClick = onStopClick) {
                    Icon(
                        painter = painterResource(R.drawable.ic_stop),
                        contentDescription = stringResource(R.string.stop),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun playbackStatusText(status: PlaybackStatus): String = when (status) {
    PlaybackStatus.PLAYING -> stringResource(R.string.status_playing)
    PlaybackStatus.BUFFERING -> stringResource(R.string.status_buffering)
    PlaybackStatus.PAUSED -> stringResource(R.string.status_paused)
    PlaybackStatus.STOPPED -> stringResource(R.string.status_stopped)
    PlaybackStatus.ERROR -> stringResource(R.string.status_error)
}
