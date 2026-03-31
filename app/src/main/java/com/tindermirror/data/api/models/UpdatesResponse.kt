package com.tindermirror.data.api.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UpdatesResponse(
    val matches: List<MatchDto> = emptyList(),
    @SerialName("last_activity_date") val lastActivityDate: String = ""
)
