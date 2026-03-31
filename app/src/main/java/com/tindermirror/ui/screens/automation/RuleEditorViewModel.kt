package com.tindermirror.ui.screens.automation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tindermirror.data.db.dao.AutomationDao
import com.tindermirror.data.db.entities.AutomationRuleEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.*
import javax.inject.Inject

data class RuleEditorState(
    val name: String = "",
    val triggerType: String = "new_match",
    val triggerExpanded: Boolean = false,
    val actionType: String = "send_message",
    val actionExpanded: Boolean = false,
    val messageTemplate: String = "",
    val keywords: String = "",
    val existingId: Long = 0
)

@HiltViewModel
class RuleEditorViewModel @Inject constructor(
    private val automationDao: AutomationDao
) : ViewModel() {

    private val _state = MutableStateFlow(RuleEditorState())
    val state = _state.asStateFlow()

    fun loadRule(id: Long) {
        viewModelScope.launch {
            automationDao.getById(id)?.let { rule ->
                _state.value = RuleEditorState(
                    name = rule.name,
                    triggerType = rule.triggerType,
                    actionType = rule.actionType,
                    messageTemplate = try {
                        Json.parseToJsonElement(rule.actionConfig)
                            .jsonObject["template"]?.jsonPrimitive?.content ?: ""
                    } catch (_: Exception) { "" },
                    existingId = rule.id
                )
            }
        }
    }

    fun onNameChanged(name: String) = _state.update { it.copy(name = name) }
    fun onTriggerTypeChanged(type: String) = _state.update { it.copy(triggerType = type, triggerExpanded = false) }
    fun onActionTypeChanged(type: String) = _state.update { it.copy(actionType = type, actionExpanded = false) }
    fun onTemplateChanged(template: String) = _state.update { it.copy(messageTemplate = template) }
    fun onTriggerExpandedChange(expanded: Boolean) = _state.update { it.copy(triggerExpanded = expanded) }
    fun onActionExpandedChange(expanded: Boolean) = _state.update { it.copy(actionExpanded = expanded) }

    fun save() {
        val s = _state.value
        val triggerConfig = when (s.triggerType) {
            "keyword" -> buildJsonObject {
                putJsonArray("keywords") {
                    s.keywords.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { add(it) }
                }
            }.toString()
            else -> "{}"
        }
        val actionConfig = when (s.actionType) {
            "send_message" -> buildJsonObject {
                put("template", s.messageTemplate)
            }.toString()
            else -> "{}"
        }

        viewModelScope.launch {
            automationDao.upsert(
                AutomationRuleEntity(
                    id = s.existingId,
                    name = s.name,
                    triggerType = s.triggerType,
                    triggerConfig = triggerConfig,
                    actionType = s.actionType,
                    actionConfig = actionConfig
                )
            )
        }
    }
}
