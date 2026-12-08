package com.app.notesapp.core.domain.usecase.auth

import com.app.notesapp.core.domain.repository.AuthRepository
import javax.inject.Inject

class LogoutUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke() = repository.logout()
}

class ObserveCurrentUserUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    operator fun invoke() = repository.observeCurrentUser()
}
