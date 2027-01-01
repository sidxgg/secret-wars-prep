package com.beyond.companion.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.ui.components.EmptyStateCard
import com.beyond.companion.ui.components.PosterArtwork
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun LibraryScreen(
    repository: BeyondRepository,
    onOpenDetail: (String) -> Unit,
    onOpenComics: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val vm: LibraryViewModel = viewModel(factory = LibraryViewModel.factory(repository))
    val state by vm.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Watchlist", "Favourites", "Notes", "History")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("My Library", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = if (state.auth.isSignedIn) {
                            "${state.auth.displayName ?: state.auth.email} · Cloud Sync"
                        } else {
                            "Guest Mode · Local Storage"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Open settings")
                }
            }
        }

        // Dedicated Comics Source Material Entry Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenComics)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Secret Wars Comic Source Material", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${state.comicsReadCount}/${state.comicsTotalCount} comics read · Tracked separately from movies & TV",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Tab Row
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label) }
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                if (state.watchlist.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Your Watchlist is empty",
                            subtitle = "Mark titles as Planned to queue them here.",
                            icon = Icons.Rounded.BookmarkBorder
                        )
                    }
                } else {
                    items(state.watchlist, key = { it.id }) { item ->
                        LibraryRow(item.title, "${item.releaseYear} · ${item.universe.displayName}", item, { onOpenDetail(item.id) })
                    }
                }
            }
            1 -> {
                if (state.favourites.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No favourites yet",
                            subtitle = "Tap the heart icon on any title page to bookmark it here."
                        )
                    }
                } else {
                    items(state.favourites, key = { it.id }) { item ->
                        LibraryRow(item.title, "${item.releaseYear} · ${item.relevanceTier.displayName}", item, { onOpenDetail(item.id) })
                    }
                }
            }
            2 -> {
                if (state.notedItems.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No personal notes yet",
                            subtitle = "Add private reflections or character notes inside any detail page."
                        )
                    }
                } else {
                    items(state.notedItems, key = { it.first.id }) { (item, progress) ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().clickable { onOpenDetail(item.id) }
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text(progress.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            else -> {
                if (state.history.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No viewing history yet",
                            subtitle = "Completed films, rewatches, and episodes appear here chronologically."
                        )
                    }
                } else {
                    val fmt = DateTimeFormatter.ofPattern("MMM d, yyyy · HH:mm")
                    items(state.history, key = { it.first.id }) { (entry, item) ->
                        val ts = Instant.ofEpochMilli(entry.timestampMillis).atZone(ZoneId.systemDefault()).format(fmt)
                        LibraryRow(item.title, "${entry.eventType.replace('_', ' ')} · $ts", item, { onOpenDetail(item.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryRow(
    title: String,
    subtitle: String,
    item: com.beyond.companion.domain.model.ContentItem,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PosterArtwork(item = item, modifier = Modifier.width(54.dp), cornerRadiusDp = 10)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
