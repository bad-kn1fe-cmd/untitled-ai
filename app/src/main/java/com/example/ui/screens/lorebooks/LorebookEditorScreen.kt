package com.example.ui.screens.lorebooks

import android.content.Intent
import android.widget.Toast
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
fun LorebookEditorScreen(
    lorebook: LorebookEntity?,
    entries: List<LorebookEntryEntity>,
    onSaveLorebook: (LorebookEntity) -> Unit,
    onSaveEntry: (LorebookEntryEntity) -> Unit,
    onDeleteEntry: (LorebookEntryEntity) -> Unit,
    onExportJson: (LorebookEntity) -> String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val appLang = LocalAppLanguage.current
    val isEn = appLang.equals("en", ignoreCase = true)

    if (lorebook == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var showBookSettings by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<LorebookEntryEntity?>(null) }
    var showEntryDialog by remember { mutableStateOf(false) }
    var entryToDelete by remember { mutableStateOf<LorebookEntryEntity?>(null) }

    val filteredEntries = remember(entries, searchQuery) {
        if (searchQuery.isBlank()) entries
        else entries.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.keys.contains(searchQuery, ignoreCase = true) ||
                it.content.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = lorebook.name,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isEn) "${entries.size} entries • depth ${lorebook.scanDepth}" else "Записей: ${entries.size} • глубина ${lorebook.scanDepth}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isEn) "Back" else "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val json = onExportJson(lorebook)
                        clipboard.setText(AnnotatedString(json))
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "${lorebook.name}.json")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, if (isEn) "Export Lorebook" else "Экспорт лорбука"))
                        Toast.makeText(context, if (isEn) "JSON copied" else "JSON скопирован", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Export")
                    }
                    IconButton(onClick = { showBookSettings = true }) {
                        Icon(Icons.Default.Tune, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingEntry = LorebookEntryEntity(
                        lorebookId = lorebook.id,
                        uid = entries.size,
                        insertionOrder = (entries.maxOfOrNull { it.insertionOrder } ?: 90) + 10
                    )
                    showEntryDialog = true
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(if (isEn) "Add Entry" else "Добавить запись") }
            )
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
                placeholder = { Text(if (isEn) "Search entries or keys..." else "Поиск по названию, ключам или тексту...") },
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

            if (filteredEntries.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isEn) "No entries yet. Tap + to add one." else "Записей пока нет. Нажми + чтобы добавить.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp, top = 4.dp)
                ) {
                    items(filteredEntries, key = { it.id }) { entry ->
                        LorebookEntryCard(
                            entry = entry,
                            isEn = isEn,
                            onClick = {
                                editingEntry = entry
                                showEntryDialog = true
                            },
                            onToggleEnabled = { enabled ->
                                onSaveEntry(entry.copy(isEnabled = enabled))
                            },
                            onDelete = { entryToDelete = entry }
                        )
                    }
                }
            }
        }
    }

    if (showBookSettings) {
        LorebookMetadataDialog(
            initial = lorebook,
            isEn = isEn,
            onDismiss = { showBookSettings = false },
            onSave = { updated ->
                onSaveLorebook(updated)
                showBookSettings = false
            }
        )
    }

    if (showEntryDialog && editingEntry != null) {
        LorebookEntryEditDialog(
            initial = editingEntry!!,
            isEn = isEn,
            onDismiss = { showEntryDialog = false },
            onSave = { saved ->
                onSaveEntry(saved)
                showEntryDialog = false
            }
        )
    }

    entryToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { entryToDelete = null },
            title = { Text(if (isEn) "Delete Entry?" else "Удалить запись?") },
            text = { Text(target.name.ifBlank { target.keys }) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteEntry(target)
                        entryToDelete = null
                    }
                ) {
                    Text(if (isEn) "Delete" else "Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { entryToDelete = null }) {
                    Text(if (isEn) "Cancel" else "Отмена")
                }
            }
        )
    }
}

@Composable
private fun LorebookEntryCard(
    entry: LorebookEntryEntity,
    isEn: Boolean,
    onClick: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (entry.isEnabled) MaterialTheme.colorScheme.outlineVariant
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.name.ifBlank { if (isEn) "Untitled Entry" else "Без названия" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!entry.isConstant && entry.keys.isNotBlank()) {
                        Text(
                            text = if (isEn) "Keys: ${entry.keys}" else "Ключи: ${entry.keys}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = entry.isEnabled,
                        onCheckedChange = onToggleEnabled
                    )
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (entry.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = entry.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (entry.isConstant) {
                    SuggestionChip(onClick = {}, label = { Text("Constant", fontSize = 11.sp) })
                }
                if (entry.isSelective) {
                    SuggestionChip(onClick = {}, label = { Text("Selective", fontSize = 11.sp) })
                }
                if (entry.useRegex) {
                    SuggestionChip(onClick = {}, label = { Text("Regex", fontSize = 11.sp) })
                }
                SuggestionChip(
                    onClick = {},
                    label = { Text("${entry.position} • #${entry.insertionOrder}", fontSize = 11.sp) }
                )
            }
        }
    }
}

@Composable
private fun LorebookEntryEditDialog(
    initial: LorebookEntryEntity,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onSave: (LorebookEntryEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var keys by remember { mutableStateOf(initial.keys) }
    var secondaryKeys by remember { mutableStateOf(initial.secondaryKeys) }
    var content by remember { mutableStateOf(initial.content) }
    var isEnabled by remember { mutableStateOf(initial.isEnabled) }
    var isConstant by remember { mutableStateOf(initial.isConstant) }
    var isSelective by remember { mutableStateOf(initial.isSelective) }
    var selectiveLogic by remember { mutableIntStateOf(initial.selectiveLogic) }
    var insertionOrder by remember { mutableStateOf(initial.insertionOrder.toString()) }
    var position by remember { mutableStateOf(initial.position) }
    var probability by remember { mutableStateOf(initial.probability.toString()) }
    var useRegex by remember { mutableStateOf(initial.useRegex) }

    val positions = listOf(
        "before_char" to (if (isEn) "Before Char" else "До персонажа"),
        "after_char" to (if (isEn) "After Char" else "После персонажа"),
        "top" to (if (isEn) "Top of Prompt" else "Начало промпта"),
        "bottom" to (if (isEn) "Bottom of Prompt" else "Конец промпта")
    )

    val logicOptions = listOf(
        0 to "AND ANY",
        3 to "AND ALL",
        2 to "NOT ANY",
        1 to "NOT ALL"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial.id == 0L) {
                    if (isEn) "New Entry" else "Новая запись"
                } else {
                    if (isEn) "Edit Entry" else "Редактировать запись"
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
                    label = { Text(if (isEn) "Title / Comment" else "Название / Заметка") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = keys,
                    onValueChange = { keys = it },
                    label = { Text(if (isEn) "Trigger Keys (comma-separated)" else "Ключевые слова (через запятую)") },
                    placeholder = { Text(if (isEn) "tavern, inn, bartender" else "таверна, трактир, бармен") },
                    enabled = !isConstant,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(if (isEn) "Lore Content ({{char}}, {{user}})" else "Текст лора ({{char}}, {{user}})") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isEn) "Always active (Constant)" else "Всегда активна (Constant)")
                    Switch(checked = isConstant, onCheckedChange = { isConstant = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isEn) "Selective (secondary keys)" else "Selective (вторичные ключи)")
                    Switch(checked = isSelective, onCheckedChange = { isSelective = it })
                }

                if (isSelective) {
                    OutlinedTextField(
                        value = secondaryKeys,
                        onValueChange = { secondaryKeys = it },
                        label = { Text(if (isEn) "Secondary Keys" else "Вторичные ключи") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        logicOptions.forEach { (code, label) ->
                            FilterChip(
                                selected = selectiveLogic == code,
                                onClick = { selectiveLogic = code },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                Text(
                    text = if (isEn) "Insertion Position" else "Позиция вставки",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    positions.chunked(2).forEach { rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { (posKey, posLabel) ->
                                FilterChip(
                                    selected = position == posKey,
                                    onClick = { position = posKey },
                                    label = { Text(posLabel, fontSize = 12.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = insertionOrder,
                        onValueChange = { insertionOrder = it.filter { ch -> ch.isDigit() || ch == '-' } },
                        label = { Text(if (isEn) "Order" else "Порядок") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = probability,
                        onValueChange = { probability = it.filter { ch -> ch.isDigit() } },
                        label = { Text(if (isEn) "Prob %" else "Шанс %") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isEn) "Use Regex" else "Использовать Regex")
                    Switch(checked = useRegex, onCheckedChange = { useRegex = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isEn) "Enabled" else "Включена")
                    Switch(checked = isEnabled, onCheckedChange = { isEnabled = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = content.isNotBlank(),
                onClick = {
                    val saved = initial.copy(
                        name = name.trim().ifBlank { keys.substringBefore(",").trim().ifBlank { "Entry" } },
                        keys = keys.trim(),
                        secondaryKeys = secondaryKeys.trim(),
                        content = content.trim(),
                        isEnabled = isEnabled,
                        isConstant = isConstant,
                        isSelective = isSelective,
                        selectiveLogic = selectiveLogic,
                        insertionOrder = insertionOrder.toIntOrNull() ?: 100,
                        position = position,
                        probability = (probability.toIntOrNull() ?: 100).coerceIn(0, 100),
                        useRegex = useRegex
                    )
                    onSave(saved)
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
