package com.tindermirror.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cron_jobs")
data class CronJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,           // "sync", "auto_reply", "backup", "auto_like"
    val intervalMinutes: Int,
    val isEnabled: Boolean = true,
    val lastRunAt: Long? = null,
    val nextRunAt: Long? = null,
    val config: String = "{}",
    val createdAt: Long = System.currentTimeMillis()
)
