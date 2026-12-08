package com.app.notesapp.core.domain.util

import kotlinx.datetime.Instant

/** Abstraction over "now" and id generation so use cases are deterministic in tests. */
interface TimeProvider {
    fun now(): Instant
}

interface IdGenerator {
    fun newId(): String
}
