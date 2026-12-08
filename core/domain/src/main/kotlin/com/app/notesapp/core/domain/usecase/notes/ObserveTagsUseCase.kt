package com.app.notesapp.core.domain.usecase.notes

import com.app.notesapp.core.domain.repository.NotesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** All distinct tags, most used first. Powers the filter chips. */
class ObserveTagsUseCase @Inject constructor(
    private val repository: NotesRepository,
) {
    operator fun invoke(): Flow<List<String>> =
        repository.observeNotes()
            .map { notes ->
                notes.flatMap { it.tags }
                    .groupingBy { it.lowercase() }
                    .eachCount()
                    .entries
                    .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                    .map { it.key }
            }
            .distinctUntilChanged()
}
