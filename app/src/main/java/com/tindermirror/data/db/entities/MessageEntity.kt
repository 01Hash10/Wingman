package com.tindermirror.data.db.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "messages",
    foreignKeys = [ForeignKey(
        entity = MatchEntity::class,
        parentColumns = ["matchId"],
        childColumns = ["matchId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("matchId"), Index("sentDate")]
)
data class MessageEntity(
    @PrimaryKey val messageId: String,
    val matchId: String,
    val senderId: String,
    val message: String,
    val sentDate: String,
    val messageType: String = "text",
    val isProcessed: Boolean = false,
    val capturedAt: Long = System.currentTimeMillis()
)
