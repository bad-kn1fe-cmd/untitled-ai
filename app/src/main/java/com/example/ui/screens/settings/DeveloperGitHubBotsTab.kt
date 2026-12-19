package com.example.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.datastore.UserSettings
import com.example.data.local.entity.CharacterEntity
import com.example.data.repository.BoxJsonValidationResult
import com.example.data.repository.GitHubBoxRepository
import com.example.data.repository.RemoteBoxCharacterSummary
import com.example.ui.viewmodels.MainViewModel
import kotlinx.coroutines.launch

@Composable
internal fun DeveloperGitHubBotsTab(
    settings: UserSettings,
    githubBoxRepository: GitHubBoxRepository,
    storeState: MainViewModel.StoreUiState,
    localCharacters: List<CharacterEntity>,
    isEn: Boolean,
    onUpdateSettings: (UserSettings) -> Unit,
    onRefreshStore: () -> Unit,
    onRefreshAccess: suspend () -> Result<com.example.data.repository.GitHubAccountStatus>
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var ownerInput by remember(settings.githubTargetOwner) { mutableStateOf(settings.githubTargetOwner) }
    var repoInput by remember(settings.githubTargetRepo) { mutableStateOf(settings.githubTargetRepo) }
    var branchInput by remember(settings.githubTargetBranch) { mutableStateOf(settings.githubTargetBranch) }

    var isLoadingValidation by remember { mutableStateOf(false) }
    var validationResult by remember { mutableStateOf<BoxJsonValidationResult?>(null) }

    var isLoadingBots by remember { mutableStateOf(false) }
    var remoteBots by remember { mutableStateOf<List<RemoteBoxCharacterSummary>>(emptyList()) }
    var botActionProgress by remember { mutableStateOf<String?>(null) }

    var botToUpdate by remember { mutableStateOf<RemoteBoxCharacterSummary?>(null) }
    var botToDelete by remember { mutableStateOf<RemoteBoxCharacterSummary?>(null) }
    var commitMessageInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Target Repo & Branch Switcher
        DevCardSurface {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "Target Repo & Branch" else "Целевой репозиторий и ветка",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(onClick = {
                    ownerInput = GitHubBoxRepository.TARGET_OWNER
                    repoInput = GitHubBoxRepository.TARGET_REPO
                    branchInput = ""
                    onUpdateSettings(
                        settings.copy(
                            githubTargetOwner = GitHubBoxRepository.TARGET_OWNER,
                            githubTargetRepo = GitHubBoxRepository.TARGET_REPO,
                            githubTargetBranch = ""
                        )
                    )
                    Toast.makeText(context, "Сброшено на прод-репозиторий", Toast.LENGTH_SHORT).show()
                }) {
                    Text(if (isEn) "Reset Prod" else "Прод", fontSize = 12.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = ownerInput,
                    onValueChange = { ownerInput = it },
                    label = { Text("Owner") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    label = { Text("Repo") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            OutlinedTextField(
                value = branchInput,
                onValueChange = { branchInput = it },
                label = { Text(if (isEn) "Branch (empty = default)" else "Ветка (пусто = default branch)") },
                placeholder = { Text("main / dev") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val cleanOwner = ownerInput.trim().ifBlank { GitHubBoxRepository.TARGET_OWNER }
                        val cleanRepo = repoInput.trim().ifBlank { GitHubBoxRepository.TARGET_REPO }
                        val cleanBranch = branchInput.trim()
                        onUpdateSettings(
                            settings.copy(
                                githubTargetOwner = cleanOwner,
                                githubTargetRepo = cleanRepo,
                                githubTargetBranch = cleanBranch
                            )
                        )
                        scope.launch {
                            if (settings.githubAccessToken.isNotBlank()) {
                                onRefreshAccess()
                            }
                            Toast.makeText(context, "Сохранено: $cleanOwner/$cleanRepo", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isEn) "Apply Target" else "Применить репо", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = onRefreshStore,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isEn) "Refresh" else "Кэш", fontSize = 12.sp)
                }
            }

            val catalogSummary = when (storeState) {
                is MainViewModel.StoreUiState.Success ->
                    "box.json: ${storeState.catalog.characters.size} ботов (v${storeState.catalog.info.ver})"
                is MainViewModel.StoreUiState.Loading -> "Загрузка box.json..."
                is MainViewModel.StoreUiState.Offline -> "Нет сети"
                is MainViewModel.StoreUiState.Error -> "Ошибка: ${storeState.message}"
                MainViewModel.StoreUiState.Idle -> "Не загружен"
            }
            Text(text = catalogSummary, style = MaterialTheme.typography.bodySmall)
        }

        // 2. Preview & Validator for box.json
        DevCardSurface {
            Text(
                text = if (isEn) "box.json Preview & Validator" else "Превью и валидатор box.json",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedButton(
                onClick = {
                    if (isLoadingValidation) return@OutlinedButton
                    isLoadingValidation = true
                    scope.launch {
                        val res = githubBoxRepository.fetchAndValidateBoxJson(
                            token = settings.githubAccessToken,
                            targetOwner = settings.githubTargetOwner,
                            targetRepo = settings.githubTargetRepo,
                            targetBranch = settings.githubTargetBranch
                        )
                        isLoadingValidation = false
                        if (res.isSuccess) {
                            validationResult = res.getOrThrow()
                        } else {
                            Toast.makeText(context, res.exceptionOrNull()?.message ?: "Ошибка", Toast.LENGTH_LONG).show()
                        }
                    }
                },
                enabled = !isLoadingValidation,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoadingValidation) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (isEn) "Fetch & Validate box.json" else "Проверить структуру и открыть JSON")
            }
        }

        // 3. Manage Bots in box.json (Update / Delete)
        DevCardSurface {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "Manage Bots in box.json" else "Управление ботами в box.json",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedButton(
                    onClick = {
                        if (isLoadingBots) return@OutlinedButton
                        isLoadingBots = true
                        scope.launch {
                            val res = githubBoxRepository.fetchBoxCharactersList(
                                token = settings.githubAccessToken,
                                targetOwner = settings.githubTargetOwner,
                                targetRepo = settings.githubTargetRepo,
                                targetBranch = settings.githubTargetBranch
                            )
                            isLoadingBots = false
                            if (res.isSuccess) {
                                remoteBots = res.getOrThrow()
                            } else {
                                Toast.makeText(context, res.exceptionOrNull()?.message ?: "Ошибка загрузки", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = !isLoadingBots,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(if (isLoadingBots) "..." else if (isEn) "Load List" else "Загрузить", fontSize = 11.sp)
                }
            }

            if (!settings.githubRepoWriteAccess) {
                Text(
                    text = if (isEn) "Sign in with write access to update or delete bots." else "Для обновления и удаления ботов нужен вход в GitHub с правами записи.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (botActionProgress != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(botActionProgress!!, style = MaterialTheme.typography.bodySmall)
                }
            }

            remoteBots.forEach { bot ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "#${bot.index + 1} ${bot.name}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "by ${bot.author}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (settings.githubRepoWriteAccess) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = {
                                        commitMessageInput = "Update character: ${bot.name}"
                                        botToUpdate = bot
                                    },
                                    enabled = botActionProgress == null
                                ) {
                                    Icon(Icons.Default.Update, contentDescription = "Update", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(
                                    onClick = {
                                        commitMessageInput = "Delete character: ${bot.name}"
                                        botToDelete = bot
                                    },
                                    enabled = botActionProgress == null
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Validation & Raw JSON Dialog
    validationResult?.let { v ->
        AlertDialog(
            onDismissRequest = { validationResult = null },
            title = {
                Text(
                    text = if (v.isValid) "✅ box.json валиден" else "❌ Ошибки в box.json",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Version: ${v.version} | Declared: ${v.declaredCount} | Actual: ${v.actualCount} | Repaired: ${v.isRepaired}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        fontSize = 11.sp
                    )
                    if (v.errors.isNotEmpty()) {
                        Text("Ошибки:\n" + v.errors.joinToString("\n") { "• $it" }, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    if (v.warnings.isNotEmpty()) {
                        Text("Предупреждения:\n" + v.warnings.joinToString("\n") { "• $it" }, color = Color(0xFFD97706), style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider()
                    SelectionContainer {
                        Text(
                            text = v.formattedJson.take(20000),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            fontSize = 10.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(v.formattedJson))
                    Toast.makeText(context, "box.json скопирован!", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Копировать JSON")
                }
            },
            dismissButton = {
                TextButton(onClick = { validationResult = null }) {
                    Text("Закрыть")
                }
            }
        )
    }

    // Update Bot Dialog (pick local character to replace card in box.json)
    botToUpdate?.let { targetBot ->
        var selectedChar by remember {
            mutableStateOf(
                localCharacters.firstOrNull { it.name.equals(targetBot.name, ignoreCase = true) }
                    ?: localCharacters.firstOrNull()
            )
        }
        AlertDialog(
            onDismissRequest = { botToUpdate = null },
            title = { Text("Обновить «${targetBot.name}»", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Выберите локального персонажа, которым заменить карточку #${targetBot.index + 1} в box.json:", style = MaterialTheme.typography.bodySmall)
                    localCharacters.forEach { ch ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = selectedChar?.id == ch.id,
                                onClick = { selectedChar = ch }
                            )
                            Text(ch.name, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    OutlinedTextField(
                        value = commitMessageInput,
                        onValueChange = { commitMessageInput = it },
                        label = { Text("Commit message") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val chosen = selectedChar ?: return@Button
                        val msg = commitMessageInput
                        botToUpdate = null
                        botActionProgress = "Обновление ${targetBot.name}..."
                        scope.launch {
                            val res = githubBoxRepository.updateCharacterInBoxJson(
                                token = settings.githubAccessToken,
                                index = targetBot.index,
                                character = chosen,
                                commitMessage = msg,
                                targetOwner = settings.githubTargetOwner,
                                targetRepo = settings.githubTargetRepo,
                                targetBranch = settings.githubTargetBranch,
                                onProgress = { botActionProgress = it }
                            )
                            botActionProgress = null
                            if (res.isSuccess) {
                                Toast.makeText(context, "Бот обновлён в box.json!", Toast.LENGTH_LONG).show()
                                onRefreshStore()
                                githubBoxRepository.fetchBoxCharactersList(
                                    settings.githubAccessToken,
                                    settings.githubTargetOwner,
                                    settings.githubTargetRepo,
                                    settings.githubTargetBranch
                                ).onSuccess { remoteBots = it }
                            } else {
                                Toast.makeText(context, res.exceptionOrNull()?.message ?: "Ошибка", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = selectedChar != null
                ) {
                    Text("Обновить")
                }
            },
            dismissButton = {
                TextButton(onClick = { botToUpdate = null }) { Text("Отмена") }
            }
        )
    }

    // Delete Bot Dialog
    botToDelete?.let { targetBot ->
        AlertDialog(
            onDismissRequest = { botToDelete = null },
            title = { Text("Удалить «${targetBot.name}»?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Карточка #${targetBot.index + 1} будет удалена из box.json.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = commitMessageInput,
                        onValueChange = { commitMessageInput = it },
                        label = { Text("Commit message") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        val msg = commitMessageInput
                        botToDelete = null
                        botActionProgress = "Удаление ${targetBot.name}..."
                        scope.launch {
                            val res = githubBoxRepository.deleteCharacterFromBoxJson(
                                token = settings.githubAccessToken,
                                index = targetBot.index,
                                characterName = targetBot.name,
                                commitMessage = msg,
                                targetOwner = settings.githubTargetOwner,
                                targetRepo = settings.githubTargetRepo,
                                targetBranch = settings.githubTargetBranch,
                                onProgress = { botActionProgress = it }
                            )
                            botActionProgress = null
                            if (res.isSuccess) {
                                Toast.makeText(context, "Бот удалён из box.json!", Toast.LENGTH_LONG).show()
                                onRefreshStore()
                                githubBoxRepository.fetchBoxCharactersList(
                                    settings.githubAccessToken,
                                    settings.githubTargetOwner,
                                    settings.githubTargetRepo,
                                    settings.githubTargetBranch
                                ).onSuccess { remoteBots = it }
                            } else {
                                Toast.makeText(context, res.exceptionOrNull()?.message ?: "Ошибка", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { botToDelete = null }) { Text("Отмена") }
            }
        )
    }
}
