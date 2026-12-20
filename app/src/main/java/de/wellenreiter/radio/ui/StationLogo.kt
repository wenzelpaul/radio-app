package de.wellenreiter.radio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import de.wellenreiter.radio.data.Station

private val LogoShape = RoundedCornerShape(14.dp)

/**
 * Shows the station favicon when available, otherwise a colored monogram.
 */
@Composable
fun StationLogo(station: Station, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val faviconUrl = station.faviconUrl
    if (faviconUrl.isNullOrBlank()) {
        StationMonogram(station, size, modifier)
    } else {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(faviconUrl)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(LogoShape),
            loading = { StationMonogram(station, size) },
            error = { StationMonogram(station, size) },
        )
    }
}

@Composable
private fun StationMonogram(station: Station, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(LogoShape)
            .background(monogramColor(station.name)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = monogramText(station.name),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.36f).sp,
            maxLines = 1,
        )
    }
}

private val MonogramPalette = listOf(
    Color(0xFF00796B),
    Color(0xFF1976D2),
    Color(0xFF7B1FA2),
    Color(0xFFC2185B),
    Color(0xFFD84315),
    Color(0xFF00695C),
    Color(0xFF4527A0),
    Color(0xFF2E7D32),
    Color(0xFFAD1457),
    Color(0xFF00838F),
)

internal fun monogramText(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.isEmpty()) return "?"
    val first = words.first().firstOrNull { it.isLetterOrDigit() } ?: return "?"
    return if (words.size >= 2) {
        val second = words[1].firstOrNull { it.isLetterOrDigit() }
        if (second != null) "$first$second".uppercase() else name.trim().take(2).uppercase()
    } else {
        name.trim().take(2).uppercase()
    }
}

internal fun monogramColor(name: String): Color {
    val hash = name.hashCode().let { it xor (it ushr 16) } and 0x7fffffff
    return MonogramPalette[hash % MonogramPalette.size]
}
