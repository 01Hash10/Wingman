package com.tindermirror.data.api

import com.tindermirror.data.auth.TokenManager
import com.tindermirror.util.NotificationHelper
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class TokenExpirationInterceptor @Inject constructor(
    private val tokenManager: TokenManager,
    private val notificationHelper: NotificationHelper
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())

        if (response.code == 401) {
            tokenManager.clearToken()

            notificationHelper.show(
                title = "TinderMirror — Token expirado",
                body = "Abra o app para colar um novo token do Tinder Web.",
                channelId = NotificationHelper.CHANNEL_TOKEN
            )
        }

        return response
    }
}
