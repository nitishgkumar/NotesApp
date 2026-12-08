package com.app.notesapp.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.notesapp.core.common.AppError
import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.domain.usecase.auth.LoginUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val emailError: Int? = null,
    val passwordError: Int? = null,
    val formError: Int? = null,
) {
    val canSubmit: Boolean get() = email.isNotBlank() && password.isNotBlank() && !isLoading
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val login: LoginUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val loggedInChannel = Channel<Unit>(Channel.CONFLATED)
    val loggedIn: Flow<Unit> = loggedInChannel.receiveAsFlow()

    fun onEmailChange(value: String) =
        _uiState.update { it.copy(email = value, emailError = null, formError = null) }

    fun onPasswordChange(value: String) =
        _uiState.update { it.copy(password = value, passwordError = null, formError = null) }

    fun onUseDemoAccount() =
        _uiState.update { LoginUiState(email = DEMO_EMAIL, password = DEMO_PASSWORD) }

    fun onSubmit() {
        val state = _uiState.value
        if (!state.canSubmit) return
        _uiState.update { it.copy(isLoading = true, formError = null) }

        viewModelScope.launch {
            when (val result = login(state.email, state.password)) {
                is AppResult.Success -> loggedInChannel.send(Unit)
                is AppResult.Failure -> _uiState.update { it.withError(result.error).copy(isLoading = false) }
            }
        }
    }

    private fun LoginUiState.withError(error: AppError): LoginUiState = when {
        error is AppError.Validation && error.field == LoginUseCase.FIELD_EMAIL ->
            copy(emailError = R.string.auth_error_email)
        error is AppError.Validation && error.field == LoginUseCase.FIELD_PASSWORD ->
            copy(passwordError = R.string.auth_error_password)
        error is AppError.Unauthorized -> copy(formError = R.string.auth_error_credentials)
        error is AppError.Network -> copy(formError = R.string.auth_error_network)
        else -> copy(formError = R.string.auth_error_generic)
    }

    private companion object {
        // Mock backend credentials, shown on screen for reviewers. Never ship real ones.
        const val DEMO_EMAIL = "demo@notesapp.dev"
        const val DEMO_PASSWORD = "Demo@123"
    }
}
