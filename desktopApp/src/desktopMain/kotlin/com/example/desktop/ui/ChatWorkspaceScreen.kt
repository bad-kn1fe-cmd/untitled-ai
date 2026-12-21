package com.example.desktop.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.CharacterEntity
import com.example.data.local.entity.ChatEntity
import com.example.data.local.entity.MessageEntity
import com.example.desktop.DesktopAppController
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatWorkspaceScreen(
    controller: DesktopAppController,
    strings: DesktopStrings,
    onEditCharacter: (CharacterEntity) -> Unit
) {
    val characters by controller.characters.collectAsState()
    val allChats by controller.allChats.collectAsState()
    val activeChatId by controller.activeChatId.collectAsState()
    val messages by controller.activeMessages.collectAsState()
    val summaries by controller.activeSummaries.collectAsState()
    val relationship by controller.activeRelationship.collectAsState()
    val generation by controller.generation.collectAsState()
    val providers by controller.providers.collectAsState()
    val personas by controller.personas.collectAsState()
    val lorebooks by controller.lorebooks.collectAsState()
    val lorebookLinks by controller.lorebookLinks.collectAsState()
    val settings by controller.settings.collectAsState()

    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val activeChat = allChats.find { it.id == activeChatId }
    val activeChar = characters.find { it.id == activeChat?.characterId }

    var inputText by remember(activeChatId) { mutableStateOf(activeChat?.draftText.orEmpty()) }
    var editingMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var editingText by remember { mutableStateOf("") }
    var inspectorTab by remember { mutableStateOf(0) } // 0=settings, 1=memory, 2=lore
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, generation.streamingText.length) {
        val total = messages.size + if (generation.isGenerating && generation.activeChatId == activeChatId) 1 else 0
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // LEFT PANE: Chat List
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.width(260.dp).fillMaxHeight()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.navChat, style = MaterialTheme.typography.titleMedium)
                    IconButton(
                        enabled = activeChar != null || characters.isNotEmpty(),
                        onClick = {
                            val targetCharId = activeChar?.id ?: characters.firstOrNull()?.id ?: return@IconButton
                            scope.launch { controller.createNewChat(targetCharId) }
                        }
                    ) { Icon(Icons.Outlined.AddComment, strings.newChat) }
                }
                HorizontalDivider()
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(allChats, key = { it.id }) { chat ->
                        val ch = characters.find { it.id == chat.characterId }
                        val selected = chat.id == activeChatId
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth().clickable { controller.selectChat(chat.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DesktopAvatar(ch?.avatarUri.orEmpty(), ch?.uiName ?: chat.title, size = 36.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        chat.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        ch?.uiName.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // CENTER PANE: Active Conversation
        if (activeChat == null || activeChar == null) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                EmptyPlaceholder(
                    title = strings.t("Выберите или создайте чат", "Select or create a chat"),
                    subtitle = strings.t("Откройте персонажа в разделе Персонажи, чтобы начать диалог.", "Open a character in Vault to start a roleplay session."),
                    actionLabel = if (characters.isNotEmpty()) strings.t("Открыть первый чат", "Open First Character") else null,
                    onAction = if (characters.isNotEmpty()) {
                        { scope.launch { controller.openCharacterChat(characters.first().id) } }
                    } else null
                )
            }
            return@Row
        }

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Top bar
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DesktopAvatar(activeChar.avatarUri, activeChar.uiName, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activeChar.getDisplayName(strings.lang), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        val activeProvider = providers.find { it.id == activeChat.providerProfileId }
                            ?: providers.firstOrNull { it.isDefaultText }
                        Text(
                            "${activeChat.title} · ${activeProvider?.model?.ifBlank { activeProvider.name } ?: "no provider"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onEditCharacter(activeChar) }) {
                        Icon(Icons.Outlined.Edit, strings.edit)
                    }
                    IconButton(onClick = { controller.clearChat(activeChat.id) }) {
                        Icon(Icons.Outlined.CleaningServices, strings.clearChat)
                    }
                    IconButton(onClick = { controller.updateSettings { it.copy(inspectorOpen = !it.inspectorOpen) } }) {
                        Icon(
                            if (settings.inspectorOpen) Icons.Outlined.ChevronRight else Icons.Outlined.Info,
                            strings.t("Инспектор", "Inspector")
                        )
                    }
                }
            }
            HorizontalDivider()

            // Message feed
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 18.dp),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.sender == "user"
                    val variants = remember(msg.variantsJson, msg.content) { DesktopAppController.parseVariants(msg) }
                    MessageBubbleRow(
                        message = msg,
                        isUser = isUser,
                        senderName = if (isUser) {
                            personas.find { it.id == activeChat.personaId }?.name ?: strings.t("Вы", "You")
                        } else activeChar.getDisplayName(strings.lang),
                        avatarSource = if (isUser) personas.find { it.id == activeChat.personaId }?.avatarUri.orEmpty() else activeChar.avatarUri,
                        variantsCount = variants.size,
                        showAvatar = settings.showAvatarsInChat,
                        showTimestamp = settings.showTimestamps,
                        fontSize = settings.chatFontSize.sp,
                        lineHeight = settings.chatLineHeight.sp,
                        cornerRadius = settings.bubbleCornerRadius.dp,
                        strings = strings,
                        onCopy = { clipboard.setText(AnnotatedString(msg.content)) },
                        onEdit = {
                            editingMessage = msg
                            editingText = msg.content
                        },
                        onRegenerate = { controller.regenerateMessage(msg) },
                        onBranch = { controller.branchChatFromMessage(activeChat.id, msg.id) },
                        onDelete = { controller.deleteMessage(msg.id) },
                        onPrevVariant = { controller.switchMessageVariant(msg, -1) },
                        onNextVariant = { controller.switchMessageVariant(msg, +1) }
                    )
                }

                if (generation.isGenerating && generation.activeChatId == activeChat.id) {
                    item(key = "__streaming__") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.Top
                        ) {
                            if (settings.showAvatarsInChat) {
                                DesktopAvatar(activeChar.avatarUri, activeChar.uiName, size = 36.dp)
                                Spacer(Modifier.width(10.dp))
                            }
                            Surface(
                                shape = RoundedCornerShape(settings.bubbleCornerRadius.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                modifier = Modifier.widthIn(max = 760.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (generation.streamingText.isBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Text(generation.statusText.ifBlank { "..." }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    } else {
                                        RoleplayMarkdownText(
                                            text = generation.streamingText + " ▌",
                                            fontSize = settings.chatFontSize.sp,
                                            lineHeight = settings.chatLineHeight.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // Composer
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = {
                            inputText = it
                            controller.updateChatDraft(activeChat.id, it)
                        },
                        placeholder = {
                            Text(
                                if (settings.sendOnEnter) strings.t("Сообщение... (Enter — отправить, Shift+Enter — перенос)", "Message... (Enter to send, Shift+Enter newline)")
                                else strings.t("Сообщение... (Ctrl+Enter — отправить)", "Message... (Ctrl+Enter to send)")
                            )
                        },
                        minLines = 1,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyDown && (ev.key == Key.Enter || ev.key == Key.NumPadEnter)) {
                                val sendTriggered = if (settings.sendOnEnter) !ev.isShiftPressed else ev.isCtrlPressed
                                if (sendTriggered && inputText.isNotBlank() && !generation.isGenerating) {
                                    controller.sendMessage(activeChat.id, inputText)
                                    inputText = ""
                                    return@onPreviewKeyEvent true
                                }
                            }
                            false
                        }
                    )

                    if (generation.isGenerating && generation.activeChatId == activeChat.id) {
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            onClick = { controller.stopGeneration() },
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(Icons.Outlined.Stop, null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.stop)
                        }
                    } else {
                        Button(
                            enabled = inputText.isNotBlank(),
                            onClick = {
                                controller.sendMessage(activeChat.id, inputText)
                                inputText = ""
                            },
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(Icons.Outlined.Send, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.send)
                        }
                    }
                }
            }
        }

        // RIGHT PANE: Collapsible Inspector
        if (settings.inspectorOpen) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.width(300.dp).fillMaxHeight()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    TabRow(selectedTabIndex = inspectorTab) {
                        Tab(selected = inspectorTab == 0, onClick = { inspectorTab = 0 }, text = { Text(strings.t("Чат", "Chat")) })
                        Tab(selected = inspectorTab == 1, onClick = { inspectorTab = 1 }, text = { Text(strings.t("Память", "Memory")) })
                        Tab(selected = inspectorTab == 2, onClick = { inspectorTab = 2 }, text = { Text(strings.t("Лор", "Lore")) })
                    }
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (inspectorTab) {
                            0 -> ChatSettingsInspectorTab(activeChat, providers, personas, strings, controller)
                            1 -> MemoryInspectorTab(activeChat, summaries, relationship, strings, controller)
                            2 -> LoreInspectorTab(activeChar, lorebooks, lorebookLinks, strings, controller)
                        }
                    }
                }
            }
        }
    }

    editingMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            title = { Text(strings.t("Редактировать сообщение", "Edit Message")) },
            text = {
                OutlinedTextField(
                    value = editingText,
                    onValueChange = { editingText = it },
                    minLines = 4,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (msg.sender == "user") {
                        OutlinedButton(onClick = {
                            controller.editAndRegenerateUserMessage(msg, editingText)
                            editingMessage = null
                        }) { Text(strings.t("И перегенерировать", "Save & Regen")) }
                    }
                    Button(onClick = {
                        controller.editMessageContent(msg, editingText)
                        editingMessage = null
                    }) { Text(strings.save) }
                }
            },
            dismissButton = { TextButton(onClick = { editingMessage = null }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun MessageBubbleRow(
    message: MessageEntity,
    isUser: Boolean,
    senderName: String,
    avatarSource: String,
    variantsCount: Int,
    showAvatar: Boolean,
    showTimestamp: Boolean,
    fontSize: androidx.compose.ui.unit.TextUnit,
    lineHeight: androidx.compose.ui.unit.TextUnit,
    cornerRadius: androidx.compose.ui.unit.Dp,
    strings: DesktopStrings,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onRegenerate: () -> Unit,
    onBranch: () -> Unit,
    onDelete: () -> Unit,
    onPrevVariant: () -> Unit,
    onNextVariant: () -> Unit
) {
    val timeStr = remember(message.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp))
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isUser && showAvatar) {
            DesktopAvatar(avatarSource, senderName, size = 36.dp)
            Spacer(Modifier.width(10.dp))
        }
        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 780.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(senderName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (showTimestamp) {
                    Text(timeStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f))
                }
            }
            Spacer(Modifier.height(3.dp))
            Surface(
                shape = RoundedCornerShape(cornerRadius),
                color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant)
            ) {
                RoleplayMarkdownText(
                    text = message.content,
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    baseColor = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (!isUser && variantsCount > 1) {
                    IconButton(onClick = onPrevVariant, modifier = Modifier.size(26.dp), enabled = message.currentVariantIndex > 0) {
                        Icon(Icons.Outlined.ChevronLeft, null, modifier = Modifier.size(16.dp))
                    }
                    Text("${message.currentVariantIndex + 1}/$variantsCount", style = MaterialTheme.typography.labelSmall)
                    IconButton(onClick = onNextVariant, modifier = Modifier.size(26.dp), enabled = message.currentVariantIndex < variantsCount - 1) {
                        Icon(Icons.Outlined.ChevronRight, null, modifier = Modifier.size(16.dp))
                    }
                }
                IconButton(onClick = onCopy, modifier = Modifier.size(26.dp)) { Icon(Icons.Outlined.ContentCopy, strings.copy, modifier = Modifier.size(14.dp)) }
                IconButton(onClick = onEdit, modifier = Modifier.size(26.dp)) { Icon(Icons.Outlined.Edit, strings.edit, modifier = Modifier.size(14.dp)) }
                if (!isUser) {
                    IconButton(onClick = onRegenerate, modifier = Modifier.size(26.dp)) { Icon(Icons.Outlined.Refresh, strings.regenerate, modifier = Modifier.size(14.dp)) }
                }
                IconButton(onClick = onBranch, modifier = Modifier.size(26.dp)) { Icon(Icons.Outlined.AccountTree, strings.branch, modifier = Modifier.size(14.dp)) }
                IconButton(onClick = onDelete, modifier = Modifier.size(26.dp)) { Icon(Icons.Outlined.Delete, strings.delete, modifier = Modifier.size(14.dp)) }
            }
        }
        if (isUser && showAvatar) {
            Spacer(Modifier.width(10.dp))
            DesktopAvatar(avatarSource, senderName, size = 36.dp)
        }
    }
}

@Composable
private fun ChatSettingsInspectorTab(
    chat: ChatEntity,
    providers: List<com.example.data.local.entity.AiProviderProfileEntity>,
    personas: List<com.example.data.local.entity.UserPersonaEntity>,
    strings: DesktopStrings,
    controller: DesktopAppController
) {
    var notes by remember(chat.id, chat.notes) { mutableStateOf(chat.notes) }

    OutlinedTextField(
        value = chat.title,
        onValueChange = { controller.updateChat(chat.copy(title = it)) },
        label = { Text(strings.t("Название чата", "Chat Title")) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("NSFW (18+)", style = MaterialTheme.typography.bodyMedium)
        Switch(checked = chat.isNsfwEnabled, onCheckedChange = { controller.updateChat(chat.copy(isNsfwEnabled = it)) })
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(strings.t("Режим переписки", "Texting Mode"), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = chat.isTextingMode, onCheckedChange = { controller.updateChat(chat.copy(isTextingMode = it)) })
    }

    Text(strings.t("Длина ответа", "Response Length"), style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf("short", "medium", "long", "epic").forEach { len ->
            FilterChip(
                selected = chat.responseLength == len,
                onClick = { controller.updateChat(chat.copy(responseLength = len)) },
                label = { Text(len, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }

    Text(strings.t("Режим ролплея", "Roleplay Mode"), style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf("light", "medium", "hard").forEach { mode ->
            FilterChip(
                selected = chat.roleplayMode == mode,
                onClick = { controller.updateChat(chat.copy(roleplayMode = mode)) },
                label = { Text(mode, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }

    Text(strings.t("Провайдер чата", "Chat Provider"), style = MaterialTheme.typography.labelLarge)
    providers.forEach { p ->
        val selected = chat.providerProfileId == p.id
        FilterChip(
            selected = selected,
            onClick = { controller.updateChat(chat.copy(providerProfileId = if (selected) null else p.id)) },
            label = { Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (personas.isNotEmpty()) {
        Text(strings.t("Персона", "Persona"), style = MaterialTheme.typography.labelLarge)
        personas.forEach { p ->
            FilterChip(
                selected = chat.personaId == p.id,
                onClick = { controller.updateChat(chat.copy(personaId = p.id)) },
                label = { Text(p.name, maxLines = 1) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text(strings.t("Заметки к чату", "Chat Notes")) },
        minLines = 3,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedButton(
        onClick = { controller.updateChat(chat.copy(notes = notes)) },
        modifier = Modifier.fillMaxWidth()
    ) { Text(strings.t("Сохранить заметки", "Save Notes")) }
}

@Composable
private fun MemoryInspectorTab(
    chat: ChatEntity,
    summaries: List<com.example.data.local.entity.SummaryEntity>,
    relationship: com.example.data.local.entity.RelationshipTableEntity?,
    strings: DesktopStrings,
    controller: DesktopAppController
) {
    Button(
        onClick = { controller.triggerManualSummary(chat.id) },
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Outlined.Psychology, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(strings.t("Обновить память", "Update Memory"))
    }

    if (relationship != null) {
        SectionCard(title = strings.t("Отношения", "Relationship"), contentPadding = 12.dp) {
            Text("${relationship.status} (${relationship.trustScore}%)", style = MaterialTheme.typography.titleMedium)
            LinearProgressIndicator(
                progress = { ((relationship.trustScore + 100) / 200f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )
            Text("${strings.t("Настроение", "Mood")}: ${relationship.mood}", style = MaterialTheme.typography.bodyMedium)
            val events = remember(relationship.keyEvents) {
                try {
                    val a = JSONArray(relationship.keyEvents)
                    (0 until a.length()).mapNotNull { a.optString(it, "").takeIf(String::isNotBlank) }
                } catch (_: Exception) { emptyList() }
            }
            events.forEach { ev ->
                Text("• $ev", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (summaries.isEmpty()) {
        Text(strings.t("Саммари пока нет. Они создаются автоматически или кнопкой выше.", "No summaries yet. Generated automatically or via button above."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        summaries.forEach { s ->
            SectionCard(title = s.messageRange.ifBlank { "Summary" }, contentPadding = 12.dp) {
                Text(s.summaryText, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun LoreInspectorTab(
    character: CharacterEntity,
    lorebooks: List<com.example.data.local.entity.LorebookEntity>,
    links: List<com.example.data.local.entity.LorebookLinkEntity>,
    strings: DesktopStrings,
    controller: DesktopAppController
) {
    val linkedIds = remember(links, character.id) {
        links.filter { it.characterId == character.id }.map { it.lorebookId }.toSet()
    }
    if (lorebooks.isEmpty()) {
        Text(strings.t("Лорбуков нет. Создайте их во вкладке Лорбуки.", "No lorebooks yet. Create them in Lorebooks tab."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        lorebooks.forEach { lb ->
            val isLinked = lb.id in linkedIds
            Row(
                modifier = Modifier.fillMaxWidth().clickable {
                    if (!lb.isGlobal) controller.toggleLorebookCharacterLink(lb.id, character.id, isLinked)
                },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(
                    checked = lb.isGlobal || isLinked,
                    enabled = !lb.isGlobal,
                    onCheckedChange = { controller.toggleLorebookCharacterLink(lb.id, character.id, isLinked) }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(lb.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    Text(
                        if (lb.isGlobal) strings.t("Глобальный", "Global") else strings.t("Для персонажа", "Per character"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
