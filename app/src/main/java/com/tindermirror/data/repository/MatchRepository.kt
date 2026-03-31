package com.tindermirror.data.repository

import com.tindermirror.data.db.dao.MatchDao
import com.tindermirror.data.db.entities.MatchEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MatchRepository @Inject constructor(
    private val matchDao: MatchDao
) {
    fun observeAll(): Flow<List<MatchEntity>> = matchDao.observeAll()

    fun observeCount(): Flow<Int> = matchDao.observeCount()

    suspend fun getById(matchId: String): MatchEntity? = matchDao.getById(matchId)
}
