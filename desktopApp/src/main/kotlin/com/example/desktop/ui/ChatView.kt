package com.example.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ai.engine.RoleplayMarkdownParser
import com.example.ai.engine.RoleplayPresets
import com.example.data.local.entity.CharacterEntity
import com.example.data.local.entity.ChatEntity
import com.example.data.local.entity.MessageEntity
import com.example.desktop.vm.DesktopAppState
import org.json.JSONArray

@Composable
fun ChatWorkspacePane(
    state: DesktopAppState,
    isEn: Boolean,
    showInspector: Boolean,
    onEditCharacter: (CharacterEntity) -> Unit
) {
    val chat by state.activeChat.collectAsState()
    val character by state.activeCharacter.collectAsState()
    val messages by state.activeMessages.collectAsState()
    val isGenerating by state.isGenerating.collectAsState()
    val streamingText by state.streamingText.collectAsState()
    val settings by state.settings.collectAsState()
    val providers by state.providers.collectAsState()
    val personas by state.personas.collectAsState()
    val summaries by state.activeSummaries.collectAsState()
    val relationships by state.activeRelationships.collectAsState()

    val currentChat = chat
    val currentChar = character

    if (currentChat == null || currentChar == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.Forum,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (isEn) "Select or create a character to start chatting" else "Выберите или создайте персонажа, чтобы начать диалог",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    var inputText by remember(currentChat.id) { mutableStateOf(currentChat.draftText) }
    var editingMessage by remember { mutableStateOf<MessageEntity?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingText.length) {
        val targetIdx = messages.size + if (isGenerating) 1 else 0
        if (targetIdx > 0) {
            runCatching { listState.animateScrollToItem(targetIdx - 1) }
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // Center Chat Column
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Top Chat Header
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            currentChar.name.take(1).uppercase(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentChar.getDisplayName(isEn),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val activeProvider = providers.find { it.id == currentChat.providerProfileId }
                            ?: providers.find { it.isDefaultText }
                            ?: providers.firstOrNull()
                        Text(
                            text = buildString {
                                append(currentChat.title)
                                if (activeProvider != null) append("  •  ${activeProvider.name} (${activeProvider.model})")
                                else append(if (isEn) "  •  No API provider configured" else "  •  Провайдер не настроен")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onEditCharacter(currentChar) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Character")
                    }
                    IconButton(onClick = { state.triggerManualMemoryUpdate() }) {
                        Icon(Icons.Default.Psychology, contentDescription = "Update Memory")
                    }
                    IconButton(onClick = { state.updateSettings { it.copy(showInspectorPanel = !it.showInspectorPanel) } }) {
                        Icon(
                            if (showInspector) Icons.Default.ViewSidebar else Icons.Default.Info,
                            contentDescription = "Toggle Inspector"
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Messages Feed
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    MessageBubbleCard(
                        message = msg,
                        charName = currentChar.getDisplayName(isEn),
                        fontSizeSp = settings.fontSizeSp,
                        bubbleStyle = settings.bubbleStyle,
                        isEn = isEn,
                        isLastCharacterMsg = msg.id == messages.lastOrNull { it.sender == "character" }?.id,
                        onEdit = { editingMessage = msg },
                        onDelete = { state.deleteMessage(msg) },
                        onRegenerate = { state.regenerateLastReply() },
                        onSwitchVariant = { delta -> state.switchVariant(msg, delta) },
                        onReact = { reaction -> state.setReaction(msg, reaction) }
                    )
                }

                if (isGenerating) {
                    item(key = "streaming_bubble") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth(0.88f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${currentChar.getDisplayName(isEn)} ${if (isEn) "is typing..." else "печатает..."}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (streamingText.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    val parsed = remember(streamingText, settings.fontSizeSp) {
                                        RoleplayMarkdownParser.parseToAnnotatedString(
                                            rawText = streamingText,
                                            accentColor = Color(settings.accentColorLong),
                                            textColor = Color(0xFFE6E1E5),
                                            baseFontSizeSp = settings.fontSizeSp
                                        )
                                    }
                                    SelectionContainer {
                                        Text(text = parsed, lineHeight = (settings.fontSizeSp + 7).sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Composer Bar
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                if (isEn) "Write a message... (Enter to send, Shift+Enter newline)"
                                else "Напишите сообщение... (Enter — отправить, Shift+Enter — новая строка)",
                                fontSize = 13.sp
                            )
                        },
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .onPreviewKeyEvent { ev ->
                                if (ev.type == KeyEventType.KeyDown &&
                                    ev.key == Key.Enter &&
                                    !ev.isShiftPressed &&
                                    !isGenerating
                                ) {
                                    if (inputText.isNotBlank()) {
                                        val toSend = inputText
                                        inputText = ""
                                        state.sendMessage(toSend)
                                    }
                                    true
                                } else {
                                    false
                                }
                            }
                    )
                    Spacer(Modifier.width(10.dp))
                    if (isGenerating) {
                        FilledTonalIconButton(
                            onClick = { state.stopGeneration() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "Stop")
                        }
                    } else {
                        FilledIconButton(
                            enabled = inputText.isNotBlank(),
                            onClick = {
                                val toSend = inputText
                                inputText = ""
                                state.sendMessage(toSend)
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                        }
                    }
                }
            }
        }

        // Right Collapsible Inspector Panel
        if (showInspector) {
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ChatInspectorPanel(
                chat = currentChat,
                providers = providers,
                personas = personas,
                summaries = summaries,
                relationships = relationships,
                isEn = isEn,
                onUpdateChat = { state.updateChat(it) },
                onRefreshMemory = { state.triggerManualMemoryUpdate() }
            )
        }
    }

    editingMessage?.let { msg ->
        var text by remember(msg.id) { mutableStateOf(msg.content) }
        Dialog(onDismissRequest = { editingMessage = null }) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(520.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        if (isEn) "Edit Message" else "Редактировать сообщение",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        minLines = 5,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { editingMessage = null }) {
                            Text(if (isEn) "Cancel" else "Отмена")
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = {
                            state.editMessage(msg, text)
                            editingMessage = null
                        }) {
                            Text(if (isEn) "Save" else "Сохранить")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubbleCard(
    message: MessageEntity,
    charName: String,
    fontSizeSp: Int,
    bubbleStyle: String,
    isEn: Boolean,
    isLastCharacterMsg: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRegenerate: () -> Unit,
    onSwitchVariant: (Int) -> Unit,
    onReact: (String) -> Unit
) {
    val isUser = message.sender == "user"
    val clipboard = LocalClipboardManager.current
    val textColor = MaterialTheme.colorScheme.onSurface
    val accentColor = MaterialTheme.colorScheme.primary
    val isDark = MaterialTheme.colorScheme.background.red < 0.5f

    val parsed = remember(message.content, fontSizeSp, accentColor, textColor) {
        RoleplayMarkdownParser.parseToAnnotatedString(
            rawText = message.content,
            accentColor = accentColor,
            textColor = textColor,
            baseFontSizeSp = fontSizeSp
        )
    }

    val variantsCount = remember(message.variantsJson) {
        try {
            val raw = message.variantsJson ?: return@remember 1
            JSONArray(raw).length().coerceAtLeast(1)
        } catch (_: Exception) {
            1
        }
    }

    val containerColor = when {
        isUser -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        bubbleStyle == "novel" -> MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = containerColor,
            tonalElevation = if (isUser) 2.dp else 0.dp,
            modifier = Modifier.widthIn(max = if (bubbleStyle == "novel" && !isUser) 920.dp else 720.dp)
                .fillMaxWidth(if (bubbleStyle == "novel" && !isUser) 0.96f else 0.82f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isUser) (if (isEn) "You" else "Вы") else charName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.weight(1f))
                    if (!isUser && variantsCount > 1) {
                        IconButton(
                            onClick = { onSwitchVariant(-1) },
                            enabled = message.currentVariantIndex > 0,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(Icons.Default.ChevronLeft, null, Modifier.size(16.dp))
                        }
                        Text(
                            "${message.currentVariantIndex + 1}/$variantsCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = { onSwitchVariant(1) },
                            enabled = message.currentVariantIndex < variantsCount - 1,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(Icons.Default.ChevronRight, null, Modifier.size(16.dp))
                        }
                    }
                    IconButton(onClick = { clipboard.setText(AnnotatedString(message.content)) }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.ContentCopy, "Copy", Modifier.size(14.dp))
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Edit, "Edit", Modifier.size(14.dp))
                    }
                    if (!isUser && isLastCharacterMsg) {
                        IconButton(onClick = onRegenerate, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Refresh, "Regenerate", Modifier.size(14.dp))
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.DeleteOutline, "Delete", Modifier.size(14.dp))
                    }
                }

                Spacer(Modifier.height(6.dp))
                SelectionContainer {
                    Text(
                        text = parsed,
                        lineHeight = (fontSizeSp + 8).sp
                    )
                }

                if (!isUser) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("👍", "❤️", "😂", "🔥", "👎").forEach { emoji ->
                            val selected = message.reaction == emoji
                            Surface(
                                onClick = { onReact(emoji) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                else Color.Transparent
                            ) {
                                Text(emoji, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatInspectorPanel(
    chat: ChatEntity,
    providers: List<com.example.data.local.entity.AiProviderProfileEntity>,
    personas: List<com.example.data.local.entity.UserPersonaEntity>,
    summaries: List<com.example.data.local.entity.SummaryEntity>,
    relationships: List<com.example.data.local.entity.RelationshipTableEntity>,
    isEn: Boolean,
    onUpdateChat: (ChatEntity) -> Unit,
    onRefreshMemory: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(290.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            if (isEn) "Session Settings" else "Параметры сессии",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        // Provider Picker
        var providerMenu by remember { mutableStateOf(false) }
        val activeProvider = providers.find { it.id == chat.providerProfileId }
            ?: providers.find { it.isDefaultText }
        Box {
            OutlinedButton(onClick = { providerMenu = true }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    activeProvider?.name ?: (if (isEn) "Select provider..." else "Выберите провайдер..."),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.ArrowDropDown, null)
            }
            DropdownMenu(expanded = providerMenu, onDismissRequest = { providerMenu = false }) {
                providers.forEach { p ->
                    DropdownMenuItem(
                        text = { Text("${p.name} (${p.model})", maxLines = 1) },
                        onClick = {
                            providerMenu = false
                            onUpdateChat(chat.copy(providerProfileId = p.id))
                        }
                    )
                }
            }
        }

        // Persona Picker
        var personaMenu by remember { mutableStateOf(false) }
        val activePersona = personas.find { it.id == chat.personaId }
            ?: personas.find { it.isSelected }
        Box {
            OutlinedButton(onClick = { personaMenu = true }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    activePersona?.name ?: (if (isEn) "Default User" else "Персона по умолчанию"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.ArrowDropDown, null)
            }
            DropdownMenu(expanded = personaMenu, onDismissRequest = { personaMenu = false }) {
                personas.forEach { p ->
                    DropdownMenuItem(
                        text = { Text(p.name) },
                        onClick = {
                            personaMenu = false
                            onUpdateChat(chat.copy(personaId = p.id))
                        }
                    )
                }
            }
        }

        // Roleplay Mode Chips
        Text(if (isEn) "Roleplay Mode" else "Стиль ролплея", style = MaterialTheme.typography.labelMedium)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            RoleplayPresets.ROLEPLAY_MODES.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { mode ->
                        FilterChip(
                            selected = chat.roleplayMode == mode.id,
                            onClick = { onUpdateChat(chat.copy(roleplayMode = mode.id)) },
                            label = { Text(mode.displayTitle(if (isEn) "en" else "ru"), fontSize = 11.sp, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Response Length
        Text(if (isEn) "Response Length" else "Длина ответа", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            RoleplayPresets.RESPONSE_LENGTHS.forEach { len ->
                FilterChip(
                    selected = chat.responseLength == len.id,
                    onClick = { onUpdateChat(chat.copy(responseLength = len.id)) },
                    label = { Text(len.title.take(5), fontSize = 10.sp, maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Toggles
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(if (isEn) "Texting mode" else "Режим переписки", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Switch(checked = chat.isTextingMode, onCheckedChange = { onUpdateChat(chat.copy(isTextingMode = it)) })
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("NSFW (18+)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Switch(checked = chat.isNsfwEnabled, onCheckedChange = { onUpdateChat(chat.copy(isNsfwEnabled = it)) })
        }

        HorizontalDivider()

        // Relationship Status
        val latestRel = relationships.firstOrNull()
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(if (isEn) "Memory & Bond" else "Память и отношения", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = onRefreshMemory, modifier = Modifier.size(26.dp)) {
                Icon(Icons.Default.Refresh, null, Modifier.size(16.dp))
            }
        }
        if (latestRel != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${latestRel.status} (${latestRel.trustScore}%)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    LinearProgressIndicator(
                        progress = { ((latestRel.trustScore + 100) / 200f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                    )
                    Text("${if (isEn) "Mood" else "Настроение"}: ${latestRel.mood}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Latest Summary
        val latestSummary = summaries.firstOrNull()
        if (latestSummary != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(if (isEn) "Latest Chronicle" else "Последняя хроника", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text(latestSummary.summaryText, style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            Text(
                if (isEn) "No chronicles generated yet." else "Хроники ещё не сформированы.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
