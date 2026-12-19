package com.example.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.debug.DevTestOverrides
import com.example.ai.debug.GeminiDebugLogger
import com.example.ai.debug.GeminiDebugSession
import com.example.data.datastore.UserSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun DeveloperDebugOverviewTab(
    settings: UserSettings,
    isEn: Boolean,
    onUpdateSettings: (UserSettings) -> Unit,
    onOpenGeminiDebug: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        DevCardSurface {
            Text(
                text = if (isEn) "AI & Chat Debugging" else "Отладка ИИ и чата",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Button(
                onClick = onOpenGeminiDebug,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isEn) "Open AI & Gemini Debug Screen" else "Открыть экран AI & Gemini Debug")
            }

            DevSwitchRow(
                title = if (isEn) "Enable AI API Debug Mode" else "Режим отладки AI API (geminiDebugEnabled)",
                subtitle = if (isEn) "Detailed stream/chunk logging & diagnostics" else "Подробное логирование потоков, чанков и метрик",
                checked = settings.geminiDebugEnabled,
                onCheckedChange = {
                    GeminiDebugLogger.isDebugModeGloballyEnabled = it
                    onUpdateSettings(settings.copy(geminiDebugEnabled = it))
                }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            DevSwitchRow(
                title = if (isEn) "Internal Reasoning Debug (<thought>)" else "Показывать <thought> (showInternalReasoningDebug)",
                subtitle = if (isEn) "Display hidden thought blocks below AI replies" else "Отображать скрытые размышления <thought> под репликами",
                checked = settings.showInternalReasoningDebug,
                onCheckedChange = { onUpdateSettings(settings.copy(showInternalReasoningDebug = it)) }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            DevSwitchRow(
                title = if (isEn) "Global RAG Debug Button in Chat" else "Глобальный тумблер RAG Debug в чате",
                subtitle = if (isEn) "Shows quick RagDebugDialog button in chat top bar" else "Выводит иконку RagDebugDialog прямо в шапку чата",
                checked = settings.globalRagDebugEnabled,
                onCheckedChange = { onUpdateSettings(settings.copy(globalRagDebugEnabled = it)) }
            )
        }

        DevCardSurface {
            DevSwitchRow(
                title = if (isEn) "Show Developer Settings in Menu" else "Показывать в меню Настроек",
                subtitle = if (isEn) {
                    "You can always reopen this screen by tapping «Untitled» 15 times"
                } else {
                    "Вы всегда сможете снова открыть этот экран, нажав 15 раз на «Untitled» сверху"
                },
                checked = settings.developerSettingsUnlocked,
                onCheckedChange = { onUpdateSettings(settings.copy(developerSettingsUnlocked = it)) }
            )
        }
    }
}

@Composable
internal fun DeveloperAiNetworkTab(
    isEn: Boolean,
    onOpenGeminiDebug: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sessions by GeminiDebugLogger.sessions.collectAsState()
    val overrides by DevTestOverrides.state.collectAsState()
    var inspectedSession by remember { mutableStateOf<GeminiDebugSession?>(null) }
    var timeoutInput by remember(overrides.overrideTimeoutSeconds) {
        mutableStateOf(overrides.overrideTimeoutSeconds?.toString() ?: "")
    }
    var mockTextInput by remember(overrides.mockResponseText) {
        mutableStateOf(overrides.mockResponseText)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Network Test Overrides
        DevCardSurface {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "Network Test Overrides" else "Оверрайды сети для тестов",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(onClick = { DevTestOverrides.reset() }) {
                    Text(if (isEn) "Reset" else "Сбросить", fontSize = 12.sp)
                }
            }

            DevSwitchRow(
                title = if (isEn) "Force Disable Streaming" else "Принудительно вырубить Streaming",
                subtitle = if (isEn) "Forces non-streaming fallback for all providers" else "Проверяет fallback на обычный HTTP-ответ без SSE",
                checked = overrides.forceDisableStreaming,
                onCheckedChange = { enabled ->
                    DevTestOverrides.update { it.copy(forceDisableStreaming = enabled) }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = timeoutInput,
                    onValueChange = { valStr ->
                        timeoutInput = valStr.filter { it.isDigit() }.take(4)
                        val parsed = timeoutInput.toIntOrNull()?.takeIf { it > 0 }
                        DevTestOverrides.update { it.copy(overrideTimeoutSeconds = parsed) }
                    },
                    label = { Text(if (isEn) "Timeout override (sec)" else "Подмена таймаута (сек)") },
                    placeholder = { Text("60 / 90 (по умолчанию)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            Text(
                text = if (isEn) "Simulate Error / Mock Response:" else "Симуляция ошибки сети или Mock-ответа:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )

            val simOptions = listOf(
                null to (if (isEn) "Off" else "Выкл"),
                "HTTP_429" to "429",
                "HTTP_500" to "500",
                "TIMEOUT" to "Timeout",
                "EMPTY_RESPONSE" to "Empty",
                "MOCK_OK" to "Mock OK"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                simOptions.forEach { (key, label) ->
                    FilterChip(
                        selected = overrides.simulatedErrorType == key,
                        onClick = { DevTestOverrides.update { it.copy(simulatedErrorType = key) } },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }

            if (overrides.simulatedErrorType == "MOCK_OK") {
                OutlinedTextField(
                    value = mockTextInput,
                    onValueChange = { txt ->
                        mockTextInput = txt
                        DevTestOverrides.update { it.copy(mockResponseText = txt) }
                    },
                    label = { Text(if (isEn) "Mock Response Text" else "Текст Mock-ответа") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        // 2. Prompt Inspector & Unified API Logger
        DevCardSurface {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEn) "Prompt Inspector & API Logger" else "Инспектор промптов и API-логгер",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isEn) "All providers: payload, tokens, TTFB, tok/s, HTTP" else "Все провайдеры: payload, ~токены, TTFB, tok/s, HTTP",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onOpenGeminiDebug) {
                        Icon(Icons.Default.OpenInNew, contentDescription = "Full Debug")
                    }
                    IconButton(onClick = { GeminiDebugLogger.clearHistory() }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear")
                    }
                }
            }

            if (sessions.isEmpty()) {
                Text(
                    text = if (isEn) "No AI requests recorded yet. Send a message in chat." else "Запросов ещё нет. Отправьте сообщение в чате.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
                sessions.take(15).forEach { session ->
                    val isErr = session.error != null || session.isTimeout
                    val accent = when {
                        isErr -> MaterialTheme.colorScheme.error
                        session.connectionStatus == "COMPLETED" -> Color(0xFF10B981)
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { inspectedSession = session }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${session.providerType} • ${session.model}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = timeFmt.format(Date(session.startTimeMs)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val metrics = buildList {
                                add("HTTP ${session.httpStatusCode ?: "-"}")
                                session.ttfbMs?.let { add("TTFB ${it}ms") }
                                session.tokensPerSecond?.let { add(String.format(Locale.US, "%.1f tok/s", it)) }
                                add("~${session.estimatedPromptTokens} tok")
                            }.joinToString(" | ")
                            Text(
                                text = metrics,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                fontSize = 11.sp,
                                color = accent
                            )
                            if (!session.error.isNullOrBlank()) {
                                Text(
                                    text = session.error!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedSession?.let { session ->
        AlertDialog(
            onDismissRequest = { inspectedSession = null },
            title = {
                Text("${session.providerType} • ${session.requestId}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Model: ${session.model}\nHTTP: ${session.httpStatusCode ?: "N/A"} | TTFB: ${session.ttfbMs ?: "-"}ms | Speed: ${session.tokensPerSecond?.let { String.format(Locale.US, "%.1f tok/s", it) } ?: "-"}\nEst. Payload Tokens: ~${session.estimatedPromptTokens}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        fontSize = 11.sp
                    )
                    HorizontalDivider()
                    Text("Final Request Payload:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    SelectionContainer {
                        Text(
                            text = session.requestPayloadJson.ifBlank { "[Payload not recorded]" },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            fontSize = 10.sp
                        )
                    }
                    if (session.rawResponsePreview.isNotBlank()) {
                        HorizontalDivider()
                        Text("Raw Response Preview:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        SelectionContainer {
                            Text(
                                text = session.rawResponsePreview,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val full = session.requestPayloadJson.ifBlank { session.toFormattedLog() }
                    clipboard.setText(AnnotatedString(full))
                    Toast.makeText(context, "Payload скопирован!", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Копировать Payload")
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectedSession = null }) {
                    Text(if (isEn) "Close" else "Закрыть")
                }
            }
        )
    }
}

@Composable
internal fun DevCardSurface(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
internal fun DevSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
