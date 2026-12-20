package de.wellenreiter.radio.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import de.wellenreiter.radio.data.Station

/** Converts a [Station] into a Media3 [MediaItem] carrying the metadata shown in the media controls. */
fun Station.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(streamUrl)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(name)
            .setArtist(primaryTag ?: countryCode)
            .setArtworkUri(faviconUrl?.takeIf { it.isNotBlank() }?.let(Uri::parse))
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .build(),
    )
    .build()

/** Reconstructs a [Station] from the currently playing [MediaItem]. */
fun MediaItem.toStation(): Station {
    val metadata = mediaMetadata
    val uri = localConfiguration?.uri?.toString().orEmpty()
    return Station(
        id = mediaId,
        name = metadata.title?.toString()?.takeIf { it.isNotBlank() } ?: uri,
        streamUrl = uri,
        faviconUrl = metadata.artworkUri?.toString(),
        tags = listOfNotNull(metadata.artist?.toString()?.takeIf { it.isNotBlank() }),
    )
}
