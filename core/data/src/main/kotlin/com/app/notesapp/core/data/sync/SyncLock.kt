package com.app.notesapp.core.data.sync

import kotlinx.coroutines.sync.Mutex
import javax.inject.Inject
import javax.inject.Singleton

/**
 * One lock shared by sync, sign-in and sign-out. Anything that wipes or rewrites local
 * notes takes it, so a sync that is still running can never write notes back after a
 * sign-out or account switch has cleared them.
 */
@Singleton
internal class SyncLock @Inject constructor() {
    val mutex = Mutex()
}
