package com.beyond.companion

import com.beyond.companion.domain.engine.ProgressCalculator
import com.beyond.companion.domain.model.EpisodeProgress
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.WatchStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressCalculatorTest {

    @Test
    fun seriesWithUnreleasedEpisodes_calculatesProgressOnlyAgainstReleasedEpisodes() {
        val series = TestFixtures.sampleSeriesWithUnreleasedSeason()
        val epMap = mapOf(
            "dd_s1_e1" to EpisodeProgress("dd_s1_e1", series.id, 1, 1, true, 1000L, 1000L),
            "dd_s1_e2" to EpisodeProgress("dd_s1_e2", series.id, 1, 2, true, 2000L, 2000L)
        )

        val snap = ProgressCalculator.calculateSeriesSnapshot(series, epMap, WatchStatus.IN_PROGRESS)
        assertEquals(2, snap.watchedReleasedEpisodes)
        assertEquals(2, snap.totalReleasedEpisodes)
        assertEquals(4, snap.totalAllEpisodes)
        assertEquals(1.0f, snap.completionPercent, 0.001f)
        assertEquals(WatchStatus.WATCHED, snap.derivedStatus)
        assertTrue(ProgressCalculator.isEffectivelyCompleted(series, null, epMap))
    }

    @Test
    fun partiallyCompletedSeries_isNeverTreatedAsWatched() {
        val series = TestFixtures.sampleSeriesWithUnreleasedSeason()
        val epMap = mapOf(
            "dd_s1_e1" to EpisodeProgress("dd_s1_e1", series.id, 1, 1, true, 1000L, 1000L)
        )

        val snap = ProgressCalculator.calculateSeriesSnapshot(series, epMap, WatchStatus.WATCHED)
        assertEquals(0.5f, snap.completionPercent, 0.001f)
        assertEquals(WatchStatus.IN_PROGRESS, snap.derivedStatus)
        assertFalse(ProgressCalculator.isEffectivelyCompleted(series, UserProgress(series.id, WatchStatus.WATCHED), epMap))
    }

    @Test
    fun rewatchingFilm_remainsEffectivelyCompleted() {
        val film = TestFixtures.sampleFilm()
        val progress = UserProgress(film.id, status = WatchStatus.REWATCHING, completedAtMillis = 5000L)
        assertTrue(ProgressCalculator.isEffectivelyCompleted(film, progress, emptyMap()))
        assertEquals(150, ProgressCalculator.estimatedWatchedMinutes(film, progress, emptyMap()))
    }
}
