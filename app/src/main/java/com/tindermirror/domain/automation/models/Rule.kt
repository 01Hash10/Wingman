package com.tindermirror.domain.automation.models

import kotlinx.serialization.Serializable

@Serializable
data class MessageActionConfig(
    val template: String,
    val delayMs: Long? = null
)

@Serializable
data class NotifyActionConfig(
    val title: String = "TinderMirror"
)

@Serializable
data class KeywordTriggerConfig(
    val keywords: List<String> = emptyList()
)
