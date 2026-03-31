package com.tindermirror.work

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.File

@HiltWorker
class BackupWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val dbFile = appContext.getDatabasePath("tinder_mirror.db")
            if (!dbFile.exists()) return Result.success()

            val backupDir = File(appContext.filesDir, "backups")
            backupDir.mkdirs()

            val timestamp = System.currentTimeMillis()
            val backupFile = File(backupDir, "tinder_mirror_$timestamp.db")
            dbFile.copyTo(backupFile, overwrite = true)

            // Keep only last 3 backups
            backupDir.listFiles()
                ?.sortedByDescending { it.lastModified() }
                ?.drop(3)
                ?.forEach { it.delete() }

            Log.i("BackupWorker", "Backup created: ${backupFile.name}")
            Result.success()
        } catch (e: Exception) {
            Log.e("BackupWorker", "Backup failed", e)
            Result.failure()
        }
    }
}
