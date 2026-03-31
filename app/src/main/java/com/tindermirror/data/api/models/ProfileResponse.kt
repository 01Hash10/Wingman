package com.tindermirror.data.api.models

import kotlinx.serialization.Serializable

@Serializable
data class ProfileResponse(
    val data: ProfileData? = null
)

@Serializable
data class ProfileData(
    val user: ProfileUser? = null
)

@Serializable
data class ProfileUser(
    val _id: String = "",
    val name: String = ""
)
