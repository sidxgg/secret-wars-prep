package com.beyond.companion.data.remote

import android.content.Context
import com.beyond.companion.domain.model.ComicProgress
import com.beyond.companion.domain.model.EpisodeProgress
import com.beyond.companion.domain.model.ThemeMode
import com.beyond.companion.domain.model.UserPreferences
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.ViewingHistoryEntry
import com.beyond.companion.domain.model.WatchPathType
import com.beyond.companion.domain.model.WatchStatus
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

enum class SyncStatus {
    LOCAL_ONLY,
    SYNCING,
    SYNCED,
    OFFLINE_PENDING,
    ERROR
}

data class RemoteUserBundle(
    val progress: List<UserProgress>,
    val episodes: List<EpisodeProgress>,
    val history: List<ViewingHistoryEntry>,
    val comics: List<ComicProgress>,
    val preferences: UserPreferences?
)

class FirestoreSyncManager(private val context: Context) {

    private val _syncStatus = MutableStateFlow(SyncStatus.LOCAL_ONLY)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private val _lastSyncedMillis = MutableStateFlow<Long?>(null)
    val lastSyncedMillis: StateFlow<Long?> = _lastSyncedMillis.asStateFlow()

    private val firestore: FirebaseFirestore? by lazy {
        if (runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)) {
            FirebaseFirestore.getInstance().apply {
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
            }
        } else {
            null
        }
    }

    suspend fun pullUserBundle(uid: String): Result<RemoteUserBundle> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        _syncStatus.value = SyncStatus.SYNCING
        return runCatching {
            val userDoc = db.collection("users").document(uid)

            val progressSnap = userDoc.collection("progress").get().await()
            val progress = progressSnap.documents.mapNotNull { doc ->
                val contentId = doc.getString("contentId") ?: doc.id
                UserProgress(
                    contentId = contentId,
                    status = runCatching { WatchStatus.valueOf(doc.getString("status") ?: "NOT_STARTED") }
                        .getOrDefault(WatchStatus.NOT_STARTED),
                    personalRating = doc.getDouble("personalRating")?.toFloat(),
                    notes = doc.getString("notes") ?: "",
                    isFavourite = doc.getBoolean("isFavourite") ?: false,
                    completedAtMillis = doc.getLong("completedAtMillis"),
                    lastWatchedEpisodeId = doc.getString("lastWatchedEpisodeId"),
                    updatedAtMillis = doc.getLong("updatedAtMillis") ?: 0L
                )
            }

            val epSnap = userDoc.collection("episodeProgress").get().await()
            val episodes = epSnap.documents.mapNotNull { doc ->
                EpisodeProgress(
                    episodeId = doc.getString("episodeId") ?: doc.id,
                    contentId = doc.getString("contentId") ?: return@mapNotNull null,
                    seasonNumber = (doc.getLong("seasonNumber") ?: 1L).toInt(),
                    episodeNumber = (doc.getLong("episodeNumber") ?: 1L).toInt(),
                    isWatched = doc.getBoolean("isWatched") ?: false,
                    watchedAtMillis = doc.getLong("watchedAtMillis"),
                    updatedAtMillis = doc.getLong("updatedAtMillis") ?: 0L
                )
            }

            val histSnap = userDoc.collection("viewingHistory").get().await()
            val history = histSnap.documents.mapNotNull { doc ->
                ViewingHistoryEntry(
                    id = doc.getString("id") ?: doc.id,
                    contentId = doc.getString("contentId") ?: return@mapNotNull null,
                    episodeId = doc.getString("episodeId"),
                    eventType = doc.getString("eventType") ?: "COMPLETED",
                    timestampMillis = doc.getLong("timestampMillis") ?: 0L
                )
            }

            val comicSnap = userDoc.collection("comicProgress").get().await()
            val comics = comicSnap.documents.map { doc ->
                ComicProgress(
                    comicId = doc.getString("comicId") ?: doc.id,
                    isRead = doc.getBoolean("isRead") ?: false,
                    notes = doc.getString("notes") ?: "",
                    updatedAtMillis = doc.getLong("updatedAtMillis") ?: 0L
                )
            }

            val prefDoc = userDoc.collection("preferences").document("main").get().await()
            val preferences = if (prefDoc.exists()) {
                UserPreferences(
                    onboardingCompleted = prefDoc.getBoolean("onboardingCompleted") ?: true,
                    preferredWatchPath = runCatching {
                        WatchPathType.valueOf(prefDoc.getString("preferredWatchPath") ?: "ESSENTIAL")
                    }.getOrDefault(WatchPathType.ESSENTIAL),
                    themeMode = runCatching {
                        ThemeMode.valueOf(prefDoc.getString("themeMode") ?: "DARK")
                    }.getOrDefault(ThemeMode.DARK),
                    useDynamicColor = prefDoc.getBoolean("useDynamicColor") ?: false,
                    reducedMotionOverride = prefDoc.getBoolean("reducedMotionOverride") ?: false,
                    spoilerShieldEnabled = prefDoc.getBoolean("spoilerShieldEnabled") ?: true,
                    updatedAtMillis = prefDoc.getLong("updatedAtMillis") ?: 0L
                )
            } else null

            _syncStatus.value = SyncStatus.SYNCED
            _lastSyncedMillis.value = System.currentTimeMillis()
            RemoteUserBundle(progress, episodes, history, comics, preferences)
        }.onFailure {
            _syncStatus.value = SyncStatus.OFFLINE_PENDING
        }
    }

    suspend fun pushProgress(uid: String, item: UserProgress) {
        val db = firestore ?: return
        runCatching {
            val userDoc = db.collection("users").document(uid)
            val data = hashMapOf<String, Any?>(
                "contentId" to item.contentId,
                "status" to item.status.name,
                "personalRating" to item.personalRating,
                "notes" to item.notes,
                "isFavourite" to item.isFavourite,
                "completedAtMillis" to item.completedAtMillis,
                "lastWatchedEpisodeId" to item.lastWatchedEpisodeId,
                "updatedAtMillis" to item.updatedAtMillis
            )
            userDoc.collection("progress").document(item.contentId).set(data, SetOptions.merge()).await()
            _syncStatus.value = SyncStatus.SYNCED
            _lastSyncedMillis.value = System.currentTimeMillis()
        }.onFailure {
            _syncStatus.value = SyncStatus.OFFLINE_PENDING
        }
    }

    suspend fun pushEpisodeProgress(uid: String, ep: EpisodeProgress) {
        val db = firestore ?: return
        runCatching {
            val data = hashMapOf<String, Any?>(
                "episodeId" to ep.episodeId,
                "contentId" to ep.contentId,
                "seasonNumber" to ep.seasonNumber,
                "episodeNumber" to ep.episodeNumber,
                "isWatched" to ep.isWatched,
                "watchedAtMillis" to ep.watchedAtMillis,
                "updatedAtMillis" to ep.updatedAtMillis
            )
            db.collection("users").document(uid)
                .collection("episodeProgress").document(ep.episodeId)
                .set(data, SetOptions.merge()).await()
            _syncStatus.value = SyncStatus.SYNCED
            _lastSyncedMillis.value = System.currentTimeMillis()
        }.onFailure {
            _syncStatus.value = SyncStatus.OFFLINE_PENDING
        }
    }

    suspend fun pushHistoryEntry(uid: String, entry: ViewingHistoryEntry) {
        val db = firestore ?: return
        runCatching {
            val data = hashMapOf<String, Any?>(
                "id" to entry.id,
                "contentId" to entry.contentId,
                "episodeId" to entry.episodeId,
                "eventType" to entry.eventType,
                "timestampMillis" to entry.timestampMillis
            )
            db.collection("users").document(uid)
                .collection("viewingHistory").document(entry.id)
                .set(data, SetOptions.merge()).await()
        }.onFailure {
            _syncStatus.value = SyncStatus.OFFLINE_PENDING
        }
    }

    suspend fun pushComicProgress(uid: String, comic: ComicProgress) {
        val db = firestore ?: return
        runCatching {
            val data = hashMapOf<String, Any?>(
                "comicId" to comic.comicId,
                "isRead" to comic.isRead,
                "notes" to comic.notes,
                "updatedAtMillis" to comic.updatedAtMillis
            )
            db.collection("users").document(uid)
                .collection("comicProgress").document(comic.comicId)
                .set(data, SetOptions.merge()).await()
        }.onFailure {
            _syncStatus.value = SyncStatus.OFFLINE_PENDING
        }
    }

    suspend fun pushPreferences(uid: String, prefs: UserPreferences) {
        val db = firestore ?: return
        runCatching {
            val data = hashMapOf<String, Any?>(
                "onboardingCompleted" to prefs.onboardingCompleted,
                "preferredWatchPath" to prefs.preferredWatchPath.name,
                "themeMode" to prefs.themeMode.name,
                "useDynamicColor" to prefs.useDynamicColor,
                "reducedMotionOverride" to prefs.reducedMotionOverride,
                "spoilerShieldEnabled" to prefs.spoilerShieldEnabled,
                "updatedAtMillis" to prefs.updatedAtMillis
            )
            db.collection("users").document(uid)
                .collection("preferences").document("main")
                .set(data, SetOptions.merge()).await()
        }.onFailure {
            _syncStatus.value = SyncStatus.OFFLINE_PENDING
        }
    }

    suspend fun deleteAllRemoteUserData(uid: String) {
        val db = firestore ?: return
        runCatching {
            val userDoc = db.collection("users").document(uid)
            val subcollections = listOf(
                "progress", "episodeProgress", "viewingHistory", "comicProgress", "preferences"
            )
            for (sub in subcollections) {
                val snap = userDoc.collection(sub).get().await()
                for (doc in snap.documents) {
                    doc.reference.delete().await()
                }
            }
            userDoc.delete().await()
        }
    }
}
