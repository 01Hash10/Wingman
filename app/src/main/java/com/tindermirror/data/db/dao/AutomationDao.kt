package com.tindermirror.data.db.dao

import androidx.room.*
import com.tindermirror.data.db.entities.AutomationRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automation_rules ORDER BY priority DESC")
    fun observeAll(): Flow<List<AutomationRuleEntity>>

    @Query("SELECT * FROM automation_rules WHERE isEnabled = 1 ORDER BY priority DESC")
    suspend fun getEnabledRules(): List<AutomationRuleEntity>

    @Query("SELECT * FROM automation_rules WHERE id = :id")
    suspend fun getById(id: Long): AutomationRuleEntity?

    @Upsert
    suspend fun upsert(rule: AutomationRuleEntity)

    @Delete
    suspend fun delete(rule: AutomationRuleEntity)

    @Query("UPDATE automation_rules SET executionCount = executionCount + 1, lastTriggeredAt = :now WHERE id = :id")
    suspend fun incrementExecutionCount(id: Long, now: Long = System.currentTimeMillis())
}
