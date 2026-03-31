package com.tindermirror.data.api.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MessageResponse(
    val data: MessageData
)

@Serializable
data class MessageData(
    val messages: List<MessageDto>,
    @SerialName("next_page_token") val nextPageToken: String? = null
)

@Serializable
data class MessageDto(
    @SerialName("_id") val id: String,
    @SerialName("match_id") val matchId: String = "",
    @SerialName("from") val senderId: String = "",
    val message: String = "",
    @SerialName("sent_date") val sentDate: String = "",
    val type: String = "text"
)
