package com.app.notesapp.core.domain.usecase.auth

import com.app.notesapp.core.common.AppError
import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.domain.repository.AuthRepository
import com.app.notesapp.core.model.User
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class LoginUseCaseTest {

    private val repository = mockk<AuthRepository>()
    private val useCase = LoginUseCase(repository)

    @Test
    fun `invalid email fails validation without calling the server`() = runTest {
        val result = useCase("not-an-email", "secret123")

        assertEquals(AppResult.Failure(AppError.Validation(LoginUseCase.FIELD_EMAIL)), result)
        coVerify(exactly = 0) { repository.login(any(), any()) }
    }

    @Test
    fun `short password fails validation`() = runTest {
        val result = useCase("demo@notesapp.dev", "123")

        assertEquals(AppResult.Failure(AppError.Validation(LoginUseCase.FIELD_PASSWORD)), result)
    }

    @Test
    fun `valid input is trimmed and passed to the repository`() = runTest {
        val user = User("1", "Demo", "demo@notesapp.dev")
        coEvery { repository.login("demo@notesapp.dev", "Demo@123") } returns AppResult.Success(user)

        val result = useCase("  demo@notesapp.dev ", "Demo@123")

        assertEquals(AppResult.Success(user), result)
    }
}
