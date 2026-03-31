package com.tindermirror.data.api.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MatchResponse(
    val data: MatchData
)

@Serializable
data class MatchData(
    val matches: List<MatchDto>,
    @SerialName("next_page_token") val nextPageToken: String? = null
)

@Serializable
data class MatchDto(
    @SerialName("_id") val id: String,
    val person: PersonDto? = null,
    @SerialName("created_date") val createdDate: String = "",
    @SerialName("last_activity_date") val lastActivityDate: String = "",
    @SerialName("is_super_like") val isSuperLike: Boolean = false,
    val messages: List<MessageDto>? = null
)

@Serializable
data class PersonDto(
    @SerialName("_id") val id: String,
    val name: String = "",
    val bio: String? = null,
    @SerialName("birth_date") val birthDate: String? = null,
    val photos: List<PhotoDto> = emptyList()
)

@Serializable
data class PhotoDto(
    val id: String = "",
    val url: String = ""
)
