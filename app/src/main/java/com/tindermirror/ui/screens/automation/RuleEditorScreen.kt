package com.tindermirror.ui.screens.automation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleEditorScreen(
    ruleId: Long?,
    navController: NavController,
    viewModel: RuleEditorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(ruleId) {
        ruleId?.let { viewModel.loadRule(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (ruleId == null) "Nova Regra" else "Editar Regra") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::onNameChanged,
                label = { Text("Nome da regra") },
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = state.triggerExpanded,
                onExpandedChange = { viewModel.onTriggerExpandedChange(it) }
            ) {
                OutlinedTextField(
                    value = state.triggerType,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Trigger") },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = state.triggerExpanded,
                    onDismissRequest = { viewModel.onTriggerExpandedChange(false) }
                ) {
                    listOf("new_match", "new_message", "keyword").forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type) },
                            onClick = { viewModel.onTriggerTypeChanged(type) }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = state.actionExpanded,
                onExpandedChange = { viewModel.onActionExpandedChange(it) }
            ) {
                OutlinedTextField(
                    value = state.actionType,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Acao") },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = state.actionExpanded,
                    onDismissRequest = { viewModel.onActionExpandedChange(false) }
                ) {
                    listOf("send_message", "notify", "log").forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type) },
                            onClick = { viewModel.onActionTypeChanged(type) }
                        )
                    }
                }
            }

            if (state.actionType == "send_message") {
                OutlinedTextField(
                    value = state.messageTemplate,
                    onValueChange = viewModel::onTemplateChanged,
                    label = { Text("Template da mensagem") },
                    placeholder = { Text("Oi {name}! Tudo bem?") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    viewModel.save()
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.name.isNotBlank()
            ) {
                Text("Salvar")
            }
        }
    }
}
