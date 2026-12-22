package de.wellenreiter.radio.playback

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import de.wellenreiter.radio.data.Station

private const val EXTRA_COUNTRY_CODE = "countryCode"
private const val EXTRA_TAGS = "tags"
private const val EXTRA_CODEC = "codec"
private const val EXTRA_BITRATE = "bitrate"
private const val EXTRA_IS_SEED = "isSeed"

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
            .setExtras(
                Bundle().apply {
                    putString(EXTRA_COUNTRY_CODE, countryCode)
                    putStringArrayList(EXTRA_TAGS, ArrayList(tags))
                    putString(EXTRA_CODEC, codec)
                    putInt(EXTRA_BITRATE, bitrate)
                    putBoolean(EXTRA_IS_SEED, isSeed)
                },
            )
            .build(),
    )
    .build()

/** Reconstructs a [Station] from the currently playing [MediaItem]. */
fun MediaItem.toStation(): Station {
    val metadata = mediaMetadata
    val extras = metadata.extras
    val uri = localConfiguration?.uri?.toString().orEmpty()
    val fallbackTags = listOfNotNull(metadata.artist?.toString()?.takeIf { it.isNotBlank() })
    return Station(
        id = mediaId,
        name = metadata.title?.toString()?.takeIf { it.isNotBlank() } ?: uri,
        streamUrl = uri,
        faviconUrl = metadata.artworkUri?.toString(),
        countryCode = extras?.getString(EXTRA_COUNTRY_CODE).orEmpty(),
        tags = extras?.getStringArrayList(EXTRA_TAGS) ?: fallbackTags,
        codec = extras?.getString(EXTRA_CODEC).orEmpty(),
        bitrate = extras?.getInt(EXTRA_BITRATE, 0) ?: 0,
        isSeed = extras?.getBoolean(EXTRA_IS_SEED, false) ?: false,
    )
}
