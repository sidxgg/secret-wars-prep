package com.beyond.companion.domain.engine

import com.beyond.companion.domain.model.AnalyticsSummary
import com.beyond.companion.domain.model.BreakdownStat
import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.ContentType
import com.beyond.companion.domain.model.EpisodeProgress
import com.beyond.companion.domain.model.McuPhase
import com.beyond.companion.domain.model.MonthlyActivityPoint
import com.beyond.companion.domain.model.PathProgressSummary
import com.beyond.companion.domain.model.RelevanceTier
import com.beyond.companion.domain.model.Saga
import com.beyond.companion.domain.model.Universe
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.ViewingHistoryEntry
import com.beyond.companion.domain.model.WatchPathType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object AnalyticsEngine {

    private val ymFormatter = DateTimeFormatter.ofPattern("yyyy-MM")
    private val labelFormatter = DateTimeFormatter.ofPattern("MMM yy")

    fun compute(
        catalog: List<ContentItem>,
        selectedPath: WatchPathType,
        progressMap: Map<String, UserProgress>,
        episodeMap: Map<String, EpisodeProgress>,
        history: List<ViewingHistoryEntry>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): AnalyticsSummary {
        val releasedCatalog = catalog.filter { it.isReleased }

        fun summarize(items: List<ContentItem>, pathType: WatchPathType): PathProgressSummary {
            val released = items.filter { it.isReleased }
            var completed = 0
            var inProgress = 0
            var watchedMin = 0
            var totalMin = 0

            for (item in released) {
                val p = progressMap[item.id]
                val isDone = ProgressCalculator.isEffectivelyCompleted(item, p, episodeMap)
                val frac = ProgressCalculator.calculateItemCompletionFraction(item, p, episodeMap)
                if (isDone) completed++
                else if (frac > 0f) inProgress++

                watchedMin += ProgressCalculator.estimatedWatchedMinutes(item, p, episodeMap)
                totalMin += item.estimatedTotalRuntimeMinutes
            }

            val total = released.size
            val unwatched = (total - completed - inProgress).coerceAtLeast(0)
            val pct = if (total == 0) 0f else completed.toFloat() / total.toFloat()

            return PathProgressSummary(
                pathType = pathType,
                totalTitles = total,
                completedTitles = completed,
                inProgressTitles = inProgress,
                unwatchedTitles = unwatched,
                completionPercent = pct,
                estimatedMinutesWatched = watchedMin,
                estimatedMinutesRemaining = (totalMin - watchedMin).coerceAtLeast(0)
            )
        }

        val selectedSummary = summarize(WatchPathEngine.filterForPath(catalog, selectedPath), selectedPath)
        val essentialSummary = summarize(WatchPathEngine.filterForPath(catalog, WatchPathType.ESSENTIAL), WatchPathType.ESSENTIAL)
        val wideSummary = summarize(catalog, WatchPathType.COMPLETIONIST)

        val allReleasedEpisodes = releasedCatalog.filter { it.isSeries }.flatMap { it.releasedEpisodes }
        val completedEpisodes = allReleasedEpisodes.count { episodeMap[it.id]?.isWatched == true }

        fun <K> breakdown(groups: Map<K, List<ContentItem>>, labelOf: (K) -> String): List<BreakdownStat> {
            return groups.mapNotNull { (key, list) ->
                val rel = list.filter { it.isReleased }
                if (rel.isEmpty()) return@mapNotNull null
                val done = rel.count { ProgressCalculator.isEffectivelyCompleted(it, progressMap[it.id], episodeMap) }
                BreakdownStat(
                    label = labelOf(key),
                    completed = done,
                    total = rel.size,
                    percent = done.toFloat() / rel.size.toFloat()
                )
            }
        }

        val phaseBreakdown = McuPhase.entries.mapNotNull { phase ->
            val list = releasedCatalog.filter { it.mcuPhase == phase }
            if (list.isEmpty()) return@mapNotNull null
            val done = list.count { ProgressCalculator.isEffectivelyCompleted(it, progressMap[it.id], episodeMap) }
            BreakdownStat(phase.displayName, done, list.size, done.toFloat() / list.size.toFloat())
        }

        val sagaBreakdown = Saga.entries.mapNotNull { saga ->
            val list = releasedCatalog.filter { it.saga == saga }
            if (list.isEmpty()) return@mapNotNull null
            val done = list.count { ProgressCalculator.isEffectivelyCompleted(it, progressMap[it.id], episodeMap) }
            BreakdownStat(saga.displayName, done, list.size, done.toFloat() / list.size.toFloat())
        }

        val universeBreakdown = breakdown(releasedCatalog.groupBy { it.universe }) { it.displayName }
            .sortedByDescending { it.completed }

        val franchiseBreakdown = breakdown(releasedCatalog.groupBy { it.franchise }) { it }
            .sortedByDescending { it.total }
            .take(8)

        val formatBreakdown = ContentType.entries.mapNotNull { type ->
            val list = releasedCatalog.filter { it.contentType == type }
            if (list.isEmpty()) return@mapNotNull null
            val done = list.count { ProgressCalculator.isEffectivelyCompleted(it, progressMap[it.id], episodeMap) }
            BreakdownStat(type.displayName, done, list.size, done.toFloat() / list.size.toFloat())
        }

        val tierBreakdown = RelevanceTier.entries.mapNotNull { tier ->
            val list = releasedCatalog.filter { it.relevanceTier == tier }
            if (list.isEmpty()) return@mapNotNull null
            val done = list.count { ProgressCalculator.isEffectivelyCompleted(it, progressMap[it.id], episodeMap) }
            BreakdownStat("${tier.shortLabel}: ${tier.displayName}", done, list.size, done.toFloat() / list.size.toFloat())
        }

        val monthlyActivity = history
            .filter { it.eventType == "COMPLETED" || it.eventType == "EPISODE_WATCHED" || it.eventType == "REWATCH_COMPLETED" }
            .groupBy { entry ->
                Instant.ofEpochMilli(entry.timestampMillis).atZone(zoneId).format(ymFormatter)
            }
            .toSortedMap()
            .entries
            .toList()
            .takeLast(6)
            .map { (ym, entries) ->
                val sampleInstant = Instant.ofEpochMilli(entries.first().timestampMillis).atZone(zoneId)
                MonthlyActivityPoint(
                    yearMonth = ym,
                    label = sampleInstant.format(labelFormatter),
                    completions = entries.size
                )
            }

        val mostExploredUniverse = universeBreakdown.firstOrNull { it.completed > 0 }?.label
        val mostCompletedFormat = formatBreakdown.maxByOrNull { it.completed }?.takeIf { it.completed > 0 }?.label

        val catalogById = catalog.associateBy { it.id }
        val ratedPairs = progressMap.values
            .mapNotNull { p ->
                val rating = p.personalRating ?: return@mapNotNull null
                val item = catalogById[p.contentId] ?: return@mapNotNull null
                item to rating
            }
            .sortedByDescending { it.second }

        val avgRating = if (ratedPairs.isEmpty()) null else {
            ratedPairs.map { it.second }.average().toFloat()
        }

        val recentlyCompleted = progressMap.values
            .mapNotNull { p ->
                val ts = p.completedAtMillis ?: return@mapNotNull null
                val item = catalogById[p.contentId] ?: return@mapNotNull null
                item to ts
            }
            .sortedByDescending { it.second }
            .take(8)

        return AnalyticsSummary(
            selectedPathSummary = selectedSummary,
            essentialPathSummary = essentialSummary,
            catalogueWideSummary = wideSummary,
            completedEpisodes = completedEpisodes,
            totalReleasedEpisodes = allReleasedEpisodes.size,
            phaseBreakdown = phaseBreakdown,
            sagaBreakdown = sagaBreakdown,
            universeBreakdown = universeBreakdown,
            franchiseBreakdown = franchiseBreakdown,
            formatBreakdown = formatBreakdown,
            tierBreakdown = tierBreakdown,
            monthlyActivity = monthlyActivity,
            mostExploredUniverse = mostExploredUniverse,
            mostCompletedFormat = mostCompletedFormat,
            averagePersonalRating = avgRating,
            highestRatedItems = ratedPairs.take(5),
            recentlyCompleted = recentlyCompleted
        )
    }
}
