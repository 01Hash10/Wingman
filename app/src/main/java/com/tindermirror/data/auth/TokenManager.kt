package com.tindermirror.data.auth

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.tindermirror.data.api.HttpException
import com.tindermirror.data.api.TinderApi
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val securePrefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            "tinder_mirror_secure",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun saveToken(token: String) {
        securePrefs.edit()
            .putString("auth_token", token.trim())
            .putLong("token_saved_at", System.currentTimeMillis())
            .apply()
    }

    fun getToken(): String? =
        securePrefs.getString("auth_token", null)

    fun getTokenAge(): Long =
        System.currentTimeMillis() - securePrefs.getLong("token_saved_at", 0)

    fun clearToken() {
        securePrefs.edit().clear().apply()
    }

    suspend fun validateToken(api: TinderApi): Boolean {
        val token = getToken() ?: return false
        return try {
            api.getProfile()
            true
        } catch (e: HttpException) {
            if (e.code == 401) {
                clearToken()
                false
            } else throw e
        }
    }
}
