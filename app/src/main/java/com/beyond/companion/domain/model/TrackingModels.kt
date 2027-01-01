package com.beyond.companion.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class WatchStatus(val displayName: String) {
    NOT_STARTED("Not Started"),
    IN_PROGRESS("In Progress"),
    PAUSED("Paused"),
    WATCHED("Watched"),
    REWATCHING("Rewatching")
}

@Serializable
enum class WatchPathType(val displayName: String, val subtitle: String) {
    ESSENTIAL("Essential", "Core story & returning characters"),
    EXPANDED("Expanded", "Essential + strongly recommended context"),
    COMPLETIONIST("Completionist", "Every MCU, legacy & animated tie-in")
}

@Serializable
enum class WatchSortMode(val displayName: String) {
    RECOMMENDED("Recommended"),
    IMPORTANCE("Importance"),
    MCU_PHASE("Era / Phase"),
    RELEASE_DATE("Release Date"),
    CHRONOLOGICAL("Chronological"),
    UNIVERSE("Universe"),
    USER_PROGRESS("Progress")
}

@Serializable
enum class BrowseLayoutMode(val displayName: String) {
    POSTER_GRID("Grid"),
    COMPACT_LIST("List"),
    PHASE_GROUPED("By Phase"),
    UNIVERSE_GROUPED("By Universe"),
    RECOMMENDED_PATH("Watch Order")
}

@Serializable
enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    DARK("Dark"),
    AMOLED("Pitch Black"),
    LIGHT("Light")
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
    val eventType: String,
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
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoledBlack: Boolean = true,
    val useDynamicColor: Boolean = false,
    val reducedMotionOverride: Boolean = false,
    val spoilerShieldEnabled: Boolean = true,
    val showUnreleasedTitles: Boolean = true,
    val autoAdvanceEpisode: Boolean = true,
    val comfortDensity: Boolean = true,
    val highContrastBorders: Boolean = false,
    val defaultExploreLayout: BrowseLayoutMode = BrowseLayoutMode.COMPACT_LIST,
    val localDisplayName: String = "",
    val userTmdbApiKey: String = "",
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
    val schemaVersion: Int = 3,
    val exportedAtMillis: Long,
    val preferences: UserPreferences,
    val progress: List<UserProgress>,
    val episodeProgress: List<EpisodeProgress>,
    val viewingHistory: List<ViewingHistoryEntry>,
    val comicProgress: List<ComicProgress>
)
