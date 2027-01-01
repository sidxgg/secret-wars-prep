package com.beyond.companion.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beyond.companion.data.remote.TmdbCastMember
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.engine.ProgressCalculator
import com.beyond.companion.domain.engine.SeriesProgressSnapshot
import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.EpisodeProgress
import com.beyond.companion.domain.model.PaletteColors
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.ViewingHistoryEntry
import com.beyond.companion.domain.model.WatchStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DetailUiState(
    val item: ContentItem? = null,
    val progress: UserProgress? = null,
    val episodeMap: Map<String, EpisodeProgress> = emptyMap(),
    val seriesSnapshot: SeriesProgressSnapshot? = null,
    val history: List<ViewingHistoryEntry> = emptyList(),
    val prerequisiteItems: List<ContentItem> = emptyList(),
    val preparesForItems: List<ContentItem> = emptyList(),
    val castMembers: List<TmdbCastMember> = emptyList(),
    val cachedPalette: PaletteColors? = null
)

class DetailViewModel(
    private val contentId: String,
    private val repository: BeyondRepository
) : ViewModel() {

    private val paletteFlow = MutableStateFlow<PaletteColors?>(null)

    init {
        viewModelScope.launch {
            paletteFlow.value = repository.getCachedPalette(contentId)
            repository.enrichItemFromTmdbIfNeeded(contentId)
        }
    }

    private val baseFlow = combine(
        repository.catalog,
        repository.progressMap,
        repository.episodeProgressMap,
        repository.viewingHistory,
        paletteFlow
    ) { catalog, progressMap, episodeMap, history, palette ->
        val byId = catalog.associateBy { it.id }
        val item = byId[contentId]
        val progress = progressMap[contentId]
        val seriesSnap = item?.takeIf { it.isSeries }?.let {
            ProgressCalculator.calculateSeriesSnapshot(
                item = it,
                episodeProgressMap = episodeMap,
                existingStatus = progress?.status ?: WatchStatus.NOT_STARTED
            )
        }
        DetailUiState(
            item = item,
            progress = progress,
            episodeMap = episodeMap,
            seriesSnapshot = seriesSnap,
            history = history.filter { it.contentId == contentId },
            prerequisiteItems = item?.prerequisites?.mapNotNull { byId[it] } ?: emptyList(),
            preparesForItems = item?.preparesFor?.mapNotNull { byId[it] } ?: emptyList(),
            cachedPalette = palette
        )
    }

    val uiState: StateFlow<DetailUiState> = combine(baseFlow, repository.castByContentId) { base, castMap ->
        base.copy(castMembers = castMap[contentId].orEmpty())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DetailUiState())

    fun onPaletteExtracted(palette: PaletteColors) {
        paletteFlow.value = palette
        viewModelScope.launch { repository.saveCachedPalette(palette) }
    }

    fun setWatchStatus(status: WatchStatus) {
        viewModelScope.launch { repository.setWatchStatus(contentId, status) }
    }

    fun toggleFavourite() {
        viewModelScope.launch { repository.toggleFavourite(contentId) }
    }

    fun setPersonalRating(rating: Float?) {
        viewModelScope.launch { repository.updatePersonalRating(contentId, rating) }
    }

    fun saveNotes(notes: String) {
        viewModelScope.launch { repository.updateNotes(contentId, notes) }
    }

    fun toggleEpisode(episodeId: String, seasonNumber: Int, episodeNumber: Int, watched: Boolean) {
        val item = uiState.value.item ?: return
        viewModelScope.launch {
            repository.toggleEpisodeWatched(item, episodeId, seasonNumber, episodeNumber, watched)
        }
    }

    fun markSeasonWatched(seasonNumber: Int, watched: Boolean) {
        val item = uiState.value.item ?: return
        viewModelScope.launch {
            repository.markSeasonWatched(item, seasonNumber, watched)
        }
    }

    companion object {
        fun factory(contentId: String, repository: BeyondRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = DetailViewModel(contentId, repository) as T
        }
    }
}
