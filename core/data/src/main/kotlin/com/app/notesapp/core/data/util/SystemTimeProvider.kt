package com.app.notesapp.core.data.util

import com.app.notesapp.core.domain.util.IdGenerator
import com.app.notesapp.core.domain.util.TimeProvider
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import java.util.UUID
import javax.inject.Inject

internal class SystemTimeProvider @Inject constructor() : TimeProvider {
    override fun now(): Instant = Clock.System.now()
}

/** Client-generated UUIDs let notes be created offline without asking the server for an id. */
internal class UuidGenerator @Inject constructor() : IdGenerator {
    override fun newId(): String = UUID.randomUUID().toString()
}
