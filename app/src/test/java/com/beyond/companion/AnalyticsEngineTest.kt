package com.beyond.companion

import com.beyond.companion.domain.engine.AnalyticsEngine
import com.beyond.companion.domain.model.RelevanceTier
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.WatchPathType
import com.beyond.companion.domain.model.WatchStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class AnalyticsEngineTest {

    @Test
    fun analyticsSeparatesEssentialPathFromCatalogueWideAndComputesEstimatedTime() {
        val f1 = TestFixtures.sampleFilm(id = "f1", title = "F1", runtime = 120, essential = true, expanded = true)
        val f2 = TestFixtures.sampleFilm(id = "f2", title = "F2", runtime = 150, essential = true, expanded = true)
        val f3 = TestFixtures.sampleFilm(
            id = "f3",
            title = "F3",
            runtime = 100,
            tier = RelevanceTier.TIER_4_BONUS_COMPLETIONIST,
            essential = false,
            expanded = false
        )

        val progress = mapOf(
            "f1" to UserProgress("f1", WatchStatus.WATCHED, personalRating = 4.5f, completedAtMillis = 1000L)
        )

        val summary = AnalyticsEngine.compute(
            catalog = listOf(f1, f2, f3),
            selectedPath = WatchPathType.ESSENTIAL,
            progressMap = progress,
            episodeMap = emptyMap(),
            history = emptyList()
        )

        assertEquals(1, summary.essentialPathSummary.completedTitles)
        assertEquals(2, summary.essentialPathSummary.totalTitles)
        assertEquals(0.5f, summary.essentialPathSummary.completionPercent, 0.001f)
        assertEquals(120, summary.essentialPathSummary.estimatedMinutesWatched)
        assertEquals(150, summary.essentialPathSummary.estimatedMinutesRemaining)

        assertEquals(3, summary.catalogueWideSummary.totalTitles)
        assertEquals(1, summary.catalogueWideSummary.completedTitles)
        assertEquals(4.5f, summary.averagePersonalRating ?: 0f, 0.001f)
    }
}
