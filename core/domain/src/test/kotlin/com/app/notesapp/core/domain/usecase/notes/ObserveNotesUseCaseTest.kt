package com.app.notesapp.core.domain.usecase.notes

import app.cash.turbine.test
import com.app.notesapp.core.domain.fake.FakeNotesRepository
import com.app.notesapp.core.domain.fake.testNote
import com.app.notesapp.core.model.NoteFilter
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveNotesUseCaseTest {

    private val repository = FakeNotesRepository(
        listOf(
            testNote("old", title = "Groceries", tags = listOf("personal"), updatedAtMillis = 1),
            testNote("new", title = "Sprint plan", tags = listOf("work"), updatedAtMillis = 3),
            testNote("pinned", title = "Welcome", isPinned = true, updatedAtMillis = 2),
        ),
    )
    private val useCase = ObserveNotesUseCase(repository)

    @Test
    fun `pinned notes come first, then most recently updated`() = runTest {
        useCase(query = "", filter = NoteFilter.All).test {
            assertEquals(listOf("pinned", "new", "old"), awaitItem().map { it.id })
        }
    }

    @Test
    fun `pinned filter returns only pinned notes`() = runTest {
        useCase(query = "", filter = NoteFilter.Pinned).test {
            assertEquals(listOf("pinned"), awaitItem().map { it.id })
        }
    }

    @Test
    fun `tag filter is case insensitive`() = runTest {
        useCase(query = "", filter = NoteFilter.Tag("WORK")).test {
            assertEquals(listOf("new"), awaitItem().map { it.id })
        }
    }

    @Test
    fun `search matches title, content and tags ignoring case and spaces`() = runTest {
        useCase(query = "  groc ", filter = NoteFilter.All).test {
            assertEquals(listOf("old"), awaitItem().map { it.id })
        }
        useCase(query = "PERSONAL", filter = NoteFilter.All).test {
            assertEquals(listOf("old"), awaitItem().map { it.id })
        }
    }

    @Test
    fun `list updates when the repository changes`() = runTest {
        useCase(query = "", filter = NoteFilter.All).test {
            assertEquals(3, awaitItem().size)
            repository.delete("old")
            assertEquals(listOf("pinned", "new"), awaitItem().map { it.id })
        }
    }
}
