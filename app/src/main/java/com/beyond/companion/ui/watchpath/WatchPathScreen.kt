package com.beyond.companion.ui.watchpath

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.model.WatchPathType
import com.beyond.companion.domain.model.WatchSortMode
import com.beyond.companion.ui.components.PosterArtwork
import com.beyond.companion.ui.components.RelevanceTierBadge
import com.beyond.companion.ui.components.formatMinutesReadable

@Composable
fun WatchPathScreen(
    repository: BeyondRepository,
    onOpenDetail: (String) -> Unit
) {
    val vm: WatchPathViewModel = viewModel(factory = WatchPathViewModel.factory(repository))
    val state by vm.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Watch Path", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Curated sequences tailored to how deeply you want to prepare for Secret Wars.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Viewing Path Selector
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WatchPathType.entries) { path ->
                    FilterChip(
                        selected = state.selectedPath == path,
                        onClick = { vm.selectPath(path) },
                        label = { Text(path.displayName) }
                    )
                }
            }
        }

        // Sort Selector
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WatchSortMode.entries) { mode ->
                    FilterChip(
                        selected = state.sortMode == mode,
                        onClick = { vm.selectSort(mode) },
                        label = { Text(mode.displayName) }
                    )
                }
            }
        }

        // Path Progress Header
        state.summary?.let { sum ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(sum.pathType.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${sum.completedTitles}/${sum.totalTitles} completed",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { sum.completionPercent },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Est. ${formatMinutesReadable(sum.estimatedMinutesWatched)} watched · ${formatMinutesReadable(sum.estimatedMinutesRemaining)} remaining",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Timeline Entries
        items(state.entries, key = { it.item.id }) { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clickable { onOpenDetail(entry.item.id) },
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Timeline Rail
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(30.dp).fillMaxHeight()
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(
                                when {
                                    entry.isCompleted -> Color(0xFF34D399)
                                    entry.isMainPath -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (entry.isCompleted) {
                            Icon(Icons.Rounded.Check, contentDescription = "Completed", tint = Color.Black, modifier = Modifier.size(16.dp))
                        } else {
                            Text(
                                text = entry.sequenceNumber.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .weight(1f)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }

                // Entry Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PosterArtwork(item = entry.item, modifier = Modifier.width(62.dp), cornerRadiusDp = 10)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = entry.item.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${entry.item.releaseYear} · ${entry.item.contentType.displayName} · ${entry.item.mcuPhase?.displayName ?: entry.item.universe.designation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            RelevanceTierBadge(tier = entry.item.relevanceTier, compact = true)
                            if (entry.unwatchedPrerequisiteTitles.isNotEmpty() && !entry.isCompleted) {
                                Text(
                                    text = "Recommended before: ${entry.unwatchedPrerequisiteTitles.take(2).joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
