package com.beyond.companion.ui.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.engine.AnalyticsEngine
import com.beyond.companion.domain.engine.CatalogFilterEngine
import com.beyond.companion.domain.engine.CatalogFilterState
import com.beyond.companion.domain.engine.WatchPathEngine
import com.beyond.companion.domain.engine.WatchPathEntry
import com.beyond.companion.domain.model.ContentType
import com.beyond.companion.domain.model.McuPhase
import com.beyond.companion.domain.model.PathProgressSummary
import com.beyond.companion.domain.model.RelevanceTier
import com.beyond.companion.domain.model.Universe
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.WatchPathType
import com.beyond.companion.domain.model.WatchSortMode
import com.beyond.companion.domain.model.WatchStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExploreUiState(
    val selectedPath: WatchPathType = WatchPathType.ESSENTIAL,
    val sortMode: WatchSortMode = WatchSortMode.RECOMMENDED,
    val filterState: CatalogFilterState = CatalogFilterState(),
    val isGridView: Boolean = false,
    val entries: List<WatchPathEntry> = emptyList(),
    val progressMap: Map<String, UserProgress> = emptyMap(),
    val summary: PathProgressSummary? = null,
    val totalInPath: Int = 0
)

class ExploreViewModel(private val repository: BeyondRepository) : ViewModel() {

    private val filterFlow = MutableStateFlow(CatalogFilterState())
    private val sortFlow = MutableStateFlow(WatchSortMode.RECOMMENDED)
    private val overridePathFlow = MutableStateFlow<WatchPathType?>(null)
    private val gridFlow = MutableStateFlow(false)

    private val controlFlow = combine(filterFlow, sortFlow, overridePathFlow, gridFlow) { f, s, p, g ->
        ControlBundle(f, s, p, g)
    }

    val uiState: StateFlow<ExploreUiState> = combine(
        repository.catalog,
        repository.progressMap,
        repository.episodeProgressMap,
        repository.preferences,
        controlFlow
    ) { catalog, progressMap, episodeMap, prefs, controls ->
        val activePath = controls.overridePath ?: prefs.preferredWatchPath
        val baseCatalog = if (prefs.showUnreleasedTitles) catalog else catalog.filter { it.isReleased }

        // Build full watch-path entries first so sequence numbers & prerequisite hints stay accurate
        val allPathEntries = WatchPathEngine.buildOrderedEntries(
            catalog = baseCatalog,
            pathType = activePath,
            sortMode = controls.sortMode,
            progressMap = progressMap,
            episodeMap = episodeMap
        )

        // Apply search & filter criteria cleanly over the path entries
        val matchingIds = CatalogFilterEngine.filter(
            catalog = allPathEntries.map { it.item },
            state = controls.filterState,
            progressMap = progressMap,
            episodeMap = episodeMap
        ).map { it.id }.toSet()

        val filteredEntries = allPathEntries.filter { it.item.id in matchingIds }

        val summary = AnalyticsEngine.compute(
            catalog = baseCatalog,
            progressMap = progressMap,
            episodeMap = episodeMap,
            history = emptyList(),
            selectedPath = activePath
        ).selectedPathSummary

        ExploreUiState(
            selectedPath = activePath,
            sortMode = controls.sortMode,
            filterState = controls.filterState,
            isGridView = controls.isGrid,
            entries = filteredEntries,
            progressMap = progressMap,
            summary = summary,
            totalInPath = allPathEntries.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExploreUiState())

    private data class ControlBundle(
        val filterState: CatalogFilterState,
        val sortMode: WatchSortMode,
        val overridePath: WatchPathType?,
        val isGrid: Boolean
    )

    fun selectPath(path: WatchPathType) {
        overridePathFlow.value = path
        viewModelScope.launch { repository.updatePreferences { it.copy(preferredWatchPath = path) } }
    }

    fun selectSort(mode: WatchSortMode) { sortFlow.value = mode }
    fun toggleGridView() { gridFlow.value = !gridFlow.value }
    fun updateQuery(q: String) = filterFlow.update { it.copy(query = q) }
    fun clearFilters() = filterFlow.update { it.clearAll() }

    fun togglePhase(phase: McuPhase) = filterFlow.update { s ->
        s.copy(phases = if (phase in s.phases) s.phases - phase else s.phases + phase)
    }
    fun toggleUniverse(u: Universe) = filterFlow.update { s ->
        s.copy(universes = if (u in s.universes) s.universes - u else s.universes + u)
    }
    fun toggleTier(t: RelevanceTier) = filterFlow.update { s ->
        s.copy(tiers = if (t in s.tiers) s.tiers - t else s.tiers + t)
    }
    fun toggleContentType(ct: ContentType) = filterFlow.update { s ->
        s.copy(contentTypes = if (ct in s.contentTypes) s.contentTypes - ct else s.contentTypes + ct)
    }
    fun toggleStatus(st: WatchStatus) = filterFlow.update { s ->
        s.copy(watchStatuses = if (st in s.watchStatuses) s.watchStatuses - st else s.watchStatuses + st)
    }

    companion object {
        fun factory(repository: BeyondRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = ExploreViewModel(repository) as T
        }
    }
}
