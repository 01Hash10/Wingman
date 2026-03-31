package com.tindermirror.ui.screens.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tindermirror.data.api.TinderApi
import com.tindermirror.data.db.entities.MessageEntity
import com.tindermirror.data.preferences.UserPreferences
import com.tindermirror.data.repository.MatchRepository
import com.tindermirror.data.repository.MessageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val messageRepository: MessageRepository,
    private val matchRepository: MatchRepository,
    private val api: TinderApi,
    private val preferences: UserPreferences
) : ViewModel() {

    private var currentMatchId: String = ""
    private var myUserId: String = ""

    private val _messages = MutableStateFlow<List<MessageEntity>>(emptyList())
    val messages = _messages.asStateFlow()

    private val _matchName = MutableStateFlow("")
    val matchName = _matchName.asStateFlow()

    fun loadMatch(matchId: String) {
        currentMatchId = matchId
        viewModelScope.launch {
            myUserId = preferences.getMyUserId()
            matchRepository.getById(matchId)?.let { match ->
                _matchName.value = match.personName
            }
            messageRepository.observeByMatch(matchId).collect { msgs ->
                _messages.value = msgs
            }
        }
    }

    fun isFromMe(senderId: String): Boolean = senderId == myUserId

    fun sendMessage(text: String) {
        viewModelScope.launch {
            try {
                api.sendMessage(currentMatchId, text)
            } catch (_: Exception) { }
        }
    }
}
