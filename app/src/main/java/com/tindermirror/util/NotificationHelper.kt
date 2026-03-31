package com.tindermirror.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.tindermirror.R
import com.tindermirror.app.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_MATCHES = "matches"
        const val CHANNEL_MESSAGES = "messages"
        const val CHANNEL_AUTOMATION = "automation"
        const val CHANNEL_TOKEN = "token_expired"
    }

    init {
        createChannels()
    }

    private fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java)

        listOf(
            NotificationChannel(
                CHANNEL_MATCHES, "Matches",
                NotificationManager.IMPORTANCE_HIGH
            ),
            NotificationChannel(
                CHANNEL_MESSAGES, "Mensagens",
                NotificationManager.IMPORTANCE_HIGH
            ),
            NotificationChannel(
                CHANNEL_AUTOMATION, "Automações",
                NotificationManager.IMPORTANCE_DEFAULT
            ),
            NotificationChannel(
                CHANNEL_TOKEN, "Token expirado",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisa quando o token do Tinder expira"
            }
        ).forEach { manager.createNotificationChannel(it) }
    }

    fun show(
        title: String,
        body: String,
        channelId: String = CHANNEL_AUTOMATION,
        matchId: String? = null
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            matchId?.let { putExtra("matchId", it) }
        }

        val pendingIntent = PendingIntent.getActivity(
            context, matchId?.hashCode() ?: 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(matchId?.hashCode() ?: System.currentTimeMillis().toInt(), notification)
    }
}
