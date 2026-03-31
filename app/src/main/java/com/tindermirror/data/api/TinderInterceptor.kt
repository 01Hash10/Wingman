package com.tindermirror.data.api

import com.tindermirror.data.auth.SessionManager
import com.tindermirror.data.auth.TokenManager
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * Interceptor que simula o Tinder Web (browser).
 *
 * NUNCA usar platform "android" — o token vem de sessao web,
 * e o backend cruza platform x device-id x sessao.
 */
class TinderInterceptor @Inject constructor(
    private val tokenManager: TokenManager,
    private val sessionManager: SessionManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()

        val request = original.newBuilder().apply {
            // -- Autenticacao --
            tokenManager.getToken()?.let { header("X-Auth-Token", it) }

            // -- Identidade: CLIENTE WEB, nao Android --
            header("platform", "web")
            header("Origin", "https://tinder.com")
            header("Referer", "https://tinder.com/")
            header("x-supported-image-formats", "webp,jpeg")

            // User-Agent de browser real (Chrome no Android)
            header("User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) " +
                "AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/122.0.0.0 Mobile Safari/537.36"
            )

            // -- Headers de sessao (consistentes) --
            header("persistent-device-id", sessionManager.getDeviceId())
            header("app-session-id", sessionManager.getAppSessionId())
            header("app-session-time-elapsed",
                sessionManager.getAppSessionElapsed().toString()
            )
            header("user-session-id", sessionManager.getUserSessionId())
            header("user-session-time-elapsed",
                sessionManager.getUserSessionElapsed().toString()
            )
            header("app-version", "1020700")

            header("Accept", "application/json")
            header("Content-Type", "application/json")
        }.build()

        return chain.proceed(request)
    }
}
