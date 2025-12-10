package com.meuapp.autoreply.ui.settings

import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meuapp.autoreply.data.model.AIProvider
import com.meuapp.autoreply.data.model.ContactFilter
import com.meuapp.autoreply.ui.components.LoadingState
import com.meuapp.autoreply.util.toDayName
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configurações", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        if (uiState.isLoading) {
            LoadingState(modifier = Modifier.padding(paddingValues))
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
            ) {
                // WhatsApp Settings
                SettingsSection(title = "Aplicativos") {
                    SwitchSetting(
                        title = "WhatsApp",
                        subtitle = "Responder mensagens do WhatsApp",
                        checked = uiState.whatsappEnabled,
                        onCheckedChange = { viewModel.setWhatsappEnabled(it) },
                        icon = Icons.Default.Chat
                    )
                    SwitchSetting(
                        title = "WhatsApp Business",
                        subtitle = "Responder mensagens do WhatsApp Business",
                        checked = uiState.whatsappBusinessEnabled,
                        onCheckedChange = { viewModel.setWhatsappBusinessEnabled(it) },
                        icon = Icons.Default.Business
                    )
                }

                Divider()

                // Reply Settings
                SettingsSection(title = "Respostas") {
                    SwitchSetting(
                        title = "Responder grupos",
                        subtitle = "Enviar respostas automáticas para grupos",
                        checked = uiState.replyToGroups,
                        onCheckedChange = { viewModel.setReplyToGroups(it) },
                        icon = Icons.Default.Group
                    )

                    NumberSetting(
                        title = "Delay de resposta",
                        subtitle = "Segundos antes de enviar",
                        value = (uiState.replyDelay / 1000).toInt(),
                        onValueChange = { viewModel.setReplyDelay(it.toLong() * 1000) },
                        suffix = "s",
                        icon = Icons.Default.Timer
                    )

                    NumberSetting(
                        title = "Intervalo anti-spam",
                        subtitle = "Minutos entre respostas ao mesmo contato",
                        value = (uiState.cooldown / 60000).toInt(),
                        onValueChange = { viewModel.setCooldown(it.toLong() * 60000) },
                        suffix = "min",
                        icon = Icons.Default.Block
                    )

                    TextSetting(
                        title = "Resposta padrão",
                        subtitle = "Resposta quando nenhuma regra corresponde",
                        value = uiState.defaultReply,
                        onValueChange = { viewModel.setDefaultReply(it) },
                        placeholder = "Deixe vazio para não responder",
                        icon = Icons.Default.Message
                    )
                }

                Divider()

                // Schedule Settings
                SettingsSection(title = "Agendamento") {
                    SwitchSetting(
                        title = "Ativar agendamento",
                        subtitle = "Responder apenas em horários específicos",
                        checked = uiState.scheduleEnabled,
                        onCheckedChange = { viewModel.setScheduleEnabled(it) },
                        icon = Icons.Default.Schedule
                    )

                    if (uiState.scheduleEnabled) {
                        TimeSetting(
                            title = "Horário de início",
                            hour = uiState.scheduleStartHour,
                            minute = uiState.scheduleStartMinute,
                            onTimeSelected = { h, m -> viewModel.setScheduleStart(h, m) }
                        )

                        TimeSetting(
                            title = "Horário de fim",
                            hour = uiState.scheduleEndHour,
                            minute = uiState.scheduleEndMinute,
                            onTimeSelected = { h, m -> viewModel.setScheduleEnd(h, m) }
                        )

                        DaysSelector(
                            activeDays = uiState.activeDays,
                            onDayToggle = { viewModel.toggleDay(it) }
                        )
                    }
                }

                Divider()

                // Contact Filter
                SettingsSection(title = "Filtros de Contato") {
                    ContactFilterSelector(
                        selected = uiState.contactFilter,
                        onSelected = { viewModel.setContactFilter(it) }
                    )

                    BlacklistManager(
                        blacklist = uiState.blacklist,
                        onAdd = { viewModel.addToBlacklist(it) },
                        onRemove = { viewModel.removeFromBlacklist(it) }
                    )
                }

                Divider()

                // AI Settings
                SettingsSection(title = "Inteligência Artificial") {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Para usar IA, ative a opção ao criar/editar uma regra",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    AIProviderSelector(
                        selected = uiState.aiProvider,
                        onSelected = { viewModel.setAiProvider(it) }
                    )

                    PasswordSetting(
                        title = "API Key",
                        subtitle = "Chave de API do ${uiState.aiProvider.name}",
                        value = uiState.aiApiKey,
                        onValueChange = { viewModel.setAiApiKey(it) },
                        placeholder = "Insira sua API Key",
                        icon = Icons.Default.Key
                    )

                    TextSetting(
                        title = "Modelo (opcional)",
                        subtitle = "Ex: gpt-4, llama-3.1-70b-versatile",
                        value = uiState.aiModel,
                        onValueChange = { viewModel.setAiModel(it) },
                        placeholder = "Deixe vazio para usar padrão",
                        icon = Icons.Default.Memory
                    )

                    TextSetting(
                        title = "Prompt do Sistema",
                        subtitle = "Instruções para a IA",
                        value = uiState.aiSystemPrompt,
                        onValueChange = { viewModel.setAiSystemPrompt(it) },
                        placeholder = "Ex: Você é um assistente amigável...",
                        icon = Icons.Default.Description
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        content()
    }
}

@Composable
private fun SwitchSetting(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun NumberSetting(
    title: String,
    subtitle: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    suffix: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    var text by remember(value) { mutableStateOf(value.toString()) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
        OutlinedTextField(
            value = text,
            onValueChange = { newText ->
                text = newText
                newText.toIntOrNull()?.let { onValueChange(it) }
            },
            modifier = Modifier.width(80.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            suffix = { Text(suffix) }
        )
    }
}

@Composable
private fun TextSetting(
    title: String,
    subtitle: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    var expanded by remember { mutableStateOf(false) }
    var text by remember(value) { mutableStateOf(value) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = if (value.isBlank()) subtitle else value,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    maxLines = 1
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null
            )
        }

        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    onValueChange(it)
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(placeholder) },
                minLines = 2
            )
        }
    }
}

@Composable
private fun TimeSetting(
    title: String,
    hour: Int,
    minute: Int,
    onTimeSelected: (Int, Int) -> Unit
) {
    val context = LocalContext.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                TimePickerDialog(
                    context,
                    { _, h, m -> onTimeSelected(h, m) },
                    hour,
                    minute,
                    true
                ).show()
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.width(40.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = String.format("%02d:%02d", hour, minute),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun DaysSelector(
    activeDays: Set<Int>,
    onDayToggle: (Int) -> Unit
) {
    val days = listOf(
        Calendar.SUNDAY, Calendar.MONDAY, Calendar.TUESDAY,
        Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        days.forEach { day ->
            FilterChip(
                selected = day in activeDays,
                onClick = { onDayToggle(day) },
                label = { Text(day.toDayName()) }
            )
        }
    }
}

@Composable
private fun PasswordSetting(
    title: String,
    subtitle: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    var expanded by remember { mutableStateOf(false) }
    var text by remember(value) { mutableStateOf(value) }
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = if (value.isBlank()) subtitle else "••••••••••••",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    maxLines = 1
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null
            )
        }

        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    onValueChange(it)
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(placeholder) },
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (passwordVisible) "Ocultar" else "Mostrar"
                        )
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AIProviderSelector(
    selected: AIProvider,
    onSelected: (AIProvider) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Cloud,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Provedor de IA",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AIProvider.entries.forEach { provider ->
                    FilterChip(
                        selected = selected == provider,
                        onClick = { onSelected(provider) },
                        label = {
                            Text(
                                text = when (provider) {
                                    AIProvider.OPENAI -> "OpenAI"
                                    AIProvider.GROQ -> "Groq"
                                }
                            )
                        },
                        leadingIcon = if (selected == provider) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContactFilterSelector(
    selected: ContactFilter,
    onSelected: (ContactFilter) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Responder para",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ContactFilter.entries.forEachIndexed { index, filter ->
                SegmentedButton(
                    selected = selected == filter,
                    onClick = { onSelected(filter) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = ContactFilter.entries.size
                    )
                ) {
                    Text(
                        text = when (filter) {
                            ContactFilter.ALL -> "Todos"
                            ContactFilter.CONTACTS_ONLY -> "Contatos"
                            ContactFilter.UNKNOWN_ONLY -> "Desconhecidos"
                        },
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BlacklistManager(
    blacklist: Set<String>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var newContact by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.PersonOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Lista de bloqueio", style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = "${blacklist.size} contatos bloqueados",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null
            )
        }

        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newContact,
                    onValueChange = { newContact = it },
                    placeholder = { Text("Nome do contato") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (newContact.isNotBlank()) {
                            onAdd(newContact.trim())
                            newContact = ""
                        }
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Adicionar")
                }
            }

            blacklist.forEach { contact ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = contact,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    IconButton(onClick = { onRemove(contact) }) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remover",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
