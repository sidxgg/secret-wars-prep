package com.beyond.companion.domain.engine

import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.EpisodeProgress
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.WatchStatus

data class SeriesProgressSnapshot(
    val watchedReleasedEpisodes: Int,
    val totalReleasedEpisodes: Int,
    val totalAllEpisodes: Int,
    val completionPercent: Float,
    val derivedStatus: WatchStatus,
    val nextUnwatchedEpisodeId: String?
)

object ProgressCalculator {

    fun calculateSeriesSnapshot(
        item: ContentItem,
        episodeProgressMap: Map<String, EpisodeProgress>,
        existingStatus: WatchStatus
    ): SeriesProgressSnapshot {
        val released = item.releasedEpisodes
        val totalAll = item.totalEpisodesCount
        if (released.isEmpty()) {
            return SeriesProgressSnapshot(
                watchedReleasedEpisodes = 0,
                totalReleasedEpisodes = 0,
                totalAllEpisodes = totalAll,
                completionPercent = 0f,
                derivedStatus = if (existingStatus == WatchStatus.PLANNED) WatchStatus.PLANNED else WatchStatus.NOT_STARTED,
                nextUnwatchedEpisodeId = null
            )
        }

        val watchedCount = released.count { ep -> episodeProgressMap[ep.id]?.isWatched == true }
        val percent = (watchedCount.toFloat() / released.size.toFloat()).coerceIn(0f, 1f)
        val nextUnwatched = released.firstOrNull { ep -> episodeProgressMap[ep.id]?.isWatched != true }?.id

        val derivedStatus = when {
            watchedCount == 0 -> when (existingStatus) {
                WatchStatus.PLANNED -> WatchStatus.PLANNED
                WatchStatus.PAUSED -> WatchStatus.PAUSED
                else -> WatchStatus.NOT_STARTED
            }
            watchedCount < released.size -> when (existingStatus) {
                WatchStatus.PAUSED -> WatchStatus.PAUSED
                WatchStatus.REWATCHING -> WatchStatus.REWATCHING
                else -> WatchStatus.IN_PROGRESS
            }
            else -> if (existingStatus == WatchStatus.REWATCHING) WatchStatus.REWATCHING else WatchStatus.WATCHED
        }

        return SeriesProgressSnapshot(
            watchedReleasedEpisodes = watchedCount,
            totalReleasedEpisodes = released.size,
            totalAllEpisodes = totalAll,
            completionPercent = percent,
            derivedStatus = derivedStatus,
            nextUnwatchedEpisodeId = nextUnwatched
        )
    }

    fun calculateItemCompletionFraction(
        item: ContentItem,
        progress: UserProgress?,
        episodeProgressMap: Map<String, EpisodeProgress>
    ): Float {
        if (!item.isReleased) return 0f
        if (item.isSeries) {
            return calculateSeriesSnapshot(
                item = item,
                episodeProgressMap = episodeProgressMap,
                existingStatus = progress?.status ?: WatchStatus.NOT_STARTED
            ).completionPercent
        }
        return when (progress?.status) {
            WatchStatus.WATCHED, WatchStatus.REWATCHING -> 1f
            WatchStatus.IN_PROGRESS, WatchStatus.PAUSED -> 0.5f
            else -> 0f
        }
    }

    fun isEffectivelyCompleted(
        item: ContentItem,
        progress: UserProgress?,
        episodeProgressMap: Map<String, EpisodeProgress>
    ): Boolean {
        if (!item.isReleased) return false
        return if (item.isSeries) {
            val snap = calculateSeriesSnapshot(
                item,
                episodeProgressMap,
                progress?.status ?: WatchStatus.NOT_STARTED
            )
            snap.totalReleasedEpisodes > 0 && snap.watchedReleasedEpisodes == snap.totalReleasedEpisodes
        } else {
            progress?.status == WatchStatus.WATCHED || progress?.status == WatchStatus.REWATCHING
        }
    }

    fun estimatedWatchedMinutes(
        item: ContentItem,
        progress: UserProgress?,
        episodeProgressMap: Map<String, EpisodeProgress>
    ): Int {
        if (!item.isReleased) return 0
        return if (item.isSeries) {
            item.releasedEpisodes
                .filter { episodeProgressMap[it.id]?.isWatched == true }
                .sumOf { it.runtimeMinutes }
        } else {
            if (progress?.status == WatchStatus.WATCHED || progress?.status == WatchStatus.REWATCHING) {
                item.runtimeMinutes
            } else {
                0
            }
        }
    }
}
