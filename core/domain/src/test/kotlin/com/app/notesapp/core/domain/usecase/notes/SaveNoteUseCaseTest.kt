package com.app.notesapp.core.domain.usecase.notes

import com.app.notesapp.core.common.AppError
import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.domain.fake.FakeNotesRepository
import com.app.notesapp.core.domain.fake.FixedTimeProvider
import com.app.notesapp.core.domain.fake.SequentialIdGenerator
import com.app.notesapp.core.domain.fake.testNote
import com.app.notesapp.core.model.NoteColor
import com.app.notesapp.core.model.SyncStatus
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveNoteUseCaseTest {

    private val repository = FakeNotesRepository()
    private val time = FixedTimeProvider(Instant.fromEpochMilliseconds(5_000))
    private val useCase = SaveNoteUseCase(repository, time, SequentialIdGenerator())

    private fun params(
        id: String? = null,
        title: String = "Title",
        content: String = "Body",
        tags: List<String> = emptyList(),
    ) = SaveNoteUseCase.Params(id, title, content, NoteColor.Blue, tags, isPinned = false)

    @Test
    fun `new note gets an id, timestamps and pending sync status`() = runTest {
        val result = useCase(params(), existing = null)

        assertEquals(AppResult.Success("generated-1"), result)
        val saved = repository.current().single()
        assertEquals(time.now, saved.createdAt)
        assertEquals(time.now, saved.updatedAt)
        assertEquals(SyncStatus.PendingUpload, saved.syncStatus)
    }

    @Test
    fun `editing keeps the original creation time`() = runTest {
        val existing = testNote("n1")
        useCase(params(id = "n1", title = "Edited"), existing = existing)

        val saved = repository.current().single()
        assertEquals(existing.createdAt, saved.createdAt)
        assertEquals("Edited", saved.title)
    }

    @Test
    fun `blank note is rejected and nothing is saved`() = runTest {
        val result = useCase(params(title = "  ", content = "\n"), existing = null)

        assertEquals(
            AppResult.Failure(AppError.Validation(SaveNoteUseCase.FIELD_EMPTY_NOTE)),
            result,
        )
        assertTrue(repository.current().isEmpty())
    }

    @Test
    fun `tags are trimmed, lower-cased, de-duplicated and capped`() = runTest {
        useCase(params(tags = listOf(" #Work", "work", "", "A", "b", "c", "d", "e")), existing = null)

        assertEquals(listOf("work", "a", "b", "c", "d"), repository.current().single().tags)
    }
}
