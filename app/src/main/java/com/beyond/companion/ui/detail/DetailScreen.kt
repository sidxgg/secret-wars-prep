package com.beyond.companion.ui.detail

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.beyond.companion.data.remote.TmdbCastMember
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.UserPreferences
import com.beyond.companion.domain.model.WatchStatus
import com.beyond.companion.ui.components.EmbeddedTrailerPlayer
import com.beyond.companion.ui.components.PosterArtwork
import com.beyond.companion.ui.components.RelevanceTierBadge
import com.beyond.companion.ui.components.WatchStatusPill

@OptIn(ExperimentalLayoutApi::class)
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

    LaunchedEffect(state.progress?.notes) {
        notesDraft = state.progress?.notes ?: ""
    }

    if (item == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Loading title…")
        }
        return
    }

    val status = state.progress?.status ?: WatchStatus.NOT_STARTED
    val currentRating = state.progress?.personalRating ?: 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Compact floating top action bar (zero wasted TopAppBar gap)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(onClick = onBack, shape = CircleShape) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    FilledTonalIconButton(onClick = { vm.toggleFavourite() }, shape = CircleShape) {
                        Icon(
                            imageVector = if (state.progress?.isFavourite == true) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favourite",
                            tint = if (state.progress?.isFavourite == true) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Hero Header with Large Expressive Title
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    PosterArtwork(
                        item = item,
                        modifier = Modifier.width(126.dp),
                        cornerRadius = 22.dp,
                        onPaletteExtracted = vm::onPaletteExtracted
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(item.title, style = MaterialTheme.typography.headlineLarge)
                        Text(
                            text = "${item.releaseDate} · ${item.contentType.displayName} · ${item.estimatedTotalRuntimeMinutes}m",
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
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(String.format("%.1f / 10 (TMDB)", rating), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Action Buttons
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val isWatched = status == WatchStatus.WATCHED
                    Button(
                        onClick = { vm.setWatchStatus(if (isWatched) WatchStatus.NOT_STARTED else WatchStatus.WATCHED) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isWatched) "Watched" else "Mark Watched")
                    }

                    val isInProgress = status == WatchStatus.IN_PROGRESS
                    FilledTonalButton(
                        onClick = { vm.setWatchStatus(if (isInProgress) WatchStatus.NOT_STARTED else WatchStatus.IN_PROGRESS) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isInProgress) "Watching" else "In Progress")
                    }
                }
            }

            // Official Trailer
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Official Trailer", style = MaterialTheme.typography.titleLarge)
                    EmbeddedTrailerPlayer(trailer = item.trailer, title = item.title)
                }
            }

            // Secret Wars Relevance & Synopsis
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Why It Matters", style = MaterialTheme.typography.titleLarge)
                        Text(item.secretWarsRelevance, style = MaterialTheme.typography.bodyMedium)
                        Text("Synopsis", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(item.spoilerFreeSynopsis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (item.spoilerNotes.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { spoilerRevealed = !spoilerRevealed }
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                        Text(item.spoilerNotes, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Key Characters (Character Name + Portrait Photo + Actor Name)
            val displayCast: List<TmdbCastMember> = if (state.castMembers.isNotEmpty()) {
                state.castMembers
            } else {
                item.importantCharacters.map { charName ->
                    TmdbCastMember(characterName = charName, actorName = "Sync TMDB for cast", profileUrl = null)
                }
            }
            if (displayCast.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Key Characters", style = MaterialTheme.typography.titleLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(displayCast, key = { "${it.characterName}_${it.actorName}" }) { member ->
                                CharacterPortraitCard(member = member)
                            }
                        }
                    }
                }
            }

            // Leads Into — rich full-width rounded bordered cards with poster, name, release date, and partial synopsis
            if (state.preparesForItems.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Leads Into", style = MaterialTheme.typography.titleLarge)
                        state.preparesForItems.forEach { nextItem ->
                            ConnectedTitleCard(
                                item = nextItem,
                                badgeLabel = "Next in story",
                                onClick = { onOpenDetail(nextItem.id) }
                            )
                        }
                    }
                }
            }

            // Recommended Before — same clean rich card treatment
            if (state.prerequisiteItems.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Watch Before This", style = MaterialTheme.typography.titleLarge)
                        state.prerequisiteItems.forEach { preItem ->
                            ConnectedTitleCard(
                                item = preItem,
                                badgeLabel = "Prerequisite",
                                onClick = { onOpenDetail(preItem.id) }
                            )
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
                            Text("Episodes", style = MaterialTheme.typography.titleLarge)
                            if (snap != null) {
                                Text(
                                    "${snap.watchedReleasedEpisodes}/${snap.totalReleasedEpisodes} watched",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (snap != null) {
                            LinearProgressIndicator(
                                progress = { snap.completionPercent.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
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
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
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
                                                Text("E${ep.episodeNumber} · ${ep.title}", style = MaterialTheme.typography.bodyMedium)
                                                Text("${ep.runtimeMinutes}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Modern Tactile Star Rating & Notes (no dated Slider!)
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Your Rating", style = MaterialTheme.typography.titleLarge)
                            if (currentRating > 0f) {
                                TextButton(onClick = { vm.setPersonalRating(null) }) {
                                    Text("Clear")
                                }
                            }
                        }

                        ModernStarRatingBar(
                            rating = currentRating,
                            onRatingSelected = { vm.setPersonalRating(it) }
                        )

                        OutlinedTextField(
                            value = notesDraft,
                            onValueChange = { notesDraft = it },
                            label = { Text("Personal notes or theories") },
                            shape = RoundedCornerShape(20.dp),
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
        }
    }
}

@Composable
private fun CharacterPortraitCard(member: TmdbCastMember) {
    val initials = remember(member.characterName) {
        member.characterName.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "?" }
    }
    Surface(
        modifier = Modifier.width(126.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!member.profileUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = member.profileUrl,
                        contentDescription = member.actorName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Text(
                text = member.characterName,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = member.actorName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ConnectedTitleCard(
    item: ContentItem,
    badgeLabel: String,
    onClick: () -> Unit
) {
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.2.dp, borderBrush)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PosterArtwork(item = item, modifier = Modifier.width(72.dp), cornerRadius = 14.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "$badgeLabel · ${item.releaseDate}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.spoilerFreeSynopsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open ${item.title}",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(8.dp).size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ModernStarRatingBar(
    rating: Float,
    onRatingSelected: (Float) -> Unit
) {
    val labels = listOf("Skip", "Okay", "Good", "Great", "Peak")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (1..5).forEach { star ->
                val filled = rating >= star.toFloat()
                val scale by animateFloatAsState(
                    targetValue = if (filled) 1.06f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "starScale"
                )
                val bgColor by animateColorAsState(
                    targetValue = if (filled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    label = "starBg"
                )
                val iconColor by animateColorAsState(
                    targetValue = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "starFg"
                )

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .clickable { onRatingSelected(star.toFloat()) },
                    shape = CircleShape,
                    color = bgColor,
                    border = BorderStroke(
                        1.dp,
                        if (filled) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else Color.Transparent
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "$star stars",
                            tint = iconColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
        if (rating >= 1f) {
            val idx = (rating.toInt() - 1).coerceIn(0, 4)
            Text(
                text = "${rating.toInt()}/5 · ${labels[idx]}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
