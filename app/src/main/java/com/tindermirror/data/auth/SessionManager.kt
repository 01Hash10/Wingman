package com.tindermirror.data.auth

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Gerencia IDs de sessão persistentes.
 *
 * CRITICAL: O persistent-device-id deve ser gerado UMA VEZ e reutilizado
 * em todas as sessões subsequentes. Trocar esse ID é equivalente a
 * trocar de dispositivo — aciona detecção.
 */
@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences(
        "tinder_session", Context.MODE_PRIVATE
    )

    private var appSessionStart: Long = System.currentTimeMillis()
    private var userSessionStart: Long = System.currentTimeMillis()

    /**
     * Device ID persistente — gerado uma vez, nunca muda.
     * Pode ser sobrescrito pelo ID capturado do browser do usuario.
     */
    fun getDeviceId(): String {
        val key = "persistent_device_id"
        return prefs.getString(key, null) ?: run {
            val id = UUID.randomUUID().toString()
            prefs.edit().putString(key, id).apply()
            id
        }
    }

    /**
     * Define o device ID capturado do browser (preferivel ao gerado).
     */
    fun setDeviceId(id: String) {
        prefs.edit().putString("persistent_device_id", id.trim()).apply()
    }

    /**
     * App Session ID — muda a cada "abertura" do app.
     * Simula o ciclo de vida de uma aba do browser.
     */
    private var _appSessionId: String? = null
    fun getAppSessionId(): String {
        if (_appSessionId == null) {
            _appSessionId = UUID.randomUUID().toString()
            appSessionStart = System.currentTimeMillis()
        }
        return _appSessionId!!
    }

    /**
     * User Session ID — muda a cada login/validacao de token.
     */
    fun getUserSessionId(): String {
        val key = "user_session_id"
        return prefs.getString(key, null) ?: run {
            val id = UUID.randomUUID().toString()
            prefs.edit().putString(key, id).apply()
            userSessionStart = System.currentTimeMillis()
            id
        }
    }

    fun getAppSessionElapsed(): Long =
        System.currentTimeMillis() - appSessionStart

    fun getUserSessionElapsed(): Long =
        System.currentTimeMillis() - userSessionStart

    /**
     * Chamado no login — reseta sessao do usuario.
     */
    fun resetUserSession() {
        val id = UUID.randomUUID().toString()
        prefs.edit().putString("user_session_id", id).apply()
        userSessionStart = System.currentTimeMillis()
        _appSessionId = null
    }
}
