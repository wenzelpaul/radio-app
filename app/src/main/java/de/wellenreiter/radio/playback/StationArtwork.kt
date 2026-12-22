package de.wellenreiter.radio.playback

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import de.wellenreiter.radio.data.StationMonogram
import java.io.ByteArrayOutputStream

private const val ARTWORK_SIZE = 256

/** Renders the station monogram as a bitmap. */
internal fun monogramBitmap(name: String): Bitmap {
    val size = ARTWORK_SIZE
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(StationMonogram.colorArgb(name))
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = size * 0.36f
    }
    val baseline = size / 2f - (paint.descent() + paint.ascent()) / 2f
    canvas.drawText(StationMonogram.text(name), size / 2f, baseline, paint)
    return bitmap
}

/** Renders the station monogram as PNG bytes for the media notification artwork. */
internal fun monogramArtwork(name: String): ByteArray {
    val bitmap = monogramBitmap(name)
    try {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    } finally {
        bitmap.recycle()
    }
}

/**
 * Wraps Media3's default artwork loader and falls back to the station's monogram when
 * artwork is missing or loading a favicon fails (offline, HTTP error, invalid image, ...).
 */
internal class StationArtworkBitmapLoader(
    private val delegate: BitmapLoader,
) : BitmapLoader {

    override fun supportsMimeType(mimeType: String): Boolean = delegate.supportsMimeType(mimeType)

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> = delegate.decodeBitmap(data)

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> = delegate.loadBitmap(uri)

    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap> {
        val future = delegate.loadBitmapFromMetadata(metadata) ?: return monogramFuture(metadata)
        return Futures.catchingAsync(
            future,
            Exception::class.java,
            { monogramFuture(metadata) },
            MoreExecutors.directExecutor(),
        )
    }

    private fun monogramFuture(metadata: MediaMetadata): ListenableFuture<Bitmap> =
        Futures.immediateFuture(monogramBitmap(metadata.title?.toString().orEmpty()))
}
