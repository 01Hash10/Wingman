package com.tindermirror.work

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tindermirror.domain.sync.SyncEngine
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class FullSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncEngine: SyncEngine
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            syncEngine.fullSync()
            Result.success()
        } catch (e: Exception) {
            Log.e("FullSyncWorker", "Full sync failed", e)
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}
