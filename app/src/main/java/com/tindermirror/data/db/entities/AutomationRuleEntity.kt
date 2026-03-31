package com.tindermirror.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "automation_rules")
data class AutomationRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val triggerType: String,    // "new_match", "new_message", "keyword", "schedule"
    val triggerConfig: String,  // JSON
    val actionType: String,     // "send_message", "notify", "like", "log"
    val actionConfig: String,   // JSON
    val isEnabled: Boolean = true,
    val priority: Int = 0,
    val executionCount: Int = 0,
    val lastTriggeredAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
