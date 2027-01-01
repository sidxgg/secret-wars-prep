package com.beyond.companion.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class WatchStatus(val displayName: String) {
    NOT_STARTED("Not Started"),
    PLANNED("Planned"),
    IN_PROGRESS("In Progress"),
    PAUSED("Paused"),
    WATCHED("Watched"),
    REWATCHING("Rewatching")
}

@Serializable
enum class WatchPathType(val displayName: String, val subtitle: String) {
    ESSENTIAL("Essential Path", "Direct narrative & core returning characters"),
    EXPANDED("Expanded Multiverse", "Essential + strongly recommended context"),
    COMPLETIONIST("Completionist Path", "Full MCU, legacy films & animated multiverse")
}

@Serializable
enum class WatchSortMode(val displayName: String) {
    RECOMMENDED("Recommended Secret Wars Order"),
    RELEASE_DATE("Original Release Order"),
    CHRONOLOGICAL("In-Universe Chronological"),
    MCU_PHASE("MCU Phases"),
    UNIVERSE("Universe / Franchise"),
    IMPORTANCE("Relevance Tier"),
    USER_PROGRESS("User Progress")
}

@Serializable
enum class BrowseLayoutMode(val displayName: String) {
    POSTER_GRID("Poster Grid"),
    COMPACT_LIST("Compact List"),
    PHASE_GROUPED("By Phase"),
    UNIVERSE_GROUPED("By Universe"),
    RECOMMENDED_PATH("Watch Path")
}

@Serializable
enum class ThemeMode(val displayName: String) {
    DARK("Dark (Default)"),
    LIGHT("Light"),
    SYSTEM("Follow System")
}

@Serializable
data class UserProgress(
    val contentId: String,
    val status: WatchStatus = WatchStatus.NOT_STARTED,
    val personalRating: Float? = null,
    val notes: String = "",
    val isFavourite: Boolean = false,
    val completedAtMillis: Long? = null,
    val lastWatchedEpisodeId: String? = null,
    val updatedAtMillis: Long = 0L
)

@Serializable
data class EpisodeProgress(
    val episodeId: String,
    val contentId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val isWatched: Boolean,
    val watchedAtMillis: Long? = null,
    val updatedAtMillis: Long = 0L
)

@Serializable
data class ViewingHistoryEntry(
    val id: String,
    val contentId: String,
    val episodeId: String? = null,
    val eventType: String, // "COMPLETED", "REWATCH_STARTED", "REWATCH_COMPLETED", "EPISODE_WATCHED"
    val timestampMillis: Long
)

@Serializable
data class ComicProgress(
    val comicId: String,
    val isRead: Boolean = false,
    val notes: String = "",
    val updatedAtMillis: Long = 0L
)

@Serializable
data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val preferredWatchPath: WatchPathType = WatchPathType.ESSENTIAL,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val useDynamicColor: Boolean = false,
    val reducedMotionOverride: Boolean = false,
    val spoilerShieldEnabled: Boolean = true,
    val updatedAtMillis: Long = 0L
)

@Serializable
data class PaletteColors(
    val contentId: String,
    val dominantArgb: Long,
    val secondaryArgb: Long,
    val backgroundArgb: Long
)

@Serializable
data class BeyondExportPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long,
    val preferences: UserPreferences,
    val progress: List<UserProgress>,
    val episodeProgress: List<EpisodeProgress>,
    val viewingHistory: List<ViewingHistoryEntry>,
    val comicProgress: List<ComicProgress>
)
