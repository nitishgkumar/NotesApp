package com.app.notesapp.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.domain.usecase.auth.LogoutUseCase
import com.app.notesapp.core.domain.usecase.auth.ObserveCurrentUserUseCase
import com.app.notesapp.core.domain.usecase.notes.ObservePendingSyncCountUseCase
import com.app.notesapp.core.domain.usecase.notes.SyncNotesUseCase
import com.app.notesapp.core.domain.usecase.settings.ObservePreferencesUseCase
import com.app.notesapp.core.domain.usecase.settings.SetAppLockUseCase
import com.app.notesapp.core.domain.usecase.settings.SetThemeModeUseCase
import com.app.notesapp.core.model.ThemeMode
import com.app.notesapp.core.model.User
import com.app.notesapp.core.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Build info the app module passes in (feature modules can't see the app's BuildConfig). */
data class AppInfo(val versionName: String, val environment: String)

data class SettingsUiState(
    val user: User? = null,
    val preferences: UserPreferences = UserPreferences(),
    val isSyncing: Boolean = false,
    /** Local changes the server hasn't confirmed; signing out now would delete them. */
    val pendingSyncCount: Int = 0,
    val showLogoutConfirm: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observePreferences: ObservePreferencesUseCase,
    observeCurrentUser: ObserveCurrentUserUseCase,
    private val setThemeMode: SetThemeModeUseCase,
    private val setAppLock: SetAppLockUseCase,
    private val syncNotes: SyncNotesUseCase,
    private val logout: LogoutUseCase,
    observePendingSyncCount: ObservePendingSyncCountUseCase,
) : ViewModel() {

    private val isSyncing = MutableStateFlow(false)
    private val showLogoutConfirm = MutableStateFlow(false)

    private val messageChannel = Channel<Int>(Channel.BUFFERED)
    val messages: Flow<Int> = messageChannel.receiveAsFlow()

    val uiState: StateFlow<SettingsUiState> =
        combine(
            observeCurrentUser(),
            observePreferences(),
            isSyncing,
            observePendingSyncCount(),
            showLogoutConfirm,
            ::SettingsUiState,
        )
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun onThemeChange(mode: ThemeMode) = viewModelScope.launch { setThemeMode(mode) }

    fun onAppLockChange(enabled: Boolean) = viewModelScope.launch { setAppLock(enabled) }

    fun onSyncNow() = viewModelScope.launch {
        isSyncing.value = true
        val result = syncNotes()
        isSyncing.value = false
        messageChannel.send(if (result is AppResult.Success) R.string.settings_sync_done else R.string.settings_sync_failed)
    }

    /**
     * Sign-out deletes local notes, so first try to upload pending changes. The dialog then
     * shows how many (if any) are still unsynced and would be lost.
     */
    fun onLogoutClick() = viewModelScope.launch {
        if (isSyncing.value) return@launch
        isSyncing.value = true
        syncNotes()
        isSyncing.value = false
        showLogoutConfirm.value = true
    }

    fun onLogoutDismiss() {
        showLogoutConfirm.value = false
    }

    /** The app's root observes the signed-in user and returns to Login by itself. */
    fun onLogoutConfirm() = viewModelScope.launch {
        showLogoutConfirm.value = false
        logout()
    }
}
