package com.app.notesapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.notesapp.core.domain.usecase.auth.ObserveCurrentUserUseCase
import com.app.notesapp.core.domain.usecase.settings.ObservePreferencesUseCase
import com.app.notesapp.core.model.User
import com.app.notesapp.core.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface MainUiState {
    data object Loading : MainUiState
    data class Ready(val user: User?, val preferences: UserPreferences) : MainUiState
}

/** App-level state: who is signed in, theme, and whether the app lock screen is up. */
@HiltViewModel
class MainViewModel @Inject constructor(
    observeCurrentUser: ObserveCurrentUserUseCase,
    observePreferences: ObservePreferencesUseCase,
) : ViewModel() {

    val uiState: StateFlow<MainUiState> =
        combine(observeCurrentUser(), observePreferences()) { user, prefs -> MainUiState.Ready(user, prefs) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState.Loading)

    // Starts locked; the UI only shows the lock if app lock is enabled and a user is signed in.
    private val _isLocked = MutableStateFlow(true)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    init {
        // If app lock is off at start-up, begin unlocked, so turning it on later in
        // Settings doesn't immediately cover the screen.
        viewModelScope.launch {
            val ready = uiState.filterIsInstance<MainUiState.Ready>().first()
            if (!ready.preferences.appLockEnabled) unlock()
        }
    }

    /** Called when the app goes to the background. */
    fun lock() {
        val ready = uiState.value as? MainUiState.Ready ?: return
        if (ready.preferences.appLockEnabled) _isLocked.value = true
    }

    fun unlock() {
        _isLocked.value = false
    }
}
