package com.tindermirror.ui.screens.cron

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tindermirror.data.db.dao.CronDao
import com.tindermirror.data.db.entities.CronJobEntity
import com.tindermirror.work.CronScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CronViewModel @Inject constructor(
    private val cronDao: CronDao,
    private val cronScheduler: CronScheduler
) : ViewModel() {

    val jobs = cronDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleJob(job: CronJobEntity) {
        viewModelScope.launch {
            val updated = job.copy(isEnabled = !job.isEnabled)
            cronDao.upsert(updated)
            if (updated.isEnabled) {
                cronScheduler.scheduleJob(updated)
            } else {
                cronScheduler.cancelJob("${job.type}_${job.id}")
            }
        }
    }
}
