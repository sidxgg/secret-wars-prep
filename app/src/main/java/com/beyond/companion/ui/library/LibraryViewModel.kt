package com.beyond.companion.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beyond.companion.data.remote.AuthUserState
import com.beyond.companion.data.remote.SyncStatus
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.ViewingHistoryEntry
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class LibraryUiState(
    val displayName: String = "Multiverse Traveller",
    val subtitle: String = "Local Offline Mode",
    val isSignedIn: Boolean = false,
    val favourites: List<ContentItem> = emptyList(),
    val notedItems: List<Pair<ContentItem, UserProgress>> = emptyList(),
    val history: List<Pair<ViewingHistoryEntry, ContentItem?>> = emptyList(),
    val comicsReadCount: Int = 0,
    val totalComicsCount: Int = 0,
    val tmdbEnrichedCount: Int = 0,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

class LibraryViewModel(repository: BeyondRepository) : ViewModel() {

    val uiState: StateFlow<LibraryUiState> = combine(
        repository.catalog,
        repository.progressMap,
        repository.viewingHistory,
        repository.comics,
        repository.comicProgressMap
    ) { catalog, progressMap, history, comics, comicProgress ->
        val byId = catalog.associateBy { it.id }
        val favs = catalog.filter { progressMap[it.id]?.isFavourite == true }
        val noted = catalog.mapNotNull { item ->
            val p = progressMap[item.id]
            if (p != null && p.notes.isNotBlank()) item to p else null
        }
        val histPairs = history.take(25).map { entry -> entry to byId[entry.contentId] }
        val readCount = comicProgress.values.count { it.isRead }

        LibraryUiState(
            favourites = favs,
            notedItems = noted,
            history = histPairs,
            comicsReadCount = readCount,
            totalComicsCount = comics.size
        )
    }.combine(
        combine(
            repository.authState,
            repository.preferences,
            repository.tmdbEnrichedCount,
            repository.syncStatus
        ) { auth, prefs, enriched, sync ->
            QuadState(auth, prefs.localDisplayName, enriched, sync)
        }
    ) { base, meta ->
        val name = meta.auth.displayName?.takeIf { it.isNotBlank() }
            ?: meta.localName.takeIf { it.isNotBlank() }
            ?: "Multiverse Traveller"
        val sub = if (meta.auth.isSignedIn) {
            meta.auth.email ?: "Signed in with Google"
        } else {
            "Guest Mode · Local Storage"
        }
        base.copy(
            displayName = name,
            subtitle = sub,
            isSignedIn = meta.auth.isSignedIn,
            tmdbEnrichedCount = meta.enriched,
            syncStatus = meta.sync
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    private data class QuadState(
        val auth: AuthUserState,
        val localName: String,
        val enriched: Int,
        val sync: SyncStatus
    )

    companion object {
        fun factory(repository: BeyondRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = LibraryViewModel(repository) as T
        }
    }
}
