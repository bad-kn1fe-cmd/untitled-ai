package com.example.ui.screens.lorebooks

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.LorebookEntity
import com.example.data.local.entity.LorebookEntryEntity
import com.example.util.LocalAppLanguage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LorebooksScreen(
    lorebooks: List<LorebookEntity>,
    allEntries: List<LorebookEntryEntity>,
    onOpenLorebook: (Long) -> Unit,
    onSaveLorebook: (LorebookEntity, (Long) -> Unit) -> Unit,
    onDeleteLorebook: (LorebookEntity) -> Unit,
    onImportBytes: (ByteArray, String, (Result<Long>) -> Unit) -> Unit,
    onImportJson: (String, String, (Result<Long>) -> Unit) -> Unit,
    onImportUrl: (String, (Result<Long>) -> Unit) -> Unit,
    onExportJson: (LorebookEntity) -> String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val appLang = LocalAppLanguage.current
    val isEn = appLang.equals("en", ignoreCase = true)
    val isFemboy = appLang.equals("femboy", ignoreCase = true)

    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showUrlImportDialog by remember { mutableStateOf(false) }
    var showPasteJsonDialog by remember { mutableStateOf(false) }
    var bookToDelete by remember { mutableStateOf<LorebookEntity?>(null) }
    var isImporting by remember { mutableStateOf(false) }

    val entriesCountByBook = remember(allEntries) {
        allEntries.groupingBy { it.lorebookId }.eachCount()
    }

    val filteredBooks = remember(lorebooks, searchQuery) {
        if (searchQuery.isBlank()) lorebooks
        else lorebooks.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.description.contains(searchQuery, ignoreCase = true)
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isImporting = true
        try {
            val fileName = uri.lastPathSegment?.substringAfterLast("/")?.substringBeforeLast(".") ?: "Imported Lorebook"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes == null) {
                isImporting = false
                Toast.makeText(context, if (isEn) "Failed to read file" else "Не удалось прочитать файл", Toast.LENGTH_SHORT).show()
            } else {
                onImportBytes(bytes, fileName) { res ->
                    isImporting = false
                    res.onSuccess { newId ->
                        Toast.makeText(context, if (isEn) "Lorebook imported!" else "Лорбук импортирован!", Toast.LENGTH_SHORT).show()
                        onOpenLorebook(newId)
                    }.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Ошибка импорта", Toast.LENGTH_LONG).show()
                    }
                }
            }
        } catch (e: Exception) {
            isImporting = false
            Toast.makeText(context, e.message ?: "Ошибка чтения файла", Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            isFemboy -> "Лорбуки (World Info) ~"
                            isEn -> "Lorebooks (World Info)"
                            else -> "Лорбуки (World Info)"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isEn) "Back" else "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = { showImportDialog = true }) {
                        Icon(Icons.Default.FileDownload, contentDescription = if (isEn) "Import" else "Импорт")
                    }
                    IconButton(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = if (isEn) "Create" else "Создать")
                    }
                }
            )
        },
        floatingActionButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ExtendedFloatingActionButton(
                    onClick = { showImportDialog = true },
                    icon = { Icon(Icons.Default.CloudDownload, contentDescription = null) },
                    text = { Text(if (isEn) "Import" else "Импорт") },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(if (isEn) "Create" else "Создать") }
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(if (isEn) "Search lorebooks..." else "Поиск лорбуков...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = null)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )

            if (isImporting) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
            }

            if (filteredBooks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(
                            Icons.Default.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (isEn) "No lorebooks yet" else "Лорбуков пока нет",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isEn) {
                                "Create a lorebook or import from SillyTavern, Chub.ai, NovelAI, or Character Card V2 (.json / .png)."
                            } else {
                                "Создай свой лорбук или импортируй из SillyTavern, Chub.ai, NovelAI или карточки персонажа V2 (.json / .png)."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp, top = 4.dp)
                ) {
                    items(filteredBooks, key = { it.id }) { book ->
                        val entryCount = entriesCountByBook[book.id] ?: 0
                        LorebookListCard(
                            lorebook = book,
                            entryCount = entryCount,
                            isEn = isEn,
                            onClick = { onOpenLorebook(book.id) },
                            onToggleEnabled = { enabled ->
                                onSaveLorebook(book.copy(isEnabled = enabled)) {}
                            },
                            onToggleGlobal = { isGlobal ->
                                onSaveLorebook(book.copy(isGlobal = isGlobal)) {}
                            },
                            onExport = {
                                val json = onExportJson(book)
                                clipboard.setText(AnnotatedString(json))
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "${book.name}.json")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, if (isEn) "Export Lorebook" else "Экспорт лорбука"))
                                Toast.makeText(context, if (isEn) "JSON copied & ready to share" else "JSON скопирован в буфер", Toast.LENGTH_SHORT).show()
                            },
                            onDelete = { bookToDelete = book }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        LorebookMetadataDialog(
            initial = null,
            isEn = isEn,
            onDismiss = { showCreateDialog = false },
            onSave = { newBook ->
                showCreateDialog = false
                onSaveLorebook(newBook) { createdId ->
                    onOpenLorebook(createdId)
                }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(if (isEn) "Import Lorebook" else "Импорт лорбука", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isEn) {
                            "Supported formats: SillyTavern World Info (.json), Character Card V2/V3 (.json / .png), NovelAI (.lorebook), Agnai, RisuAI."
                        } else {
                            "Поддерживаются: SillyTavern World Info (.json), Character Card V2/V3 (.json / .png), NovelAI (.lorebook), Agnai, RisuAI."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ElevatedButton(
                        onClick = {
                            showImportDialog = false
                            filePickerLauncher.launch(arrayOf("*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isEn) "From File (.json / .png / .lorebook)" else "Из файла (.json / .png / .lorebook)")
                    }
                    ElevatedButton(
                        onClick = {
                            showImportDialog = false
                            showUrlImportDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Link, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isEn) "From URL (Chub.ai, GitHub, Rentry)" else "По ссылке URL (Chub.ai, GitHub, Rentry)")
                    }
                    ElevatedButton(
                        onClick = {
                            showImportDialog = false
                            showPasteJsonDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isEn) "Paste JSON Text" else "Вставить JSON текстом")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(if (isEn) "Close" else "Закрыть")
                }
            }
        )
    }

    if (showUrlImportDialog) {
        var urlText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showUrlImportDialog = false },
            title = { Text(if (isEn) "Import from URL" else "Импорт по ссылке") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isEn) {
                            "Paste a Chub.ai lorebook link (chub.ai/lorebooks/...) or a direct link to a JSON/PNG file (GitHub, Rentry, etc.)."
                        } else {
                            "Вставь ссылку на лорбук Chub.ai (chub.ai/lorebooks/...) или прямую ссылку на JSON/PNG (GitHub, Rentry и т.д.)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = urlText,
                        onValueChange = { urlText = it },
                        label = { Text("URL") },
                        placeholder = { Text("https://chub.ai/lorebooks/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = urlText.isNotBlank() && !isImporting,
                    onClick = {
                        showUrlImportDialog = false
                        isImporting = true
                        onImportUrl(urlText) { res ->
                            isImporting = false
                            res.onSuccess { newId ->
                                Toast.makeText(context, if (isEn) "Lorebook downloaded!" else "Лорбук скачан и импортирован!", Toast.LENGTH_SHORT).show()
                                onOpenLorebook(newId)
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Ошибка загрузки", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text(if (isEn) "Download" else "Скачать")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUrlImportDialog = false }) {
                    Text(if (isEn) "Cancel" else "Отмена")
                }
            }
        )
    }

    if (showPasteJsonDialog) {
        var jsonText by remember { mutableStateOf("") }
        var fallbackName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasteJsonDialog = false },
            title = { Text(if (isEn) "Paste Lorebook JSON" else "Вставить JSON лорбука") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fallbackName,
                        onValueChange = { fallbackName = it },
                        label = { Text(if (isEn) "Name (optional)" else "Название (если нет в JSON)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = jsonText,
                        onValueChange = { jsonText = it },
                        label = { Text("JSON") },
                        placeholder = { Text("{ \"entries\": { ... } }") },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = jsonText.isNotBlank(),
                    onClick = {
                        showPasteJsonDialog = false
                        onImportJson(jsonText, fallbackName.ifBlank { "Pasted Lorebook" }) { res ->
                            res.onSuccess { newId ->
                                Toast.makeText(context, if (isEn) "Imported!" else "Импортировано!", Toast.LENGTH_SHORT).show()
                                onOpenLorebook(newId)
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Ошибка JSON", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text(if (isEn) "Import" else "Импортировать")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteJsonDialog = false }) {
                    Text(if (isEn) "Cancel" else "Отмена")
                }
            }
        )
    }

    bookToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { bookToDelete = null },
            title = { Text(if (isEn) "Delete Lorebook?" else "Удалить лорбук?") },
            text = {
                Text(
                    if (isEn) "Delete \"${target.name}\" and all its entries? This cannot be undone."
                    else "Удалить «${target.name}» и все его записи? Это действие нельзя отменить."
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteLorebook(target)
                        bookToDelete = null
                    }
                ) {
                    Text(if (isEn) "Delete" else "Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { bookToDelete = null }) {
                    Text(if (isEn) "Cancel" else "Отмена")
                }
            }
        )
    }
}

@Composable
private fun LorebookListCard(
    lorebook: LorebookEntity,
    entryCount: Int,
    isEn: Boolean,
    onClick: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleGlobal: (Boolean) -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (lorebook.isEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lorebook.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (lorebook.description.isNotBlank()) {
                        Text(
                            text = lorebook.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Switch(
                    checked = lorebook.isEnabled,
                    onCheckedChange = onToggleEnabled
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = onClick,
                    label = {
                        Text(
                            if (isEn) "$entryCount entries" else "Записей: $entryCount",
                            fontSize = 12.sp
                        )
                    }
                )
                FilterChip(
                    selected = lorebook.isGlobal,
                    onClick = { onToggleGlobal(!lorebook.isGlobal) },
                    label = {
                        Text(
                            if (isEn) "Global" else "Глобальный",
                            fontSize = 12.sp
                        )
                    },
                    leadingIcon = if (lorebook.isGlobal) {
                        { Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    } else null
                )
                if (lorebook.sourceFormat != "native") {
                    SuggestionChip(
                        onClick = {},
                        label = { Text(lorebook.sourceFormat, fontSize = 11.sp) }
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onExport, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Share, contentDescription = "Export", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LorebookMetadataDialog(
    initial: LorebookEntity?,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onSave: (LorebookEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var scanDepth by remember { mutableStateOf((initial?.scanDepth ?: 6).toString()) }
    var tokenBudget by remember { mutableStateOf((initial?.tokenBudget ?: 1500).toString()) }
    var recursive by remember { mutableStateOf(initial?.recursiveScanning ?: false) }
    var caseSensitive by remember { mutableStateOf(initial?.caseSensitive ?: false) }
    var matchWholeWords by remember { mutableStateOf(initial?.matchWholeWords ?: false) }
    var isGlobal by remember { mutableStateOf(initial?.isGlobal ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) {
                    if (isEn) "New Lorebook" else "Новый лорбук"
                } else {
                    if (isEn) "Lorebook Settings" else "Настройки лорбука"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isEn) "Name" else "Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (isEn) "Description" else "Описание") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = scanDepth,
                        onValueChange = { scanDepth = it.filter { ch -> ch.isDigit() } },
                        label = { Text(if (isEn) "Scan Depth" else "Глубина (сообщ.)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tokenBudget,
                        onValueChange = { tokenBudget = it.filter { ch -> ch.isDigit() } },
                        label = { Text(if (isEn) "Token Budget" else "Лимит токенов") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isEn) "Global (active in all chats)" else "Глобальный (во всех чатах)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isGlobal, onCheckedChange = { isGlobal = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isEn) "Recursive scanning" else "Рекурсивное сканирование", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = recursive, onCheckedChange = { recursive = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isEn) "Case sensitive" else "Учитывать регистр", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = caseSensitive, onCheckedChange = { caseSensitive = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isEn) "Match whole words" else "Только целые слова", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = matchWholeWords, onCheckedChange = { matchWholeWords = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    val book = (initial ?: LorebookEntity(name = name.trim())).copy(
                        name = name.trim(),
                        description = description.trim(),
                        scanDepth = (scanDepth.toIntOrNull() ?: 6).coerceIn(1, 50),
                        tokenBudget = (tokenBudget.toIntOrNull() ?: 1500).coerceAtLeast(0),
                        recursiveScanning = recursive,
                        caseSensitive = caseSensitive,
                        matchWholeWords = matchWholeWords,
                        isGlobal = isGlobal
                    )
                    onSave(book)
                }
            ) {
                Text(if (isEn) "Save" else "Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEn) "Cancel" else "Отмена")
            }
        }
    )
}
