package com.tindermirror.data.api.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RecsResponse(
    val data: RecsData? = null
)

@Serializable
data class RecsData(
    val results: List<RecResult> = emptyList()
)

@Serializable
data class RecResult(
    val user: RecUser
)

@Serializable
data class RecUser(
    @SerialName("_id") val id: String,
    val name: String = "",
    val bio: String? = null,
    @SerialName("birth_date") val birthDate: String? = null,
    val photos: List<PhotoDto> = emptyList()
)
