package com.tindermirror.work

import androidx.work.*
import com.tindermirror.data.db.dao.CronDao
import com.tindermirror.data.db.entities.CronJobEntity
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CronScheduler @Inject constructor(
    private val workManager: WorkManager,
    private val cronDao: CronDao
) {
    companion object {
        const val SYNC_WORK = "tinder_sync"
        const val FULL_SYNC_WORK = "tinder_full_sync"
        const val BACKUP_WORK = "tinder_backup"
    }

    suspend fun setupAllJobs() {
        val jobs = cronDao.getEnabledJobs()
        jobs.forEach { job -> scheduleJob(job) }
    }

    fun scheduleJob(job: CronJobEntity) {
        val workName = "${job.type}_${job.id}"

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<SyncWorker>(
            repeatInterval = job.intervalMinutes.toLong(),
            repeatIntervalTimeUnit = TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .setInputData(workDataOf("job_type" to job.type))
            .build()

        workManager.enqueueUniquePeriodicWork(
            workName,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun setupIncrementalSync(intervalMinutes: Int = 5) {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(
            intervalMinutes.toLong(), TimeUnit.MINUTES
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        workManager.enqueueUniquePeriodicWork(
            SYNC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun setupFullSync() {
        val request = PeriodicWorkRequestBuilder<FullSyncWorker>(
            1, TimeUnit.DAYS
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.UNMETERED)
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .build()

        workManager.enqueueUniquePeriodicWork(
            FULL_SYNC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun setupBackup() {
        val request = PeriodicWorkRequestBuilder<BackupWorker>(
            7, TimeUnit.DAYS
        ).build()

        workManager.enqueueUniquePeriodicWork(
            BACKUP_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun cancelJob(workName: String) {
        workManager.cancelUniqueWork(workName)
    }
}
