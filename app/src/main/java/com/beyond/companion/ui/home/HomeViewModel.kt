package com.beyond.companion.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beyond.companion.data.remote.SyncStatus
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.engine.AnalyticsEngine
import com.beyond.companion.domain.engine.ProgressCalculator
import com.beyond.companion.domain.engine.WatchPathEngine
import com.beyond.companion.domain.engine.WatchPathEntry
import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.PathProgressSummary
import com.beyond.companion.domain.model.RelevanceTier
import com.beyond.companion.domain.model.Universe
import com.beyond.companion.domain.model.WatchPathType
import com.beyond.companion.domain.model.WatchStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class HomeUiState(
    val userName: String? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
    val daysUntilSecretWars: Long = 0L,
    val secretWarsReleaseLabel: String = "Dec 17, 2027",
    val selectedPath: WatchPathType = WatchPathType.ESSENTIAL,
    val essentialSummary: PathProgressSummary? = null,
    val overallSummary: PathProgressSummary? = null,
    val continueWatching: List<Pair<ContentItem, Float>> = emptyList(),
    val nextMission: WatchPathEntry? = null,
    val universes: List<Pair<Universe, Int>> = emptyList(),
    val recentlyUpdated: List<ContentItem> = emptyList(),
    val optionalDiscoveries: List<ContentItem> = emptyList()
)

class HomeViewModel(private val repository: BeyondRepository) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        repository.catalog,
        repository.progressMap,
        repository.episodeProgressMap,
        repository.preferences,
        repository.authState
    ) { catalog, progressMap, episodeMap, prefs, auth ->
        val analytics = AnalyticsEngine.compute(
            catalog = catalog,
            selectedPath = prefs.preferredWatchPath,
            progressMap = progressMap,
            episodeMap = episodeMap,
            history = emptyList()
        )

        val continueWatching = catalog.mapNotNull { item ->
            val p = progressMap[item.id]
            val frac = ProgressCalculator.calculateItemCompletionFraction(item, p, episodeMap)
            val done = ProgressCalculator.isEffectivelyCompleted(item, p, episodeMap)
            if (!done && (frac > 0f || p?.status == WatchStatus.IN_PROGRESS || p?.status == WatchStatus.REWATCHING)) {
                item to frac
            } else null
        }.take(6)

        val nextMission = WatchPathEngine.nextRecommendedMission(
            catalog = catalog,
            pathType = prefs.preferredWatchPath,
            progressMap = progressMap,
            episodeMap = episodeMap
        )

        val universes = Universe.entries.mapNotNull { u ->
            val count = catalog.count { it.universe == u }
            if (count > 0) u to count else null
        }

        val catalogById = catalog.associateBy { it.id }
        val recent = progressMap.values
            .filter { it.updatedAtMillis > 0L }
            .sortedByDescending { it.updatedAtMillis }
            .mapNotNull { catalogById[it.contentId] }
            .take(5)

        val optional = catalog.filter {
            (it.relevanceTier == RelevanceTier.TIER_3_OPTIONAL_CONTEXT ||
                it.relevanceTier == RelevanceTier.TIER_4_BONUS_COMPLETIONIST) &&
                !ProgressCalculator.isEffectivelyCompleted(it, progressMap[it.id], episodeMap)
        }.take(6)

        val releaseDate = runCatching { LocalDate.parse(repository.catalogMetadata.targetEventReleaseDate) }
            .getOrDefault(LocalDate.of(2027, 12, 17))
        val daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), releaseDate).coerceAtLeast(0L)

        HomeUiState(
            userName = auth.displayName,
            syncStatus = repository.syncStatus.value,
            daysUntilSecretWars = daysLeft,
            selectedPath = prefs.preferredWatchPath,
            essentialSummary = analytics.essentialPathSummary,
            overallSummary = analytics.catalogueWideSummary,
            continueWatching = continueWatching,
            nextMission = nextMission,
            universes = universes,
            recentlyUpdated = recent,
            optionalDiscoveries = optional
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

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
