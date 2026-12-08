package com.app.notesapp.core.common

import javax.inject.Qualifier

/**
 * Coroutine dispatchers are injected, never hard-coded, so tests can swap in a
 * TestDispatcher and run deterministically.
 */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class Dispatcher(val dispatcher: NotesDispatchers)

enum class NotesDispatchers { Default, IO }

/** Scope that outlives any screen, used for work that must finish (e.g. sync after save). */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class ApplicationScope
