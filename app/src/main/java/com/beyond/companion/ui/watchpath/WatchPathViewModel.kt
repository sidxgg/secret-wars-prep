package com.beyond.companion.ui.watchpath

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.engine.AnalyticsEngine
import com.beyond.companion.domain.engine.WatchPathEngine
import com.beyond.companion.domain.engine.WatchPathEntry
import com.beyond.companion.domain.model.PathProgressSummary
import com.beyond.companion.domain.model.WatchPathType
import com.beyond.companion.domain.model.WatchSortMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WatchPathUiState(
    val selectedPath: WatchPathType = WatchPathType.ESSENTIAL,
    val sortMode: WatchSortMode = WatchSortMode.RECOMMENDED,
    val summary: PathProgressSummary? = null,
    val entries: List<WatchPathEntry> = emptyList()
)

class WatchPathViewModel(private val repository: BeyondRepository) : ViewModel() {

    private val sortFlow = MutableStateFlow(WatchSortMode.RECOMMENDED)
    private val overridePathFlow = MutableStateFlow<WatchPathType?>(null)

    val uiState: StateFlow<WatchPathUiState> = combine(
        repository.catalog,
        repository.progressMap,
        repository.episodeProgressMap,
        repository.preferences,
        combine(sortFlow, overridePathFlow) { s, p -> s to p }
    ) { catalog, progressMap, episodeMap, prefs, (sort, overridePath) ->
        val activePath = overridePath ?: prefs.preferredWatchPath
        val entries = WatchPathEngine.buildOrderedEntries(
            catalog = catalog,
            pathType = activePath,
            sortMode = sort,
            progressMap = progressMap,
            episodeMap = episodeMap
        )
        val summary = AnalyticsEngine.compute(
            catalog = catalog,
            selectedPath = activePath,
            progressMap = progressMap,
            episodeMap = episodeMap,
            history = emptyList()
        ).selectedPathSummary

        WatchPathUiState(
            selectedPath = activePath,
            sortMode = sort,
            summary = summary,
            entries = entries
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WatchPathUiState())

    fun selectPath(path: WatchPathType) {
        overridePathFlow.value = path
        viewModelScope.launch {
            repository.updatePreferences { it.copy(preferredWatchPath = path) }
        }
    }

    fun selectSort(mode: WatchSortMode) {
        sortFlow.value = mode
    }

    companion object {
        fun factory(repository: BeyondRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = WatchPathViewModel(repository) as T
        }
    }
}
