package com.app.notesapp.core.datastore

import javax.inject.Qualifier

/** Two separate files: signing out wipes the session without touching e.g. the theme. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class SessionDataStore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class PreferencesDataStore
