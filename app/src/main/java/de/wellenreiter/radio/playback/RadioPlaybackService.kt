package de.wellenreiter.radio.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.extractor.metadata.icy.IcyInfo
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import de.wellenreiter.radio.MainActivity

/**
 * Hosts the ExoPlayer instance and the MediaSession. Media3 automatically shows
 * the media notification (with play/pause/stop controls) and exposes the session
 * to the lock screen, quick settings and other media controllers.
 *
 * The current ICY title/artist info (best effort, only provided by some streams)
 * is published to controllers as a session extra.
 */
class RadioPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var nowPlaying: String? = null
    private var currentMediaId: String? = null

    private val playerListener = object : Player.Listener {
        override fun onMetadata(metadata: Metadata) {
            val title = metadata.getFirstEntryOfType(IcyInfo::class.java)
                ?.title
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            updateNowPlaying(title)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (mediaItem?.mediaId == currentMediaId) return
            currentMediaId = mediaItem?.mediaId
            updateNowPlaying(null)
        }

        override fun onPlayerError(error: PlaybackException) {
            updateNowPlaying(null)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        player.addListener(playerListener)

        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val artworkLoader = StationArtworkBitmapLoader(
            DataSourceBitmapLoader.Builder(this).build(),
        )
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .setBitmapLoader(artworkLoader)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        nowPlaying = null
        super.onDestroy()
    }

    private fun updateNowPlaying(title: String?) {
        val session = mediaSession ?: return
        if (title == nowPlaying) return
        nowPlaying = title
        val extras = Bundle(session.sessionExtras).apply {
            if (title == null) {
                remove(EXTRA_NOW_PLAYING)
            } else {
                putString(EXTRA_NOW_PLAYING, title)
            }
        }
        session.setSessionExtras(extras)

        // Updating only MediaMetadata keeps the stream playing (ExoPlayer reuses the media source).
        val player = session.player
        val item = player.currentMediaItem ?: return
        val index = player.currentMediaItemIndex
        if (index != C.INDEX_UNSET) {
            player.replaceMediaItem(index, item.withNowPlaying(title))
        }
    }

    companion object {
        const val EXTRA_NOW_PLAYING = "de.wellenreiter.radio.extra.NOW_PLAYING"
    }
}
