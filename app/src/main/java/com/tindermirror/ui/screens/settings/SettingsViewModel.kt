package com.tindermirror.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tindermirror.data.auth.TokenManager
import com.tindermirror.data.preferences.UserPreferences
import com.tindermirror.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: UserPreferences,
    private val tokenManager: TokenManager
) : ViewModel() {

    val syncInterval = preferences.observeSyncInterval()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 5)

    val notificationsEnabled = preferences.observeNotificationsEnabled()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    fun setSyncInterval(minutes: Int) {
        viewModelScope.launch { preferences.setSyncInterval(minutes) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setNotificationsEnabled(enabled) }
    }

    fun logout(navController: NavController) {
        tokenManager.clearToken()
        navController.navigate(Screen.Auth.route) {
            popUpTo(0) { inclusive = true }
        }
    }
}
