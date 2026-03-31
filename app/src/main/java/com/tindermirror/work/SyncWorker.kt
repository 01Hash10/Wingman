package com.tindermirror.work

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tindermirror.data.preferences.UserPreferences
import com.tindermirror.domain.automation.AutomationEngine
import com.tindermirror.domain.sync.SyncEngine
import com.tindermirror.domain.sync.SyncResult
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncEngine: SyncEngine,
    private val automationEngine: AutomationEngine,
    private val preferences: UserPreferences
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val syncResult = syncEngine.incrementalSync()

            if (syncResult is SyncResult.Success) {
                val myUserId = preferences.getMyUserId()
                automationEngine.processNewEvents(myUserId)
            }

            Result.success()
        } catch (e: Exception) {
            Log.e("SyncWorker", "Sync failed", e)
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}
