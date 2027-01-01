package com.beyond.companion.ui.explore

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.beyond.companion.domain.model.WatchStatus
import com.beyond.companion.ui.components.PosterArtwork
import com.beyond.companion.ui.components.RelevanceTierBadge
import com.beyond.companion.ui.components.WatchStatusPill
import com.beyond.companion.ui.watchpath.WatchPathContent

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    repository: BeyondRepository,
    onOpenDetail: (String) -> Unit
) {
    var activeSegment by rememberSaveable { mutableIntStateOf(0) } // 0 = Catalogue, 1 = Watch Path

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 12.dp)
    ) {
        // Consolidated top rounded pill switcher: Catalogue vs Watch Path
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Catalogue", "Watch Path").forEachIndexed { idx, label ->
                    val selected = activeSegment == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable { activeSegment = idx },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (activeSegment == 1) {
            WatchPathContent(
                repository = repository,
                onOpenDetail = onOpenDetail
            )
            return
        }

        val vm: ExploreViewModel = viewModel(factory = ExploreViewModel.factory(repository))
        val state by vm.uiState.collectAsStateWithLifecycle()
        var showFilterSheet by rememberSaveable { mutableStateOf(false) }

        // Search pill + filter pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = state.filterState.query,
                onValueChange = vm::updateQuery,
                placeholder = { Text("Search titles, characters, universes…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.filterState.query.isNotEmpty()) {
                        IconButton(onClick = { vm.updateQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            )
            FilledTonalIconButton(
                onClick = { showFilterSheet = true },
                shape = CircleShape,
                modifier = Modifier.size(52.dp)
            ) {
                Icon(Icons.Rounded.FilterList, contentDescription = "Filters")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Rounded layout mode pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(BrowseLayoutMode.entries) { mode ->
                FilterChip(
                    selected = state.layoutMode == mode,
                    onClick = { vm.setLayout(mode) },
                    label = { Text(mode.displayName) },
                    shape = CircleShape
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Showing ${state.items.size} of ${state.totalCatalogCount} productions",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (state.filterState.activeFilterCount > 0) {
                Text(
                    text = "Reset filters",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { vm.clearFilters() }
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        when (state.layoutMode) {
            BrowseLayoutMode.POSTER_GRID -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 112.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.items, key = { it.id }) { item ->
                        val status = state.progressMap[item.id]?.status ?: WatchStatus.NOT_STARTED
                        PosterGridItem(
                            item = item,
                            status = status,
                            onClick = { onOpenDetail(item.id) }
                        )
                    }
                }
            }

            BrowseLayoutMode.COMPACT_LIST -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.items, key = { it.id }) { item ->
                        val status = state.progressMap[item.id]?.status ?: WatchStatus.NOT_STARTED
                        CompactCatalogRow(
                            item = item,
                            status = status,
                            onClick = { onOpenDetail(item.id) }
                        )
                    }
                }
            }

            BrowseLayoutMode.PHASE_GROUPED, BrowseLayoutMode.UNIVERSE_GROUPED, BrowseLayoutMode.RECOMMENDED_PATH -> {
                val grouped: Map<String, List<ContentItem>> = when (state.layoutMode) {
                    BrowseLayoutMode.PHASE_GROUPED -> state.items.groupBy { it.mcuPhase?.displayName ?: "Multiverse / Other" }
                    BrowseLayoutMode.UNIVERSE_GROUPED -> state.items.groupBy { "${it.universe.displayName} (${it.universe.designation})" }
                    else -> state.items.groupBy { it.relevanceTier.displayName }
                }

                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    grouped.forEach { (header, groupItems) ->
                        item(key = "hdr_$header") {
                            Text(
                                text = "$header (${groupItems.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        items(groupItems, key = { it.id }) { item ->
                            val status = state.progressMap[item.id]?.status ?: WatchStatus.NOT_STARTED
                            CompactCatalogRow(
                                item = item,
                                status = status,
                                onClick = { onOpenDetail(item.id) }
                            )
                        }
                    }
                }
            }
        }

        if (showFilterSheet) {
            ModalBottomSheet(
                onDismissRequest = { showFilterSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Text("Filter Catalogue", style = MaterialTheme.typography.headlineSmall)
                    }
                    item {
                        Text("Relevance Tier", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            RelevanceTier.entries.forEach { tier ->
                                FilterChip(
                                    selected = tier in state.filterState.tiers,
                                    onClick = { vm.toggleTier(tier) },
                                    label = { Text(tier.shortLabel) },
                                    shape = CircleShape
                                )
                            }
                        }
                    }
                    item {
                        Text("Watch Status", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            WatchStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = st in state.filterState.watchStatuses,
                                    onClick = { vm.toggleStatus(st) },
                                    label = { Text(st.displayName) },
                                    shape = CircleShape
                                )
                            }
                        }
                    }
                    item {
                        Text("Format", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ContentType.entries.forEach { ct ->
                                FilterChip(
                                    selected = ct in state.filterState.contentTypes,
                                    onClick = { vm.toggleContentType(ct) },
                                    label = { Text(ct.displayName) },
                                    shape = CircleShape
                                )
                            }
                        }
                    }
                    item {
                        Text("Universe", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Universe.entries.forEach { u ->
                                FilterChip(
                                    selected = u in state.filterState.universes,
                                    onClick = { vm.toggleUniverse(u) },
                                    label = { Text(u.designation) },
                                    shape = CircleShape
                                )
                            }
                        }
                    }
                    item {
                        Text("MCU Phase", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            McuPhase.entries.forEach { phase ->
                                FilterChip(
                                    selected = phase in state.filterState.phases,
                                    onClick = { vm.togglePhase(phase) },
                                    label = { Text(phase.displayName) },
                                    shape = CircleShape
                                )
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { vm.clearFilters() },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Clear All")
                            }
                            Button(
                                onClick = { showFilterSheet = false },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Apply")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterGridItem(
    item: ContentItem,
    status: WatchStatus,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box {
            PosterArtwork(item = item, modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp)
            if (status == WatchStatus.WATCHED) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Watched",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(4.dp).size(16.dp)
                    )
                }
            }
        }
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        RelevanceTierBadge(tier = item.relevanceTier, compact = true)
    }
}

@Composable
private fun CompactCatalogRow(
    item: ContentItem,
    status: WatchStatus,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PosterArtwork(item = item, modifier = Modifier.width(62.dp), cornerRadius = 14.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.releaseYear} · ${item.contentType.displayName} · ${item.universe.designation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
