package com.example.desktop.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.StoryEntity
import com.example.data.local.entity.UserPersonaEntity
import com.example.data.repository.DesktopImageStorage
import com.example.desktop.DesktopAppController

@Composable
fun PersonasScreen(
    controller: DesktopAppController,
    strings: DesktopStrings
) {
    val personas by controller.personas.collectAsState()
    var selectedId by remember(personas.size) { mutableStateOf(personas.firstOrNull { it.isSelected }?.id ?: personas.firstOrNull()?.id) }
    val selected = personas.find { it.id == selectedId }

    Row(modifier = Modifier.fillMaxSize().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(modifier = Modifier.width(290.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(strings.navPersonas, style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = {
                    controller.savePersona(UserPersonaEntity(name = strings.t("Новая персона", "New Persona")))
                }) { Icon(Icons.Outlined.Add, "Add") }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(personas, key = { it.id }) { p ->
                    val isSel = p.id == selectedId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().clickable { selectedId = p.id }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DesktopAvatar(p.avatarUri, p.name, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (p.isSelected) StatusPill(strings.t("АКТИВНА", "ACTIVE"))
                            }
                        }
                    }
                }
            }
        }

        if (selected == null) {
            Box(Modifier.weight(1f)) { EmptyPlaceholder(strings.t("Выберите персону", "Select a persona")) }
        } else {
            var name by remember(selected.id) { mutableStateOf(selected.name) }
            var avatar by remember(selected.id) { mutableStateOf(selected.avatarUri) }
            var age by remember(selected.id) { mutableStateOf(selected.age.toString()) }
            var gender by remember(selected.id) { mutableStateOf(selected.gender) }
            var shortDesc by remember(selected.id) { mutableStateOf(selected.shortDescription) }
            var personality by remember(selected.id) { mutableStateOf(selected.personality) }
            var appearance by remember(selected.id) { mutableStateOf(selected.appearance) }
            var likes by remember(selected.id) { mutableStateOf(selected.likes) }
            var dislikes by remember(selected.id) { mutableStateOf(selected.dislikes) }

            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionCard(title = strings.t("Редактор персоны", "Persona Editor")) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DesktopAvatar(avatar, name.ifBlank { "?" }, size = 64.dp)
                        OutlinedButton(onClick = {
                            val f = DesktopFileDialogs.pickOpenFile("Pick avatar", listOf("png", "jpg", "jpeg", "webp"), "Images")
                            if (f != null) avatar = DesktopImageStorage.importLocalFile(f.absolutePath, "personas") ?: f.absolutePath
                        }) { Text(strings.t("Выбрать аватар", "Pick Avatar")) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.t("Имя", "Name")) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = age, onValueChange = { age = it }, label = { Text(strings.t("Возраст", "Age")) }, singleLine = true, modifier = Modifier.width(100.dp))
                        OutlinedTextField(value = gender, onValueChange = { gender = it }, label = { Text(strings.t("Пол", "Gender")) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = shortDesc, onValueChange = { shortDesc = it }, label = { Text(strings.t("Краткое описание", "Short Description")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = personality, onValueChange = { personality = it }, label = { Text(strings.t("Характер", "Personality")) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = appearance, onValueChange = { appearance = it }, label = { Text(strings.t("Внешность", "Appearance")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = likes, onValueChange = { likes = it }, label = { Text(strings.t("Нравится", "Likes")) }, minLines = 2, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = dislikes, onValueChange = { dislikes = it }, label = { Text(strings.t("Не нравится", "Dislikes")) }, minLines = 2, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            controller.savePersona(
                                selected.copy(
                                    name = name.trim().ifBlank { "Player" },
                                    avatarUri = avatar.trim(),
                                    age = age.toIntOrNull()?.coerceIn(1, 9999) ?: 20,
                                    gender = gender.trim(),
                                    shortDescription = shortDesc.trim(),
                                    personality = personality.trim(),
                                    appearance = appearance.trim(),
                                    likes = likes.trim(),
                                    dislikes = dislikes.trim()
                                )
                            )
                            controller.showToast(strings.t("Персона сохранена", "Persona saved"))
                        }) { Text(strings.save) }
                        FilledTonalButton(onClick = {
                            controller.selectPersona(selected.id)
                            controller.showToast(strings.t("Персона активирована", "Persona activated"))
                        }) { Text(strings.t("Сделать активной", "Set Active")) }
                        Spacer(Modifier.weight(1f))
                        TextButton(
                            enabled = personas.size > 1,
                            onClick = {
                                controller.deletePersona(selected)
                                selectedId = personas.firstOrNull { it.id != selected.id }?.id
                            }
                        ) { Text(strings.delete, color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}

@Composable
fun StoriesScreen(
    controller: DesktopAppController,
    strings: DesktopStrings
) {
    val stories by controller.stories.collectAsState()
    var selectedId by remember(stories.size) { mutableStateOf(stories.firstOrNull()?.id) }
    val selected = stories.find { it.id == selectedId }

    Row(modifier = Modifier.fillMaxSize().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(modifier = Modifier.width(290.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(strings.navStories, style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = {
                    controller.saveStory(StoryEntity(title = strings.t("Новая история", "New Story")))
                }) { Icon(Icons.Outlined.Add, "Add") }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(stories, key = { it.id }) { st ->
                    val isSel = st.id == selectedId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().clickable { selectedId = st.id }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(st.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(st.shortDescription.ifBlank { "—" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
            }
        }

        if (selected == null) {
            Box(Modifier.weight(1f)) {
                EmptyPlaceholder(
                    title = strings.t("Историй пока нет", "No stories yet"),
                    subtitle = strings.t("Создайте сценарий или мир для нескольких персонажей.", "Create a scenario or world setting."),
                    actionLabel = strings.t("Создать историю", "Create Story"),
                    onAction = { controller.saveStory(StoryEntity(title = strings.t("Новая история", "New Story"))) }
                )
            }
        } else {
            var title by remember(selected.id) { mutableStateOf(selected.title) }
            var desc by remember(selected.id) { mutableStateOf(selected.shortDescription) }
            var lore by remember(selected.id) { mutableStateOf(selected.lore) }
            var rules by remember(selected.id) { mutableStateOf(selected.worldRules) }
            var sysPrompt by remember(selected.id) { mutableStateOf(selected.customSystemPrompt) }

            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionCard(title = strings.t("Редактор истории", "Story Editor")) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(strings.t("Название", "Title")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(strings.t("Описание", "Description")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = lore, onValueChange = { lore = it }, label = { Text(strings.t("Лор мира", "World Lore")) }, minLines = 4, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rules, onValueChange = { rules = it }, label = { Text(strings.t("Правила мира", "World Rules")) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sysPrompt, onValueChange = { sysPrompt = it }, label = { Text("Custom System Prompt") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            controller.saveStory(
                                selected.copy(
                                    title = title.trim().ifBlank { "Story" },
                                    shortDescription = desc.trim(),
                                    lore = lore.trim(),
                                    worldRules = rules.trim(),
                                    customSystemPrompt = sysPrompt.trim()
                                )
                            )
                            controller.showToast(strings.t("История сохранена", "Story saved"))
                        }) { Text(strings.save) }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = {
                            controller.deleteStory(selected)
                            selectedId = stories.firstOrNull { it.id != selected.id }?.id
                        }) { Text(strings.delete, color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}
