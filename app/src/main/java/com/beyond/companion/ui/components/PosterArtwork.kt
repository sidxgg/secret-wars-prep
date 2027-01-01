package com.beyond.companion.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.PaletteColors
import com.beyond.companion.ui.theme.parseHexColor

/**
 * Displays verified official poster artwork via Coil 3 when available, preserving 2:3 aspect ratio.
 * Never fabricates or substitutes random imagery: when a poster URL is awaiting TMDB sync or unavailable,
 * renders a clean, typographic placeholder themed to the title's verified palette tokens.
 */
@Composable
fun PosterArtwork(
    item: ContentItem,
    modifier: Modifier = Modifier,
    cornerRadiusDp: Int = 14,
    onPaletteExtracted: ((PaletteColors) -> Unit)? = null
) {
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    val dominant = parseHexColor(item.poster.dominantColorHex)
    val secondary = parseHexColor(item.poster.secondaryColorHex)
    val bg = parseHexColor(item.poster.backgroundColorHex)
    val url = item.poster.posterUrl

    Box(
        modifier = modifier
            .aspectRatio(2f / 3f)
            .clip(shape)
            .background(bg)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
    ) {
        if (!url.isNullOrBlank()) {
            val context = LocalContext.current
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(url)
                    .crossfade(true)
                    .allowHardware(false)
                    .build(),
                contentDescription = "${item.title} poster artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { PosterPlaceholder(item, dominant, secondary, bg) },
                error = { PosterPlaceholder(item, dominant, secondary, bg) },
                onSuccess = { state ->
                    if (onPaletteExtracted != null) {
                        runCatching {
                            val bmp: Bitmap = state.result.image.toBitmap()
                            Palette.from(bmp).generate { palette ->
                                if (palette != null) {
                                    val dom = palette.getVibrantColor(
                                        palette.getDominantColor(android.graphics.Color.parseColor(item.poster.dominantColorHex))
                                    )
                                    val sec = palette.getMutedColor(
                                        android.graphics.Color.parseColor(item.poster.secondaryColorHex)
                                    )
                                    val dark = palette.getDarkMutedColor(
                                        android.graphics.Color.parseColor(item.poster.backgroundColorHex)
                                    )
                                    onPaletteExtracted(
                                        PaletteColors(
                                            contentId = item.id,
                                            dominantArgb = dom.toLong() and 0xFFFFFFFFL,
                                            secondaryArgb = sec.toLong() and 0xFFFFFFFFL,
                                            backgroundArgb = dark.toLong() and 0xFFFFFFFFL
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            )
        } else {
            PosterPlaceholder(item, dominant, secondary, bg)
        }
    }
}

@Composable
private fun PosterPlaceholder(
    item: ContentItem,
    dominant: Color,
    secondary: Color,
    bg: Color
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        dominant.copy(alpha = 0.85f),
                        secondary.copy(alpha = 0.45f),
                        bg
                    )
                )
            )
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = item.mcuPhase?.displayName ?: item.universe.designation,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.releaseYear} · ${item.contentType.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1
                )
            }
        }
    }
}
