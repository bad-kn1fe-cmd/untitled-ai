package com.example.desktop.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CharacterEntity
import com.example.desktop.DesktopAppController
import kotlinx.coroutines.launch
import org.json.JSONArray

@Composable
fun VaultCharactersScreen(
    controller: DesktopAppController,
    strings: DesktopStrings,
    onOpenChat: (Long) -> Unit,
    onEditCharacter: (CharacterEntity?) -> Unit
) {
    val characters by controller.characters.collectAsState()
    val allChats by controller.allChats.collectAsState()
    val scope = rememberCoroutineScope()

    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") } // all, pinned, archived
    var confirmDelete by remember { mutableStateOf<CharacterEntity?>(null) }

    val filtered = remember(characters, search, filter) {
        val q = search.trim().lowercase()
        characters.filter { ch ->
            val matchFilter = when (filter) {
                "pinned" -> ch.isPinned && !ch.isArchived
                "archived" -> ch.isArchived
                else -> !ch.isArchived
            }
            val matchSearch = q.isEmpty() ||
                ch.uiName.lowercase().contains(q) ||
                ch.shortDescription.lowercase().contains(q) ||
                ch.tags.lowercase().contains(q) ||
                ch.author.lowercase().contains(q)
            matchFilter && matchSearch
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.navVault, style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${characters.size} " + strings.t("персонажей · ${allChats.size} чатов", "characters · ${allChats.size} chats"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = {
                    val file = DesktopFileDialogs.pickOpenFile(
                        title = strings.importCard,
                        extensions = listOf("json", "png"),
                        description = "Character Cards (JSON / PNG)"
                    )
                    if (file != null) controller.importCharacterFile(file)
                }
            ) {
                Icon(Icons.Outlined.FileOpen, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.importCard)
            }
            Button(onClick = { onEditCharacter(null) }) {
                Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.newCharacter)
            }
        }

        // Search & Filter bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(strings.search) },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = if (search.isNotEmpty()) {
                    { IconButton(onClick = { search = "" }) { Icon(Icons.Outlined.Close, null) } }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = filter == "all",
                onClick = { filter = "all" },
                label = { Text(strings.all) }
            )
            FilterChip(
                selected = filter == "pinned",
                onClick = { filter = "pinned" },
                label = { Text(strings.pinned) }
            )
            FilterChip(
                selected = filter == "archived",
                onClick = { filter = "archived" },
                label = { Text(strings.archived) }
            )
        }

        if (filtered.isEmpty()) {
            EmptyPlaceholder(
                title = strings.t("Персонажи не найдены", "No characters found"),
                subtitle = strings.t("Создайте нового персонажа или импортируйте карточку JSON/PNG.", "Create a new character or import a JSON/PNG card."),
                actionLabel = strings.newCharacter,
                onAction = { onEditCharacter(null) }
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 310.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { ch ->
                    val chatCount = allChats.count { it.characterId == ch.id }
                    CharacterCard(
                        character = ch,
                        chatCount = chatCount,
                        strings = strings,
                        onOpen = {
                            scope.launch {
                                val chatId = controller.openCharacterChat(ch.id)
                                onOpenChat(chatId)
                            }
                        },
                        onEdit = { onEditCharacter(ch) },
                        onPin = { controller.toggleCharacterPin(ch) },
                        onArchive = { controller.toggleCharacterArchive(ch) },
                        onDuplicate = { controller.duplicateCharacter(ch) },
                        onExport = {
                            val safe = ch.uiName.replace(Regex("[^a-zA-Z0-9а-яА-Я_-]+"), "_").ifBlank { "character" }
                            val file = DesktopFileDialogs.pickSaveFile(
                                title = strings.export,
                                defaultName = "$safe.json",
                                extension = "json",
                                description = "Character Card JSON"
                            )
                            if (file != null) controller.exportCharacterToFile(ch, file)
                        },
                        onDelete = { confirmDelete = ch }
                    )
                }
            }
        }
    }

    confirmDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text(strings.t("Удалить персонажа?", "Delete character?")) },
            text = { Text(strings.t("Будут удалены «${target.uiName}» и все связанные чаты.", "This will delete '${target.uiName}' and all linked chats.")) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        controller.deleteCharacter(target.id)
                        confirmDelete = null
                    }
                ) { Text(strings.delete) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun CharacterCard(
    character: CharacterEntity,
    chatCount: Int,
    strings: DesktopStrings,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onPin: () -> Unit,
    onArchive: () -> Unit,
    onDuplicate: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val tags = remember(character.tags) {
        try {
            val arr = JSONArray(character.tags)
            (0 until arr.length()).mapNotNull { arr.optString(it, "").takeIf { s -> s.isNotBlank() } }.take(3)
        } catch (_: Exception) {
            emptyList()
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (character.isPinned) 1.5.dp else 1.dp,
            color = if (character.isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DesktopAvatar(
                    source = character.avatarUri,
                    name = character.uiName,
                    size = 54.dp,
                    shape = RoundedCornerShape(14.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = character.getDisplayName(strings.lang),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (character.isPinned) {
                            Icon(Icons.Outlined.PushPin, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                        }
                    }
                    Text(
                        text = "by ${character.author.ifBlank { "UntitledAI" }} · $chatCount " + strings.t("чат(ов)", "chat(s)"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Outlined.MoreVert, null)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text(strings.edit) }, leadingIcon = { Icon(Icons.Outlined.Edit, null) }, onClick = { menuOpen = false; onEdit() })
                        DropdownMenuItem(text = { Text(if (character.isPinned) strings.t("Открепить", "Unpin") else strings.t("Закрепить", "Pin")) }, leadingIcon = { Icon(Icons.Outlined.PushPin, null) }, onClick = { menuOpen = false; onPin() })
                        DropdownMenuItem(text = { Text(strings.duplicate) }, leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) }, onClick = { menuOpen = false; onDuplicate() })
                        DropdownMenuItem(text = { Text(strings.export) }, leadingIcon = { Icon(Icons.Outlined.Download, null) }, onClick = { menuOpen = false; onExport() })
                        DropdownMenuItem(text = { Text(if (character.isArchived) strings.t("Разархивировать", "Unarchive") else strings.t("В архив", "Archive")) }, leadingIcon = { Icon(Icons.Outlined.Archive, null) }, onClick = { menuOpen = false; onArchive() })
                        HorizontalDivider()
                        DropdownMenuItem(text = { Text(strings.delete, color = MaterialTheme.colorScheme.error) }, leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error) }, onClick = { menuOpen = false; onDelete() })
                    }
                }
            }

            Text(
                text = character.getDisplayDescription(strings.lang).ifBlank { character.personality.ifBlank { "—" } },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.heightIn(min = 38.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (character.useCustomSystemPrompt) {
                    StatusPill("Custom Prompt")
                }
                tags.forEach { tag ->
                    StatusPill(tag, MaterialTheme.colorScheme.secondary)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                    Text(strings.edit)
                }
                FilledTonalButton(onClick = onOpen, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)) {
                    Text(strings.t("Чат", "Chat"))
                }
            }
        }
    }
}
