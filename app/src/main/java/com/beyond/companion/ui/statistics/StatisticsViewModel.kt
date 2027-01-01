package com.beyond.companion.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.engine.AnalyticsEngine
import com.beyond.companion.domain.model.AnalyticsSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class StatisticsViewModel(repository: BeyondRepository) : ViewModel() {

    val summary: StateFlow<AnalyticsSummary?> = combine(
        repository.catalog,
        repository.progressMap,
        repository.episodeProgressMap,
        repository.viewingHistory,
        repository.preferences
    ) { catalog, progressMap, episodeMap, history, prefs ->
        AnalyticsEngine.compute(
            catalog = catalog,
            selectedPath = prefs.preferredWatchPath,
            progressMap = progressMap,
            episodeMap = episodeMap,
            history = history
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    companion object {
        fun factory(repository: BeyondRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = StatisticsViewModel(repository) as T
        }
    }
}
