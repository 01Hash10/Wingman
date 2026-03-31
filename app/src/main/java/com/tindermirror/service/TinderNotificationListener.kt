package com.tindermirror.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.tindermirror.data.preferences.UserPreferences
import com.tindermirror.domain.automation.AutomationEngine
import com.tindermirror.domain.sync.SyncEngine
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TinderNotificationListener : NotificationListenerService() {

    private lateinit var syncEngine: SyncEngine
    private lateinit var automationEngine: AutomationEngine
    private lateinit var preferences: UserPreferences

    override fun onCreate() {
        super.onCreate()
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            NotificationListenerEntryPoint::class.java
        )
        syncEngine = entryPoint.syncEngine()
        automationEngine = entryPoint.automationEngine()
        preferences = entryPoint.preferences()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != "com.tinder") return

        val extras = sbn.notification.extras
        val title = extras.getString("android.title") ?: return
        val text = extras.getCharSequence("android.text")?.toString() ?: return

        val event = when {
            title.contains("New Match", ignoreCase = true) ||
            title.contains("Novo Match", ignoreCase = true) ->
                TinderEvent.NewMatch(name = text)

            title.contains("sent you a message", ignoreCase = true) ||
            title.contains("enviou uma mensagem", ignoreCase = true) ->
                TinderEvent.NewMessage(from = title, preview = text)

            title.contains("Super Like", ignoreCase = true) ->
                TinderEvent.SuperLike(name = text)

            else -> TinderEvent.Unknown(title = title, text = text)
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                syncEngine.incrementalSync()
                val myUserId = preferences.getMyUserId()
                automationEngine.processNewEvents(myUserId)
            } catch (e: Exception) {
                Log.e("NotificationListener", "Erro ao processar evento", e)
            }
        }

        Log.i("NotificationListener", "Evento Tinder: $event")
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Optional: track dismissed notifications
    }
}

sealed class TinderEvent {
    data class NewMatch(val name: String) : TinderEvent()
    data class NewMessage(val from: String, val preview: String) : TinderEvent()
    data class SuperLike(val name: String) : TinderEvent()
    data class Unknown(val title: String, val text: String) : TinderEvent()
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NotificationListenerEntryPoint {
    fun syncEngine(): SyncEngine
    fun automationEngine(): AutomationEngine
    fun preferences(): UserPreferences
}
