package com.tindermirror.data.api.models

import com.tindermirror.data.db.entities.MatchEntity
import com.tindermirror.data.db.entities.MessageEntity
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

fun MatchDto.toEntity(): MatchEntity = MatchEntity(
    matchId = id,
    personId = person?.id ?: "",
    personName = person?.name ?: "",
    personBio = person?.bio,
    personBirthDate = person?.birthDate,
    personPhotos = json.encodeToString(
        kotlinx.serialization.builtins.ListSerializer(PhotoDto.serializer()),
        person?.photos ?: emptyList()
    ),
    createdDate = createdDate,
    lastActivity = lastActivityDate,
    isSuperLike = isSuperLike
)

fun MessageDto.toEntity(matchId: String): MessageEntity = MessageEntity(
    messageId = id,
    matchId = matchId,
    senderId = senderId,
    message = message,
    sentDate = sentDate,
    messageType = type
)
