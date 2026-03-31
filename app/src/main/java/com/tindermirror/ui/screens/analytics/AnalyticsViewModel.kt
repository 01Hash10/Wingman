package com.tindermirror.ui.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tindermirror.domain.analytics.DashboardStats
import com.tindermirror.domain.analytics.StatsCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    statsCalculator: StatsCalculator
) : ViewModel() {

    val stats = statsCalculator.observeStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())
}
