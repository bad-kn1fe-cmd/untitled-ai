package com.example.desktop.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AiProviderProfileEntity
import com.example.desktop.DesktopAppController
import kotlinx.coroutines.launch

private data class ProviderPreset(val label: String, val type: String, val baseUrl: String, val defaultModel: String)

private val presets = listOf(
    ProviderPreset("OpenRouter", "OPENROUTER", "https://openrouter.ai/api/v1", "google/gemini-2.0-flash-lite-preview-02-05:free"),
    ProviderPreset("Google Gemini", "GEMINI", "https://generativelanguage.googleapis.com/v1beta", "gemini-2.5-flash"),
    ProviderPreset("OpenAI", "OPENAI_COMPATIBLE", "https://api.openai.com/v1", "gpt-4o-mini"),
    ProviderPreset("Anthropic", "ANTHROPIC", "https://api.anthropic.com/v1", "claude-3-5-sonnet-20241022"),
    ProviderPreset("Groq", "OPENAI_COMPATIBLE", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile"),
    ProviderPreset("DeepSeek", "OPENAI_COMPATIBLE", "https://api.deepseek.com/v1", "deepseek-chat"),
    ProviderPreset("Mistral", "MISTRAL", "https://api.mistral.ai/v1", "mistral-large-latest"),
    ProviderPreset("Ollama Local", "OPENAI_COMPATIBLE", "http://localhost:11434/v1", "llama3.1:8b"),
    ProviderPreset("LM Studio", "OPENAI_COMPATIBLE", "http://localhost:1234/v1", "local-model")
)

@Composable
fun ProvidersScreen(
    controller: DesktopAppController,
    strings: DesktopStrings
) {
    val providers by controller.providers.collectAsState()
    val scope = rememberCoroutineScope()

    var selectedId by remember(providers.size) { mutableStateOf(providers.firstOrNull()?.id) }
    val selected = providers.find { it.id == selectedId }

    var name by remember(selected?.id) { mutableStateOf(selected?.name.orEmpty()) }
    var providerType by remember(selected?.id) { mutableStateOf(selected?.providerType.orEmpty().ifBlank { "OPENAI_COMPATIBLE" }) }
    var baseUrl by remember(selected?.id) { mutableStateOf(selected?.baseUrl.orEmpty()) }
    var apiKey by remember(selected?.id) { mutableStateOf(selected?.apiKey.orEmpty()) }
    var model by remember(selected?.id) { mutableStateOf(selected?.model.orEmpty()) }
    var tempText by remember(selected?.id) { mutableStateOf((selected?.temperature ?: 0.85f).toString()) }
    var topPText by remember(selected?.id) { mutableStateOf((selected?.topP ?: 0.95f).toString()) }
    var maxTokensText by remember(selected?.id) { mutableStateOf((selected?.maxTokens ?: 1500).toString()) }
    var thinkingMode by remember(selected?.id) { mutableStateOf(selected?.thinkingMode.orEmpty().ifBlank { "auto" }) }
    var extraBodyJson by remember(selected?.id) { mutableStateOf(selected?.extraBodyJson.orEmpty().ifBlank { "{}" }) }
    var rawJsonTemplate by remember(selected?.id) { mutableStateOf(selected?.rawJsonTemplate.orEmpty()) }
    var showKey by remember { mutableStateOf(false) }

    var testOutput by remember(selected?.id) { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    var fetchedModels by remember(selected?.id) { mutableStateOf<List<String>>(emptyList()) }
    var fetchingModels by remember { mutableStateOf(false) }

    fun currentDraft(): AiProviderProfileEntity = (selected ?: AiProviderProfileEntity(name = "New Provider")).copy(
        name = name.trim().ifBlank { "Provider" },
        providerType = providerType.trim(),
        baseUrl = baseUrl.trim(),
        apiKey = apiKey.trim(),
        model = model.trim(),
        temperature = tempText.toFloatOrNull()?.coerceIn(0f, 2f) ?: 0.85f,
        topP = topPText.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.95f,
        maxTokens = maxTokensText.toIntOrNull()?.coerceIn(16, 128000) ?: 1500,
        thinkingMode = thinkingMode,
        extraBodyJson = extraBodyJson.trim().ifBlank { "{}" },
        rawJsonTemplate = rawJsonTemplate
    )

    Row(modifier = Modifier.fillMaxSize().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        // Left: Provider list
        Column(modifier = Modifier.width(290.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(strings.navProviders, style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = {
                    val fresh = AiProviderProfileEntity(
                        name = "New Provider",
                        providerType = "OPENAI_COMPATIBLE",
                        baseUrl = "https://openrouter.ai/api/v1",
                        model = ""
                    )
                    controller.saveProvider(fresh) { id -> selectedId = id }
                }) { Icon(Icons.Outlined.Add, strings.t("Добавить", "Add")) }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(providers, key = { it.id }) { p ->
                    val isSel = p.id == selectedId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().clickable { selectedId = p.id }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(p.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (p.isDefaultText) StatusPill("DEFAULT")
                            }
                            Text("${p.providerType} · ${p.model.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (p.apiKey.isNotBlank()) "Key: ••••••" else strings.t("Ключ не задан", "No API key"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (p.apiKey.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Right: Editor
        if (selected == null) {
            Box(Modifier.weight(1f)) {
                EmptyPlaceholder(strings.t("Выберите провайдера", "Select a provider"))
            }
        } else {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionCard(title = strings.t("Быстрые пресеты", "Quick Presets")) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.take(5).forEach { pr ->
                            AssistChip(onClick = {
                                name = pr.label; providerType = pr.type; baseUrl = pr.baseUrl; model = pr.defaultModel
                            }, label = { Text(pr.label) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.drop(5).forEach { pr ->
                            AssistChip(onClick = {
                                name = pr.label; providerType = pr.type; baseUrl = pr.baseUrl; model = pr.defaultModel
                            }, label = { Text(pr.label) })
                        }
                    }
                }

                SectionCard(title = strings.t("Подключение", "Connection")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.t("Название", "Name")) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = providerType, onValueChange = { providerType = it }, label = { Text("Type") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key") },
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text(strings.t("Модель", "Model")) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedButton(enabled = !fetchingModels, onClick = {
                            fetchingModels = true
                            scope.launch {
                                controller.fetchModelsForProvider(currentDraft())
                                    .onSuccess { fetchedModels = it; controller.showToast("${it.size} models loaded") }
                                    .onFailure { controller.showToast("Models error: ${it.message}") }
                                fetchingModels = false
                            }
                        }) {
                            if (fetchingModels) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            else Text(strings.fetchModels)
                        }
                    }

                    if (fetchedModels.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp)
                        ) {
                            LazyColumn(contentPadding = PaddingValues(8.dp)) {
                                items(fetchedModels.take(80)) { m ->
                                    Text(
                                        text = m,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.fillMaxWidth().clickable { model = m }.padding(6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                SectionCard(title = strings.t("Параметры генерации", "Generation Parameters")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = tempText, onValueChange = { tempText = it }, label = { Text("Temperature") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = topPText, onValueChange = { topPText = it }, label = { Text("Top P") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = maxTokensText, onValueChange = { maxTokensText = it }, label = { Text("Max Tokens") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = thinkingMode, onValueChange = { thinkingMode = it }, label = { Text("Thinking Mode") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(
                        value = extraBodyJson,
                        onValueChange = { extraBodyJson = it },
                        label = { Text("Extra Body JSON") },
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rawJsonTemplate,
                        onValueChange = { rawJsonTemplate = it },
                        label = { Text("Raw JSON Template (optional)") },
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = {
                        controller.saveProvider(currentDraft()) {
                            controller.showToast(strings.t("Провайдер сохранён", "Provider saved"))
                        }
                    }) {
                        Icon(Icons.Outlined.Save, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.save)
                    }
                    FilledTonalButton(onClick = {
                        controller.setDefaultTextProvider(selected.id)
                        controller.showToast(strings.t("Выбран по умолчанию", "Set as default"))
                    }) { Text(strings.t("Сделать основным", "Set Default")) }
                    OutlinedButton(enabled = !testing, onClick = {
                        testing = true
                        testOutput = strings.t("Проверяю...", "Testing...")
                        scope.launch {
                            controller.testProvider(currentDraft())
                                .onSuccess { testOutput = "OK: $it" }
                                .onFailure { testOutput = "ERROR: ${it.message}" }
                            testing = false
                        }
                    }) {
                        if (testing) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Text(strings.testConnection)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        enabled = providers.size > 1,
                        onClick = {
                            controller.deleteProvider(selected)
                            selectedId = providers.firstOrNull { it.id != selected.id }?.id
                        }
                    ) { Text(strings.delete, color = MaterialTheme.colorScheme.error) }
                }

                if (testOutput.isNotBlank()) {
                    SectionCard(title = strings.t("Результат теста", "Test Result")) {
                        Text(
                            testOutput,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (testOutput.startsWith("ERROR:")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
