package com.app.notesapp.core.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.app.notesapp.core.common.AppError
import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.domain.repository.NotesRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber

@HiltWorker
internal class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: NotesRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result =
        when (val result = repository.sync()) {
            is AppResult.Success -> Result.success()
            is AppResult.Failure -> when {
                // Retrying can't fix a signed-out user; the app shows the login screen instead.
                result.error is AppError.Unauthorized -> Result.failure()
                runAttemptCount < MAX_ATTEMPTS -> {
                    Timber.w("Sync failed (%s), retry #%d", result.error, runAttemptCount + 1)
                    Result.retry()
                }
                else -> Result.failure()
            }
        }

    private companion object {
        const val MAX_ATTEMPTS = 5
    }
}
