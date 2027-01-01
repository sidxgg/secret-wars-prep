package com.beyond.companion.ui.explore

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.model.BrowseLayoutMode
import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.ContentType
import com.beyond.companion.domain.model.McuPhase
import com.beyond.companion.domain.model.RelevanceTier
import com.beyond.companion.domain.model.Universe
import com.beyond.companion.domain.model.WatchPathType
import com.beyond.companion.domain.model.WatchStatus
import com.beyond.companion.ui.components.EmptyStateCard
import com.beyond.companion.ui.components.PosterArtwork
import com.beyond.companion.ui.components.RelevanceTierBadge
import com.beyond.companion.ui.components.WatchStatusPill

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    repository: BeyondRepository,
    windowWidthSizeClass: WindowWidthSizeClass,
    onOpenDetail: (String) -> Unit
) {
    val vm: ExploreViewModel = viewModel(factory = ExploreViewModel.factory(repository))
    val state by vm.uiState.collectAsStateWithLifecycle()
    var showFilterSheet by remember { mutableStateOf(false) }

    val minColumnWidth = when (windowWidthSizeClass) {
        WindowWidthSizeClass.Compact -> 136.dp
        WindowWidthSizeClass.Medium -> 156.dp
        else -> 176.dp
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search Bar & Filter Trigger
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.filterState.query,
                onValueChange = vm::updateQuery,
                placeholder = { Text("Search titles, characters, universes...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.filterState.query.isNotEmpty()) {
                        IconButton(onClick = { vm.updateQuery("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { showFilterSheet = true }) {
                Icon(Icons.Rounded.FilterList, contentDescription = "Filter catalogue")
            }
        }

        // Layout Mode Selector
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(BrowseLayoutMode.entries) { mode ->
                FilterChip(
                    selected = state.layoutMode == mode,
                    onClick = { vm.setLayout(mode) },
                    label = { Text(mode.displayName) }
                )
            }
        }

        // Active Filter Summary
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Showing ${state.items.size} of ${state.totalCatalogCount} productions",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (state.filterState.activeFilterCount > 0) {
                TextButton(onClick = vm::clearFilters) {
                    Text("Clear filters (${state.filterState.activeFilterCount})")
                }
            }
        }

        if (state.items.isEmpty()) {
            EmptyStateCard(
                title = "No matching productions",
                subtitle = "Try broadening your search terms or clearing active filters.",
                actionLabel = "Clear All Filters",
                onAction = {
                    vm.updateQuery("")
                    vm.clearFilters()
                },
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        } else {
            when (state.layoutMode) {
                BrowseLayoutMode.POSTER_GRID -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minColumnWidth),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(state.items, key = { it.id }) { item ->
                            Column(
                                modifier = Modifier.clickable { onOpenDetail(item.id) },
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PosterArtwork(item = item, modifier = Modifier.fillMaxWidth())
                                Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                RelevanceTierBadge(tier = item.relevanceTier, compact = true)
                            }
                        }
                    }
                }

                BrowseLayoutMode.COMPACT_LIST, BrowseLayoutMode.RECOMMENDED_PATH -> {
                    val ordered = if (state.layoutMode == BrowseLayoutMode.RECOMMENDED_PATH) {
                        state.items.sortedBy { it.recommendedOrder }
                    } else state.items
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(ordered, key = { it.id }) { item ->
                            CompactContentRow(
                                item = item,
                                status = state.progressMap[item.id]?.status ?: WatchStatus.NOT_STARTED,
                                onClick = { onOpenDetail(item.id) }
                            )
                        }
                    }
                }

                BrowseLayoutMode.PHASE_GROUPED -> {
                    val grouped = state.items.groupBy { it.mcuPhase?.displayName ?: "Non-MCU / Legacy & Animation" }
                    GroupedBrowseList(grouped, state.progressMap, onOpenDetail, Modifier.weight(1f))
                }

                BrowseLayoutMode.UNIVERSE_GROUPED -> {
                    val grouped = state.items.groupBy { "${it.universe.displayName} (${it.universe.designation})" }
                    GroupedBrowseList(grouped, state.progressMap, onOpenDetail, Modifier.weight(1f))
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Filter Catalogue", style = MaterialTheme.typography.headlineSmall)
                    TextButton(onClick = vm::clearFilters) { Text("Clear all") }
                }

                Text("Relevance Tier", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RelevanceTier.entries.forEach { t ->
                        FilterChip(
                            selected = t in state.filterState.tiers,
                            onClick = { vm.toggleTier(t) },
                            label = { Text(t.displayName) }
                        )
                    }
                }

                Text("Watch Path Membership", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WatchPathType.entries.forEach { p ->
                        FilterChip(
                            selected = state.filterState.watchPath == p,
                            onClick = { vm.setWatchPathFilter(if (state.filterState.watchPath == p) null else p) },
                            label = { Text(p.displayName) }
                        )
                    }
                }

                Text("MCU Phase", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    McuPhase.entries.forEach { phase ->
                        FilterChip(
                            selected = phase in state.filterState.phases,
                            onClick = { vm.togglePhase(phase) },
                            label = { Text(phase.displayName) }
                        )
                    }
                }

                Text("Universe", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Universe.entries.forEach { u ->
                        FilterChip(
                            selected = u in state.filterState.universes,
                            onClick = { vm.toggleUniverse(u) },
                            label = { Text(u.displayName) }
                        )
                    }
                }

                Text("Content Format", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ContentType.entries.forEach { type ->
                        FilterChip(
                            selected = type in state.filterState.contentTypes,
                            onClick = { vm.toggleContentType(type) },
                            label = { Text(type.displayName) }
                        )
                    }
                }

                Text("Watch Status", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WatchStatus.entries.forEach { st ->
                        FilterChip(
                            selected = st in state.filterState.watchStatuses,
                            onClick = { vm.toggleStatus(st) },
                            label = { Text(st.displayName) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactContentRow(
    item: ContentItem,
    status: WatchStatus,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PosterArtwork(item = item, modifier = Modifier.width(60.dp), cornerRadiusDp = 10)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${item.releaseYear} · ${item.contentType.displayName} · ${item.mcuPhase?.displayName ?: item.universe.designation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RelevanceTierBadge(tier = item.relevanceTier, compact = true)
                    if (status != WatchStatus.NOT_STARTED) {
                        WatchStatusPill(status = status)
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupedBrowseList(
    grouped: Map<String, List<ContentItem>>,
    progressMap: Map<String, com.beyond.companion.domain.model.UserProgress>,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
    ) {
        grouped.forEach { (header, items) ->
            item(key = "hdr_$header") {
                Text(
                    text = "$header (${items.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            items(items, key = { it.id }) { item ->
                CompactContentRow(
                    item = item,
                    status = progressMap[item.id]?.status ?: WatchStatus.NOT_STARTED,
                    onClick = { onOpenDetail(item.id) }
                )
            }
        }
    }
}
