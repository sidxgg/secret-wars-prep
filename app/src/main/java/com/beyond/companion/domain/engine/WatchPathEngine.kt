package com.beyond.companion.domain.engine

import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.EpisodeProgress
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.WatchPathType
import com.beyond.companion.domain.model.WatchSortMode

data class WatchPathEntry(
    val sequenceNumber: Int,
    val item: ContentItem,
    val isMainPath: Boolean,
    val unwatchedPrerequisiteTitles: List<String>,
    val completionFraction: Float,
    val isCompleted: Boolean
)

object WatchPathEngine {

    fun filterForPath(catalog: List<ContentItem>, pathType: WatchPathType): List<ContentItem> {
        return when (pathType) {
            WatchPathType.ESSENTIAL -> catalog.filter { it.inEssentialPath }
            WatchPathType.EXPANDED -> catalog.filter { it.inExpandedPath }
            WatchPathType.COMPLETIONIST -> catalog.filter { it.inCompletionistPath }
        }
    }

    fun buildOrderedEntries(
        catalog: List<ContentItem>,
        pathType: WatchPathType,
        sortMode: WatchSortMode,
        progressMap: Map<String, UserProgress>,
        episodeMap: Map<String, EpisodeProgress>
    ): List<WatchPathEntry> {
        val byId = catalog.associateBy { it.id }
        val filtered = filterForPath(catalog, pathType)

        val sorted = when (sortMode) {
            WatchSortMode.RECOMMENDED -> filtered.sortedBy { it.recommendedOrder }
            WatchSortMode.RELEASE_DATE -> filtered.sortedBy { it.releaseDate }
            WatchSortMode.CHRONOLOGICAL -> filtered.sortedBy { it.chronologicalOrder }
            WatchSortMode.MCU_PHASE -> filtered.sortedWith(
                compareBy<ContentItem> { it.mcuPhase?.order ?: 99 }.thenBy { it.recommendedOrder }
            )
            WatchSortMode.UNIVERSE -> filtered.sortedWith(
                compareBy<ContentItem> { it.universe.ordinal }.thenBy { it.recommendedOrder }
            )
            WatchSortMode.IMPORTANCE -> filtered.sortedWith(
                compareBy<ContentItem> { it.relevanceTier.rank }.thenBy { it.recommendedOrder }
            )
            WatchSortMode.USER_PROGRESS -> filtered.sortedWith(
                compareBy<ContentItem> { item ->
                    val completed = ProgressCalculator.isEffectivelyCompleted(item, progressMap[item.id], episodeMap)
                    val frac = ProgressCalculator.calculateItemCompletionFraction(item, progressMap[item.id], episodeMap)
                    when {
                        !completed && frac > 0f -> 0 // In progress first
                        !completed -> 1              // Unwatched next
                        else -> 2                    // Completed last
                    }
                }.thenBy { it.recommendedOrder }
            )
        }

        return sorted.mapIndexed { index, item ->
            val unwatchedPrereqs = item.prerequisites.mapNotNull { prereqId ->
                val prereqItem = byId[prereqId] ?: return@mapNotNull null
                val done = ProgressCalculator.isEffectivelyCompleted(
                    prereqItem,
                    progressMap[prereqId],
                    episodeMap
                )
                if (!done) prereqItem.title else null
            }
            val fraction = ProgressCalculator.calculateItemCompletionFraction(
                item,
                progressMap[item.id],
                episodeMap
            )
            val completed = ProgressCalculator.isEffectivelyCompleted(
                item,
                progressMap[item.id],
                episodeMap
            )
            WatchPathEntry(
                sequenceNumber = index + 1,
                item = item,
                isMainPath = item.inEssentialPath,
                unwatchedPrerequisiteTitles = unwatchedPrereqs,
                completionFraction = fraction,
                isCompleted = completed
            )
        }
    }

    fun nextRecommendedMission(
        catalog: List<ContentItem>,
        pathType: WatchPathType,
        progressMap: Map<String, UserProgress>,
        episodeMap: Map<String, EpisodeProgress>
    ): WatchPathEntry? {
        val entries = buildOrderedEntries(
            catalog = catalog,
            pathType = pathType,
            sortMode = WatchSortMode.RECOMMENDED,
            progressMap = progressMap,
            episodeMap = episodeMap
        )
        return entries.firstOrNull { !it.isCompleted && it.item.isReleased }
            ?: entries.firstOrNull { !it.isCompleted }
    }
}
