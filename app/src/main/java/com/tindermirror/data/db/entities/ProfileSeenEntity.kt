package com.tindermirror.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles_seen")
data class ProfileSeenEntity(
    @PrimaryKey val userId: String,
    val name: String,
    val bio: String?,
    val photos: String,
    val action: String,           // "like", "pass", "super_like"
    val seenAt: Long = System.currentTimeMillis()
)
