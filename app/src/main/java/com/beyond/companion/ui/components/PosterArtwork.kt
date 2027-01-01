package com.beyond.companion.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.PaletteColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun parseHexColor(hex: String, fallback: Color = Color(0xFF1D3557)): Color =
    runCatching { Color(AndroidColor.parseColor(hex)) }.getOrDefault(fallback)

@Composable
fun PosterArtwork(
    item: ContentItem,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    onPaletteExtracted: ((PaletteColors) -> Unit)? = null
) {
    val shape = RoundedCornerShape(cornerRadius)
    val dominant = remember(item.poster.dominantColorHex) { parseHexColor(item.poster.dominantColorHex) }
    val secondary = remember(item.poster.secondaryColorHex) { parseHexColor(item.poster.secondaryColorHex, Color(0xFF4C1D95)) }
    val bg = remember(item.poster.backgroundColorHex) { parseHexColor(item.poster.backgroundColorHex, Color(0xFF0B0C12)) }
    val url = item.poster.posterUrl

    Box(
        modifier = modifier
            .aspectRatio(2f / 3f)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(dominant.copy(alpha = 0.90f), secondary.copy(alpha = 0.72f), bg)
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
    ) {
        if (!url.isNullOrBlank()) {
            val context = LocalContext.current
            var extractedBitmap by remember(url) { mutableStateOf<android.graphics.Bitmap?>(null) }

            LaunchedEffect(extractedBitmap) {
                val bmp = extractedBitmap ?: return@LaunchedEffect
                if (onPaletteExtracted != null) {
                    val palette = withContext(Dispatchers.Default) {
                        Palette.from(bmp).generate()
                    }
                    val dom = palette.getDominantColor(AndroidColor.parseColor(item.poster.dominantColorHex))
                    val sec = palette.getVibrantColor(AndroidColor.parseColor(item.poster.secondaryColorHex))
                    val dark = palette.getDarkMutedColor(AndroidColor.parseColor(item.poster.backgroundColorHex))
                    onPaletteExtracted(
                        PaletteColors(
                            contentId = item.id,
                            dominantArgb = dom.toLong(),
                            secondaryArgb = sec.toLong(),
                            backgroundArgb = dark.toLong()
                        )
                    )
                }
            }

            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(url)
                    .crossfade(true)
                    .allowHardware(onPaletteExtracted == null)
                    .listener(
                        onSuccess = { _, result ->
                            if (onPaletteExtracted != null) {
                                extractedBitmap = runCatching { result.image.toBitmap() }.getOrNull()
                            }
                        }
                    )
                    .build(),
                contentDescription = "${item.title} official poster",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { StyledPosterPlaceholder(item, dominant, secondary, bg) },
                error = { StyledPosterPlaceholder(item, dominant, secondary, bg) }
            )
        } else {
            StyledPosterPlaceholder(item, dominant, secondary, bg)
        }
    }
}

@Composable
private fun StyledPosterPlaceholder(
    item: ContentItem,
    dominant: Color,
    secondary: Color,
    bg: Color
) {
    val monogram = remember(item.title) {
        item.title
            .replace(":", " ")
            .split(" ", "-")
            .filter { it.isNotBlank() && it.first().isLetterOrDigit() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "B" }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        dominant.copy(alpha = 0.85f),
                        secondary.copy(alpha = 0.55f),
                        bg.copy(alpha = 0.96f)
                    )
                )
            )
    ) {
        val isCompact = maxWidth < 88.dp

        if (isCompact) {
            // Compact thumbnail: crisp centered cosmic monogram + year pill (no broken mid-word wrapping)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.28f)
                ) {
                    Text(
                        text = item.releaseYear.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        maxLines = 1
                    )
                }
                Text(
                    text = monogram,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = item.contentType.displayName.take(6),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.30f)
                ) {
                    Text(
                        text = item.universe.designation,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.releaseYear} · ${item.contentType.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
