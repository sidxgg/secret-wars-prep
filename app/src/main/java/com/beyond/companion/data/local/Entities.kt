package com.beyond.companion.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.beyond.companion.domain.model.ComicProgress
import com.beyond.companion.domain.model.EpisodeProgress
import com.beyond.companion.domain.model.PaletteColors
import com.beyond.companion.domain.model.ThemeMode
import com.beyond.companion.domain.model.UserPreferences
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.ViewingHistoryEntry
import com.beyond.companion.domain.model.WatchPathType
import com.beyond.companion.domain.model.WatchStatus

@Entity(tableName = "user_progress")
data class UserProgressEntity(
    @PrimaryKey val contentId: String,
    val status: String,
    val personalRating: Float?,
    val notes: String,
    val isFavourite: Boolean,
    val completedAtMillis: Long?,
    val lastWatchedEpisodeId: String?,
    val updatedAtMillis: Long
) {
    fun toDomain() = UserProgress(
        contentId = contentId,
        status = runCatching { WatchStatus.valueOf(status) }.getOrDefault(WatchStatus.NOT_STARTED),
        personalRating = personalRating,
        notes = notes,
        isFavourite = isFavourite,
        completedAtMillis = completedAtMillis,
        lastWatchedEpisodeId = lastWatchedEpisodeId,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(d: UserProgress) = UserProgressEntity(
            contentId = d.contentId,
            status = d.status.name,
            personalRating = d.personalRating,
            notes = d.notes,
            isFavourite = d.isFavourite,
            completedAtMillis = d.completedAtMillis,
            lastWatchedEpisodeId = d.lastWatchedEpisodeId,
            updatedAtMillis = d.updatedAtMillis
        )
    }
}

@Entity(tableName = "episode_progress")
data class EpisodeProgressEntity(
    @PrimaryKey val episodeId: String,
    val contentId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val isWatched: Boolean,
    val watchedAtMillis: Long?,
    val updatedAtMillis: Long
) {
    fun toDomain() = EpisodeProgress(
        episodeId = episodeId,
        contentId = contentId,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        isWatched = isWatched,
        watchedAtMillis = watchedAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(d: EpisodeProgress) = EpisodeProgressEntity(
            episodeId = d.episodeId,
            contentId = d.contentId,
            seasonNumber = d.seasonNumber,
            episodeNumber = d.episodeNumber,
            isWatched = d.isWatched,
            watchedAtMillis = d.watchedAtMillis,
            updatedAtMillis = d.updatedAtMillis
        )
    }
}

@Entity(tableName = "viewing_history")
data class ViewingHistoryEntity(
    @PrimaryKey val id: String,
    val contentId: String,
    val episodeId: String?,
    val eventType: String,
    val timestampMillis: Long
) {
    fun toDomain() = ViewingHistoryEntry(
        id = id,
        contentId = contentId,
        episodeId = episodeId,
        eventType = eventType,
        timestampMillis = timestampMillis
    )

    companion object {
        fun fromDomain(d: ViewingHistoryEntry) = ViewingHistoryEntity(
            id = d.id,
            contentId = d.contentId,
            episodeId = d.episodeId,
            eventType = d.eventType,
            timestampMillis = d.timestampMillis
        )
    }
}

@Entity(tableName = "comic_progress")
data class ComicProgressEntity(
    @PrimaryKey val comicId: String,
    val isRead: Boolean,
    val notes: String,
    val updatedAtMillis: Long
) {
    fun toDomain() = ComicProgress(comicId, isRead, notes, updatedAtMillis)

    companion object {
        fun fromDomain(d: ComicProgress) = ComicProgressEntity(d.comicId, d.isRead, d.notes, d.updatedAtMillis)
    }
}

@Entity(tableName = "palette_cache")
data class PaletteCacheEntity(
    @PrimaryKey val contentId: String,
    val dominantArgb: Long,
    val secondaryArgb: Long,
    val backgroundArgb: Long
) {
    fun toDomain() = PaletteColors(contentId, dominantArgb, secondaryArgb, backgroundArgb)

    companion object {
        fun fromDomain(d: PaletteColors) = PaletteCacheEntity(d.contentId, d.dominantArgb, d.secondaryArgb, d.backgroundArgb)
    }
}

@Entity(tableName = "user_preferences")
data class UserPreferencesEntity(
    @PrimaryKey val id: Int = 1,
    val onboardingCompleted: Boolean = false,
    val preferredWatchPath: String = WatchPathType.ESSENTIAL.name,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val amoledBlack: Boolean = true,
    val useDynamicColor: Boolean = false,
    val reducedMotionOverride: Boolean = false,
    val spoilerShieldEnabled: Boolean = true,
    val showUnreleasedTitles: Boolean = true,
    val autoAdvanceEpisode: Boolean = true,
    val comfortDensity: Boolean = true,
    val highContrastBorders: Boolean = false,
    val defaultExploreLayout: String = com.beyond.companion.domain.model.BrowseLayoutMode.POSTER_GRID.name,
    val localDisplayName: String = "",
    val userTmdbApiKey: String = "",
    val updatedAtMillis: Long = 0L
) {
    fun toDomain() = UserPreferences(
        onboardingCompleted = onboardingCompleted,
        preferredWatchPath = runCatching { WatchPathType.valueOf(preferredWatchPath) }.getOrDefault(WatchPathType.ESSENTIAL),
        themeMode = runCatching { ThemeMode.valueOf(themeMode) }.getOrDefault(ThemeMode.SYSTEM),
        amoledBlack = amoledBlack,
        useDynamicColor = useDynamicColor,
        reducedMotionOverride = reducedMotionOverride,
        spoilerShieldEnabled = spoilerShieldEnabled,
        showUnreleasedTitles = showUnreleasedTitles,
        autoAdvanceEpisode = autoAdvanceEpisode,
        comfortDensity = comfortDensity,
        highContrastBorders = highContrastBorders,
        defaultExploreLayout = runCatching {
            com.beyond.companion.domain.model.BrowseLayoutMode.valueOf(defaultExploreLayout)
        }.getOrDefault(com.beyond.companion.domain.model.BrowseLayoutMode.POSTER_GRID),
        localDisplayName = localDisplayName,
        userTmdbApiKey = userTmdbApiKey,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(d: UserPreferences) = UserPreferencesEntity(
            id = 1,
            onboardingCompleted = d.onboardingCompleted,
            preferredWatchPath = d.preferredWatchPath.name,
            themeMode = d.themeMode.name,
            amoledBlack = d.amoledBlack,
            useDynamicColor = d.useDynamicColor,
            reducedMotionOverride = d.reducedMotionOverride,
            spoilerShieldEnabled = d.spoilerShieldEnabled,
            showUnreleasedTitles = d.showUnreleasedTitles,
            autoAdvanceEpisode = d.autoAdvanceEpisode,
            comfortDensity = d.comfortDensity,
            highContrastBorders = d.highContrastBorders,
            defaultExploreLayout = d.defaultExploreLayout.name,
            localDisplayName = d.localDisplayName,
            userTmdbApiKey = d.userTmdbApiKey,
            updatedAtMillis = d.updatedAtMillis
        )
    }
}
