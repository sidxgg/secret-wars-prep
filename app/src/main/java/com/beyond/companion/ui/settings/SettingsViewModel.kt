package com.beyond.companion.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beyond.companion.data.remote.AuthUserState
import com.beyond.companion.data.remote.SyncStatus
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.model.ThemeMode
import com.beyond.companion.domain.model.UserPreferences
import com.beyond.companion.domain.model.WatchPathType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val auth: AuthUserState = AuthUserState(),
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
    val lastSyncedMillis: Long? = null,
    val statusMessage: String? = null
)

class SettingsViewModel(private val repository: BeyondRepository) : ViewModel() {

    private val messageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.preferences,
        repository.authState,
        repository.syncStatus,
        repository.lastSyncedMillis,
        messageFlow
    ) { prefs, auth, sync, lastSynced, msg ->
        SettingsUiState(prefs, auth, sync, lastSynced, msg)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        repository.updatePreferences { it.copy(themeMode = mode) }
    }

    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch {
        repository.updatePreferences { it.copy(useDynamicColor = enabled) }
    }

    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch {
        repository.updatePreferences { it.copy(reducedMotionOverride = enabled) }
    }

    fun setPreferredPath(path: WatchPathType) = viewModelScope.launch {
        repository.updatePreferences { it.copy(preferredWatchPath = path) }
    }

    fun signInWithGoogle(activityContext: Context) = viewModelScope.launch {
        val res = repository.signInWithGoogleAndMigrate(activityContext)
        messageFlow.value = res.fold(
            onSuccess = { "Signed in and synced local progress." },
            onFailure = { it.message ?: "Sign-in failed." }
        )
    }

    fun signOut(activityContext: Context) = viewModelScope.launch {
        repository.authManager.signOut(activityContext)
        messageFlow.value = "Signed out. Local tracking remains available."
    }

    fun triggerSync() = viewModelScope.launch {
        repository.syncNow()
        messageFlow.value = "Cloud synchronisation completed."
    }

    suspend fun generateJsonBackup(): String = repository.exportJsonBackup()
    suspend fun generateCsvBackup(): String = repository.exportCsvBackup()

    fun importJson(raw: String) = viewModelScope.launch {
        val res = repository.importJsonBackup(raw)
        messageFlow.value = res.fold(
            onSuccess = { count -> "Restored $count tracked items from backup." },
            onFailure = { "Import failed: ${it.message}" }
        )
    }

    fun deleteAllData(deleteAccount: Boolean) = viewModelScope.launch {
        repository.clearAllLocalAndRemoteData(deleteAccount)
        messageFlow.value = "All personal tracking data has been cleared."
    }

    companion object {
        fun factory(repository: BeyondRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(repository) as T
        }
    }
}
