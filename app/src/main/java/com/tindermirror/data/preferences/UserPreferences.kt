package com.tindermirror.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val MY_USER_ID = stringPreferencesKey("my_user_id")
        val LAST_SYNC_TIME = longPreferencesKey("last_sync_time")
        val LAST_ACTIVITY_DATE = stringPreferencesKey("last_activity_date")
        val SYNC_INTERVAL_MINUTES = intPreferencesKey("sync_interval_minutes")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    suspend fun getMyUserId(): String =
        context.dataStore.data.first()[Keys.MY_USER_ID] ?: ""

    suspend fun setMyUserId(id: String) {
        context.dataStore.edit { it[Keys.MY_USER_ID] = id }
    }

    suspend fun getLastSyncTime(): Long =
        context.dataStore.data.first()[Keys.LAST_SYNC_TIME] ?: 0L

    suspend fun setLastSyncTime(time: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC_TIME] = time }
    }

    suspend fun getLastActivityDate(): String =
        context.dataStore.data.first()[Keys.LAST_ACTIVITY_DATE] ?: ""

    suspend fun setLastActivityDate(date: String) {
        context.dataStore.edit { it[Keys.LAST_ACTIVITY_DATE] = date }
    }

    fun observeSyncInterval(): Flow<Int> =
        context.dataStore.data.map { it[Keys.SYNC_INTERVAL_MINUTES] ?: 5 }

    suspend fun setSyncInterval(minutes: Int) {
        context.dataStore.edit { it[Keys.SYNC_INTERVAL_MINUTES] = minutes }
    }

    fun observeNotificationsEnabled(): Flow<Boolean> =
        context.dataStore.data.map { it[Keys.NOTIFICATIONS_ENABLED] ?: true }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }
}
