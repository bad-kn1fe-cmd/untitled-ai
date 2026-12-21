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
import com.example.data.local.entity.LorebookEntity
import com.example.data.local.entity.LorebookEntryEntity
import com.example.desktop.DesktopAppController

@Composable
fun LorebooksScreen(
    controller: DesktopAppController,
    strings: DesktopStrings
) {
    val lorebooks by controller.lorebooks.collectAsState()
    val allEntries by controller.lorebookEntries.collectAsState()
    val characters by controller.characters.collectAsState()
    val links by controller.lorebookLinks.collectAsState()

    var selectedId by remember(lorebooks.size) { mutableStateOf(lorebooks.firstOrNull()?.id) }
    val selected = lorebooks.find { it.id == selectedId }
    val entries = remember(allEntries, selectedId) {
        allEntries.filter { it.lorebookId == selectedId }
    }
    var editingEntry by remember { mutableStateOf<LorebookEntryEntity?>(null) }

    Row(modifier = Modifier.fillMaxSize().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        // Left: Lorebook list
        Column(modifier = Modifier.width(290.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(strings.navLorebooks, style = MaterialTheme.typography.headlineMedium)
                Row {
                    IconButton(onClick = {
                        val file = DesktopFileDialogs.pickOpenFile(
                            strings.t("Импорт лорбука", "Import Lorebook"),
                            listOf("json", "png", "lorebook"),
                            "Lorebook / Character Card"
                        )
                        if (file != null) controller.importLorebookFile(file)
                    }) { Icon(Icons.Outlined.FileOpen, "Import") }
                    IconButton(onClick = {
                        controller.saveLorebook(LorebookEntity(name = "New Lorebook")) { id -> selectedId = id }
                    }) { Icon(Icons.Outlined.Add, "New") }
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(lorebooks, key = { it.id }) { lb ->
                    val count = allEntries.count { it.lorebookId == lb.id }
                    val isSel = lb.id == selectedId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().clickable { selectedId = lb.id }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(lb.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (lb.isGlobal) StatusPill("GLOBAL")
                            }
                            Text("$count entries · depth ${lb.scanDepth}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Right: Selected lorebook editor
        if (selected == null) {
            Box(Modifier.weight(1f)) {
                EmptyPlaceholder(
                    title = strings.t("Нет выбранного лорбука", "No lorebook selected"),
                    subtitle = strings.t("Создайте новый или импортируйте SillyTavern / Chub JSON.", "Create a new one or import a SillyTavern / Chub JSON."),
                    actionLabel = strings.t("Создать лорбук", "Create Lorebook"),
                    onAction = { controller.saveLorebook(LorebookEntity(name = "World Lore")) { id -> selectedId = id } }
                )
            }
        } else {
            var name by remember(selected.id) { mutableStateOf(selected.name) }
            var desc by remember(selected.id) { mutableStateOf(selected.description) }
            var isGlobal by remember(selected.id) { mutableStateOf(selected.isGlobal) }
            var isEnabled by remember(selected.id) { mutableStateOf(selected.isEnabled) }
            var scanDepthText by remember(selected.id) { mutableStateOf(selected.scanDepth.toString()) }
            var tokenBudgetText by remember(selected.id) { mutableStateOf(selected.tokenBudget.toString()) }

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionCard(title = strings.t("Настройки лорбука", "Lorebook Settings")) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.t("Название", "Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(strings.t("Описание", "Description")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = scanDepthText, onValueChange = { scanDepthText = it }, label = { Text("Scan Depth") }, singleLine = true, modifier = Modifier.width(120.dp))
                        OutlinedTextField(value = tokenBudgetText, onValueChange = { tokenBudgetText = it }, label = { Text("Token Budget") }, singleLine = true, modifier = Modifier.width(140.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isEnabled, onCheckedChange = { isEnabled = it })
                            Text(strings.t("Включён", "Enabled"))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isGlobal, onCheckedChange = { isGlobal = it })
                            Text(strings.t("Глобальный", "Global"))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            controller.saveLorebook(
                                selected.copy(
                                    name = name.trim().ifBlank { "Lorebook" },
                                    description = desc.trim(),
                                    isGlobal = isGlobal,
                                    isEnabled = isEnabled,
                                    scanDepth = scanDepthText.toIntOrNull()?.coerceIn(1, 50) ?: 6,
                                    tokenBudget = tokenBudgetText.toIntOrNull()?.coerceAtLeast(0) ?: 1500
                                )
                            )
                            controller.showToast(strings.t("Лорбук сохранён", "Lorebook saved"))
                        }) { Text(strings.save) }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = {
                            controller.deleteLorebook(selected.id)
                            selectedId = lorebooks.firstOrNull { it.id != selected.id }?.id
                        }) { Text(strings.delete, color = MaterialTheme.colorScheme.error) }
                    }
                }

                if (!selected.isGlobal && characters.isNotEmpty()) {
                    SectionCard(title = strings.t("Привязка к персонажам", "Linked Characters")) {
                        val linkedCharIds = links.filter { it.lorebookId == selected.id }.mapNotNull { it.characterId }.toSet()
                        characters.forEach { ch ->
                            val isLinked = ch.id in linkedCharIds
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    controller.toggleLorebookCharacterLink(selected.id, ch.id, isLinked)
                                },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = isLinked, onCheckedChange = { controller.toggleLorebookCharacterLink(selected.id, ch.id, isLinked) })
                                Text(ch.uiName)
                            }
                        }
                    }
                }

                SectionCard(title = strings.t("Записи (${entries.size})", "Entries (${entries.size})")) {
                    Button(onClick = {
                        editingEntry = LorebookEntryEntity(lorebookId = selected.id, name = "New Entry")
                    }) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.t("Добавить запись", "Add Entry"))
                    }
                    entries.forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().clickable { editingEntry = entry }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.name.ifBlank { "Entry #${entry.id}" }, fontWeight = FontWeight.Medium)
                                    Text("Keys: ${entry.keys.ifBlank { if (entry.isConstant) "[CONSTANT]" else "—" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(entry.content, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { controller.deleteLorebookEntry(entry) }) {
                                    Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingEntry?.let { entry ->
        var eName by remember(entry) { mutableStateOf(entry.name) }
        var eKeys by remember(entry) { mutableStateOf(entry.keys) }
        var eSecKeys by remember(entry) { mutableStateOf(entry.secondaryKeys) }
        var eContent by remember(entry) { mutableStateOf(entry.content) }
        var eConst by remember(entry) { mutableStateOf(entry.isConstant) }
        var eEnabled by remember(entry) { mutableStateOf(entry.isEnabled) }
        var eOrder by remember(entry) { mutableStateOf(entry.insertionOrder.toString()) }

        AlertDialog(
            onDismissRequest = { editingEntry = null },
            title = { Text(strings.t("Запись лорбука", "Lorebook Entry")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = eName, onValueChange = { eName = it }, label = { Text(strings.t("Название", "Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = eKeys, onValueChange = { eKeys = it }, label = { Text("Keys (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = eSecKeys, onValueChange = { eSecKeys = it }, label = { Text("Secondary Keys") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = eContent, onValueChange = { eContent = it }, label = { Text(strings.t("Контент", "Content")) }, minLines = 4, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(eEnabled, { eEnabled = it }); Text("Enabled") }
                        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(eConst, { eConst = it }); Text("Constant") }
                        OutlinedTextField(value = eOrder, onValueChange = { eOrder = it }, label = { Text("Order") }, singleLine = true, modifier = Modifier.width(84.dp))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    controller.saveLorebookEntry(
                        entry.copy(
                            name = eName.trim(),
                            keys = eKeys.trim(),
                            secondaryKeys = eSecKeys.trim(),
                            content = eContent.trim(),
                            isEnabled = eEnabled,
                            isConstant = eConst,
                            insertionOrder = eOrder.toIntOrNull() ?: 100
                        )
                    )
                    editingEntry = null
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { editingEntry = null }) { Text(strings.cancel) } }
        )
    }
}
