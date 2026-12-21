package com.example.desktop.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CharacterEntity
import com.example.data.repository.DesktopImageStorage
import com.example.desktop.DesktopAppController
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun CharacterEditorScreen(
    controller: DesktopAppController,
    strings: DesktopStrings,
    initial: CharacterEntity?,
    onBack: () -> Unit,
    onSavedAndChat: (Long) -> Unit
) {
    val scope = rememberCoroutineScope()
    val isNew = initial == null || initial.id == 0L

    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var displayName by remember(initial) { mutableStateOf(initial?.displayName.orEmpty()) }
    var author by remember(initial) { mutableStateOf(initial?.author.orEmpty().ifBlank { "UntitledAI" }) }
    var ageText by remember(initial) { mutableStateOf((initial?.age ?: 18).toString()) }
    var avatarUri by remember(initial) { mutableStateOf(initial?.avatarUri.orEmpty()) }
    var bannerUri by remember(initial) { mutableStateOf(initial?.bannerUri.orEmpty()) }
    var shortDesc by remember(initial) { mutableStateOf(initial?.shortDescription.orEmpty()) }
    var personality by remember(initial) { mutableStateOf(initial?.personality.orEmpty()) }
    var appearance by remember(initial) { mutableStateOf(initial?.appearance.orEmpty()) }
    var habits by remember(initial) { mutableStateOf(initial?.habits.orEmpty()) }
    var likes by remember(initial) { mutableStateOf(initial?.likes.orEmpty()) }
    var dislikes by remember(initial) { mutableStateOf(initial?.dislikes.orEmpty()) }
    var greeting by remember(initial) { mutableStateOf(initial?.greetingMessage.orEmpty()) }
    var voiceStyle by remember(initial) { mutableStateOf(initial?.voiceStyle.orEmpty().ifBlank { "natural" }) }
    var formality by remember(initial) { mutableStateOf(initial?.communicationFormality.orEmpty().ifBlank { "adaptive" }) }
    var startRel by remember(initial) { mutableStateOf(initial?.startingRelationship.orEmpty().ifBlank { "strangers" }) }
    var customRel by remember(initial) { mutableStateOf(initial?.customRelationship.orEmpty()) }
    var relTitle by remember(initial) { mutableStateOf(initial?.initialRelationshipTitle.orEmpty()) }
    var useCustomPrompt by remember(initial) { mutableStateOf(initial?.useCustomSystemPrompt ?: false) }
    var customSystemPrompt by remember(initial) { mutableStateOf(initial?.customSystemPrompt.orEmpty()) }

    var tagsText by remember(initial) {
        mutableStateOf(
            try {
                val arr = JSONArray(initial?.tags ?: "[]")
                (0 until arr.length()).mapNotNull { arr.optString(it, "").takeIf(String::isNotBlank) }.joinToString(", ")
            } catch (_: Exception) { "" }
        )
    }

    var knowledgeCards by remember(initial) {
        mutableStateOf<List<Pair<String, String>>>(
            try {
                val arr = JSONArray(initial?.knowledgeCards ?: "[]")
                (0 until arr.length()).mapNotNull {
                    val o = arr.optJSONObject(it) ?: return@mapNotNull null
                    o.optString("title", "") to o.optString("content", "")
                }
            } catch (_: Exception) { emptyList() }
        )
    }

    // AI Creator Assistant state
    var assistantPrompt by remember { mutableStateOf("") }
    var assistantBusy by remember { mutableStateOf(false) }
    var assistantStatus by remember { mutableStateOf("") }

    fun buildEntity(): CharacterEntity {
        val tagsArr = JSONArray()
        tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { tagsArr.put(it) }
        val cardsArr = JSONArray()
        knowledgeCards.filter { it.first.isNotBlank() || it.second.isNotBlank() }.forEach { (t, c) ->
            cardsArr.put(JSONObject().apply { put("title", t.trim()); put("content", c.trim()) })
        }
        val parsedAge = ageText.toIntOrNull()?.coerceIn(1, 9999) ?: 18
        return (initial ?: CharacterEntity(name = "", avatarUri = "")).copy(
            name = name.trim().ifBlank { "Unnamed" },
            displayName = displayName.trim(),
            author = author.trim().ifBlank { "UntitledAI" },
            age = parsedAge,
            isAdult = parsedAge >= 18,
            avatarUri = avatarUri.trim().ifBlank { "drawable://untitled_logo_default" },
            bannerUri = bannerUri.trim(),
            shortDescription = shortDesc.trim(),
            personality = personality.trim(),
            appearance = appearance.trim(),
            habits = habits.trim(),
            likes = likes.trim(),
            dislikes = dislikes.trim(),
            greetingMessage = greeting.trim(),
            voiceStyle = voiceStyle,
            communicationFormality = formality,
            startingRelationship = startRel,
            customRelationship = customRel.trim(),
            initialRelationshipTitle = relTitle.trim(),
            tags = tagsArr.toString(),
            knowledgeCards = cardsArr.toString(),
            useCustomSystemPrompt = useCustomPrompt,
            customSystemPrompt = customSystemPrompt
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sticky header
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, null) }
                Text(
                    if (isNew) strings.newCharacter else strings.t("Редактор: ${initial?.uiName}", "Edit: ${initial?.uiName}"),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        controller.saveCharacter(buildEntity()) {
                            controller.showToast(strings.t("Персонаж сохранён", "Character saved"))
                            onBack()
                        }
                    }
                ) {
                    Icon(Icons.Outlined.Save, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.save)
                }
                Button(
                    onClick = {
                        controller.saveCharacter(buildEntity()) { id ->
                            scope.launch {
                                val chatId = controller.openCharacterChat(id)
                                onSavedAndChat(chatId)
                            }
                        }
                    }
                ) {
                    Icon(Icons.Outlined.Chat, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.t("Сохранить и чат", "Save & Chat"))
                }
            }
        }
        HorizontalDivider()

        Row(modifier = Modifier.fillMaxSize().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            // Left: Main Editor Form
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionCard(title = strings.t("Основное", "Identity")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        DesktopAvatar(avatarUri, name.ifBlank { "?" }, size = 76.dp, shape = RoundedCornerShape(16.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    val f = DesktopFileDialogs.pickOpenFile(
                                        strings.t("Выберите аватар", "Select Avatar"),
                                        listOf("png", "jpg", "jpeg", "webp"),
                                        "Images"
                                    )
                                    if (f != null) {
                                        avatarUri = DesktopImageStorage.importLocalFile(f.absolutePath, "avatars") ?: f.absolutePath
                                    }
                                }) {
                                    Icon(Icons.Outlined.Image, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.t("Выбрать аватар", "Pick Avatar"))
                                }
                                OutlinedButton(onClick = {
                                    val f = DesktopFileDialogs.pickOpenFile(
                                        strings.t("Выберите баннер", "Select Banner"),
                                        listOf("png", "jpg", "jpeg", "webp"),
                                        "Images"
                                    )
                                    if (f != null) {
                                        bannerUri = DesktopImageStorage.importLocalFile(f.absolutePath, "banners") ?: f.absolutePath
                                    }
                                }) {
                                    Text(strings.t("Баннер", "Banner"))
                                }
                            }
                            OutlinedTextField(
                                value = avatarUri,
                                onValueChange = { avatarUri = it },
                                label = { Text(strings.t("URL или путь аватара", "Avatar URL or Path")) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.t("Имя *", "Name *")) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text(strings.t("Отображаемое имя", "Display Name")) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = ageText, onValueChange = { ageText = it }, label = { Text(strings.t("Возраст", "Age")) }, singleLine = true, modifier = Modifier.width(100.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text(strings.t("Автор", "Author")) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = tagsText, onValueChange = { tagsText = it }, label = { Text(strings.t("Теги (через запятую)", "Tags (comma separated)")) }, singleLine = true, modifier = Modifier.weight(2f))
                    }
                    OutlinedTextField(
                        value = shortDesc,
                        onValueChange = { shortDesc = it },
                        label = { Text(strings.t("Краткое описание", "Short Description")) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                SectionCard(title = strings.t("Характер и внешность", "Personality & Appearance")) {
                    OutlinedTextField(
                        value = personality,
                        onValueChange = { personality = it },
                        label = { Text(strings.t("Характер / Биография / Сценарий", "Personality / Lore / Scenario")) },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = appearance,
                        onValueChange = { appearance = it },
                        label = { Text(strings.t("Внешность", "Appearance")) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = habits, onValueChange = { habits = it }, label = { Text(strings.t("Привычки", "Habits")) }, minLines = 2, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = likes, onValueChange = { likes = it }, label = { Text(strings.t("Нравится", "Likes")) }, minLines = 2, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = dislikes, onValueChange = { dislikes = it }, label = { Text(strings.t("Не нравится", "Dislikes")) }, minLines = 2, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(
                        value = greeting,
                        onValueChange = { greeting = it },
                        label = { Text(strings.t("Приветственное сообщение ({{user}}, {{char}})", "Greeting Message ({{user}}, {{char}})")) },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                SectionCard(title = strings.t("Стиль и отношения", "Style & Relationship")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = voiceStyle, onValueChange = { voiceStyle = it }, label = { Text(strings.t("Стиль речи", "Voice Style")) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = formality, onValueChange = { formality = it }, label = { Text(strings.t("Формальность", "Formality")) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = startRel, onValueChange = { startRel = it }, label = { Text(strings.t("Стартовые отношения", "Starting Relationship")) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = relTitle, onValueChange = { relTitle = it }, label = { Text(strings.t("Заголовок отношений", "Relationship Title")) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = customRel, onValueChange = { customRel = it }, label = { Text(strings.t("Описание отношений", "Custom Relationship")) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }

                // DB v25 feature: Per-character Custom System Prompt
                SectionCard(title = strings.t("Кастомный системный промпт (DB v25)", "Custom System Prompt (DB v25)")) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            strings.t("Использовать собственный системный промпт для этого персонажа", "Override global system prompt for this character"),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Switch(checked = useCustomPrompt, onCheckedChange = { useCustomPrompt = it })
                    }
                    if (useCustomPrompt) {
                        OutlinedTextField(
                            value = customSystemPrompt,
                            onValueChange = { customSystemPrompt = it },
                            label = { Text(strings.t("Системный промпт ({{user}}, {{char}})", "System Prompt ({{user}}, {{char}})")) },
                            minLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Knowledge Cards
                SectionCard(title = strings.t("Карточки знаний", "Knowledge Cards")) {
                    knowledgeCards.forEachIndexed { idx, (kTitle, kContent) ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                            OutlinedTextField(
                                value = kTitle,
                                onValueChange = { v -> knowledgeCards = knowledgeCards.toMutableList().apply { set(idx, v to kContent) } },
                                label = { Text(strings.t("Заголовок", "Title")) },
                                singleLine = true,
                                modifier = Modifier.weight(0.35f)
                            )
                            OutlinedTextField(
                                value = kContent,
                                onValueChange = { v -> knowledgeCards = knowledgeCards.toMutableList().apply { set(idx, kTitle to v) } },
                                label = { Text(strings.t("Содержание", "Content")) },
                                minLines = 2,
                                modifier = Modifier.weight(0.65f)
                            )
                            IconButton(onClick = { knowledgeCards = knowledgeCards.toMutableList().apply { removeAt(idx) } }) {
                                Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    OutlinedButton(onClick = { knowledgeCards = knowledgeCards + ("" to "") }) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.t("Добавить карточку", "Add Card"))
                    }
                }
            }

            // Right: AI Creator Assistant Panel
            Column(modifier = Modifier.width(340.dp)) {
                SectionCard(title = strings.t("AI-Ассистент создания", "AI Creator Assistant")) {
                    Text(
                        strings.t(
                            "Опиши идею персонажа — ассистент заполнит имя, характер, внешность, приветствие и теги с помощью активного провайдера.",
                            "Describe your character concept — the assistant will fill name, personality, appearance, greeting, and tags using your active provider."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = assistantPrompt,
                        onValueChange = { assistantPrompt = it },
                        placeholder = {
                            Text(strings.t("Например: мрачный алхимик-кот из киберпанк-Токио...", "e.g. A moody cyber-alchemist in neon Tokyo..."))
                        },
                        minLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = !assistantBusy && assistantPrompt.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            assistantBusy = true
                            assistantStatus = strings.t("Генерирую карточку...", "Generating draft...")
                            scope.launch {
                                val res = controller.generateCharacterDraft(assistantPrompt, buildEntity())
                                res.onSuccess { d ->
                                    d.name?.takeIf { it.isNotBlank() }?.let { name = it }
                                    d.age?.let { ageText = it.toString() }
                                    d.shortDescription?.takeIf { it.isNotBlank() }?.let { shortDesc = it }
                                    d.personality?.takeIf { it.isNotBlank() }?.let { personality = it }
                                    d.appearance?.takeIf { it.isNotBlank() }?.let { appearance = it }
                                    d.habits?.takeIf { it.isNotBlank() }?.let { habits = it }
                                    d.likes?.takeIf { it.isNotBlank() }?.let { likes = it }
                                    d.dislikes?.takeIf { it.isNotBlank() }?.let { dislikes = it }
                                    d.greetingMessage?.takeIf { it.isNotBlank() }?.let { greeting = it }
                                    d.voiceStyle?.takeIf { it.isNotBlank() }?.let { voiceStyle = it }
                                    d.communicationFormality?.takeIf { it.isNotBlank() }?.let { formality = it }
                                    d.startingRelationship?.takeIf { it.isNotBlank() }?.let { startRel = it }
                                    d.initialRelationshipTitle?.takeIf { it.isNotBlank() }?.let { relTitle = it }
                                    d.customRelationship?.takeIf { it.isNotBlank() }?.let { customRel = it }
                                    d.tags?.takeIf { it.isNotEmpty() }?.let { tagsText = it.joinToString(", ") }
                                    d.knowledgeCards?.takeIf { it.isNotEmpty() }?.let { knowledgeCards = it }
                                    assistantStatus = d.assistantMessage
                                }.onFailure { err ->
                                    assistantStatus = "Error: ${err.message}"
                                }
                                assistantBusy = false
                            }
                        }
                    ) {
                        if (assistantBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(strings.t("Сгенерировать поля", "Generate Fields"))
                    }
                    if (assistantStatus.isNotBlank()) {
                        Text(
                            assistantStatus,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (assistantStatus.startsWith("Error:")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
