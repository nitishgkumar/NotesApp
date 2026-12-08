package com.app.notesapp.core.data.mapper

import com.app.notesapp.core.database.entity.NoteEntity
import com.app.notesapp.core.model.SyncStatus
import com.app.notesapp.core.network.dto.NoteDto

internal fun NoteEntity.asNetworkModel(): NoteDto = NoteDto(
    id = id,
    title = title,
    content = content,
    color = color,
    tags = tags,
    isPinned = isPinned,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun NoteDto.asEntity(): NoteEntity = NoteEntity(
    id = id,
    title = title,
    content = content,
    color = color,
    tags = tags,
    isPinned = isPinned,
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncStatus = SyncStatus.Synced.name,
    isDeleted = false,
)
