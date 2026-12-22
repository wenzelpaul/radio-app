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
private const val EXTRA_DEFAULT_ARTIST = "defaultArtist"

/** Converts a [Station] into a Media3 [MediaItem] carrying the metadata shown in the media controls. */
fun Station.toMediaItem(): MediaItem {
    val fallbackArtist = primaryTag ?: countryCode
    val metadata = MediaMetadata.Builder()
        .setTitle(name)
        .setArtist(fallbackArtist)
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
                putString(EXTRA_DEFAULT_ARTIST, fallbackArtist)
            },
        )
        .apply {
            if (faviconUrl.isNullOrBlank()) {
                setArtworkData(monogramArtwork(name), MediaMetadata.PICTURE_TYPE_FRONT_COVER)
            }
        }
        .build()
    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(streamUrl)
        .setMediaMetadata(metadata)
        .build()
}

/**
 * Returns a copy of this item whose artist (shown as the second line in the media
 * notification) reflects the current ICY title, falling back to the station's default subtitle.
 */
internal fun MediaItem.withNowPlaying(nowPlaying: String?): MediaItem {
    val metadata = mediaMetadata
    val fallbackArtist = metadata.extras?.getString(EXTRA_DEFAULT_ARTIST) ?: metadata.artist?.toString()
    val artist = nowPlaying?.takeIf { it.isNotBlank() } ?: fallbackArtist
    if (metadata.artist?.toString() == artist) return this
    val updatedMetadata = metadata.buildUpon()
        .setArtist(artist)
        .build()
    return buildUpon()
        .setMediaMetadata(updatedMetadata)
        .build()
}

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
