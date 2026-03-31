package com.tindermirror.data.db.dao

import androidx.room.*
import com.tindermirror.data.db.entities.ProfileSeenEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles_seen ORDER BY seenAt DESC")
    fun observeAll(): Flow<List<ProfileSeenEntity>>

    @Query("SELECT COUNT(*) FROM profiles_seen")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM profiles_seen WHERE action = :action")
    fun observeCountByAction(action: String): Flow<Int>

    @Upsert
    suspend fun upsert(profile: ProfileSeenEntity)
}
