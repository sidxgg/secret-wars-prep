package com.beyond.companion.ui.detail

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.model.UserPreferences
import com.beyond.companion.domain.model.WatchStatus
import com.beyond.companion.ui.components.EmbeddedTrailerPlayer
import com.beyond.companion.ui.components.PosterArtwork
import com.beyond.companion.ui.components.RelevanceTierBadge
import com.beyond.companion.ui.components.WatchStatusPill
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    contentId: String,
    repository: BeyondRepository,
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit
) {
    val vm: DetailViewModel = viewModel(factory = DetailViewModel.factory(contentId, repository))
    val state by vm.uiState.collectAsStateWithLifecycle()
    val prefs by repository.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())
    val item = state.item

    var spoilerRevealed by remember(contentId, prefs.spoilerShieldEnabled) {
        mutableStateOf(!prefs.spoilerShieldEnabled)
    }
    var notesDraft by remember(contentId) { mutableStateOf("") }
    var ratingSlider by remember(contentId) { mutableFloatStateOf(0f) }

    LaunchedEffect(state.progress?.notes) {
        notesDraft = state.progress?.notes ?: ""
    }
    LaunchedEffect(state.progress?.personalRating) {
        ratingSlider = state.progress?.personalRating ?: 0f
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(item?.title ?: "Details", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { vm.toggleFavourite() }) {
                        Icon(
                            imageVector = if (state.progress?.isFavourite == true) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favourite",
                            tint = if (state.progress?.isFavourite == true) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (item == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Loading title…")
            }
            return@Scaffold
        }

        val status = state.progress?.status ?: WatchStatus.NOT_STARTED

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Hero Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    PosterArtwork(
                        item = item,
                        modifier = Modifier.width(126.dp),
                        cornerRadius = 20.dp,
                        onPaletteExtracted = vm::onPaletteExtracted
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(item.title, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${item.releaseYear} · ${item.contentType.displayName} · ${item.estimatedTotalRuntimeMinutes}m",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${item.universe.displayName} (${item.universe.designation})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RelevanceTierBadge(tier = item.relevanceTier, compact = true)
                            WatchStatusPill(status = status)
                        }
                        item.ratings.tmdbRating?.let { rating ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = String.format("%.1f / 10 (TMDB)", rating),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            // Action Buttons (No Watchlist!)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val isWatched = status == WatchStatus.WATCHED
                    Button(
                        onClick = {
                            vm.setWatchStatus(if (isWatched) WatchStatus.NOT_STARTED else WatchStatus.WATCHED)
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isWatched) "Watched" else "Mark Watched")
                    }

                    val isInProgress = status == WatchStatus.IN_PROGRESS
                    FilledTonalButton(
                        onClick = {
                            vm.setWatchStatus(if (isInProgress) WatchStatus.NOT_STARTED else WatchStatus.IN_PROGRESS)
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isInProgress) "Watching" else "In Progress")
                    }
                }
            }

            // Official Trailer Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Official Trailer", style = MaterialTheme.typography.titleMedium)
                    EmbeddedTrailerPlayer(trailer = item.trailer, title = item.title)
                }
            }

            // Secret Wars Relevance & Synopsis
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Why It Matters for Secret Wars", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = item.secretWarsRelevance,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text("Synopsis", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = item.spoilerFreeSynopsis,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (item.spoilerNotes.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { spoilerRevealed = !spoilerRevealed }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            if (spoilerRevealed) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (spoilerRevealed) "Spoiler Notes (Tap to hide)" else "Spoiler Shield Active (Tap to reveal)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                    if (spoilerRevealed) {
                                        Text(
                                            text = item.spoilerNotes,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Key Characters
            if (item.importantCharacters.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Key Characters", style = MaterialTheme.typography.titleMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item.importantCharacters.forEach { character ->
                                AssistChip(
                                    onClick = {},
                                    label = { Text(character) },
                                    shape = CircleShape
                                )
                            }
                        }
                    }
                }
            }

            // Connected Titles
            if (state.prerequisiteItems.isNotEmpty() || state.preparesForItems.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (state.prerequisiteItems.isNotEmpty()) {
                            Text("Recommended Before This", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.prerequisiteItems.forEach { pre ->
                                    AssistChip(
                                        onClick = { onOpenDetail(pre.id) },
                                        label = { Text(pre.title) },
                                        shape = CircleShape
                                    )
                                }
                            }
                        }
                        if (state.preparesForItems.isNotEmpty()) {
                            Text("Leads Into", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.preparesForItems.forEach { next ->
                                    AssistChip(
                                        onClick = { onOpenDetail(next.id) },
                                        label = { Text(next.title) },
                                        shape = CircleShape
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Episode Tracker for Series
            if (item.isSeries && item.seasons.isNotEmpty()) {
                item {
                    val snap = state.seriesSnapshot
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Episodes", style = MaterialTheme.typography.titleMedium)
                            if (snap != null) {
                                Text(
                                    text = "${snap.watchedReleasedEpisodes}/${snap.totalReleasedEpisodes} watched",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (snap != null) {
                            LinearProgressIndicator(
                                progress = { snap.completionPercent.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape),
                                strokeCap = StrokeCap.Round
                            )
                        }
                        item.seasons.forEach { season ->
                            val allWatched = season.episodes.filter { it.isReleased }.all {
                                state.episodeMap[it.id]?.isWatched == true
                            }
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(season.title, style = MaterialTheme.typography.titleSmall)
                                        OutlinedButton(
                                            onClick = { vm.markSeasonWatched(season.seasonNumber, !allWatched) },
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                        ) {
                                            Text(if (allWatched) "Unmark Season" else "Mark Season", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    season.episodes.forEach { ep ->
                                        val watched = state.episodeMap[ep.id]?.isWatched == true
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    vm.toggleEpisode(ep.id, season.seasonNumber, ep.episodeNumber, !watched)
                                                }
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = watched,
                                                onCheckedChange = { checked ->
                                                    vm.toggleEpisode(ep.id, season.seasonNumber, ep.episodeNumber, checked)
                                                }
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "E${ep.episodeNumber} · ${ep.title}",
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                                Text(
                                                    text = "${ep.runtimeMinutes}m",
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
                }
            }

            // Personal Rating & Notes
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Your Rating & Notes", style = MaterialTheme.typography.titleMedium)
                            if (ratingSlider > 0f) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(
                                        text = "${(ratingSlider * 2f).roundToInt() / 2f} ★",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Slider(
                            value = ratingSlider,
                            onValueChange = { ratingSlider = it },
                            onValueChangeFinished = {
                                val snapped = (ratingSlider * 2f).roundToInt() / 2f
                                vm.setPersonalRating(if (snapped <= 0f) null else snapped)
                            },
                            valueRange = 0f..5f,
                            steps = 9
                        )
                        OutlinedTextField(
                            value = notesDraft,
                            onValueChange = { notesDraft = it },
                            label = { Text("Personal notes or theories") },
                            shape = RoundedCornerShape(18.dp),
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { vm.saveNotes(notesDraft) },
                            shape = CircleShape,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Save Notes")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}
