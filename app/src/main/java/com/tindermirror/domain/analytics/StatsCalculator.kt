package com.tindermirror.domain.analytics

import com.tindermirror.data.db.dao.MatchDao
import com.tindermirror.data.db.dao.MessageDao
import com.tindermirror.data.db.dao.ProfileDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

data class DashboardStats(
    val totalMatches: Int = 0,
    val totalMessages: Int = 0,
    val totalProfilesSeen: Int = 0,
    val totalLikes: Int = 0,
    val totalPasses: Int = 0
)

@Singleton
class StatsCalculator @Inject constructor(
    private val matchDao: MatchDao,
    private val messageDao: MessageDao,
    private val profileDao: ProfileDao
) {
    fun observeStats(): Flow<DashboardStats> = combine(
        matchDao.observeCount(),
        messageDao.observeCount(),
        profileDao.observeCount(),
        profileDao.observeCountByAction("like"),
        profileDao.observeCountByAction("pass")
    ) { matches, messages, profiles, likes, passes ->
        DashboardStats(
            totalMatches = matches,
            totalMessages = messages,
            totalProfilesSeen = profiles,
            totalLikes = likes,
            totalPasses = passes
        )
    }
}
