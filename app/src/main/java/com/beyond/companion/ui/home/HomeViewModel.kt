package com.beyond.companion.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.engine.AnalyticsEngine
import com.beyond.companion.domain.engine.ProgressCalculator
import com.beyond.companion.domain.engine.WatchPathEngine
import com.beyond.companion.domain.engine.WatchPathEntry
import com.beyond.companion.domain.model.AnalyticsSummary
import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.Universe
import com.beyond.companion.domain.model.UserPreferences
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.WatchStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class HomeUiState(
    val displayName: String? = null,
    val daysUntilSecretWars: Long = 0L,
    val nextMission: WatchPathEntry? = null,
    val continueWatching: List<Pair<ContentItem, Float>> = emptyList(),
    val summary: AnalyticsSummary? = null,
    val universeCounts: List<Pair<Universe, Int>> = emptyList(),
    val preferredPathLabel: String = "Essential Path"
)

class HomeViewModel(private val repository: BeyondRepository) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        repository.catalog,
        repository.progressMap,
        repository.episodeProgressMap,
        repository.viewingHistory,
        repository.preferences
    ) { catalog, progressMap, episodeMap, history, prefs ->
        buildState(catalog, progressMap, episodeMap, history, prefs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private fun buildState(
        catalog: List<ContentItem>,
        progressMap: Map<String, UserProgress>,
        episodeMap: Map<String, com.beyond.companion.domain.model.EpisodeProgress>,
        history: List<com.beyond.companion.domain.model.ViewingHistoryEntry>,
        prefs: UserPreferences
    ): HomeUiState {
        val targetDate = runCatching { LocalDate.parse(repository.catalogMetadata.targetEventReleaseDate) }
            .getOrDefault(LocalDate.of(2027, 12, 17))
        val daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), targetDate).coerceAtLeast(0L)

        val nextMission = WatchPathEngine.nextRecommendedMission(
            catalog = catalog,
            pathType = prefs.preferredWatchPath,
            progressMap = progressMap,
            episodeMap = episodeMap
        )

        val continueWatching = catalog.mapNotNull { item ->
            val p = progressMap[item.id]
            val frac = ProgressCalculator.calculateItemCompletionFraction(item, p, episodeMap)
            val isInProgress = (p?.status == WatchStatus.IN_PROGRESS) || (frac > 0f && frac < 1f)
            if (isInProgress) item to frac else null
        }.take(6)

        val summary = AnalyticsEngine.compute(
            catalog = catalog,
            progressMap = progressMap,
            episodeMap = episodeMap,
            history = history,
            selectedPath = prefs.preferredWatchPath
        )

        val universeCounts = Universe.entries
            .map { u -> u to catalog.count { it.universe == u } }
            .filter { it.second > 0 }

        val authName = repository.authState.value.displayName
        val greetingName = authName?.takeIf { it.isNotBlank() }
            ?: prefs.localDisplayName.takeIf { it.isNotBlank() }

        return HomeUiState(
            displayName = greetingName,
            daysUntilSecretWars = daysLeft,
            nextMission = nextMission,
            continueWatching = continueWatching,
            summary = summary,
            universeCounts = universeCounts,
            preferredPathLabel = prefs.preferredWatchPath.displayName
        )
    }

    fun quickMarkWatched(contentId: String) {
        viewModelScope.launch {
            repository.setWatchStatus(contentId, WatchStatus.WATCHED)
        }
    }

    companion object {
        fun factory(repository: BeyondRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(repository) as T
        }
    }
}
