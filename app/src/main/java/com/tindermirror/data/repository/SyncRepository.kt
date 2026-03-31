package com.tindermirror.data.repository

import com.tindermirror.data.preferences.UserPreferences
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncRepository @Inject constructor(
    private val preferences: UserPreferences
) {
    fun observeSyncInterval(): Flow<Int> = preferences.observeSyncInterval()

    suspend fun getLastSyncTime(): Long = preferences.getLastSyncTime()
}
