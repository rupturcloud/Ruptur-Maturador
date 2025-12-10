package com.meuapp.autoreply.ui.rules

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meuapp.autoreply.data.model.MatchType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRuleScreen(
    ruleId: Long? = null,
    onNavigateBack: () -> Unit,
    viewModel: CreateRuleViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ruleId) {
        if (ruleId != null && ruleId > 0) {
            viewModel.loadRule(ruleId)
        }
    }

    LaunchedEffect(uiState.saveSuccess) {
        if (uiState.saveSuccess) {
            onNavigateBack()
        }
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let { error ->
            snackbarHostState.showSnackbar(error)
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.isEditing) "Editar Regra" else "Nova Regra",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { viewModel.saveRule() },
                        enabled = !uiState.isSaving
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Salvar", color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Match type selector
            Text(
                text = "Tipo de Correspondência",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                MatchType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = uiState.matchType == type,
                        onClick = { viewModel.updateMatchType(type) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = MatchType.entries.size
                        )
                    ) {
                        Text(
                            text = when (type) {
                                MatchType.EXACT -> "Exato"
                                MatchType.CONTAINS -> "Contém"
                                MatchType.STARTS_WITH -> "Inicia"
                                MatchType.ALL -> "Todos"
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Trigger field
            if (uiState.matchType != MatchType.ALL) {
                OutlinedTextField(
                    value = uiState.trigger,
                    onValueChange = { viewModel.updateTrigger(it) },
                    label = { Text("Texto de Gatilho") },
                    placeholder = {
                        Text(
                            when (uiState.matchType) {
                                MatchType.EXACT -> "Ex: Olá"
                                MatchType.CONTAINS -> "Ex: preço"
                                MatchType.STARTS_WITH -> "Ex: Oi"
                                else -> ""
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    }
                )
            } else {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Esta regra responderá a qualquer mensagem que não corresponda a outras regras.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // Response type selector - AI or fixed text
            Text(
                text = "Tipo de Resposta",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Usar Inteligência Artificial")
                    Text(
                        text = "A IA gera respostas personalizadas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Switch(
                    checked = uiState.useAI,
                    onCheckedChange = { viewModel.updateUseAI(it) }
                )
            }

            if (uiState.useAI) {
                // AI info card
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.SmartToy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Configure a API Key e o Prompt do sistema nas Configurações para usar respostas com IA.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            } else {
                // Response field - only show if not using AI
                OutlinedTextField(
                    value = uiState.response,
                    onValueChange = { viewModel.updateResponse(it) },
                    label = { Text("Resposta") },
                    placeholder = { Text("Ex: Olá {nome}! Obrigado pelo contato.") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    leadingIcon = {
                        Icon(Icons.Default.Message, contentDescription = null)
                    },
                    supportingText = {
                        Text("Use {nome}, {hora}, {data} para variáveis dinâmicas")
                    }
                )
            }

            Divider()

            // Options section
            Text(
                text = "Opções",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )

            // Enabled switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Regra ativa")
                    Text(
                        text = "Desative para pausar temporariamente",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Switch(
                    checked = uiState.isEnabled,
                    onCheckedChange = { viewModel.updateEnabled(it) }
                )
            }

            // Reply once switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Responder uma vez")
                    Text(
                        text = "Responde apenas na primeira mensagem do contato",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Switch(
                    checked = uiState.replyOnce,
                    onCheckedChange = { viewModel.updateReplyOnce(it) }
                )
            }

            // Delay field
            OutlinedTextField(
                value = if (uiState.delayMs == 0L) "" else (uiState.delayMs / 1000).toString(),
                onValueChange = { text ->
                    val seconds = text.toLongOrNull() ?: 0
                    viewModel.updateDelay(seconds * 1000)
                },
                label = { Text("Delay (segundos)") },
                placeholder = { Text("0") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                leadingIcon = {
                    Icon(Icons.Default.Timer, contentDescription = null)
                },
                supportingText = {
                    Text("Tempo de espera antes de enviar a resposta")
                }
            )

            // Priority field
            OutlinedTextField(
                value = if (uiState.priority == 0) "" else uiState.priority.toString(),
                onValueChange = { text ->
                    val priority = text.toIntOrNull() ?: 0
                    viewModel.updatePriority(priority)
                },
                label = { Text("Prioridade") },
                placeholder = { Text("0") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                leadingIcon = {
                    Icon(Icons.Default.LowPriority, contentDescription = null)
                },
                supportingText = {
                    Text("Maior número = maior prioridade (verificada primeiro)")
                }
            )

            Spacer(modifier = Modifier.height(72.dp)) // Space for FAB
        }
    }
}
