package com.tindermirror.data.api

import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Random

enum class RequestType {
    UPDATES, MATCHES, MESSAGES, LIKE, SEND_MESSAGE, PROFILE
}

/**
 * Rate limiter com jitter gaussiano que simula comportamento humano.
 * Delays baseados em observacao de trafego real do Tinder Web.
 */
object HumanRateLimiter {
    private val mutex = Mutex()
    private var lastRequestTime = 0L
    private var requestCount = 0
    private val random = Random()

    suspend fun throttle(requestType: RequestType = RequestType.UPDATES) {
        mutex.withLock {
            val now = System.currentTimeMillis()
            val elapsed = now - lastRequestTime

            val minDelay = when (requestType) {
                RequestType.UPDATES -> 30_000L
                RequestType.MATCHES -> 5_000L
                RequestType.MESSAGES -> 2_000L
                RequestType.LIKE -> 3_000L
                RequestType.SEND_MESSAGE -> 5_000L
                RequestType.PROFILE -> 10_000L
            }

            // Jitter gaussiano: mais natural que uniforme
            val jitter = (random.nextGaussian() * 1500 + 2000).toLong()
                .coerceIn(500, 5000)

            val totalDelay = maxOf(minDelay - elapsed, 0) + jitter

            if (totalDelay > 0) {
                delay(totalDelay)
            }

            lastRequestTime = System.currentTimeMillis()
            requestCount++

            // Pausa longa a cada 15-25 requests (simula "descanso")
            if (requestCount >= 15 + random.nextInt(10)) {
                val longPause = (30_000L..120_000L).random()
                delay(longPause)
                requestCount = 0
            }
        }
    }
}
