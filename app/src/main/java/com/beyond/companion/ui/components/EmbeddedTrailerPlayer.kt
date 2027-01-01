package com.beyond.companion.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.WebView
import android.webkit.WebViewClient
import com.beyond.companion.domain.model.TrailerMetadata

/**
 * Isolated, secure YouTube embedded trailer player.
 * - Never autoplays (autoplay=0).
 * - Uses youtube-nocookie.com with zero unsafe JS interfaces.
 * - Provides loading, error, and external YouTube fallback states.
 * - Never fabricates trailer IDs when unavailable.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EmbeddedTrailerPlayer(
    title: String,
    trailer: TrailerMetadata,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val videoId = trailer.youtubeVideoId

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (videoId.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Official trailer not yet verified in local index",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = "BEYOND only embeds verified official YouTube trailer IDs. You can search for the official trailer directly on YouTube.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            val q = Uri.encode("$title official trailer marvel")
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$q"))
                            runCatching { context.startActivity(intent) }
                        }
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                        Text("  Search on YouTube")
                    }
                }
            }
        } else {
            var isLoading by remember(videoId) { mutableStateOf(true) }
            var hasError by remember(videoId) { mutableStateOf(false) }

            val safeEmbedHtml = remember(videoId) {
                """
                <!DOCTYPE html>
                <html>
                <head>
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <style>
                    html, body { margin: 0; padding: 0; background: #090A10; width: 100%; height: 100%; overflow: hidden; }
                    iframe { width: 100%; height: 100%; border: 0; }
                  </style>
                </head>
                <body>
                  <iframe
                    src="https://www.youtube-nocookie.com/embed/$videoId?autoplay=0&rel=0&modestbranding=1&playsinline=1"
                    allow="encrypted-media; picture-in-picture; fullscreen"
                    allowfullscreen>
                  </iframe>
                </body>
                </html>
                """.trimIndent()
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (!hasError) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = true
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                webChromeClient = WebChromeClient()
                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoading = false
                                    }
                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            isLoading = false
                                            hasError = true
                                        }
                                    }
                                }
                                loadDataWithBaseURL(
                                    "https://www.youtube-nocookie.com",
                                    safeEmbedHtml,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (isLoading && !hasError) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                if (hasError) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Unable to load embedded player", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Open the verified trailer directly in YouTube.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trailer.videoTitle ?: "$title Official Trailer",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Channel: ${trailer.publishingChannel ?: "Official"} · Verified",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = {
                        val url = trailer.videoUrl ?: "https://www.youtube.com/watch?v=$videoId"
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = "Open trailer in YouTube")
                    Text("  YouTube")
                }
            }
        }
    }
}
