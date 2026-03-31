package com.tindermirror.data.api

import com.tindermirror.data.api.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

class TinderApi(
    private val client: OkHttpClient,
    private val json: Json
) {
    private val baseUrl = "https://api.gotinder.com"

    // -- Matches --

    suspend fun getMatches(
        count: Int = 60,
        pageToken: String? = null
    ): MatchResponse = get(buildString {
        append("/v2/matches?count=$count")
        pageToken?.let { append("&page_token=$it") }
    })

    suspend fun getMessages(
        matchId: String,
        count: Int = 100,
        pageToken: String? = null
    ): MessageResponse = get(buildString {
        append("/v2/matches/$matchId/messages?count=$count")
        pageToken?.let { append("&page_token=$it") }
    })

    // -- Actions --

    suspend fun sendMessage(
        matchId: String,
        message: String
    ): JsonObject = post(
        "/user/matches/$matchId",
        buildJsonObject { put("message", message) }
    )

    suspend fun like(userId: String): JsonObject =
        post("/like/$userId", null)

    suspend fun pass(userId: String): JsonObject =
        post("/pass/$userId", null)

    suspend fun superLike(userId: String): JsonObject =
        post("/like/$userId/super", null)

    // -- Profile & Recs --

    suspend fun getProfile(): ProfileResponse =
        get("/v2/profile?include=account,user")

    suspend fun getRecs(): RecsResponse =
        get("/v2/recs/core")

    // -- Updates (polling) --

    suspend fun getUpdates(
        lastActivityDate: String = ""
    ): UpdatesResponse = post(
        "/updates",
        buildJsonObject {
            put("last_activity_date", lastActivityDate)
        }
    )

    // -- HTTP helpers --

    private suspend inline fun <reified T> get(path: String): T =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$baseUrl$path")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw HttpException(response.code, response.message)
                val body = response.body?.string() ?: error("Empty response body")
                json.decodeFromString<T>(body)
            }
        }

    private suspend inline fun <reified T> post(
        path: String,
        payload: JsonObject?
    ): T = withContext(Dispatchers.IO) {
        val reqBody = (payload?.toString() ?: "{}")
            .toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url("$baseUrl$path")
            .post(reqBody)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw HttpException(response.code, response.message)
            val body = response.body?.string() ?: error("Empty response body")
            json.decodeFromString<T>(body)
        }
    }
}

data class HttpException(val code: Int, override val message: String) : Exception("HTTP $code: $message")
