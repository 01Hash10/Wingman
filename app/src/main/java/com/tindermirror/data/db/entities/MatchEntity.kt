package com.tindermirror.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "matches")
data class MatchEntity(
    @PrimaryKey val matchId: String,
    val personId: String,
    val personName: String,
    val personBio: String?,
    val personBirthDate: String?,
    val personPhotos: String,         // JSON array serialized
    val createdDate: String,
    val lastActivity: String,
    val isSuperLike: Boolean = false,
    val isNew: Boolean = true,
    val capturedAt: Long = System.currentTimeMillis()
)
