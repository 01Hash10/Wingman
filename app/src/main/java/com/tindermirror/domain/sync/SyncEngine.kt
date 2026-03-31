package com.tindermirror.domain.sync

import android.util.Log
import com.tindermirror.data.api.HumanRateLimiter
import com.tindermirror.data.api.RequestType
import com.tindermirror.data.api.TinderApi
import com.tindermirror.data.api.models.toEntity
import com.tindermirror.data.db.dao.MatchDao
import com.tindermirror.data.db.dao.MessageDao
import com.tindermirror.data.preferences.UserPreferences
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncEngine @Inject constructor(
    private val api: TinderApi,
    private val matchDao: MatchDao,
    private val messageDao: MessageDao,
    private val preferences: UserPreferences
) {
    private var hasBooted = false

    /**
     * Simula a sequencia de requests que o Tinder Web faz ao abrir.
     * Deve ser chamado uma vez antes do primeiro sync.
     */
    suspend fun safeBootSequence(): SyncResult {
        if (hasBooted) return SyncResult.Success(0, 0, 0)

        return try {
            // 1. Profile (o primeiro request que o web faz)
            HumanRateLimiter.throttle(RequestType.PROFILE)
            val profile = api.getProfile()
            Log.i("SyncEngine", "Boot: profile loaded")

            // Salvar user ID
            profile.data?.user?._id?.let { id ->
                preferences.setMyUserId(id)
            }

            // 2. Pausa natural (usuario "olhando" a tela)
            delay((3000L..8000L).random())

            // 3. Updates (polling inicial)
            HumanRateLimiter.throttle(RequestType.UPDATES)
            val updates = api.getUpdates("")
            Log.i("SyncEngine", "Boot: ${updates.matches.size} updates")

            updates.matches.forEach { match ->
                matchDao.upsertAll(listOf(match.toEntity()))
                match.messages?.let { msgs ->
                    messageDao.upsertAll(msgs.map { it.toEntity(match.id) })
                }
            }

            // 4. Pausa
            delay((2000L..5000L).random())

            // 5. Matches (primeiro batch — poucos)
            HumanRateLimiter.throttle(RequestType.MATCHES)
            val matches = api.getMatches(count = 10)
            val entities = matches.data.matches.map { it.toEntity() }
            matchDao.upsertAll(entities)
            Log.i("SyncEngine", "Boot: ${entities.size} matches loaded")

            preferences.setLastSyncTime(System.currentTimeMillis())
            preferences.setLastActivityDate(updates.lastActivityDate)
            hasBooted = true

            SyncResult.Success(
                matchesSynced = entities.size,
                messagesSynced = updates.matches.sumOf { it.messages?.size ?: 0 },
                durationMs = 0
            )
        } catch (e: Exception) {
            Log.e("SyncEngine", "Boot failed", e)
            SyncResult.Error(e.message ?: "Boot failed")
        }
    }

    /**
     * Sync completo: matches + mensagens de cada match.
     */
    suspend fun fullSync(): SyncResult {
        val startTime = System.currentTimeMillis()
        var matchesSynced = 0
        var messagesSynced = 0

        try {
            var pageToken: String? = null
            do {
                HumanRateLimiter.throttle(RequestType.MATCHES)
                val response = api.getMatches(count = 60, pageToken = pageToken)
                val entities = response.data.matches.map { it.toEntity() }
                matchDao.upsertAll(entities)
                matchesSynced += entities.size
                pageToken = response.data.nextPageToken
            } while (pageToken != null)

            val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
            val activeMatches = matchDao.getActiveMatches(since = thirtyDaysAgo)

            for (match in activeMatches) {
                try {
                    HumanRateLimiter.throttle(RequestType.MESSAGES)
                    val msgs = api.getMessages(match.matchId, count = 100)
                    val msgEntities = msgs.data.messages.map { it.toEntity(match.matchId) }
                    messageDao.upsertAll(msgEntities)
                    messagesSynced += msgEntities.size
                } catch (e: Exception) {
                    Log.w("SyncEngine", "Erro sync mensagens ${match.matchId}", e)
                }
            }

            preferences.setLastSyncTime(System.currentTimeMillis())

            return SyncResult.Success(
                matchesSynced = matchesSynced,
                messagesSynced = messagesSynced,
                durationMs = System.currentTimeMillis() - startTime
            )
        } catch (e: Exception) {
            return SyncResult.Error(e.message ?: "Unknown error")
        }
    }

    /**
     * Sync leve: so /updates (polling incremental).
     */
    suspend fun incrementalSync(): SyncResult {
        return try {
            val lastActivity = preferences.getLastActivityDate()
            HumanRateLimiter.throttle(RequestType.UPDATES)
            val updates = api.getUpdates(lastActivity)

            updates.matches.forEach { match ->
                matchDao.upsertAll(listOf(match.toEntity()))
                match.messages?.let { msgs ->
                    messageDao.upsertAll(msgs.map { it.toEntity(match.id) })
                }
            }

            preferences.setLastActivityDate(updates.lastActivityDate)

            SyncResult.Success(
                matchesSynced = updates.matches.size,
                messagesSynced = updates.matches.sumOf { it.messages?.size ?: 0 },
                durationMs = 0
            )
        } catch (e: Exception) {
            SyncResult.Error(e.message ?: "Unknown error")
        }
    }
}

sealed class SyncResult {
    data class Success(
        val matchesSynced: Int,
        val messagesSynced: Int,
        val durationMs: Long
    ) : SyncResult()

    data class Error(val message: String) : SyncResult()
}
