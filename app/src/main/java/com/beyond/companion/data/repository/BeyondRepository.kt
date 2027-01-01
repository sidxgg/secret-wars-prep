package com.beyond.companion.data.repository

import android.content.Context
import com.beyond.companion.data.export.DataPortabilityManager
import com.beyond.companion.data.local.BeyondDatabase
import com.beyond.companion.data.local.CatalogAssetLoader
import com.beyond.companion.data.local.ComicProgressEntity
import com.beyond.companion.data.local.EpisodeProgressEntity
import com.beyond.companion.data.local.PaletteCacheEntity
import com.beyond.companion.data.local.UserPreferencesEntity
import com.beyond.companion.data.local.UserProgressEntity
import com.beyond.companion.data.local.ViewingHistoryEntity
import com.beyond.companion.data.remote.AuthUserState
import com.beyond.companion.data.remote.FirebaseAuthManager
import com.beyond.companion.data.remote.FirestoreSyncManager
import com.beyond.companion.data.remote.SyncStatus
import com.beyond.companion.data.remote.TmdbMetadataClient
import com.beyond.companion.domain.engine.ProgressCalculator
import com.beyond.companion.domain.engine.SyncConflictResolver
import com.beyond.companion.domain.model.BeyondExportPayload
import com.beyond.companion.domain.model.CatalogMetadata
import com.beyond.companion.domain.model.ComicItem
import com.beyond.companion.domain.model.ComicProgress
import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.EpisodeProgress
import com.beyond.companion.domain.model.PaletteColors
import com.beyond.companion.domain.model.PosterAvailabilityStatus
import com.beyond.companion.domain.model.TrailerVerificationStatus
import com.beyond.companion.domain.model.UserPreferences
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.ViewingHistoryEntry
import com.beyond.companion.domain.model.WatchStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID

class BeyondRepository(
    private val database: BeyondDatabase,
    assetLoader: CatalogAssetLoader,
    val authManager: FirebaseAuthManager,
    val syncManager: FirestoreSyncManager,
    private val tmdbClient: TmdbMetadataClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _catalog = MutableStateFlow(assetLoader.loadScreenCatalog())
    val catalog: StateFlow<List<ContentItem>> = _catalog.asStateFlow()

    private val _comics = MutableStateFlow(assetLoader.loadComicsCatalog())
    val comics: StateFlow<List<ComicItem>> = _comics.asStateFlow()

    val catalogMetadata: CatalogMetadata = assetLoader.loadMetadata()

    val progressMap: Flow<Map<String, UserProgress>> =
        database.userProgressDao().observeAll().map { list ->
            list.associate { it.contentId to it.toDomain() }
        }

    val episodeProgressMap: Flow<Map<String, EpisodeProgress>> =
        database.episodeProgressDao().observeAll().map { list ->
            list.associate { it.episodeId to it.toDomain() }
        }

    val viewingHistory: Flow<List<ViewingHistoryEntry>> =
        database.viewingHistoryDao().observeAll().map { list -> list.map { it.toDomain() } }

    val comicProgressMap: Flow<Map<String, ComicProgress>> =
        database.comicProgressDao().observeAll().map { list ->
            list.associate { it.comicId to it.toDomain() }
        }

    val preferences: Flow<UserPreferences> =
        database.userPreferencesDao().observe().map { it?.toDomain() ?: UserPreferences() }

    val authState: StateFlow<AuthUserState> = authManager.userState
    val syncStatus: StateFlow<SyncStatus> = syncManager.syncStatus
    val lastSyncedMillis: StateFlow<Long?> = syncManager.lastSyncedMillis

    private val _tmdbEnrichedCount = MutableStateFlow(0)
    val tmdbEnrichedCount: StateFlow<Int> = _tmdbEnrichedCount.asStateFlow()

    private val _isEnrichingTmdb = MutableStateFlow(false)
    val isEnrichingTmdb: StateFlow<Boolean> = _isEnrichingTmdb.asStateFlow()

    private val _castByContentId = MutableStateFlow<Map<String, List<com.beyond.companion.data.remote.TmdbCastMember>>>(emptyMap())
    val castByContentId: StateFlow<Map<String, List<com.beyond.companion.data.remote.TmdbCastMember>>> = _castByContentId.asStateFlow()

    init {
        scope.launch {
            val prefs = database.userPreferencesDao().getOnce()?.toDomain() ?: UserPreferences()
            if (tmdbClient.effectiveApiKey(prefs.userTmdbApiKey).isNotBlank()) {
                enrichAllCatalogFromTmdb(prefs.userTmdbApiKey)
            }
        }
    }

    suspend fun enrichItemFromTmdbIfNeeded(contentId: String) {
        val prefs = database.userPreferencesDao().getOnce()?.toDomain() ?: UserPreferences()
        val key = tmdbClient.effectiveApiKey(prefs.userTmdbApiKey)
        if (key.isBlank()) return
        val current = _catalog.value.firstOrNull { it.id == contentId } ?: return
        if (current.poster.posterUrl != null && current.trailer.youtubeVideoId != null && _castByContentId.value[contentId]?.isNotEmpty() == true) return
        val enriched = tmdbClient.fetchEnrichment(current.poster.tmdbId, current.poster.tmdbMediaType, key) ?: return
        applyTmdbEnrichment(contentId, enriched)
    }

    suspend fun enrichAllCatalogFromTmdb(userKeyOverride: String? = null): Int {
        val prefs = database.userPreferencesDao().getOnce()?.toDomain() ?: UserPreferences()
        val key = tmdbClient.effectiveApiKey(userKeyOverride ?: prefs.userTmdbApiKey)
        if (key.isBlank()) return 0
        if (_isEnrichingTmdb.value) return _tmdbEnrichedCount.value
        _isEnrichingTmdb.value = true
        var count = 0
        try {
            val snapshot = _catalog.value
            for (item in snapshot) {
                if (item.poster.posterUrl != null && item.trailer.youtubeVideoId != null) {
                    count++
                    continue
                }
                val enriched = tmdbClient.fetchEnrichment(item.poster.tmdbId, item.poster.tmdbMediaType, key)
                if (enriched != null) {
                    applyTmdbEnrichment(item.id, enriched)
                    count++
                    _tmdbEnrichedCount.value = count
                }
            }
        } finally {
            _isEnrichingTmdb.value = false
        }
        return count
    }

    private fun applyTmdbEnrichment(
        contentId: String,
        enriched: com.beyond.companion.data.remote.VerifiedTmdbEnrichment
    ) {
        if (enriched.cast.isNotEmpty()) {
            _castByContentId.value = _castByContentId.value + (contentId to enriched.cast)
        }
        _catalog.value = _catalog.value.map { item ->
            if (item.id == contentId) {
                val nextTrailer = if (item.trailer.youtubeVideoId == null && enriched.youtubeTrailerId != null) {
                    item.trailer.copy(
                        youtubeVideoId = enriched.youtubeTrailerId,
                        videoUrl = "https://www.youtube.com/watch?v=${enriched.youtubeTrailerId}",
                        videoTitle = enriched.trailerTitle ?: "${item.title} Official Trailer",
                        publishingChannel = "Official (TMDB Verified)",
                        channelVerified = true,
                        verificationStatus = TrailerVerificationStatus.VERIFIED_OFFICIAL
                    )
                } else item.trailer

                item.copy(
                    poster = item.poster.copy(
                        posterUrl = enriched.posterUrl ?: item.poster.posterUrl,
                        availabilityStatus = if (enriched.posterUrl != null) PosterAvailabilityStatus.VERIFIED else item.poster.availabilityStatus
                    ),
                    ratings = item.ratings.copy(
                        tmdbRating = enriched.rating ?: item.ratings.tmdbRating,
                        tmdbVoteCount = enriched.voteCount ?: item.ratings.tmdbVoteCount
                    ),
                    trailer = nextTrailer
                )
            } else item
        }
    }

    suspend fun resetProgressOnly() {
        database.userProgressDao().clearAll()
        database.episodeProgressDao().clearAll()
        database.viewingHistoryDao().clearAll()
        database.comicProgressDao().clearAll()
    }

    suspend fun setWatchStatus(contentId: String, newStatus: WatchStatus) {
        val now = System.currentTimeMillis()
        val existing = database.userProgressDao().getByIdOnce(contentId)?.toDomain()
            ?: UserProgress(contentId = contentId)

        val completedAt = when (newStatus) {
            WatchStatus.WATCHED -> now
            WatchStatus.REWATCHING -> existing.completedAtMillis // Preserve original completion!
            else -> existing.completedAtMillis
        }

        val updated = existing.copy(
            status = newStatus,
            completedAtMillis = completedAt,
            updatedAtMillis = now
        )
        database.userProgressDao().upsert(UserProgressEntity.fromDomain(updated))

        val eventType = when (newStatus) {
            WatchStatus.WATCHED -> if (existing.status == WatchStatus.REWATCHING) "REWATCH_COMPLETED" else "COMPLETED"
            WatchStatus.REWATCHING -> "REWATCH_STARTED"
            else -> null
        }

        var historyEntry: ViewingHistoryEntry? = null
        if (eventType != null) {
            historyEntry = ViewingHistoryEntry(
                id = UUID.randomUUID().toString(),
                contentId = contentId,
                eventType = eventType,
                timestampMillis = now
            )
            database.viewingHistoryDao().insert(ViewingHistoryEntity.fromDomain(historyEntry))
        }

        authState.value.uid?.let { uid ->
            scope.launch {
                syncManager.pushProgress(uid, updated)
                historyEntry?.let { syncManager.pushHistoryEntry(uid, it) }
            }
        }
    }

    suspend fun toggleEpisodeWatched(
        item: ContentItem,
        episodeId: String,
        seasonNumber: Int,
        episodeNumber: Int,
        watched: Boolean
    ) {
        val now = System.currentTimeMillis()
        val ep = EpisodeProgress(
            episodeId = episodeId,
            contentId = item.id,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            isWatched = watched,
            watchedAtMillis = if (watched) now else null,
            updatedAtMillis = now
        )
        database.episodeProgressDao().upsert(EpisodeProgressEntity.fromDomain(ep))

        val allEps = database.episodeProgressDao().getAllOnce().associate { it.episodeId to it.toDomain() }
        val existing = database.userProgressDao().getByIdOnce(item.id)?.toDomain()
            ?: UserProgress(contentId = item.id)
        val snap = ProgressCalculator.calculateSeriesSnapshot(item, allEps, existing.status)

        val updatedProgress = existing.copy(
            status = snap.derivedStatus,
            lastWatchedEpisodeId = if (watched) episodeId else existing.lastWatchedEpisodeId,
            completedAtMillis = if (snap.derivedStatus == WatchStatus.WATCHED) now else existing.completedAtMillis,
            updatedAtMillis = now
        )
        database.userProgressDao().upsert(UserProgressEntity.fromDomain(updatedProgress))

        val hist = if (watched) {
            ViewingHistoryEntry(
                id = UUID.randomUUID().toString(),
                contentId = item.id,
                episodeId = episodeId,
                eventType = "EPISODE_WATCHED",
                timestampMillis = now
            ).also { database.viewingHistoryDao().insert(ViewingHistoryEntity.fromDomain(it)) }
        } else null

        authState.value.uid?.let { uid ->
            scope.launch {
                syncManager.pushEpisodeProgress(uid, ep)
                syncManager.pushProgress(uid, updatedProgress)
                hist?.let { syncManager.pushHistoryEntry(uid, it) }
            }
        }
    }

    suspend fun markSeasonWatched(item: ContentItem, seasonNumber: Int, watched: Boolean) {
        val season = item.seasons.firstOrNull { it.seasonNumber == seasonNumber } ?: return
        val releasedEps = season.episodes.filter { it.isReleased }
        val now = System.currentTimeMillis()

        val entities = releasedEps.map { ep ->
            EpisodeProgressEntity(
                episodeId = ep.id,
                contentId = item.id,
                seasonNumber = seasonNumber,
                episodeNumber = ep.episodeNumber,
                isWatched = watched,
                watchedAtMillis = if (watched) now else null,
                updatedAtMillis = now
            )
        }
        database.episodeProgressDao().upsertAll(entities)

        val allEps = database.episodeProgressDao().getAllOnce().associate { it.episodeId to it.toDomain() }
        val existing = database.userProgressDao().getByIdOnce(item.id)?.toDomain()
            ?: UserProgress(contentId = item.id)
        val snap = ProgressCalculator.calculateSeriesSnapshot(item, allEps, existing.status)

        val updatedProgress = existing.copy(
            status = snap.derivedStatus,
            lastWatchedEpisodeId = if (watched) releasedEps.lastOrNull()?.id else existing.lastWatchedEpisodeId,
            completedAtMillis = if (snap.derivedStatus == WatchStatus.WATCHED) now else existing.completedAtMillis,
            updatedAtMillis = now
        )
        database.userProgressDao().upsert(UserProgressEntity.fromDomain(updatedProgress))

        authState.value.uid?.let { uid ->
            scope.launch {
                entities.forEach { syncManager.pushEpisodeProgress(uid, it.toDomain()) }
                syncManager.pushProgress(uid, updatedProgress)
            }
        }
    }

    suspend fun updatePersonalRating(contentId: String, rating: Float?) {
        val now = System.currentTimeMillis()
        val existing = database.userProgressDao().getByIdOnce(contentId)?.toDomain()
            ?: UserProgress(contentId = contentId)
        val updated = existing.copy(personalRating = rating, updatedAtMillis = now)
        database.userProgressDao().upsert(UserProgressEntity.fromDomain(updated))
        authState.value.uid?.let { uid -> scope.launch { syncManager.pushProgress(uid, updated) } }
    }

    suspend fun updateNotes(contentId: String, notes: String) {
        val now = System.currentTimeMillis()
        val existing = database.userProgressDao().getByIdOnce(contentId)?.toDomain()
            ?: UserProgress(contentId = contentId)
        val updated = existing.copy(notes = notes.trim(), updatedAtMillis = now)
        database.userProgressDao().upsert(UserProgressEntity.fromDomain(updated))
        authState.value.uid?.let { uid -> scope.launch { syncManager.pushProgress(uid, updated) } }
    }

    suspend fun toggleFavourite(contentId: String) {
        val now = System.currentTimeMillis()
        val existing = database.userProgressDao().getByIdOnce(contentId)?.toDomain()
            ?: UserProgress(contentId = contentId)
        val updated = existing.copy(isFavourite = !existing.isFavourite, updatedAtMillis = now)
        database.userProgressDao().upsert(UserProgressEntity.fromDomain(updated))
        authState.value.uid?.let { uid -> scope.launch { syncManager.pushProgress(uid, updated) } }
    }

    suspend fun toggleComicRead(comicId: String, isRead: Boolean) {
        val now = System.currentTimeMillis()
        val updated = ComicProgress(comicId = comicId, isRead = isRead, updatedAtMillis = now)
        database.comicProgressDao().upsert(ComicProgressEntity.fromDomain(updated))
        authState.value.uid?.let { uid -> scope.launch { syncManager.pushComicProgress(uid, updated) } }
    }

    suspend fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        val current = database.userPreferencesDao().getOnce()?.toDomain() ?: UserPreferences()
        val updated = transform(current).copy(updatedAtMillis = System.currentTimeMillis())
        database.userPreferencesDao().upsert(UserPreferencesEntity.fromDomain(updated))
        authState.value.uid?.let { uid -> scope.launch { syncManager.pushPreferences(uid, updated) } }
    }

    suspend fun getCachedPalette(contentId: String): PaletteColors? =
        database.paletteCacheDao().getById(contentId)?.toDomain()

    suspend fun saveCachedPalette(palette: PaletteColors) {
        database.paletteCacheDao().upsert(PaletteCacheEntity.fromDomain(palette))
    }

    /**
     * Signs in with Google via Credential Manager and migrates/merges any local guest progress
     * with the user's cloud Firestore data without discarding records.
     */
    suspend fun signInWithGoogleAndMigrate(activityContext: Context): Result<AuthUserState> {
        val authResult = authManager.signInWithGoogle(activityContext)
        val user = authResult.getOrNull() ?: return authResult
        val uid = user.uid ?: return authResult
        syncNow(uid)
        return Result.success(user)
    }

    suspend fun syncNow(uid: String? = authState.value.uid) {
        if (uid == null) return
        val localProgress = database.userProgressDao().getAllOnce().map { it.toDomain() }
        val localEpisodes = database.episodeProgressDao().getAllOnce().map { it.toDomain() }
        val localHistory = database.viewingHistoryDao().getAllOnce().map { it.toDomain() }
        val localComics = database.comicProgressDao().getAllOnce().map { it.toDomain() }
        val localPrefs = database.userPreferencesDao().getOnce()?.toDomain() ?: UserPreferences()

        val remote = syncManager.pullUserBundle(uid).getOrNull()
        val mergedProgress = if (remote != null) SyncConflictResolver.mergeProgress(localProgress, remote.progress) else localProgress
        val mergedEpisodes = if (remote != null) SyncConflictResolver.mergeEpisodeProgress(localEpisodes, remote.episodes) else localEpisodes
        val mergedHistory = if (remote != null) SyncConflictResolver.mergeViewingHistory(localHistory, remote.history) else localHistory
        val mergedComics = if (remote != null) SyncConflictResolver.mergeComicProgress(localComics, remote.comics) else localComics
        val mergedPrefs = SyncConflictResolver.mergePreferences(localPrefs, remote?.preferences)

        database.userProgressDao().upsertAll(mergedProgress.map { UserProgressEntity.fromDomain(it) })
        database.episodeProgressDao().upsertAll(mergedEpisodes.map { EpisodeProgressEntity.fromDomain(it) })
        database.viewingHistoryDao().insertAll(mergedHistory.map { ViewingHistoryEntity.fromDomain(it) })
        database.comicProgressDao().upsertAll(mergedComics.map { ComicProgressEntity.fromDomain(it) })
        database.userPreferencesDao().upsert(UserPreferencesEntity.fromDomain(mergedPrefs))

        mergedProgress.forEach { syncManager.pushProgress(uid, it) }
        mergedEpisodes.forEach { syncManager.pushEpisodeProgress(uid, it) }
        mergedHistory.forEach { syncManager.pushHistoryEntry(uid, it) }
        mergedComics.forEach { syncManager.pushComicProgress(uid, it) }
        syncManager.pushPreferences(uid, mergedPrefs)
    }

    suspend fun exportJsonBackup(): String {
        val payload = BeyondExportPayload(
            exportedAtMillis = System.currentTimeMillis(),
            preferences = database.userPreferencesDao().getOnce()?.toDomain() ?: UserPreferences(),
            progress = database.userProgressDao().getAllOnce().map { it.toDomain() },
            episodeProgress = database.episodeProgressDao().getAllOnce().map { it.toDomain() },
            viewingHistory = database.viewingHistoryDao().getAllOnce().map { it.toDomain() },
            comicProgress = database.comicProgressDao().getAllOnce().map { it.toDomain() }
        )
        return DataPortabilityManager.exportToJson(payload)
    }

    suspend fun exportCsvBackup(): String {
        val progress = database.userProgressDao().getAllOnce().associate { it.contentId to it.toDomain() }
        return DataPortabilityManager.exportToCsv(_catalog.value, progress)
    }

    suspend fun importJsonBackup(rawJson: String): Result<Int> {
        val parsed = DataPortabilityManager.importFromJson(rawJson).getOrElse { return Result.failure(it) }
        database.userProgressDao().upsertAll(parsed.progress.map { UserProgressEntity.fromDomain(it) })
        database.episodeProgressDao().upsertAll(parsed.episodeProgress.map { EpisodeProgressEntity.fromDomain(it) })
        database.viewingHistoryDao().insertAll(parsed.viewingHistory.map { ViewingHistoryEntity.fromDomain(it) })
        database.comicProgressDao().upsertAll(parsed.comicProgress.map { ComicProgressEntity.fromDomain(it) })
        database.userPreferencesDao().upsert(UserPreferencesEntity.fromDomain(parsed.preferences))
        authState.value.uid?.let { scope.launch { syncNow(it) } }
        return Result.success(parsed.progress.size)
    }

    suspend fun clearAllLocalAndRemoteData(deleteCloudAccount: Boolean) {
        val uid = authState.value.uid
        if (uid != null) {
            syncManager.deleteAllRemoteUserData(uid)
            if (deleteCloudAccount) {
                authManager.deleteAccount()
            }
        }
        database.userProgressDao().clearAll()
        database.episodeProgressDao().clearAll()
        database.viewingHistoryDao().clearAll()
        database.comicProgressDao().clearAll()
        database.userPreferencesDao().clearAll()
    }
}
