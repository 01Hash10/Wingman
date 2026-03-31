package com.tindermirror.data.db.dao

import androidx.room.*
import com.tindermirror.data.db.entities.MatchEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MatchDao {
    @Query("SELECT * FROM matches ORDER BY lastActivity DESC")
    fun observeAll(): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches WHERE matchId = :matchId")
    suspend fun getById(matchId: String): MatchEntity?

    @Query("SELECT * FROM matches WHERE isNew = 1")
    suspend fun getNewMatches(): List<MatchEntity>

    @Query("SELECT * FROM matches WHERE capturedAt > :since ORDER BY lastActivity DESC")
    suspend fun getActiveMatches(since: Long): List<MatchEntity>

    @Query("SELECT COUNT(*) FROM matches")
    fun observeCount(): Flow<Int>

    @Upsert
    suspend fun upsertAll(matches: List<MatchEntity>)

    @Query("UPDATE matches SET isNew = 0 WHERE matchId = :matchId")
    suspend fun markProcessed(matchId: String)
}
