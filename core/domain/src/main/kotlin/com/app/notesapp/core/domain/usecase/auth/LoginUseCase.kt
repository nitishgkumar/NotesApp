package com.app.notesapp.core.domain.usecase.auth

import com.app.notesapp.core.common.AppError
import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.domain.repository.AuthRepository
import com.app.notesapp.core.model.User
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(email: String, password: String): AppResult<User> {
        val trimmedEmail = email.trim()
        if (!EMAIL_REGEX.matches(trimmedEmail)) {
            return AppResult.Failure(AppError.Validation(field = FIELD_EMAIL))
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            return AppResult.Failure(AppError.Validation(field = FIELD_PASSWORD))
        }
        return repository.login(trimmedEmail, password)
    }

    companion object {
        const val FIELD_EMAIL = "email"
        const val FIELD_PASSWORD = "password"
        const val MIN_PASSWORD_LENGTH = 6
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
