package com.beyond.companion.ui.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.engine.CatalogFilterEngine
import com.beyond.companion.domain.engine.CatalogFilterState
import com.beyond.companion.domain.model.BrowseLayoutMode
import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.ContentType
import com.beyond.companion.domain.model.McuPhase
import com.beyond.companion.domain.model.RelevanceTier
import com.beyond.companion.domain.model.Saga
import com.beyond.companion.domain.model.Universe
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.WatchPathType
import com.beyond.companion.domain.model.WatchStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExploreUiState(
    val filterState: CatalogFilterState = CatalogFilterState(),
    val layoutMode: BrowseLayoutMode = BrowseLayoutMode.POSTER_GRID,
    val items: List<ContentItem> = emptyList(),
    val progressMap: Map<String, UserProgress> = emptyMap(),
    val totalCatalogCount: Int = 0
)

class ExploreViewModel(private val repository: BeyondRepository) : ViewModel() {

    private val filterFlow = MutableStateFlow(CatalogFilterState())
    private val layoutFlow = MutableStateFlow(BrowseLayoutMode.POSTER_GRID)

    val uiState: StateFlow<ExploreUiState> = combine(
        repository.catalog,
        repository.progressMap,
        repository.episodeProgressMap,
        filterFlow,
        layoutFlow
    ) { catalog, progressMap, episodeMap, filterState, layout ->
        val filtered = CatalogFilterEngine.filter(catalog, filterState, progressMap, episodeMap)
        ExploreUiState(
            filterState = filterState,
            layoutMode = layout,
            items = filtered,
            progressMap = progressMap,
            totalCatalogCount = catalog.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ExploreUiState())

    fun updateQuery(q: String) = filterFlow.update { it.copy(query = q) }
    fun setLayout(mode: BrowseLayoutMode) { layoutFlow.value = mode }
    fun clearFilters() = filterFlow.update { it.clearAll() }

    fun togglePhase(phase: McuPhase) = filterFlow.update { s ->
        s.copy(phases = if (phase in s.phases) s.phases - phase else s.phases + phase)
    }

    fun toggleSaga(saga: Saga) = filterFlow.update { s ->
        s.copy(sagas = if (saga in s.sagas) s.sagas - saga else s.sagas + saga)
    }

    fun toggleUniverse(u: Universe) = filterFlow.update { s ->
        s.copy(universes = if (u in s.universes) s.universes - u else s.universes + u)
    }

    fun toggleTier(t: RelevanceTier) = filterFlow.update { s ->
        s.copy(tiers = if (t in s.tiers) s.tiers - t else s.tiers + t)
    }

    fun toggleContentType(type: ContentType) = filterFlow.update { s ->
        s.copy(contentTypes = if (type in s.contentTypes) s.contentTypes - type else s.contentTypes + type)
    }

    fun toggleStatus(status: WatchStatus) = filterFlow.update { s ->
        s.copy(watchStatuses = if (status in s.watchStatuses) s.watchStatuses - status else s.watchStatuses + status)
    }

    fun setWatchPathFilter(path: WatchPathType?) = filterFlow.update { it.copy(watchPath = path) }

    fun quickToggleWatched(item: ContentItem) {
        viewModelScope.launch {
            val current = uiState.value.progressMap[item.id]?.status ?: WatchStatus.NOT_STARTED
            val next = if (current == WatchStatus.WATCHED) WatchStatus.NOT_STARTED else WatchStatus.WATCHED
            repository.setWatchStatus(item.id, next)
        }
    }

    companion object {
        fun factory(repository: BeyondRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = ExploreViewModel(repository) as T
        }
    }
}
