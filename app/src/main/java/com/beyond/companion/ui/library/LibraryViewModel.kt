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
import com.beyond.companion.domain.model.WatchStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class LibraryUiState(
    val auth: AuthUserState = AuthUserState(),
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
    val watchlist: List<ContentItem> = emptyList(),
    val favourites: List<ContentItem> = emptyList(),
    val notedItems: List<Pair<ContentItem, UserProgress>> = emptyList(),
    val history: List<Pair<ViewingHistoryEntry, ContentItem>> = emptyList(),
    val comicsReadCount: Int = 0,
    val comicsTotalCount: Int = 0
)

class LibraryViewModel(repository: BeyondRepository) : ViewModel() {

    val uiState: StateFlow<LibraryUiState> = combine(
        repository.catalog,
        repository.progressMap,
        repository.viewingHistory,
        repository.comicProgressMap,
        repository.authState
    ) { catalog, progressMap, history, comicProgress, auth ->
        val byId = catalog.associateBy { it.id }
        val watchlist = progressMap.values
            .filter { it.status == WatchStatus.PLANNED }
            .mapNotNull { byId[it.contentId] }
        val favourites = progressMap.values
            .filter { it.isFavourite }
            .mapNotNull { byId[it.contentId] }
        val noted = progressMap.values
            .filter { it.notes.isNotBlank() }
            .sortedByDescending { it.updatedAtMillis }
            .mapNotNull { p -> byId[p.contentId]?.let { it to p } }
        val histPairs = history.mapNotNull { h -> byId[h.contentId]?.let { h to it } }.take(30)

        LibraryUiState(
            auth = auth,
            syncStatus = repository.syncStatus.value,
            watchlist = watchlist,
            favourites = favourites,
            notedItems = noted,
            history = histPairs,
            comicsReadCount = comicProgress.values.count { it.isRead },
            comicsTotalCount = repository.comics.value.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState())

    companion object {
        fun factory(repository: BeyondRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = LibraryViewModel(repository) as T
        }
    }
}
