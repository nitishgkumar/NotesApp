package com.app.notesapp.core.database.entity

import com.app.notesapp.core.model.Note
import com.app.notesapp.core.model.NoteColor
import com.app.notesapp.core.model.SyncStatus
import kotlinx.datetime.Instant

fun NoteEntity.asExternalModel(): Note = Note(
    id = id,
    title = title,
    content = content,
    color = enumValueOrDefault(color, NoteColor.Default),
    tags = tags,
    isPinned = isPinned,
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
    syncStatus = enumValueOrDefault(syncStatus, SyncStatus.PendingUpload),
)

fun Note.asEntity(isDeleted: Boolean = false): NoteEntity = NoteEntity(
    id = id,
    title = title,
    content = content,
    color = color.name,
    tags = tags,
    isPinned = isPinned,
    createdAt = createdAt.toEpochMilliseconds(),
    updatedAt = updatedAt.toEpochMilliseconds(),
    syncStatus = syncStatus.name,
    isDeleted = isDeleted,
)

private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default
