package com.beyond.companion

import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.ContentType
import com.beyond.companion.domain.model.Episode
import com.beyond.companion.domain.model.EvidenceConfidence
import com.beyond.companion.domain.model.McuPhase
import com.beyond.companion.domain.model.PosterMetadata
import com.beyond.companion.domain.model.RelevanceTier
import com.beyond.companion.domain.model.Saga
import com.beyond.companion.domain.model.Season
import com.beyond.companion.domain.model.SourceVerification
import com.beyond.companion.domain.model.Universe

object TestFixtures {
    fun sampleFilm(
        id: String = "mcu_avengers_doomsday",
        title: String = "Avengers: Doomsday",
        runtime: Int = 150,
        tier: RelevanceTier = RelevanceTier.TIER_1_ESSENTIAL,
        essential: Boolean = true,
        expanded: Boolean = true,
        order: Int = 55,
        phase: McuPhase? = McuPhase.PHASE_6,
        universe: Universe = Universe.MCU_616,
        prerequisites: List<String> = emptyList(),
        isReleased: Boolean = true
    ) = ContentItem(
        id = id,
        title = title,
        releaseDate = "2026-12-18",
        releaseYear = 2026,
        contentType = ContentType.FILM,
        runtimeMinutes = runtime,
        universe = universe,
        mcuPhase = phase,
        saga = Saga.MULTIVERSE_SAGA,
        franchise = "Avengers",
        relevanceTier = tier,
        evidenceConfidence = EvidenceConfidence.OFFICIALLY_CONFIRMED,
        recommendedOrder = order,
        chronologicalOrder = order,
        inEssentialPath = essential,
        inExpandedPath = expanded,
        inCompletionistPath = true,
        isReleased = isReleased,
        spoilerFreeSynopsis = "Synopsis",
        spoilerNotes = "Spoilers",
        secretWarsRelevance = "Direct prelude to Secret Wars",
        importantCharacters = listOf("Victor von Doom", "Loki"),
        narrativeSignificance = "Prelude",
        prerequisites = prerequisites,
        preparesFor = emptyList(),
        poster = PosterMetadata(tmdbId = 1003596),
        verification = SourceVerification(
            metadataSourceUrl = "https://www.marvel.com",
            posterSourceUrl = "https://www.themoviedb.org/movie/1003596",
            relevanceEvidenceUrl = "https://www.marvel.com",
            lastVerifiedDate = "2027-01-01",
            status = "VERIFIED"
        )
    )

    fun sampleSeriesWithUnreleasedSeason(): ContentItem = ContentItem(
        id = "mcu_daredevil_ba",
        title = "Daredevil: Born Again",
        releaseDate = "2025-03-04",
        releaseYear = 2025,
        contentType = ContentType.TV_SERIES,
        runtimeMinutes = 200,
        seasons = listOf(
            Season(
                seasonNumber = 1,
                title = "Season 1",
                releaseYear = 2025,
                episodes = listOf(
                    Episode("dd_s1_e1", 1, 1, "Ep 1", 50, isReleased = true),
                    Episode("dd_s1_e2", 1, 2, "Ep 2", 50, isReleased = true)
                )
            ),
            Season(
                seasonNumber = 2,
                title = "Season 2 (Upcoming)",
                releaseYear = 2027,
                episodes = listOf(
                    Episode("dd_s2_e1", 2, 1, "Ep 1", 50, isReleased = false),
                    Episode("dd_s2_e2", 2, 2, "Ep 2", 50, isReleased = false)
                )
            )
        ),
        universe = Universe.MCU_616,
        mcuPhase = McuPhase.PHASE_5,
        saga = Saga.MULTIVERSE_SAGA,
        franchise = "Daredevil",
        relevanceTier = RelevanceTier.TIER_4_BONUS_COMPLETIONIST,
        evidenceConfidence = EvidenceConfidence.CONTEXTUAL,
        recommendedOrder = 46,
        chronologicalOrder = 31,
        inEssentialPath = false,
        inExpandedPath = false,
        inCompletionistPath = true,
        isReleased = true,
        spoilerFreeSynopsis = "Synopsis",
        spoilerNotes = "Spoilers",
        secretWarsRelevance = "Street-level context",
        importantCharacters = listOf("Matt Murdock"),
        narrativeSignificance = "Context",
        prerequisites = emptyList(),
        preparesFor = emptyList(),
        poster = PosterMetadata(tmdbId = 202555, tmdbMediaType = "tv"),
        verification = SourceVerification(
            metadataSourceUrl = "https://www.marvel.com",
            posterSourceUrl = "https://www.themoviedb.org/tv/202555",
            relevanceEvidenceUrl = "https://www.marvel.com",
            lastVerifiedDate = "2027-01-01",
            status = "VERIFIED"
        )
    )
}
