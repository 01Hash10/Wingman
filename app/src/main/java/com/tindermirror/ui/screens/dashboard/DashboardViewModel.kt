package com.tindermirror.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tindermirror.data.preferences.UserPreferences
import com.tindermirror.domain.analytics.DashboardStats
import com.tindermirror.domain.analytics.StatsCalculator
import com.tindermirror.domain.sync.SyncEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val statsCalculator: StatsCalculator,
    private val syncEngine: SyncEngine,
    private val preferences: UserPreferences
) : ViewModel() {

    val stats = statsCalculator.observeStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    private val _lastSyncText = MutableStateFlow("Nunca sincronizado")
    val lastSyncText = _lastSyncText.asStateFlow()

    init {
        viewModelScope.launch {
            val lastSync = preferences.getLastSyncTime()
            _lastSyncText.value = if (lastSync > 0) {
                val ago = (System.currentTimeMillis() - lastSync) / 60000
                "Ultimo sync: ${ago}min atras"
            } else {
                "Nunca sincronizado"
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            _lastSyncText.value = "Sincronizando..."
            syncEngine.incrementalSync()
            _lastSyncText.value = "Ultimo sync: agora"
        }
    }
}
