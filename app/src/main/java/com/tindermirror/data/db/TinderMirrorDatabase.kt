package com.tindermirror.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.tindermirror.data.db.dao.*
import com.tindermirror.data.db.entities.*

@Database(
    entities = [
        MatchEntity::class,
        MessageEntity::class,
        ProfileSeenEntity::class,
        AutomationRuleEntity::class,
        CronJobEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TinderMirrorDatabase : RoomDatabase() {
    abstract fun matchDao(): MatchDao
    abstract fun messageDao(): MessageDao
    abstract fun profileDao(): ProfileDao
    abstract fun automationDao(): AutomationDao
    abstract fun cronDao(): CronDao
}
