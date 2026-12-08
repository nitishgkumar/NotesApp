package com.app.notesapp.core.domain.fake

import com.app.notesapp.core.domain.util.IdGenerator
import com.app.notesapp.core.domain.util.TimeProvider
import com.app.notesapp.core.model.Note
import com.app.notesapp.core.model.NoteColor
import com.app.notesapp.core.model.SyncStatus
import kotlinx.datetime.Instant

fun testNote(
    id: String,
    title: String = "Title $id",
    content: String = "Content $id",
    tags: List<String> = emptyList(),
    isPinned: Boolean = false,
    updatedAtMillis: Long = 0,
) = Note(
    id = id,
    title = title,
    content = content,
    color = NoteColor.Default,
    tags = tags,
    isPinned = isPinned,
    createdAt = Instant.fromEpochMilliseconds(0),
    updatedAt = Instant.fromEpochMilliseconds(updatedAtMillis),
    syncStatus = SyncStatus.Synced,
)

class FixedTimeProvider(var now: Instant = Instant.fromEpochMilliseconds(1_000)) : TimeProvider {
    override fun now(): Instant = now
}

class SequentialIdGenerator : IdGenerator {
    private var next = 1
    override fun newId(): String = "generated-${next++}"
}
