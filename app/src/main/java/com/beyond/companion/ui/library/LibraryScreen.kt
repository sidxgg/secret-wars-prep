package com.beyond.companion.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.ui.components.PosterArtwork
import com.beyond.companion.ui.navigation.BeyondRoutes

@Composable
fun LibraryScreen(
    repository: BeyondRepository,
    onOpenDetail: (String) -> Unit,
    onOpenComics: () -> Unit,
    onOpenSettingsRoute: (String) -> Unit
) {
    val vm: LibraryViewModel = viewModel(factory = LibraryViewModel.factory(repository))
    val state by vm.uiState.collectAsStateWithLifecycle()
    var libraryTab by rememberSaveable { mutableIntStateOf(0) } // 0=Favourites, 1=Notes, 2=History

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.16f), MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)))
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // 0. Large Expressive Page Title
        item {
            Text("Profile", style = MaterialTheme.typography.displaySmall)
        }

        // 1. Profile Header Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .clickable { onOpenSettingsRoute(BeyondRoutes.SETTINGS_ACCOUNT) },
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(state.displayName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            state.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Manage account",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Comics Source Material Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onOpenComics() },
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                        Icon(
                            Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(10.dp).size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Secret Wars Comic Guide",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "${state.comicsReadCount}/${state.totalComicsCount} comics read · Tracked separately",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // 3. Settings Hub (Organized into 6 dedicated Android 17 sub-pages)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Settings", style = MaterialTheme.typography.titleMedium)
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                ) {
                    Column {
                        SettingsHubRow(
                            icon = Icons.Rounded.Palette,
                            title = "Appearance",
                            subtitle = "Theme, Material You, typography & comfort spacing",
                            onClick = { onOpenSettingsRoute(BeyondRoutes.SETTINGS_APPEARANCE) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        SettingsHubRow(
                            icon = Icons.Rounded.Tune,
                            title = "Watch Experience",
                            subtitle = "Preferred watch path, spoiler shield & episode tracking",
                            onClick = { onOpenSettingsRoute(BeyondRoutes.SETTINGS_WATCH) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        SettingsHubRow(
                            icon = Icons.Rounded.MovieFilter,
                            title = "Media & TMDB",
                            subtitle = if (state.tmdbEnrichedCount > 0) "${state.tmdbEnrichedCount} posters & trailers synced" else "Add free TMDB key for official posters & trailers",
                            onClick = { onOpenSettingsRoute(BeyondRoutes.SETTINGS_MEDIA) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        SettingsHubRow(
                            icon = Icons.Rounded.CloudSync,
                            title = "Account & Cloud Sync",
                            subtitle = "Profile name, Google Sign-In & Firebase setup guide",
                            onClick = { onOpenSettingsRoute(BeyondRoutes.SETTINGS_ACCOUNT) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        SettingsHubRow(
                            icon = Icons.Rounded.Storage,
                            title = "Data & Backup",
                            subtitle = "Export JSON/CSV, restore backup or reset progress",
                            onClick = { onOpenSettingsRoute(BeyondRoutes.SETTINGS_DATA) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        SettingsHubRow(
                            icon = Icons.Rounded.Info,
                            title = "About BEYOND",
                            subtitle = "Version 2.0, TMDB attribution & unofficial notice",
                            onClick = { onOpenSettingsRoute(BeyondRoutes.SETTINGS_ABOUT) }
                        )
                    }
                }
            }
        }

        // 4. Personal Library (Favourites, Notes, History — NO Watchlist!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("My Collection", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Favourites (${state.favourites.size})",
                        "Notes (${state.notedItems.size})",
                        "History (${state.history.size})"
                    ).forEachIndexed { idx, label ->
                        item {
                            FilterChip(
                                selected = libraryTab == idx,
                                onClick = { libraryTab = idx },
                                label = { Text(label) },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }
        }

        when (libraryTab) {
            0 -> {
                if (state.favourites.isEmpty()) {
                    item { EmptyCollectionHint("Tap the heart icon on any movie or series to save it here.") }
                } else {
                    items(state.favourites, key = { it.id }) { item ->
                        ProfileMediaRow(
                            title = item.title,
                            subtitle = "${item.releaseYear} · ${item.universe.displayName}",
                            item = item,
                            onClick = { onOpenDetail(item.id) }
                        )
                    }
                }
            }

            1 -> {
                if (state.notedItems.isEmpty()) {
                    item { EmptyCollectionHint("Add personal notes or Secret Wars theories on any title's detail page.") }
                } else {
                    items(state.notedItems, key = { it.first.id }) { (item, prog) ->
                        ProfileMediaRow(
                            title = item.title,
                            subtitle = prog.notes,
                            item = item,
                            onClick = { onOpenDetail(item.id) }
                        )
                    }
                }
            }

            2 -> {
                if (state.history.isEmpty()) {
                    item { EmptyCollectionHint("Your recent watch updates and episode check-offs will appear here.") }
                } else {
                    items(state.history, key = { it.first.id }) { (entry, item) ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(enabled = item != null) { item?.let { onOpenDetail(it.id) } },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item?.title ?: entry.contentId, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        entry.eventType.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.bodySmall,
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

@Composable
private fun SettingsHubRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProfileMediaRow(
    title: String,
    subtitle: String,
    item: com.beyond.companion.domain.model.ContentItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PosterArtwork(item = item, modifier = Modifier.width(52.dp), cornerRadius = 12.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EmptyCollectionHint(text: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(18.dp)
        )
    }
}
