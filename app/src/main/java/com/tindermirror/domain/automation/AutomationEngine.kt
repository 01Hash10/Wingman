package com.tindermirror.domain.automation

import android.util.Log
import com.tindermirror.data.api.TinderApi
import com.tindermirror.data.db.dao.AutomationDao
import com.tindermirror.data.db.dao.MatchDao
import com.tindermirror.data.db.dao.MessageDao
import com.tindermirror.data.db.entities.AutomationRuleEntity
import com.tindermirror.data.db.entities.MatchEntity
import com.tindermirror.data.db.entities.MessageEntity
import com.tindermirror.domain.automation.models.MessageActionConfig
import com.tindermirror.domain.automation.models.NotifyActionConfig
import com.tindermirror.util.NotificationHelper
import kotlinx.coroutines.delay
import kotlinx.serialization.json.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AutomationEngine @Inject constructor(
    private val api: TinderApi,
    private val matchDao: MatchDao,
    private val messageDao: MessageDao,
    private val automationDao: AutomationDao,
    private val notificationHelper: NotificationHelper
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun processNewEvents(myUserId: String) {
        val rules = automationDao.getEnabledRules()

        val newMatches = matchDao.getNewMatches()
        for (match in newMatches) {
            rules.filter { it.triggerType == "new_match" }
                .sortedByDescending { it.priority }
                .forEach { rule -> executeRule(rule, match, null) }
            matchDao.markProcessed(match.matchId)
        }

        val unprocessed = messageDao.getUnprocessedIncoming(myUserId)
        for (msg in unprocessed) {
            val match = matchDao.getById(msg.matchId) ?: continue
            rules.filter { it.triggerType in listOf("new_message", "keyword") }
                .sortedByDescending { it.priority }
                .forEach { rule -> executeRule(rule, match, msg) }
            messageDao.markProcessed(msg.messageId)
        }
    }

    private suspend fun executeRule(
        rule: AutomationRuleEntity,
        match: MatchEntity,
        message: MessageEntity?
    ) {
        if (!checkTrigger(rule, match, message)) return

        when (rule.actionType) {
            "send_message" -> {
                val config = json.decodeFromString<MessageActionConfig>(rule.actionConfig)
                val text = config.template
                    .replace("{name}", match.personName)
                    .replace("{bio}", match.personBio ?: "")

                delay(config.delayMs ?: (5000L..30000L).random())
                api.sendMessage(match.matchId, text)
            }

            "notify" -> {
                val config = json.decodeFromString<NotifyActionConfig>(rule.actionConfig)
                notificationHelper.show(
                    title = config.title.replace("{name}", match.personName),
                    body = message?.message ?: "Novo match com ${match.personName}",
                    matchId = match.matchId
                )
            }

            "log" -> {
                Log.i("Automation", "Rule '${rule.name}' triggered for ${match.personName}")
            }
        }

        automationDao.incrementExecutionCount(rule.id)
    }

    private fun checkTrigger(
        rule: AutomationRuleEntity,
        match: MatchEntity,
        message: MessageEntity?
    ): Boolean {
        val config = json.parseToJsonElement(rule.triggerConfig).jsonObject

        return when (rule.triggerType) {
            "new_match" -> true
            "new_message" -> message != null
            "keyword" -> {
                val keywords = config["keywords"]?.jsonArray
                    ?.map { it.jsonPrimitive.content.lowercase() }
                    ?: return false

                val searchText = listOfNotNull(
                    match.personBio,
                    message?.message
                ).joinToString(" ").lowercase()

                keywords.any { it in searchText }
            }
            else -> false
        }
    }
}
