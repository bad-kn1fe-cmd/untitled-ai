package com.example.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.desktop.data.DesktopPaths
import com.example.desktop.vm.DesktopAppState
import com.example.ui.theme.AccentPresets
import com.example.ui.theme.AvailableThemes

@Composable
fun VaultRagScreen(state: DesktopAppState, isEn: Boolean) {
    val characters by state.characters.collectAsState()
    val ragCounts by state.ragStatus.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isEn) "Knowledge Base & RAG Index" else "База знаний и индекс RAG",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isEn) "Indexed lorebook chunks stored locally in SQLite (Room KMP)"
                    else "Проиндексированные чанки лора, хранятся локально в SQLite (Room KMP)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = { state.reindexAllCharacters() }) {
                Icon(Icons.Default.Refresh, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isEn) "Reindex All" else "Переиндексировать всё")
            }
        }

        Spacer(Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(characters, key = { it.id }) { char ->
                val count = ragCounts[char.id] ?: 0
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(char.getDisplayName(isEn), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${if (isEn) "Indexed chunks" else "Проиндексировано чанков"}: $count",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = { state.indexCharacterLore(char) }) {
                            Text(if (isEn) "Reindex" else "Обновить")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DebugConsoleScreen(state: DesktopAppState, isEn: Boolean) {
    val sessions by state.debugSessions.collectAsState()
    val clipboard = LocalClipboardManager.current

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isEn) "API Diagnostic Console" else "Диагностика API (Логи)",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isEn) "Live sessions from shared GeminiDebugLogger" else "Сессии в реальном времени из общего GeminiDebugLogger",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(onClick = { state.clearDebugLogs() }) {
                Icon(Icons.Default.DeleteSweep, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isEn) "Clear" else "Очистить")
            }
        }

        Spacer(Modifier.height(14.dp))

        if (sessions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (isEn) "No API requests logged yet." else "Запросов к API пока не было.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(sessions, key = { it.requestId }) { s ->
                    val formatted = remember(s.chunksCount, s.connectionStatus, s.finalTextLength, s.error) { s.toFormattedLog() }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${s.requestId}  •  ${s.model}  •  ${s.connectionStatus}",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { clipboard.setText(AnnotatedString(formatted)) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.ContentCopy, "Copy Log", Modifier.size(16.dp))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            SelectionContainer {
                                Text(
                                    text = formatted,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(state: DesktopAppState, isEn: Boolean) {
    val s by state.settings.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            if (isEn) "Settings" else "Настройки",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Language
        SettingsSectionCard(if (isEn) "Language" else "Язык интерфейса") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = s.appLanguage == "ru", onClick = { state.updateSettings { it.copy(appLanguage = "ru") } }, label = { Text("Русский") })
                FilterChip(selected = s.appLanguage == "en", onClick = { state.updateSettings { it.copy(appLanguage = "en") } }, label = { Text("English") })
            }
        }

        // Theme Presets (shared from :shared Theme.kt!)
        SettingsSectionCard(if (isEn) "Theme" else "Тема оформления") {
            AvailableThemes.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { theme ->
                        val active = s.themeMode == theme.id
                        Surface(
                            onClick = { state.updateSettings { it.copy(themeMode = theme.id) } },
                            shape = RoundedCornerShape(12.dp),
                            color = theme.previewSurface,
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(theme.previewAccent))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    theme.name,
                                    fontSize = 12.sp,
                                    color = if (theme.isDark) Color.White else Color.Black,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(if (isEn) "Accent Color" else "Акцентный цвет", style = MaterialTheme.typography.labelMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccentPresets.take(12).forEach { (_, colorLong) ->
                    val active = s.accentColorLong == colorLong
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(colorLong))
                            .border(if (active) 3.dp else 1.dp, if (active) Color.White else Color.Transparent, CircleShape)
                            .clickable { state.updateSettings { it.copy(accentColorLong = colorLong) } }
                    )
                }
            }
        }

        // Chat & AI Settings
        SettingsSectionCard(if (isEn) "Chat & Generation" else "Чат и генерация") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(if (isEn) "Real-time SSE Streaming" else "Потоковая генерация (SSE)", modifier = Modifier.weight(1f))
                Switch(checked = s.streamingEnabled, onCheckedChange = { v -> state.updateSettings { it.copy(streamingEnabled = v) } })
            }

            Text("${if (isEn) "Font size" else "Размер шрифта"}: ${s.fontSizeSp} sp", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = s.fontSizeSp.toFloat(),
                onValueChange = { v -> state.updateSettings { it.copy(fontSizeSp = v.toInt()) } },
                valueRange = 12f..24f
            )

            Text("${if (isEn) "Context window messages" else "Окно контекста (сообщений)"}: ${s.contextWindowSize}", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = s.contextWindowSize.toFloat(),
                onValueChange = { v -> state.updateSettings { it.copy(contextWindowSize = v.toInt()) } },
                valueRange = 4f..100f
            )

            Text("${if (isEn) "Default max tokens" else "Лимит токенов ответа"}: ${s.defaultMaxTokens}", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = s.defaultMaxTokens.toFloat(),
                onValueChange = { v -> state.updateSettings { it.copy(defaultMaxTokens = (v.toInt() / 64) * 64) } },
                valueRange = 256f..8192f
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = s.bubbleStyle == "novel", onClick = { state.updateSettings { it.copy(bubbleStyle = "novel") } }, label = { Text(if (isEn) "Novel style" else "Стиль новеллы") })
                FilterChip(selected = s.bubbleStyle == "bubbles", onClick = { state.updateSettings { it.copy(bubbleStyle = "bubbles") } }, label = { Text(if (isEn) "Bubbles" else "Пузыри") })
            }

            OutlinedTextField(
                value = s.openRouterFallbackModels,
                onValueChange = { v -> state.updateSettings { it.copy(openRouterFallbackModels = v) } },
                label = { Text(if (isEn) "OpenRouter fallback models" else "Резервные модели OpenRouter") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = s.customSystemPrompt,
                onValueChange = { v -> state.updateSettings { it.copy(customSystemPrompt = v) } },
                label = { Text(if (isEn) "Custom system prompt (optional)" else "Пользовательский системный промпт (опционально)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Data storage info
        SettingsSectionCard(if (isEn) "Local Storage" else "Локальные данные") {
            Text(
                "${if (isEn) "Data directory" else "Папка данных"}: ${DesktopPaths.dataDir.absolutePath}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "${if (isEn) "Database" else "База SQLite"}: ${DesktopPaths.databaseFile.name}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = { state.openDataDirectory() }) {
                Icon(Icons.Default.FolderOpen, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isEn) "Open Data Folder" else "Открыть папку данных")
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}
