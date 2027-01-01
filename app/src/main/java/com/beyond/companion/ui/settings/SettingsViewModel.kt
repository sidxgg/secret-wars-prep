package com.beyond.companion.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beyond.companion.data.remote.AuthUserState
import com.beyond.companion.data.remote.SyncStatus
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.model.BrowseLayoutMode
import com.beyond.companion.domain.model.ThemeMode
import com.beyond.companion.domain.model.UserPreferences
import com.beyond.companion.domain.model.WatchPathType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(val repository: BeyondRepository) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = repository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val authState: StateFlow<AuthUserState> = repository.authState
    val syncStatus: StateFlow<SyncStatus> = repository.syncStatus
    val tmdbEnrichedCount: StateFlow<Int> = repository.tmdbEnrichedCount
    val isEnrichingTmdb: StateFlow<Boolean> = repository.isEnrichingTmdb

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun setThemeMode(mode: ThemeMode) = updatePrefs { it.copy(themeMode = mode) }
    fun setAmoledBlack(enabled: Boolean) = updatePrefs { it.copy(amoledBlack = enabled) }
    fun getAppSha1(): String = repository.authManager.getSigningSha1()
    fun setDynamicColor(enabled: Boolean) = updatePrefs { it.copy(useDynamicColor = enabled) }
    fun setReducedMotion(enabled: Boolean) = updatePrefs { it.copy(reducedMotionOverride = enabled) }
    fun setComfortDensity(enabled: Boolean) = updatePrefs { it.copy(comfortDensity = enabled) }
    fun setHighContrastBorders(enabled: Boolean) = updatePrefs { it.copy(highContrastBorders = enabled) }

    fun setPreferredWatchPath(path: WatchPathType) = updatePrefs { it.copy(preferredWatchPath = path) }
    fun setSpoilerShield(enabled: Boolean) = updatePrefs { it.copy(spoilerShieldEnabled = enabled) }
    fun setShowUnreleased(enabled: Boolean) = updatePrefs { it.copy(showUnreleasedTitles = enabled) }
    fun setAutoAdvanceEpisode(enabled: Boolean) = updatePrefs { it.copy(autoAdvanceEpisode = enabled) }
    fun setDefaultExploreLayout(layout: BrowseLayoutMode) = updatePrefs { it.copy(defaultExploreLayout = layout) }

    fun saveLocalDisplayName(name: String) {
        updatePrefs { it.copy(localDisplayName = name.trim()) }
        _statusMessage.value = "Profile name updated."
    }

    fun saveTmdbKeyAndSync(apiKey: String) {
        val cleaned = apiKey.trim()
        viewModelScope.launch {
            repository.updatePreferences { it.copy(userTmdbApiKey = cleaned) }
            if (cleaned.isBlank()) {
                _statusMessage.value = "TMDB API key cleared."
                return@launch
            }
            _statusMessage.value = "Syncing official posters, ratings & trailers from TMDB…"
            val count = repository.enrichAllCatalogFromTmdb(cleaned)
            _statusMessage.value = if (count > 0) {
                "Synced official posters & trailers for $count titles!"
            } else {
                "Could not reach TMDB or key was rejected. Double-check your TMDB API key (v3)."
            }
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            val res = repository.signInWithGoogleAndMigrate(activityContext)
            _statusMessage.value = res.fold(
                onSuccess = { "Signed in as ${it.displayName ?: it.email ?: "Google User"}." },
                onFailure = { it.message ?: "Google Sign-In failed." }
            )
        }
    }

    fun signOut(activityContext: Context) {
        viewModelScope.launch {
            repository.authManager.signOut(activityContext)
            _statusMessage.value = "Signed out. Switched to Local Guest Mode."
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            repository.syncNow()
            _statusMessage.value = "Cloud sync triggered."
        }
    }

    fun resetProgressOnly() {
        viewModelScope.launch {
            repository.resetProgressOnly()
            _statusMessage.value = "Watch progress cleared. Preferences & TMDB key kept."
        }
    }

    fun deleteAllData(deleteCloud: Boolean) {
        viewModelScope.launch {
            repository.clearAllLocalAndRemoteData(deleteCloud)
            _statusMessage.value = "All local data cleared."
        }
    }

    fun exportJson(onReady: (String) -> Unit) {
        viewModelScope.launch { onReady(repository.exportJsonBackup()) }
    }

    fun exportCsv(onReady: (String) -> Unit) {
        viewModelScope.launch { onReady(repository.exportCsvBackup()) }
    }

    fun importJson(raw: String) {
        viewModelScope.launch {
            val res = repository.importJsonBackup(raw)
            _statusMessage.value = res.fold(
                onSuccess = { "Restored $it tracked titles from backup." },
                onFailure = { "Import failed: ${it.message}" }
            )
        }
    }

    private fun updatePrefs(transform: (UserPreferences) -> UserPreferences) {
        viewModelScope.launch { repository.updatePreferences(transform) }
    }

    companion object {
        fun factory(repository: BeyondRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(repository) as T
        }
    }
}
