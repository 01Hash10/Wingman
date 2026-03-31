package com.tindermirror.data.db.dao

import androidx.room.*
import com.tindermirror.data.db.entities.CronJobEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CronDao {
    @Query("SELECT * FROM cron_jobs ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CronJobEntity>>

    @Query("SELECT * FROM cron_jobs WHERE isEnabled = 1")
    suspend fun getEnabledJobs(): List<CronJobEntity>

    @Query("SELECT * FROM cron_jobs WHERE id = :id")
    suspend fun getById(id: Long): CronJobEntity?

    @Upsert
    suspend fun upsert(job: CronJobEntity)

    @Delete
    suspend fun delete(job: CronJobEntity)

    @Query("UPDATE cron_jobs SET lastRunAt = :time, nextRunAt = :time + (intervalMinutes * 60000) WHERE id = :id")
    suspend fun updateLastRun(id: Long, time: Long = System.currentTimeMillis())
}
