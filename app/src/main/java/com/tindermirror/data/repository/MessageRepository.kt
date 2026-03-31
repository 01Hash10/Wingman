package com.tindermirror.data.repository

import com.tindermirror.data.db.dao.MessageDao
import com.tindermirror.data.db.entities.MessageEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MessageRepository @Inject constructor(
    private val messageDao: MessageDao
) {
    fun observeByMatch(matchId: String): Flow<List<MessageEntity>> =
        messageDao.observeByMatch(matchId)

    fun observeRecent(limit: Int = 50): Flow<List<MessageEntity>> =
        messageDao.observeRecent(limit)

    fun observeCount(): Flow<Int> = messageDao.observeCount()
}
