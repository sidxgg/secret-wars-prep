package com.beyond.companion.domain.engine

import com.beyond.companion.domain.model.ComicProgress
import com.beyond.companion.domain.model.EpisodeProgress
import com.beyond.companion.domain.model.UserPreferences
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.ViewingHistoryEntry

object SyncConflictResolver {

    /**
     * Last-write-wins merge by updatedAtMillis, preserving non-empty personal notes
     * and favourites when timestamps tie or during guest-to-Google migration.
     */
    fun mergeProgress(
        local: List<UserProgress>,
        remote: List<UserProgress>
    ): List<UserProgress> {
        val result = LinkedHashMap<String, UserProgress>()
        for (item in remote) {
            result[item.contentId] = item
        }
        for (loc in local) {
            val rem = result[loc.contentId]
            if (rem == null) {
                result[loc.contentId] = loc
            } else if (loc.updatedAtMillis > rem.updatedAtMillis) {
                result[loc.contentId] = loc.copy(
                    notes = loc.notes.ifBlank { rem.notes },
                    personalRating = loc.personalRating ?: rem.personalRating
                )
            } else if (rem.updatedAtMillis > loc.updatedAtMillis) {
                result[loc.contentId] = rem.copy(
                    notes = rem.notes.ifBlank { loc.notes },
                    personalRating = rem.personalRating ?: loc.personalRating
                )
            } else {
                // Tie-breaker: preserve richer user data
                result[loc.contentId] = loc.copy(
                    isFavourite = loc.isFavourite || rem.isFavourite,
                    notes = if (loc.notes.length >= rem.notes.length) loc.notes else rem.notes,
                    personalRating = loc.personalRating ?: rem.personalRating,
                    completedAtMillis = maxOfNullable(loc.completedAtMillis, rem.completedAtMillis)
                )
            }
        }
        return result.values.toList()
    }

    fun mergeEpisodeProgress(
        local: List<EpisodeProgress>,
        remote: List<EpisodeProgress>
    ): List<EpisodeProgress> {
        val result = LinkedHashMap<String, EpisodeProgress>()
        for (r in remote) result[r.episodeId] = r
        for (l in local) {
            val r = result[l.episodeId]
            if (r == null || l.updatedAtMillis >= r.updatedAtMillis) {
                result[l.episodeId] = l
            }
        }
        return result.values.toList()
    }

    fun mergeViewingHistory(
        local: List<ViewingHistoryEntry>,
        remote: List<ViewingHistoryEntry>
    ): List<ViewingHistoryEntry> {
        val byId = LinkedHashMap<String, ViewingHistoryEntry>()
        (remote + local).forEach { byId[it.id] = it }
        return byId.values.sortedByDescending { it.timestampMillis }
    }

    fun mergeComicProgress(
        local: List<ComicProgress>,
        remote: List<ComicProgress>
    ): List<ComicProgress> {
        val result = LinkedHashMap<String, ComicProgress>()
        for (r in remote) result[r.comicId] = r
        for (l in local) {
            val r = result[l.comicId]
            if (r == null || l.updatedAtMillis >= r.updatedAtMillis) {
                result[l.comicId] = l
            }
        }
        return result.values.toList()
    }

    fun mergePreferences(local: UserPreferences, remote: UserPreferences?): UserPreferences {
        if (remote == null) return local
        return if (local.updatedAtMillis >= remote.updatedAtMillis) local else remote
    }

    private fun maxOfNullable(a: Long?, b: Long?): Long? = when {
        a == null -> b
        b == null -> a
        else -> maxOf(a, b)
    }
}
