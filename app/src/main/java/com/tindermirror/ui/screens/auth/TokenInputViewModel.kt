package com.tindermirror.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tindermirror.data.api.TinderApi
import com.tindermirror.data.auth.SessionManager
import com.tindermirror.data.auth.TokenManager
import com.tindermirror.data.preferences.UserPreferences
import com.tindermirror.domain.sync.SyncEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TokenInputState(
    val token: String = "",
    val deviceId: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class TokenInputViewModel @Inject constructor(
    private val tokenManager: TokenManager,
    private val sessionManager: SessionManager,
    private val api: TinderApi,
    private val preferences: UserPreferences,
    private val syncEngine: SyncEngine
) : ViewModel() {

    private val _state = MutableStateFlow(TokenInputState())
    val state = _state.asStateFlow()

    fun onTokenChanged(token: String) {
        _state.update { it.copy(token = token, error = null) }
    }

    fun onDeviceIdChanged(deviceId: String) {
        _state.update { it.copy(deviceId = deviceId) }
    }

    fun validateAndSave(onSuccess: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }

            try {
                // Salvar token
                tokenManager.saveToken(_state.value.token)

                // Salvar device-id se fornecido
                val deviceId = _state.value.deviceId.trim()
                if (deviceId.isNotBlank()) {
                    sessionManager.setDeviceId(deviceId)
                }

                // Reset session IDs no novo login
                sessionManager.resetUserSession()

                // Validar com boot sequence segura
                val isValid = tokenManager.validateToken(api)

                if (isValid) {
                    // Boot sequence: profile -> updates -> matches
                    syncEngine.safeBootSequence()
                    onSuccess()
                } else {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = "Token invalido ou expirado. Capture um novo."
                        )
                    }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = "Erro de conexao: ${e.message}"
                    )
                }
            }
        }
    }
}
