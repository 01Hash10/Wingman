package com.tindermirror.ui.screens.automation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tindermirror.data.db.dao.AutomationDao
import com.tindermirror.data.db.entities.AutomationRuleEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AutomationViewModel @Inject constructor(
    private val automationDao: AutomationDao
) : ViewModel() {

    val rules = automationDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleRule(rule: AutomationRuleEntity) {
        viewModelScope.launch {
            automationDao.upsert(rule.copy(isEnabled = !rule.isEnabled))
        }
    }
}
