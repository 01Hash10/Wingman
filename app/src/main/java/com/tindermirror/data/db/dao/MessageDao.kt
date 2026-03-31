package com.tindermirror.data.db.dao

import androidx.room.*
import com.tindermirror.data.db.entities.MessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE matchId = :matchId ORDER BY sentDate ASC")
    fun observeByMatch(matchId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE isProcessed = 0 AND senderId != :myUserId ORDER BY sentDate ASC")
    suspend fun getUnprocessedIncoming(myUserId: String): List<MessageEntity>

    @Query("SELECT * FROM messages ORDER BY sentDate DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<MessageEntity>>

    @Upsert
    suspend fun upsertAll(messages: List<MessageEntity>)

    @Query("UPDATE messages SET isProcessed = 1 WHERE messageId = :id")
    suspend fun markProcessed(id: String)

    @Query("SELECT COUNT(*) FROM messages")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM messages WHERE matchId = :matchId")
    fun observeCountByMatch(matchId: String): Flow<Int>
}
