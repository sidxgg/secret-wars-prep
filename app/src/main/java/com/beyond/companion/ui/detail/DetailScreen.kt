package com.beyond.companion.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.model.WatchStatus
import com.beyond.companion.ui.components.EmbeddedTrailerPlayer
import com.beyond.companion.ui.components.EvidenceConfidenceBadge
import com.beyond.companion.ui.components.PosterArtwork
import com.beyond.companion.ui.components.RelevanceTierBadge
import com.beyond.companion.ui.components.StarRatingSelector
import com.beyond.companion.ui.components.formatMinutesReadable
import com.beyond.companion.ui.theme.parseHexColor
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    contentId: String,
    repository: BeyondRepository,
    onBack: () -> Unit,
    onOpenRelated: (String) -> Unit
) {
    val vm: DetailViewModel = viewModel(
        key = "detail_$contentId",
        factory = DetailViewModel.factory(contentId, repository)
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val item = state.item ?: return

    var showSpoilers by remember(contentId) { mutableStateOf(false) }
    var noteDraft by remember(contentId) { mutableStateOf("") }
    var noteSavedNotice by remember(contentId) { mutableStateOf(false) }

    LaunchedEffect(state.progress?.notes) {
        noteDraft = state.progress?.notes ?: ""
    }

    val dominant = state.cachedPalette?.let { Color(it.dominantArgb.toInt()) }
        ?: parseHexColor(item.poster.dominantColorHex)
    val secondary = state.cachedPalette?.let { Color(it.secondaryArgb.toInt()) }
        ?: parseHexColor(item.poster.secondaryColorHex)
    val bgBase = MaterialTheme.colorScheme.background

    Box(modifier = Modifier.fillMaxSize().background(bgBase)) {
        // Signature Dynamic Poster-Themed Ambient Background
        if (!item.poster.posterUrl.isNullOrBlank()) {
            AsyncImage(
                model = item.poster.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .blur(32.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to dominant.copy(alpha = 0.52f),
                            0.28f to secondary.copy(alpha = 0.28f),
                            0.55f to bgBase.copy(alpha = 0.96f),
                            1.0f to bgBase
                        )
                    )
                )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Top Action Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Navigate back")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = vm::toggleFavourite) {
                            val fav = state.progress?.isFavourite == true
                            Icon(
                                imageVector = if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (fav) "Remove from favourites" else "Add to favourites",
                                tint = if (fav) Color(0xFFF43F5E) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Section 1: Cinematic Poster-Led Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    PosterArtwork(
                        item = item,
                        modifier = Modifier.width(126.dp),
                        onPaletteExtracted = vm::onPaletteExtracted
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(item.title, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = buildString {
                                append("${item.releaseYear} · ${item.contentType.displayName}")
                                if (item.estimatedTotalRuntimeMinutes > 0) {
                                    append(" · ${formatMinutesReadable(item.estimatedTotalRuntimeMinutes)}")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${item.universe.displayName} (${item.universe.designation})" +
                                (item.mcuPhase?.let { " · ${it.displayName}" } ?: ""),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        RelevanceTierBadge(tier = item.relevanceTier)
                        EvidenceConfidenceBadge(confidence = item.evidenceConfidence)

                        item.ratings.tmdbRating?.let { rating ->
                            Text(
                                text = "TMDB Community: %.1f/10 (%d votes)".format(rating, item.ratings.tmdbVoteCount ?: 0),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Quick Primary CTA
            item {
                val currentStatus = state.seriesSnapshot?.derivedStatus
                    ?: state.progress?.status
                    ?: WatchStatus.NOT_STARTED
                if (!item.isSeries) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val next = if (currentStatus == WatchStatus.WATCHED) WatchStatus.REWATCHING else WatchStatus.WATCHED
                                vm.setWatchStatus(next)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Text(
                                if (currentStatus == WatchStatus.WATCHED) "  Start Rewatch" else "  Mark Watched"
                            )
                        }
                        if (currentStatus != WatchStatus.PLANNED && currentStatus != WatchStatus.WATCHED) {
                            OutlinedButton(onClick = { vm.setWatchStatus(WatchStatus.PLANNED) }) {
                                Text("Watchlist")
                            }
                        }
                    }
                }
            }

            // Section 2: Synopsis + Optional Spoiler Reveal
            item {
                DetailSectionCard(title = "Synopsis") {
                    Text(item.spoilerFreeSynopsis, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showSpoilers = !showSpoilers }) {
                        Icon(
                            imageVector = if (showSpoilers) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null
                        )
                        Text(if (showSpoilers) "  Hide Spoiler Context" else "  Reveal Spoiler Context")
                    }
                    if (showSpoilers) {
                        Text(
                            text = item.spoilerNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Section 3: Why This Matters for Secret Wars
            item {
                DetailSectionCard(title = "Why This Matters for Secret Wars") {
                    Text(item.secretWarsRelevance, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Key Characters",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item.importantCharacters.forEach { character ->
                            AssistChip(onClick = {}, label = { Text(character) })
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Verified: ${item.verification.lastVerifiedDate} · ${item.verification.status}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Section 4: Watch-Order Context
            item {
                DetailSectionCard(title = "Watch-Order Context") {
                    Text(
                        text = "Recommended Position #${item.recommendedOrder} · " +
                            if (item.inEssentialPath) "Required on Essential Path" else "Safely skippable on Essential Path",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (state.prerequisiteItems.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Recommended Before This", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.prerequisiteItems, key = { it.id }) { pre ->
                                AssistChip(
                                    onClick = { onOpenRelated(pre.id) },
                                    label = { Text(pre.title) }
                                )
                            }
                        }
                    }
                    if (state.preparesForItems.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Prepares You For", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.preparesForItems, key = { it.id }) { next ->
                                AssistChip(
                                    onClick = { onOpenRelated(next.id) },
                                    label = { Text(next.title) }
                                )
                            }
                        }
                    }
                }
            }

            // Section 5: Embedded Official Trailer
            item {
                DetailSectionCard(title = "Official Trailer") {
                    EmbeddedTrailerPlayer(title = item.title, trailer = item.trailer)
                }
            }

            // Section 6A: Episode Tracker (Series Only)
            if (item.isSeries) {
                item {
                    val snap = state.seriesSnapshot
                    DetailSectionCard(title = "Episode Progress") {
                        if (snap != null) {
                            Text(
                                text = "${snap.watchedReleasedEpisodes} of ${snap.totalReleasedEpisodes} released episodes watched",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            LinearProgressIndicator(
                                progress = { snap.completionPercent },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            )
                        }
                        item.seasons.forEach { season ->
                            val releasedInSeason = season.episodes.filter { it.isReleased }
                            val allSeasonWatched = releasedInSeason.isNotEmpty() &&
                                releasedInSeason.all { state.episodeMap[it.id]?.isWatched == true }

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(season.title, style = MaterialTheme.typography.titleSmall)
                                if (releasedInSeason.isNotEmpty()) {
                                    TextButton(onClick = {
                                        vm.markSeasonWatched(season.seasonNumber, !allSeasonWatched)
                                    }) {
                                        Text(if (allSeasonWatched) "Unmark Season" else "Mark Season Watched")
                                    }
                                }
                            }
                            season.episodes.forEach { ep ->
                                val watched = state.episodeMap[ep.id]?.isWatched == true
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = ep.isReleased) {
                                            vm.toggleEpisode(ep.id, season.seasonNumber, ep.episodeNumber, !watched)
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(
                                        checked = watched,
                                        enabled = ep.isReleased,
                                        onCheckedChange = { checked ->
                                            vm.toggleEpisode(ep.id, season.seasonNumber, ep.episodeNumber, checked)
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "E${ep.episodeNumber}. ${ep.title}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (ep.isReleased) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (ep.isReleased) "${ep.runtimeMinutes}m" else "Unreleased · Excluded from completion %",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 6B: Personal Tracking, Rating, Notes & History
            item {
                val currentStatus = state.seriesSnapshot?.derivedStatus
                    ?: state.progress?.status
                    ?: WatchStatus.NOT_STARTED

                DetailSectionCard(title = "Personal Tracking & Notes") {
                    Text("Watch Status", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WatchStatus.entries.forEach { st ->
                            FilterChip(
                                selected = currentStatus == st,
                                onClick = { vm.setWatchStatus(st) },
                                label = { Text(st.displayName) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Your Personal Rating", style = MaterialTheme.typography.labelLarge)
                    StarRatingSelector(
                        rating = state.progress?.personalRating,
                        onRatingSelected = vm::setPersonalRating
                    )

                    Spacer(Modifier.height(12.dp))
                    Text("Private Viewing Notes", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = {
                            noteDraft = it
                            noteSavedNotice = false
                        },
                        placeholder = { Text("Record theories, character details, or favorite moments...") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (noteSavedNotice) {
                            Text("Notes saved", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (noteDraft.isNotBlank()) {
                                TextButton(onClick = {
                                    noteDraft = ""
                                    vm.saveNotes("")
                                    noteSavedNotice = true
                                }) { Text("Delete Note") }
                            }
                            Button(onClick = {
                                vm.saveNotes(noteDraft)
                                noteSavedNotice = true
                            }) { Text("Save Note") }
                        }
                    }

                    if (state.history.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text("Viewing History", style = MaterialTheme.typography.labelLarge)
                        val fmt = remember { DateTimeFormatter.ofPattern("MMM d, yyyy · HH:mm") }
                        state.history.take(6).forEach { h ->
                            val ts = Instant.ofEpochMilli(h.timestampMillis)
                                .atZone(ZoneId.systemDefault()).format(fmt)
                            Text(
                                text = "• ${h.eventType.replace('_', ' ')} — $ts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun DetailSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}
