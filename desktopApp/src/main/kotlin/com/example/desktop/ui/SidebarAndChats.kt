package com.example.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.entity.CharacterEntity
import com.example.desktop.vm.DesktopAppState
import org.json.JSONArray
import org.json.JSONObject
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@Composable
fun ChatsWorkspace(state: DesktopAppState, isEn: Boolean) {
    val characters by state.characters.collectAsState()
    val chats by state.chats.collectAsState()
    val activeChatId by state.selectedChatId.collectAsState()
    val settings by state.settings.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showArchived by remember { mutableStateOf(false) }
    var editingCharacter by remember { mutableStateOf<CharacterEntity?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }

    val filteredCharacters = remember(characters, searchQuery, showArchived) {
        characters
            .filter { if (showArchived) true else !it.isArchived }
            .filter {
                if (searchQuery.isBlank()) true
                else it.name.contains(searchQuery, ignoreCase = true) ||
                    it.shortDescription.contains(searchQuery, ignoreCase = true) ||
                    it.tags.contains(searchQuery, ignoreCase = true)
            }
            .sortedWith(compareByDescending<CharacterEntity> { it.isPinned }.thenByDescending { it.lastInteractedAt }.thenByDescending { it.createdAt })
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // Left Character & Chat List Sidebar
        Column(
            modifier = Modifier
                .width(300.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "Characters" else "Персонажи",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        chooseJsonFile(save = false, title = if (isEn) "Import Character JSON" else "Импорт карточки персонажа") { file ->
                            state.importCharacterFromFile(file)
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = "Import", modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = {
                        editingCharacter = null
                        showEditorDialog = true
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "New Character", modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(if (isEn) "Search characters..." else "Поиск персонажей...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = showArchived,
                    onClick = { showArchived = !showArchived },
                    label = { Text(if (isEn) "Show archived" else "Архив", fontSize = 12.sp) },
                    leadingIcon = if (showArchived) {
                        { Icon(Icons.Default.Archive, null, Modifier.size(14.dp)) }
                    } else null
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${filteredCharacters.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredCharacters, key = { it.id }) { character ->
                    val charChats = chats.filter { it.characterId == character.id }
                    val isCharActive = charChats.any { it.id == activeChatId }

                    CharacterSidebarCard(
                        character = character,
                        charChats = charChats,
                        activeChatId = activeChatId,
                        isCharActive = isCharActive,
                        isEn = isEn,
                        onSelectChat = { state.selectChat(it) },
                        onNewChat = { state.createNewChat(character.id) },
                        onEdit = {
                            editingCharacter = character
                            showEditorDialog = true
                        },
                        onPin = { state.toggleCharacterPinned(character) },
                        onArchive = { state.toggleCharacterArchived(character) },
                        onExport = {
                            chooseJsonFile(
                                save = true,
                                defaultName = "${character.name.replace(Regex("[^a-zA-Z0-9а-яА-Я_-]"), "_")}.json",
                                title = if (isEn) "Export Character JSON" else "Экспорт карточки персонажа"
                            ) { file ->
                                state.exportCharacterToFile(character, file)
                            }
                        },
                        onDelete = { state.deleteCharacter(character) },
                        onDeleteChat = { state.deleteChat(it) }
                    )
                }
            }
        }

        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

        // Main Chat Pane + Optional Inspector
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            ChatWorkspacePane(
                state = state,
                isEn = isEn,
                showInspector = settings.showInspectorPanel,
                onEditCharacter = {
                    editingCharacter = it
                    showEditorDialog = true
                }
            )
        }
    }

    if (showEditorDialog) {
        CharacterEditorDialog(
            initial = editingCharacter,
            isEn = isEn,
            onDismiss = { showEditorDialog = false },
            onSave = { updated ->
                state.saveCharacter(updated)
                showEditorDialog = false
            }
        )
    }
}

@Composable
private fun CharacterSidebarCard(
    character: CharacterEntity,
    charChats: List<com.example.data.local.entity.ChatEntity>,
    activeChatId: Long?,
    isCharActive: Boolean,
    isEn: Boolean,
    onSelectChat: (Long) -> Unit,
    onNewChat: () -> Unit,
    onEdit: () -> Unit,
    onPin: () -> Unit,
    onArchive: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onDeleteChat: (Long) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isCharActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val existing = charChats.firstOrNull()
                        if (existing != null) onSelectChat(existing.id) else onNewChat()
                    }
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = character.name.take(1).uppercase(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (character.isPinned) {
                            Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = character.getDisplayName(isEn),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = character.getDisplayDescription(isEn).ifBlank { if (isEn) "No description" else "Без описания" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More", modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(if (isEn) "New chat" else "Новый чат") },
                            leadingIcon = { Icon(Icons.Default.AddComment, null) },
                            onClick = { menuExpanded = false; onNewChat() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Edit" else "Редактировать") },
                            leadingIcon = { Icon(Icons.Default.Edit, null) },
                            onClick = { menuExpanded = false; onEdit() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (character.isPinned) (if (isEn) "Unpin" else "Открепить") else (if (isEn) "Pin" else "Закрепить")) },
                            leadingIcon = { Icon(Icons.Default.PushPin, null) },
                            onClick = { menuExpanded = false; onPin() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (character.isArchived) (if (isEn) "Unarchive" else "Из архива") else (if (isEn) "Archive" else "В архив")) },
                            leadingIcon = { Icon(Icons.Default.Archive, null) },
                            onClick = { menuExpanded = false; onArchive() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Export JSON" else "Экспорт JSON") },
                            leadingIcon = { Icon(Icons.Default.FileDownload, null) },
                            onClick = { menuExpanded = false; onExport() }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Delete" else "Удалить", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { menuExpanded = false; onDelete() }
                        )
                    }
                }
            }

            if (charChats.isNotEmpty() && isCharActive) {
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    charChats.forEach { chat ->
                        val selected = chat.id == activeChatId
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.3f))
                                .clickable { onSelectChat(chat.id) }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Default.Forum, null, Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = chat.title,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                            if (charChats.size > 1) {
                                IconButton(onClick = { onDeleteChat(chat.id) }, modifier = Modifier.size(20.dp)) {
                                    Icon(Icons.Default.Close, null, Modifier.size(12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CharacterEditorDialog(
    initial: CharacterEntity?,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onSave: (CharacterEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var shortDesc by remember { mutableStateOf(initial?.shortDescription.orEmpty()) }
    var personality by remember { mutableStateOf(initial?.personality.orEmpty()) }
    var appearance by remember { mutableStateOf(initial?.appearance.orEmpty()) }
    var habits by remember { mutableStateOf(initial?.habits.orEmpty()) }
    var likes by remember { mutableStateOf(initial?.likes.orEmpty()) }
    var dislikes by remember { mutableStateOf(initial?.dislikes.orEmpty()) }
    var greeting by remember { mutableStateOf(initial?.greetingMessage.orEmpty()) }
    var ageText by remember { mutableStateOf((initial?.age ?: 21).toString()) }
    var author by remember { mutableStateOf(initial?.author ?: "UntitledAI") }
    var tagsText by remember {
        mutableStateOf(
            try {
                val arr = JSONArray(initial?.tags ?: "[]")
                (0 until arr.length()).joinToString(", ") { arr.getString(it) }
            } catch (_: Exception) {
                ""
            }
        )
    }
    var loreText by remember {
        mutableStateOf(
            try {
                val arr = JSONArray(initial?.knowledgeCards ?: "[]")
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val t = o.optString("title", "")
                    val c = o.optString("content", "")
                    if (t.isNotBlank() || c.isNotBlank()) "$t :: $c" else null
                }.joinToString("\n")
            } catch (_: Exception) {
                ""
            }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier.width(640.dp).heightIn(max = 720.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (initial == null) (if (isEn) "Create Character" else "Создать персонажа")
                    else (if (isEn) "Edit Character" else "Редактировать персонажа"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(if (isEn) "Name *" else "Имя *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it.filter { ch -> ch.isDigit() } },
                            label = { Text(if (isEn) "Age" else "Возраст") },
                            singleLine = true,
                            modifier = Modifier.width(100.dp)
                        )
                        OutlinedTextField(
                            value = author,
                            onValueChange = { author = it },
                            label = { Text(if (isEn) "Author" else "Автор") },
                            singleLine = true,
                            modifier = Modifier.width(150.dp)
                        )
                    }
                    OutlinedTextField(
                        value = shortDesc,
                        onValueChange = { shortDesc = it },
                        label = { Text(if (isEn) "Short description" else "Краткое описание") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = personality,
                        onValueChange = { personality = it },
                        label = { Text(if (isEn) "Personality" else "Характер и личность") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = appearance,
                        onValueChange = { appearance = it },
                        label = { Text(if (isEn) "Appearance" else "Внешность") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = greeting,
                        onValueChange = { greeting = it },
                        label = { Text(if (isEn) "Greeting ({{char}}, {{user}})" else "Приветствие ({{char}}, {{user}})") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = likes,
                            onValueChange = { likes = it },
                            label = { Text(if (isEn) "Likes" else "Нравится") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dislikes,
                            onValueChange = { dislikes = it },
                            label = { Text(if (isEn) "Dislikes" else "Не нравится") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = habits,
                        onValueChange = { habits = it },
                        label = { Text(if (isEn) "Habits / Speech quirks" else "Привычки и манера речи") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tagsText,
                        onValueChange = { tagsText = it },
                        label = { Text(if (isEn) "Tags (comma-separated)" else "Теги (через запятую)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = loreText,
                        onValueChange = { loreText = it },
                        label = { Text(if (isEn) "Lorebook (Title :: Content per line)" else "Карточки знаний (Название :: Текст на каждой строке)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text(if (isEn) "Cancel" else "Отмена")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = name.isNotBlank(),
                        onClick = {
                            val tagsArr = JSONArray()
                            tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { tagsArr.put(it) }
                            val loreArr = JSONArray()
                            loreText.lines().map { it.trim() }.filter { it.isNotBlank() }.forEach { line ->
                                val parts = line.split("::", limit = 2)
                                val obj = JSONObject()
                                obj.put("title", parts[0].trim())
                                obj.put("content", parts.getOrNull(1)?.trim().orEmpty())
                                loreArr.put(obj)
                            }
                            val entity = (initial ?: CharacterEntity(name = name.trim(), avatarUri = "")).copy(
                                name = name.trim(),
                                shortDescription = shortDesc.trim(),
                                personality = personality.trim(),
                                appearance = appearance.trim(),
                                habits = habits.trim(),
                                likes = likes.trim(),
                                dislikes = dislikes.trim(),
                                greetingMessage = greeting.trim(),
                                age = ageText.toIntOrNull()?.coerceAtLeast(18) ?: 18,
                                author = author.trim().ifBlank { "UntitledAI" },
                                tags = tagsArr.toString(),
                                knowledgeCards = loreArr.toString(),
                                isAdult = true
                            )
                            onSave(entity)
                        }
                    ) {
                        Text(if (isEn) "Save" else "Сохранить")
                    }
                }
            }
        }
    }
}

fun chooseJsonFile(save: Boolean, defaultName: String = "character.json", title: String, onChosen: (File) -> Unit) {
    val mode = if (save) FileDialog.SAVE else FileDialog.LOAD
    val dialog = FileDialog(null as Frame?, title, mode)
    if (save) dialog.file = defaultName
    dialog.setFilenameFilter { _, name -> name.endsWith(".json", ignoreCase = true) }
    dialog.isVisible = true
    val file = dialog.file
    val dir = dialog.directory
    if (file != null && dir != null) {
        onChosen(File(dir, file))
    }
}
