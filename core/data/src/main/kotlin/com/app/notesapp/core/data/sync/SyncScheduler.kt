package com.app.notesapp.core.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.app.notesapp.core.network.NetworkConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

interface SyncScheduler {
    /** Push local changes soon (runs when the device is online). */
    fun requestSync()

    /** Safety net: pull server changes every few hours even if the app isn't opened. */
    fun schedulePeriodicSync()
    fun cancelAll()
}

@Singleton
internal class WorkManagerSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    networkConfig: NetworkConfig,
) : SyncScheduler {

    private val workManager get() = WorkManager.getInstance(context)

    // Real backend: only run when online. Mock backend lives inside the app, so a
    // network is not needed (and emulators often have no validated internet).
    private val constraints = Constraints.Builder()
        .setRequiredNetworkType(
            if (networkConfig.useMockBackend) NetworkType.NOT_REQUIRED else NetworkType.CONNECTED,
        )
        .build()

    override fun requestSync() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        // APPEND_OR_REPLACE: an edit made while a sync is running queues one more run,
        // so the latest change is never skipped; many quick edits still collapse into one.
        workManager.enqueueUniqueWork(ONE_TIME_WORK, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    override fun schedulePeriodicSync() {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(PERIODIC_HOURS, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        workManager.enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    override fun cancelAll() {
        workManager.cancelUniqueWork(ONE_TIME_WORK)
        workManager.cancelUniqueWork(PERIODIC_WORK)
    }

    private companion object {
        const val ONE_TIME_WORK = "notes_sync"
        const val PERIODIC_WORK = "notes_periodic_sync"
        const val BACKOFF_SECONDS = 10L
        const val PERIODIC_HOURS = 6L
    }
}
