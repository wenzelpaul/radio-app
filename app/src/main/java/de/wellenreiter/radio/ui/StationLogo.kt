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
import de.wellenreiter.radio.data.StationMonogram

private val LogoShape = RoundedCornerShape(14.dp)

/**
 * Shows the station favicon when available, otherwise a colored monogram.
 */
@Composable
fun StationLogo(station: Station, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val faviconUrl = station.faviconUrl
    if (faviconUrl.isNullOrBlank()) {
        MonogramBadge(station, size, modifier)
    } else {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(faviconUrl)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(LogoShape),
            loading = { MonogramBadge(station, size) },
            error = { MonogramBadge(station, size) },
        )
    }
}

@Composable
private fun MonogramBadge(station: Station, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(LogoShape)
            .background(Color(StationMonogram.colorArgb(station.name))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = StationMonogram.text(station.name),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.36f).sp,
            maxLines = 1,
        )
    }
}
