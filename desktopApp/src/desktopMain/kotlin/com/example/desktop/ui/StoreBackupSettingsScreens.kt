package com.example.desktop.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.desktop.DesktopAppController
import com.example.desktop.theme.DesktopAccentPresets
import com.example.platform.openFolderInFileManager
import com.example.platform.platformName
import kotlinx.coroutines.launch

@Composable
fun BoxStoreScreen(
    controller: DesktopAppController,
    strings: DesktopStrings
) {
    val settings by controller.settings.collectAsState()
    val items by controller.storeItems.collectAsState()
    val loading by controller.storeLoading.collectAsState()
    val error by controller.storeError.collectAsState()

    var catalogUrl by remember { mutableStateOf(settings.boxStoreRepoUrl) }
    var search by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (items.isEmpty() && !loading) {
            controller.loadBoxStore(catalogUrl)
        }
    }

    val filtered = remember(items, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) items else items.filter {
            it.name.lowercase().contains(q) || it.description.lowercase().contains(q) || it.author.lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(strings.navStore, style = MaterialTheme.typography.headlineMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = catalogUrl,
                onValueChange = { catalogUrl = it },
                label = { Text("Box Catalog URL (box.json)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(enabled = !loading, onClick = {
                controller.updateSettings { it.copy(boxStoreRepoUrl = catalogUrl.trim()) }
                controller.loadBoxStore(catalogUrl)
            }) {
                if (loading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text(strings.t("Обновить", "Refresh"))
            }
        }
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text(strings.search) },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (!error.isNullOrBlank()) {
            SectionCard {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
            }
        }
        if (filtered.isEmpty() && !loading) {
            EmptyPlaceholder(
                title = strings.t("Каталог пуст", "Catalog is empty"),
                subtitle = strings.t("Проверьте URL box.json или подключение к интернету.", "Check the box.json URL or internet connection.")
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 290.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                DesktopAvatar(item.avatarUrl, item.name, size = 46.dp, shape = RoundedCornerShape(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("by ${item.author}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(item.description.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Button(onClick = { controller.downloadStoreCharacter(item) }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.t("Импортировать", "Import"))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BackupScreen(
    controller: DesktopAppController,
    strings: DesktopStrings
) {
    val scope = rememberCoroutineScope()
    val characters by controller.characters.collectAsState()
    val chats by controller.allChats.collectAsState()
    val lorebooks by controller.lorebooks.collectAsState()
    val personas by controller.personas.collectAsState()
    val providers by controller.providers.collectAsState()

    var includeProviders by remember { mutableStateOf(true) }
    var includeSettings by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(strings.navBackup, style = MaterialTheme.typography.headlineMedium)

        SectionCard(title = strings.t("Хранилище данных (SQLite)", "Local Storage (SQLite)")) {
            Text("${strings.t("Платформа", "Platform")}: ${platformName()}", style = MaterialTheme.typography.bodyMedium)
            Text("${strings.t("Папка данных", "Data folder")}: ${controller.dataDirPath()}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
            Text(
                strings.t(
                    "Персонажей: ${characters.size} · Чатов: ${chats.size} · Лорбуков: ${lorebooks.size} · Персон: ${personas.size} · Провайдеров: ${providers.size}",
                    "Characters: ${characters.size} · Chats: ${chats.size} · Lorebooks: ${lorebooks.size} · Personas: ${personas.size} · Providers: ${providers.size}"
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = { openFolderInFileManager(controller.dataDirPath()) }) {
                Icon(Icons.Outlined.FolderOpen, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.t("Открыть папку данных", "Open Data Folder"))
            }
        }

        SectionCard(title = strings.t("Экспорт бэкапа", "Export Backup")) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(includeProviders, { includeProviders = it })
                Text(strings.t("Включить профили провайдеров (и API-ключи)", "Include AI provider profiles (and API keys)"))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(includeSettings, { includeSettings = it })
                Text(strings.t("Включить настройки приложения", "Include app settings"))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    val file = DesktopFileDialogs.pickSaveFile("Export Backup ZIP", "untitled_ai_backup.zip", "zip", "ZIP Backup")
                    if (file != null) {
                        scope.launch {
                            controller.backupManager.exportBackupJson(file, includeProviders, includeSettings)
                                .onSuccess { status = "Exported ZIP: ${it.characters} chars, ${it.chats} chats, ${it.messages} msgs" }
                                .onFailure { status = "Export error: ${it.message}" }
                        }
                    }
                }) { Text(strings.t("Экспорт ZIP", "Export ZIP")) }
                OutlinedButton(onClick = {
                    val file = DesktopFileDialogs.pickSaveFile("Export Backup JSON", "untitled_ai_backup.json", "json", "JSON Backup")
                    if (file != null) {
                        scope.launch {
                            controller.backupManager.exportBackupJson(file, includeProviders, includeSettings)
                                .onSuccess { status = "Exported JSON: ${it.characters} chars, ${it.chats} chats, ${it.messages} msgs" }
                                .onFailure { status = "Export error: ${it.message}" }
                        }
                    }
                }) { Text(strings.t("Экспорт JSON", "Export JSON")) }
            }
        }

        SectionCard(title = strings.t("Импорт бэкапа", "Import Backup")) {
            OutlinedButton(onClick = {
                val file = DesktopFileDialogs.pickOpenFile("Import Backup", listOf("zip", "json"), "Backup (ZIP / JSON)")
                if (file != null) {
                    scope.launch {
                        controller.backupManager.importBackup(file)
                            .onSuccess { status = "Imported: ${it.characters} chars, ${it.chats} chats, ${it.messages} msgs" }
                            .onFailure { status = "Import error: ${it.message}" }
                    }
                }
            }) {
                Icon(Icons.Outlined.UploadFile, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.t("Выбрать файл ZIP / JSON", "Select ZIP / JSON file"))
            }
        }

        if (status.isNotBlank()) {
            SectionCard {
                Text(status, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
fun SettingsScreen(
    controller: DesktopAppController,
    strings: DesktopStrings
) {
    val settings by controller.settings.collectAsState()
    val appLogs by controller.appLogs.collectAsState()
    val debugSessions by controller.debugSessions.collectAsState()
    var globalPromptDraft by remember(settings.globalSystemPrompt) { mutableStateOf(settings.globalSystemPrompt) }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(strings.navSettings, style = MaterialTheme.typography.headlineMedium)

        SectionCard(title = strings.t("Язык и тема", "Language & Appearance")) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(strings.t("Язык:", "Language:"), modifier = Modifier.width(120.dp))
                listOf("ru" to "Русский", "en" to "English", "femboy" to "Femboy (ня~)").forEach { (id, label) ->
                    FilterChip(
                        selected = settings.language == id,
                        onClick = { controller.updateSettings { it.copy(language = id) } },
                        label = { Text(label) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(strings.t("Тема:", "Theme:"), modifier = Modifier.width(120.dp))
                listOf("dark" to "Dark", "oled" to "OLED", "light" to "Light").forEach { (id, label) ->
                    FilterChip(
                        selected = settings.themeMode == id,
                        onClick = { controller.updateSettings { it.copy(themeMode = id) } },
                        label = { Text(label) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(strings.t("Шрифт:", "Font:"), modifier = Modifier.width(120.dp))
                listOf("default" to "Default", "montserrat" to "Montserrat", "playfair" to "Playfair", "roboto_mono" to "Roboto Mono").forEach { (id, label) ->
                    FilterChip(
                        selected = settings.fontFamily == id,
                        onClick = { controller.updateSettings { it.copy(fontFamily = id) } },
                        label = { Text(label) }
                    )
                }
            }
            Text(strings.t("Акцент", "Accent"), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DesktopAccentPresets.take(5).forEach { preset ->
                    FilterChip(
                        selected = settings.accentPreset == preset.id,
                        onClick = { controller.updateSettings { it.copy(accentPreset = preset.id) } },
                        label = { Text(if (strings.isEn) preset.labelEn else preset.labelRu) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DesktopAccentPresets.drop(5).forEach { preset ->
                    FilterChip(
                        selected = settings.accentPreset == preset.id,
                        onClick = { controller.updateSettings { it.copy(accentPreset = preset.id) } },
                        label = { Text(if (strings.isEn) preset.labelEn else preset.labelRu) }
                    )
                }
            }
        }

        SectionCard(title = strings.t("Чат и генерация", "Chat & Generation")) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.t("Стриминг ответов (SSE)", "Stream responses (SSE)"))
                Switch(settings.enableStreaming, { v -> controller.updateSettings { it.copy(enableStreaming = v) } })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.t("Очистка обрезанных фраз", "Sanitize cutoff responses"))
                Switch(settings.enableResponseCutoffSanitizer, { v -> controller.updateSettings { it.copy(enableResponseCutoffSanitizer = v) } })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.t("Авто-память и отношения", "Auto memory & relationships"))
                Switch(settings.enableAutoSummary, { v -> controller.updateSettings { it.copy(enableAutoSummary = v) } })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.t("Отправлять по Enter", "Send on Enter"))
                Switch(settings.sendOnEnter, { v -> controller.updateSettings { it.copy(sendOnEnter = v) } })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.t("Показывать аватары в чате", "Show avatars in chat"))
                Switch(settings.showAvatarsInChat, { v -> controller.updateSettings { it.copy(showAvatarsInChat = v) } })
            }
            Text("${strings.t("Размер шрифта чата", "Chat font size")}: ${settings.chatFontSize.toInt()} sp")
            Slider(
                value = settings.chatFontSize,
                onValueChange = { v -> controller.updateSettings { it.copy(chatFontSize = v, chatLineHeight = v + 7f) } },
                valueRange = 12f..22f
            )
        }

        SectionCard(title = strings.t("Глобальный системный промпт", "Global System Prompt")) {
            OutlinedTextField(
                value = globalPromptDraft,
                onValueChange = { globalPromptDraft = it },
                minLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    controller.updateSettings { it.copy(globalSystemPrompt = globalPromptDraft) }
                    controller.showToast(strings.t("Промпт сохранён", "Prompt saved"))
                }) { Text(strings.save) }
                OutlinedButton(onClick = { controller.fetchRemoteSystemPrompt() }) {
                    Text(strings.t("Загрузить с GitHub", "Fetch from GitHub"))
                }
            }
        }

        SectionCard(title = strings.t("Диагностика и логи (${appLogs.size} / ${debugSessions.size} AI)", "Diagnostics & Logs (${appLogs.size} / ${debugSessions.size} AI)")) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { controller.clearLogs() }) { Text(strings.t("Очистить логи", "Clear Logs")) }
                OutlinedButton(onClick = { openFolderInFileManager(controller.dataDirPath()) }) { Text(strings.t("Папка данных", "Data Folder")) }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().height(180.dp)
            ) {
                LazyColumn(contentPadding = PaddingValues(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(appLogs.takeLast(80).reversed()) { e ->
                        Text(
                            "[${e.timestamp}] [${e.level}] [${e.tag}] ${e.message}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (e.level == "ERROR") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        SectionCard(title = strings.t("О программе", "About")) {
            Text("Untitled AI Desktop (Kotlin Multiplatform / Compose Multiplatform)", fontWeight = FontWeight.SemiBold)
            Text("Target: Linux & Windows · Version 1.1.0 · DB schema v25 compatible", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Platform: ${platformName()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
