package com.example.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.datastore.UserSettings
import com.example.data.local.entity.CharacterEntity
import com.example.data.repository.GitHubAccountStatus
import com.example.data.repository.GitHubBoxRepository
import com.example.data.repository.GitHubDeviceCodeResponse
import com.example.ui.components.AvatarImage
import com.example.ui.viewmodels.MainViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperSettingsScreen(
    settings: UserSettings,
    githubBoxRepository: GitHubBoxRepository,
    githubAccessStatusMessage: String?,
    storeState: MainViewModel.StoreUiState,
    localCharacters: List<CharacterEntity> = emptyList(),
    onUpdateSettings: (UserSettings) -> Unit,
    onVerifyTokenAndSave: suspend (token: String, clientId: String?) -> Result<GitHubAccountStatus>,
    onRefreshAccess: suspend () -> Result<GitHubAccountStatus>,
    onLogoutGitHub: () -> Unit,
    onRefreshStore: () -> Unit,
    onClearBoxCache: () -> Unit = {},
    onReindexAllRag: suspend (onProgress: (String) -> Unit) -> Result<Int> = { Result.success(0) },
    onOpenGeminiDebug: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val isEn = com.example.util.LocalAppLanguage.current.equals("en", ignoreCase = true)

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var clientIdInput by rememberSaveable(settings.githubOAuthClientId) {
        mutableStateOf(settings.githubOAuthClientId)
    }
    var manualTokenInput by remember { mutableStateOf("") }
    var showTokenText by remember { mutableStateOf(false) }

    var isVerifying by remember { mutableStateOf(false) }
    var authErrorText by remember { mutableStateOf<String?>(null) }

    var activeDeviceFlow by remember { mutableStateOf<GitHubDeviceCodeResponse?>(null) }
    var deviceFlowJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            deviceFlowJob?.cancel()
        }
    }

    val openBrowserUrl: (String) -> Unit = { url ->
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(
                context,
                if (isEn) "Failed to open browser: ${e.localizedMessage}" else "Не удалось открыть браузер: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val isSignedIn = settings.githubAccessToken.isNotBlank()
    val tabs = remember(isEn) {
        if (isEn) listOf("Debug", "AI & Net", "GitHub & Bots", "Pets", "Plugins", "Logs & Data")
        else listOf("Дебаг", "Сеть и AI", "GitHub и Боты", "Питомцы", "Плагины", "Логи и Данные")
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = if (isEn) "Developer Settings" else "Настройки разработчика",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${settings.githubTargetOwner}/${settings.githubTargetRepo}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = if (isEn) "Back" else "Назад"
                            )
                        }
                    }
                )
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 12.dp
                ) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(title, fontSize = 13.sp, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                0 -> item {
                    DeveloperDebugOverviewTab(
                        settings = settings,
                        isEn = isEn,
                        onUpdateSettings = onUpdateSettings,
                        onOpenGeminiDebug = onOpenGeminiDebug
                    )
                }
                1 -> item {
                    DeveloperAiNetworkTab(
                        isEn = isEn,
                        onOpenGeminiDebug = onOpenGeminiDebug
                    )
                }
                3 -> item {
                    DeveloperPetsTab(
                        settings = settings,
                        githubBoxRepository = githubBoxRepository,
                        isEn = isEn
                    )
                }
                4 -> item {
                    DeveloperPluginsTab(isEn = isEn)
                }
                5 -> item {
                    DeveloperLogsAndDataTab(
                        settings = settings,
                        isEn = isEn,
                        onClearBoxCache = onClearBoxCache,
                        onReindexAllRag = onReindexAllRag
                    )
                }
                else -> {
            // Tab 2: GitHub Auth & Bots Management
            if (isSignedIn) {
                item {
                    val hasWrite = settings.githubRepoWriteAccess
                    val cardAccent = if (hasWrite) Color(0xFF10B981) else Color(0xFFF59E0B)

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.5.dp, cardAccent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AvatarImage(
                                        uri = settings.githubAvatarUrl.ifBlank { "drawable://app_logo_black" },
                                        contentDescription = settings.githubUsername,
                                        size = 48.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "@${settings.githubUsername.ifBlank { "github-user" }}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isEn) "GitHub Account Connected" else "Аккаунт GitHub подключён",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = cardAccent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, cardAccent.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = if (hasWrite) (if (isEn) "WRITE ACCESS" else "ДОСТУП ЕСТЬ")
                                        else (if (isEn) "NO WRITE ACCESS" else "НЕТ ПРАВ ЗАПИСИ"),
                                        color = cardAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cardAccent.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, cardAccent.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (hasWrite) Icons.Default.Verified else Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = cardAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (hasWrite) {
                                            if (isEn) {
                                                "Write access to ${GitHubBoxRepository.TARGET_OWNER}/${GitHubBoxRepository.TARGET_REPO} verified. «Publish to GitHub» button is active in the character editor."
                                            } else {
                                                "Доступ к редактированию ${GitHubBoxRepository.TARGET_OWNER}/${GitHubBoxRepository.TARGET_REPO} подтверждён! Кнопка «Выложить в Github» активна в редакторе персонажа."
                                            }
                                        } else {
                                            githubAccessStatusMessage?.takeIf { it.isNotBlank() }
                                                ?: if (isEn) {
                                                    "No write permission to ${GitHubBoxRepository.TARGET_OWNER}/${GitHubBoxRepository.TARGET_REPO}. Button «Publish to GitHub» stays hidden."
                                                } else {
                                                    "Нет доступа к редактированию файлов в ${GitHubBoxRepository.TARGET_OWNER}/${GitHubBoxRepository.TARGET_REPO}. Кнопка «Выложить в Github» скрыта."
                                                }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (isVerifying) return@Button
                                        isVerifying = true
                                        authErrorText = null
                                        coroutineScope.launch {
                                            val res = onRefreshAccess()
                                            isVerifying = false
                                            if (res.isSuccess) {
                                                val status = res.getOrThrow()
                                                Toast.makeText(context, status.statusMessage, Toast.LENGTH_SHORT).show()
                                            } else {
                                                authErrorText = res.exceptionOrNull()?.localizedMessage ?: "Ошибка проверки"
                                            }
                                        }
                                    },
                                    enabled = !isVerifying,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (isVerifying) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isEn) "Check Access" else "Проверить доступ", fontSize = 12.sp)
                                    }
                                }

                                OutlinedButton(
                                    onClick = { openBrowserUrl(GitHubBoxRepository.BOX_JSON_HTML_URL) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("box.json", fontSize = 12.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        deviceFlowJob?.cancel()
                                        activeDeviceFlow = null
                                        onLogoutGitHub()
                                        Toast.makeText(
                                            context,
                                            if (isEn) "Signed out of GitHub" else "Вы вышли из GitHub",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    )
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 2. GitHub Browser Authorization Card (Method 1: OAuth Device Flow + Method 2: Browser PAT)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Code,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isSignedIn) {
                                        if (isEn) "Switch / Re-authorize GitHub Account" else "Войти в другой аккаунт GitHub"
                                    } else {
                                        if (isEn) "Sign in to GitHub via Browser" else "Авторизация в GitHub через браузер"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isEn) {
                                        "Grants access check & direct character publishing to box.json"
                                    } else {
                                        "Для проверки прав на box-of-untitledAI и публикации персонажей в box.json"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // Method A: GitHub OAuth Device Flow
                        Text(
                            text = if (isEn) "Method 1: OAuth via Browser (Device Flow)" else "Способ 1: Вход через браузер (OAuth Device Flow)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = clientIdInput,
                            onValueChange = {
                                clientIdInput = it
                                onUpdateSettings(settings.copy(githubOAuthClientId = it.trim()))
                            },
                            label = { Text("GitHub OAuth / App Client ID") },
                            placeholder = { Text("Ov23li... или Iv1...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            trailingIcon = {
                                TextButton(onClick = { openBrowserUrl(GitHubBoxRepository.NEW_OAUTH_APP_URL) }) {
                                    Text(if (isEn) "Create" else "Создать", fontSize = 11.sp)
                                }
                            }
                        )

                        Text(
                            text = if (isEn) {
                                "Create a GitHub OAuth App (with «Enable Device Flow» checked), paste its Client ID above, and authorize in one tap via browser."
                            } else {
                                "Если у вас есть GitHub OAuth App (с включённой галочкой «Enable Device Flow»), вставьте Client ID — приложение само откроет браузер и подхватит вход."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = {
                                val cid = clientIdInput.trim()
                                if (cid.isBlank()) {
                                    authErrorText = if (isEn) "Enter GitHub OAuth Client ID first or use Method 2 below" else "Сначала укажите Client ID или используйте Способ 2 ниже"
                                    return@Button
                                }
                                deviceFlowJob?.cancel()
                                authErrorText = null
                                isVerifying = true
                                deviceFlowJob = coroutineScope.launch {
                                    val codeRes = githubBoxRepository.requestDeviceCode(cid)
                                    if (codeRes.isFailure) {
                                        isVerifying = false
                                        authErrorText = codeRes.exceptionOrNull()?.localizedMessage ?: "Ошибка запуска Device Flow"
                                        return@launch
                                    }
                                    val deviceResp = codeRes.getOrThrow()
                                    activeDeviceFlow = deviceResp
                                    isVerifying = false
                                    clipboardManager.setText(AnnotatedString(deviceResp.userCode))
                                    Toast.makeText(
                                        context,
                                        if (isEn) "Code ${deviceResp.userCode} copied! Paste it on GitHub." else "Код ${deviceResp.userCode} скопирован! Вставьте его на странице GitHub.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    openBrowserUrl(deviceResp.verificationUri)

                                    val tokenRes = githubBoxRepository.pollDeviceAccessToken(
                                        clientId = cid,
                                        deviceCode = deviceResp.deviceCode,
                                        intervalSeconds = deviceResp.interval,
                                        expiresInSeconds = deviceResp.expiresIn
                                    )
                                    activeDeviceFlow = null
                                    if (tokenRes.isSuccess) {
                                        isVerifying = true
                                        val verifyRes = onVerifyTokenAndSave(tokenRes.getOrThrow(), cid)
                                        isVerifying = false
                                        if (verifyRes.isSuccess) {
                                            Toast.makeText(
                                                context,
                                                if (isEn) "Signed in as @${verifyRes.getOrThrow().username}" else "Вход выполнен: @${verifyRes.getOrThrow().username}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            authErrorText = verifyRes.exceptionOrNull()?.localizedMessage
                                        }
                                    } else {
                                        authErrorText = tokenRes.exceptionOrNull()?.localizedMessage
                                    }
                                }
                            },
                            enabled = !isVerifying && clientIdInput.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isEn) "Sign in via Browser (OAuth)" else "Войти через браузер (OAuth)")
                        }

                        AnimatedVisibility(visible = activeDeviceFlow != null) {
                            activeDeviceFlow?.let { flow ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (isEn) "Enter this code in the GitHub browser tab:" else "Введите этот код в открывшемся окне GitHub:",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Text(
                                            text = flow.userCode,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 2.sp
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Text(
                                                text = if (isEn) "Waiting for GitHub confirmation..." else "Ожидание подтверждения в браузере...",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    clipboardManager.setText(AnnotatedString(flow.userCode))
                                                    openBrowserUrl(flow.verificationUri)
                                                },
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(if (isEn) "Open Browser" else "Открыть браузер", fontSize = 12.sp)
                                            }
                                            TextButton(
                                                onClick = {
                                                    deviceFlowJob?.cancel()
                                                    activeDeviceFlow = null
                                                }
                                            ) {
                                                Text(if (isEn) "Cancel" else "Отмена", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // Method B: Fast Browser Token Authorization (Works out of the box without Client ID)
                        Text(
                            text = if (isEn) "Method 2: Quick Browser Auth (No Client ID required)" else "Способ 2: Быстрая авторизация через браузер (без OAuth App)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            text = if (isEn) {
                                "Opens GitHub in your browser with the required «repo» scope pre-selected. Sign in, generate a token, copy it, and paste below."
                            } else {
                                "Откроет GitHub в браузере с уже выбранными правами «repo». Войдите в аккаунт, нажмите «Generate token», скопируйте его и вставьте ниже."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedButton(
                            onClick = { openBrowserUrl(GitHubBoxRepository.CLASSIC_TOKEN_BROWSER_URL) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isEn) "Authorize in Browser (Create Classic Token)" else "Авторизоваться в браузере (Создать токен)")
                        }

                        TextButton(
                            onClick = { openBrowserUrl(GitHubBoxRepository.FINE_GRAINED_TOKEN_BROWSER_URL) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isEn) "Or create Fine-grained Token (Contents: Read & write)" else "Или Fine-grained токен (выберите Contents: Read and write)",
                                fontSize = 11.5.sp
                            )
                        }

                        OutlinedTextField(
                            value = manualTokenInput,
                            onValueChange = {
                                manualTokenInput = it
                                authErrorText = null
                            },
                            label = { Text(if (isEn) "GitHub Token" else "Токен GitHub (ghp_... / github_pat_...)") },
                            placeholder = { Text("ghp_xxxxxxxxxxxxxxxxxxxx") },
                            singleLine = true,
                            visualTransformation = if (showTokenText) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                Row {
                                    IconButton(onClick = {
                                        val clipText = clipboardManager.getText()?.text?.trim().orEmpty()
                                        if (clipText.isNotBlank()) {
                                            manualTokenInput = clipText
                                            authErrorText = null
                                        }
                                    }) {
                                        Icon(
                                            imageVector = Icons.Default.ContentPaste,
                                            contentDescription = if (isEn) "Paste" else "Вставить"
                                        )
                                    }
                                    IconButton(onClick = { showTokenText = !showTokenText }) {
                                        Icon(
                                            imageVector = if (showTokenText) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = null
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Button(
                            onClick = {
                                val cleanToken = manualTokenInput.trim()
                                if (cleanToken.isBlank() || isVerifying) return@Button
                                isVerifying = true
                                authErrorText = null
                                coroutineScope.launch {
                                    val res = onVerifyTokenAndSave(cleanToken, null)
                                    isVerifying = false
                                    if (res.isSuccess) {
                                        val status = res.getOrThrow()
                                        manualTokenInput = ""
                                        Toast.makeText(
                                            context,
                                            if (status.hasRepoWriteAccess) {
                                                if (isEn) "Signed in as @${status.username} (write access OK)" else "Выполнен вход: @${status.username} (доступ к записи есть)"
                                            } else {
                                                status.statusMessage
                                            },
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } else {
                                        authErrorText = res.exceptionOrNull()?.localizedMessage ?: "Ошибка авторизации"
                                    }
                                }
                            },
                            enabled = manualTokenInput.isNotBlank() && !isVerifying,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isVerifying) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isEn) "Verifying..." else "Проверка аккаунта и прав...")
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isEn) "Sign in & Verify Repo Access" else "Войти и проверить доступ")
                            }
                        }

                        if (!authErrorText.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = authErrorText!!,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Target Repo Switcher, box.json Validator & Bots Management
            item {
                DeveloperGitHubBotsTab(
                    settings = settings,
                    githubBoxRepository = githubBoxRepository,
                    storeState = storeState,
                    localCharacters = localCharacters,
                    isEn = isEn,
                    onUpdateSettings = onUpdateSettings,
                    onRefreshStore = onRefreshStore,
                    onRefreshAccess = onRefreshAccess
                )
            }
                }
            }
        }
    }
}
