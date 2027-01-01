package com.beyond.companion.domain.engine

import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.ContentType
import com.beyond.companion.domain.model.EpisodeProgress
import com.beyond.companion.domain.model.McuPhase
import com.beyond.companion.domain.model.RelevanceTier
import com.beyond.companion.domain.model.Saga
import com.beyond.companion.domain.model.Universe
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.WatchPathType
import com.beyond.companion.domain.model.WatchStatus

data class CatalogFilterState(
    val query: String = "",
    val phases: Set<McuPhase> = emptySet(),
    val sagas: Set<Saga> = emptySet(),
    val universes: Set<Universe> = emptySet(),
    val franchises: Set<String> = emptySet(),
    val tiers: Set<RelevanceTier> = emptySet(),
    val contentTypes: Set<ContentType> = emptySet(),
    val watchStatuses: Set<WatchStatus> = emptySet(),
    val releaseYear: Int? = null,
    val watchPath: WatchPathType? = null
) {
    val activeFilterCount: Int
        get() = phases.size + sagas.size + universes.size + franchises.size +
            tiers.size + contentTypes.size + watchStatuses.size +
            (if (releaseYear != null) 1 else 0) + (if (watchPath != null) 1 else 0)

    fun clearAll(): CatalogFilterState = CatalogFilterState(query = query)
}

object CatalogFilterEngine {

    fun filter(
        catalog: List<ContentItem>,
        state: CatalogFilterState,
        progressMap: Map<String, UserProgress>,
        episodeMap: Map<String, EpisodeProgress>
    ): List<ContentItem> {
        val q = state.query.trim().lowercase()

        return catalog.filter { item ->
            if (q.isNotEmpty()) {
                val matchesQuery = item.title.lowercase().contains(q) ||
                    (item.alternativeTitle?.lowercase()?.contains(q) == true) ||
                    item.franchise.lowercase().contains(q) ||
                    item.universe.displayName.lowercase().contains(q) ||
                    item.universe.designation.lowercase().contains(q) ||
                    (item.mcuPhase?.displayName?.lowercase()?.contains(q) == true) ||
                    item.contentType.displayName.lowercase().contains(q) ||
                    item.importantCharacters.any { it.lowercase().contains(q) }
                if (!matchesQuery) return@filter false
            }

            if (state.phases.isNotEmpty() && item.mcuPhase !in state.phases) return@filter false
            if (state.sagas.isNotEmpty() && item.saga !in state.sagas) return@filter false
            if (state.universes.isNotEmpty() && item.universe !in state.universes) return@filter false
            if (state.franchises.isNotEmpty() && item.franchise !in state.franchises) return@filter false
            if (state.tiers.isNotEmpty() && item.relevanceTier !in state.tiers) return@filter false
            if (state.contentTypes.isNotEmpty() && item.contentType !in state.contentTypes) return@filter false
            if (state.releaseYear != null && item.releaseYear != state.releaseYear) return@filter false

            if (state.watchPath != null) {
                val inPath = when (state.watchPath) {
                    WatchPathType.ESSENTIAL -> item.inEssentialPath
                    WatchPathType.EXPANDED -> item.inExpandedPath
                    WatchPathType.COMPLETIONIST -> item.inCompletionistPath
                }
                if (!inPath) return@filter false
            }

            if (state.watchStatuses.isNotEmpty()) {
                val effectiveStatus = if (item.isSeries) {
                    ProgressCalculator.calculateSeriesSnapshot(
                        item,
                        episodeMap,
                        progressMap[item.id]?.status ?: WatchStatus.NOT_STARTED
                    ).derivedStatus
                } else {
                    progressMap[item.id]?.status ?: WatchStatus.NOT_STARTED
                }
                if (effectiveStatus !in state.watchStatuses) return@filter false
            }

            true
        }
    }
}
