package com.example.desktop.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.entity.AiProviderProfileEntity
import com.example.data.local.entity.UserPersonaEntity
import com.example.desktop.vm.DesktopAppState
import kotlinx.coroutines.launch

@Composable
fun PersonasScreen(state: DesktopAppState, isEn: Boolean) {
    val personas by state.personas.collectAsState()
    var editing by remember { mutableStateOf<UserPersonaEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isEn) "User Personas" else "Персоны пользователя",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isEn) "Define who you are in roleplay stories ({{user}})" else "Опишите, от чьего лица вы играете ({{user}})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = { editing = null; showDialog = true }) {
                Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isEn) "New Persona" else "Создать персону")
            }
        }

        Spacer(Modifier.height(16.dp))

        if (personas.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (isEn) "No personas created yet." else "Персоны ещё не созданы.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(personas, key = { it.id }) { p ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (p.isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = p.isSelected, onClick = { state.selectPersona(p.id) })
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (p.shortDescription.isNotBlank()) {
                                    Text(p.shortDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "${if (isEn) "Age" else "Возраст"}: ${p.age}  •  ${p.gender.ifBlank { if (isEn) "Unspecified" else "Не указан" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { editing = p; showDialog = true }) {
                                Icon(Icons.Default.Edit, "Edit")
                            }
                            IconButton(onClick = { state.deletePersona(p) }) {
                                Icon(Icons.Default.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        PersonaEditorDialog(
            initial = editing,
            isEn = isEn,
            onDismiss = { showDialog = false },
            onSave = {
                state.savePersona(it)
                showDialog = false
            }
        )
    }
}

@Composable
private fun PersonaEditorDialog(
    initial: UserPersonaEntity?,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onSave: (UserPersonaEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var ageText by remember { mutableStateOf((initial?.age ?: 21).toString()) }
    var gender by remember { mutableStateOf(initial?.gender.orEmpty()) }
    var shortDesc by remember { mutableStateOf(initial?.shortDescription.orEmpty()) }
    var personality by remember { mutableStateOf(initial?.personality.orEmpty()) }
    var appearance by remember { mutableStateOf(initial?.appearance.orEmpty()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.width(520.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (initial == null) (if (isEn) "New Persona" else "Новая персона")
                    else (if (isEn) "Edit Persona" else "Редактировать персону"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text(if (isEn) "Name *" else "Имя *") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(ageText, { ageText = it.filter { c -> c.isDigit() } }, label = { Text(if (isEn) "Age" else "Возраст") }, singleLine = true, modifier = Modifier.width(90.dp))
                }
                OutlinedTextField(gender, { gender = it }, label = { Text(if (isEn) "Gender" else "Пол") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(shortDesc, { shortDesc = it }, label = { Text(if (isEn) "Short description" else "Краткое описание") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(personality, { personality = it }, label = { Text(if (isEn) "Personality" else "Характер") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(appearance, { appearance = it }, label = { Text(if (isEn) "Appearance" else "Внешность") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(if (isEn) "Cancel" else "Отмена") }
                    Spacer(Modifier.width(8.dp))
                    Button(enabled = name.isNotBlank(), onClick = {
                        onSave(
                            (initial ?: UserPersonaEntity(name = name.trim())).copy(
                                name = name.trim(),
                                age = ageText.toIntOrNull()?.coerceAtLeast(1) ?: 20,
                                gender = gender.trim(),
                                shortDescription = shortDesc.trim(),
                                personality = personality.trim(),
                                appearance = appearance.trim()
                            )
                        )
                    }) {
                        Text(if (isEn) "Save" else "Сохранить")
                    }
                }
            }
        }
    }
}

private val PROVIDER_TYPES = listOf(
    "OPENROUTER" to "https://openrouter.ai/api/v1",
    "GEMINI" to "https://generativelanguage.googleapis.com",
    "OPENAI" to "https://api.openai.com/v1",
    "ANTHROPIC" to "https://api.anthropic.com",
    "DEEPSEEK" to "https://api.deepseek.com/v1",
    "GROQ" to "https://api.groq.com/openai/v1",
    "GROK" to "https://api.x.ai/v1",
    "CEREBRAS" to "https://api.cerebras.ai/v1",
    "MISTRAL" to "https://api.mistral.ai/v1",
    "CUSTOM" to "http://localhost:11434/v1"
)

@Composable
fun ProvidersScreen(state: DesktopAppState, isEn: Boolean) {
    val providers by state.providers.collectAsState()
    var editing by remember { mutableStateOf<AiProviderProfileEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isEn) "AI Providers (BYOK)" else "AI-провайдеры (BYOK)",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isEn) "Connect OpenRouter, Gemini, Anthropic, DeepSeek, Groq, Ollama or any OpenAI-compatible API"
                    else "Подключайте OpenRouter, Gemini, Anthropic, DeepSeek, Groq, Ollama или любой OpenAI-совместимый API",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = { editing = null; showDialog = true }) {
                Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isEn) "Add Provider" else "Добавить провайдер")
            }
        }

        Spacer(Modifier.height(16.dp))

        if (providers.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (isEn) "No providers added yet. Click \"Add Provider\" to configure your API key."
                    else "Провайдеры ещё не добавлены. Нажмите «Добавить провайдер», чтобы ввести API-ключ.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(providers, key = { it.id }) { profile ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (profile.isDefaultText) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = profile.isDefaultText,
                                onClick = { state.setDefaultTextProvider(profile.id) }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${profile.name}  [${profile.providerType}]",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${profile.model}  •  ${profile.baseUrl}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "T=${profile.temperature}  topP=${profile.topP}  maxTokens=${profile.maxTokens}  ${if (profile.apiKey.isNotBlank()) "🔑 ••••${profile.apiKey.takeLast(4)}" else "⚠ No API key"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { editing = profile; showDialog = true }) {
                                Icon(Icons.Default.Edit, "Edit")
                            }
                            IconButton(onClick = { state.deleteProvider(profile) }) {
                                Icon(Icons.Default.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        ProviderEditorDialog(
            state = state,
            initial = editing,
            isEn = isEn,
            onDismiss = { showDialog = false },
            onSave = {
                state.saveProvider(it)
                showDialog = false
            }
        )
    }
}

@Composable
private fun ProviderEditorDialog(
    state: DesktopAppState,
    initial: AiProviderProfileEntity?,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onSave: (AiProviderProfileEntity) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial?.name ?: "OpenRouter") }
    var providerType by remember { mutableStateOf(initial?.providerType ?: "OPENROUTER") }
    var baseUrl by remember { mutableStateOf(initial?.baseUrl ?: "https://openrouter.ai/api/v1") }
    var apiKey by remember { mutableStateOf(initial?.apiKey.orEmpty()) }
    var showKey by remember { mutableStateOf(false) }
    var model by remember { mutableStateOf(initial?.model ?: "google/gemini-2.0-flash-lite-preview-02-05:free") }
    var temperature by remember { mutableStateOf(initial?.temperature ?: 0.85f) }
    var topP by remember { mutableStateOf(initial?.topP ?: 0.95f) }
    var maxTokensText by remember { mutableStateOf((initial?.maxTokens ?: 1500).toString()) }
    var isDefault by remember { mutableStateOf(initial?.isDefaultText ?: true) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var isTesting by remember { mutableStateOf(false) }
    var fetchedModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var showModelsMenu by remember { mutableStateOf(false) }

    fun buildCurrent(): AiProviderProfileEntity =
        (initial ?: AiProviderProfileEntity(name = name)).copy(
            name = name.trim().ifBlank { providerType },
            providerType = providerType,
            baseUrl = baseUrl.trim(),
            apiKey = apiKey.trim(),
            model = model.trim(),
            temperature = temperature,
            topP = topP,
            maxTokens = maxTokensText.toIntOrNull()?.coerceIn(64, 65536) ?: 1500,
            isDefaultText = isDefault
        )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.width(600.dp).heightIn(max = 700.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    if (initial == null) (if (isEn) "Add AI Provider" else "Добавить AI-провайдер")
                    else (if (isEn) "Edit AI Provider" else "Редактировать AI-провайдер"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(if (isEn) "Provider Type" else "Тип провайдера", style = MaterialTheme.typography.labelMedium)
                    PROVIDER_TYPES.chunked(5).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { (type, defaultUrl) ->
                                FilterChip(
                                    selected = providerType == type,
                                    onClick = {
                                        providerType = type
                                        baseUrl = defaultUrl
                                        if (initial == null) name = type
                                    },
                                    label = { Text(type, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    OutlinedTextField(name, { name = it }, label = { Text(if (isEn) "Profile Name" else "Название профиля") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(baseUrl, { baseUrl = it }, label = { Text("Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key") },
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(model, { model = it }, label = { Text(if (isEn) "Model ID" else "Модель") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            DropdownMenu(expanded = showModelsMenu && fetchedModels.isNotEmpty(), onDismissRequest = { showModelsMenu = false }) {
                                fetchedModels.take(40).forEach { m ->
                                    DropdownMenuItem(text = { Text(m) }, onClick = { model = m; showModelsMenu = false })
                                }
                            }
                        }
                        OutlinedButton(onClick = {
                            scope.launch {
                                testResult = if (isEn) "Fetching models..." else "Загрузка моделей..."
                                val res = state.fetchModelsForProvider(providerType, baseUrl, apiKey)
                                res.onSuccess { list ->
                                    fetchedModels = list
                                    testResult = if (isEn) "Loaded ${list.size} models" else "Загружено моделей: ${list.size}"
                                    showModelsMenu = list.isNotEmpty()
                                }.onFailure { err ->
                                    testResult = "ERR: ${err.message}"
                                }
                            }
                        }) {
                            Text(if (isEn) "Fetch" else "Список")
                        }
                    }

                    Text("Temperature: ${"%.2f".format(temperature)}", style = MaterialTheme.typography.labelMedium)
                    Slider(value = temperature, onValueChange = { temperature = it }, valueRange = 0f..2f)

                    Text("Top P: ${"%.2f".format(topP)}", style = MaterialTheme.typography.labelMedium)
                    Slider(value = topP, onValueChange = { topP = it }, valueRange = 0.05f..1f)

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(maxTokensText, { maxTokensText = it.filter { c -> c.isDigit() } }, label = { Text("Max Tokens") }, singleLine = true, modifier = Modifier.width(150.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isDefault, onCheckedChange = { isDefault = it })
                            Text(if (isEn) "Default text provider" else "По умолчанию")
                        }
                    }

                    if (!testResult.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(testResult.orEmpty(), modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = !isTesting,
                        onClick = {
                            scope.launch {
                                isTesting = true
                                testResult = if (isEn) "Testing connection..." else "Проверка соединения..."
                                val res = state.testProviderConnection(buildCurrent())
                                res.onSuccess { testResult = "OK: $it" }
                                    .onFailure { testResult = "ERR: ${it.message}" }
                                isTesting = false
                            }
                        }
                    ) {
                        Text(if (isEn) "Test Connection" else "Проверить связь")
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text(if (isEn) "Cancel" else "Отмена") }
                    Button(onClick = { onSave(buildCurrent()) }) { Text(if (isEn) "Save" else "Сохранить") }
                }
            }
        }
    }
}
