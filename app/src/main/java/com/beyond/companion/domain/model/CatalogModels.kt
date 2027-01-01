package com.beyond.companion.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ContentType(val displayName: String) {
    FILM("Film"),
    TV_SERIES("Series"),
    SPECIAL_PRESENTATION("Special"),
    ONE_SHOT("One-Shot"),
    ANIMATED_FILM("Animated Film"),
    ANIMATED_SERIES("Animated Series")
}

@Serializable
enum class RelevanceTier(val shortLabel: String, val displayName: String, val rank: Int) {
    TIER_1_ESSENTIAL("Tier 1", "Essential", 1),
    TIER_2_STRONGLY_RECOMMENDED("Tier 2", "Strongly Recommended", 2),
    TIER_3_OPTIONAL_CONTEXT("Tier 3", "Optional Context", 3),
    TIER_4_BONUS_COMPLETIONIST("Tier 4", "Bonus / Completionist", 4)
}

@Serializable
enum class EvidenceConfidence(val displayName: String) {
    OFFICIALLY_CONFIRMED("Officially Confirmed"),
    STRONGLY_SUPPORTED("Strongly Supported"),
    CONTEXTUAL("Contextual"),
    SPECULATIVE_UNCONFIRMED("Speculative / Unconfirmed")
}

@Serializable
enum class McuPhase(val displayName: String, val order: Int) {
    PHASE_1("Phase 1", 1),
    PHASE_2("Phase 2", 2),
    PHASE_3("Phase 3", 3),
    PHASE_4("Phase 4", 4),
    PHASE_5("Phase 5", 5),
    PHASE_6("Phase 6", 6)
}

@Serializable
enum class Saga(val displayName: String) {
    INFINITY_SAGA("Infinity Saga"),
    MULTIVERSE_SAGA("Multiverse Saga"),
    LEGACY_MARVEL("Legacy Marvel Universes"),
    ANIMATED_MULTIVERSE("Animated Multiverse")
}

@Serializable
enum class Universe(val displayName: String, val designation: String) {
    MCU_616("MCU Main Timeline", "Earth-616"),
    EARTH_828("Fantastic Four Universe", "Earth-828"),
    FOX_XMEN("Fox X-Men Universe", "Earth-10005"),
    RAIMI_SPIDERMAN("Raimi Spider-Man Universe", "Earth-96283"),
    AMAZING_SPIDERMAN("Amazing Spider-Man Universe", "Earth-120703"),
    SONY_SPIDERMAN("Sony Spider-Man Universe", "Earth-688"),
    ANIMATED_MULTIVERSE("Animated Universes", "Multiverse"),
    LEGACY_OTHER("Other Legacy Universes", "Legacy")
}

@Serializable
enum class PosterAvailabilityStatus {
    VERIFIED,
    NEEDS_TMDB_SYNC,
    UNAVAILABLE
}

@Serializable
enum class TrailerVerificationStatus {
    VERIFIED_OFFICIAL,
    UNVERIFIED,
    UNAVAILABLE
}

@Serializable
data class Episode(
    val id: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val runtimeMinutes: Int,
    val isReleased: Boolean = true
)

@Serializable
data class Season(
    val seasonNumber: Int,
    val title: String,
    val releaseYear: Int,
    val episodes: List<Episode>
)

@Serializable
data class ExternalRatings(
    val tmdbRating: Double? = null,
    val tmdbVoteCount: Int? = null,
    val tmdbSource: String = "TMDB"
)

@Serializable
data class PosterMetadata(
    val tmdbId: Int,
    val tmdbMediaType: String = "movie",
    val posterUrl: String? = null,
    val imageSource: String = "TMDB",
    val provenance: String = "",
    val availabilityStatus: PosterAvailabilityStatus = PosterAvailabilityStatus.NEEDS_TMDB_SYNC,
    val dominantColorHex: String = "#1D3557",
    val secondaryColorHex: String = "#6D28D9",
    val backgroundColorHex: String = "#090A10"
)

@Serializable
data class TrailerMetadata(
    val youtubeVideoId: String? = null,
    val videoUrl: String? = null,
    val videoTitle: String? = null,
    val publishingChannel: String? = null,
    val channelVerified: Boolean = false,
    val verificationStatus: TrailerVerificationStatus = TrailerVerificationStatus.UNVERIFIED
)

@Serializable
data class SourceVerification(
    val metadataSourceUrl: String,
    val posterSourceUrl: String,
    val trailerSourceUrl: String? = null,
    val relevanceEvidenceUrl: String,
    val lastVerifiedDate: String,
    val status: String
)

@Serializable
data class ContentItem(
    val id: String,
    val title: String,
    val alternativeTitle: String? = null,
    val releaseDate: String,
    val releaseYear: Int,
    val contentType: ContentType,
    val runtimeMinutes: Int,
    val seasons: List<Season> = emptyList(),
    val universe: Universe,
    val mcuPhase: McuPhase? = null,
    val saga: Saga,
    val franchise: String,
    val relevanceTier: RelevanceTier,
    val evidenceConfidence: EvidenceConfidence,
    val recommendedOrder: Int,
    val chronologicalOrder: Int,
    val inEssentialPath: Boolean,
    val inExpandedPath: Boolean,
    val inCompletionistPath: Boolean,
    val isReleased: Boolean = true,
    val spoilerFreeSynopsis: String,
    val spoilerNotes: String,
    val secretWarsRelevance: String,
    val importantCharacters: List<String>,
    val narrativeSignificance: String,
    val prerequisites: List<String>,
    val preparesFor: List<String>,
    val ratings: ExternalRatings = ExternalRatings(),
    val poster: PosterMetadata,
    val trailer: TrailerMetadata = TrailerMetadata(),
    val verification: SourceVerification
) {
    val isSeries: Boolean
        get() = contentType == ContentType.TV_SERIES || contentType == ContentType.ANIMATED_SERIES

    val releasedEpisodes: List<Episode>
        get() = seasons.flatMap { it.episodes }.filter { it.isReleased }

    val totalEpisodesCount: Int
        get() = seasons.sumOf { it.episodes.size }

    val estimatedTotalRuntimeMinutes: Int
        get() = if (isSeries) releasedEpisodes.sumOf { it.runtimeMinutes } else runtimeMinutes
}

@Serializable
data class ComicItem(
    val id: String,
    val title: String,
    val creators: String,
    val issueRange: String,
    val releaseYear: Int,
    val relevanceTier: RelevanceTier,
    val evidenceConfidence: EvidenceConfidence,
    val description: String,
    val secretWarsConnection: String
)

@Serializable
data class CatalogMetadata(
    val catalogueVersion: String,
    val lastVerifiedDate: String,
    val targetEventTitle: String,
    val targetEventReleaseDate: String,
    val targetEventSourceUrl: String,
    val totalScreenItems: Int,
    val totalComicItems: Int,
    val tmdbAttribution: String,
    val unofficialNotice: String
)
