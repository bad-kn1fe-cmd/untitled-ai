package com.example.ui.screens.providers

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.AiProviderProfileEntity
import com.example.data.model.CivitaiModelItem
import com.example.ui.studio.studioElement
import kotlinx.coroutines.launch

private data class ProviderPreset(
    val type: String,
    val chipLabel: String,
    val profileName: String,
    val baseUrl: String,
    val defaultModel: String,
    val visionModel: String = "",
    val isImage: Boolean = false,
    val defaultNegativePrompt: String = "",
    val defaultResolution: String = "832x1216",
    val defaultText: Boolean = false
)

private val QUICK_PROVIDER_PRESETS = listOf(
    ProviderPreset(
        type = "GEMINI",
        chipLabel = "Gemini",
        profileName = "Google Gemini",
        baseUrl = "https://generativelanguage.googleapis.com",
        defaultModel = "gemini-3.5-flash-lite",
        visionModel = "gemini-3.5-flash-lite",
        defaultText = true
    ),
    ProviderPreset(
        type = "OPENROUTER",
        chipLabel = "OpenRouter",
        profileName = "OpenRouter",
        baseUrl = "https://openrouter.ai/api/v1",
        defaultModel = "google/gemma-4-26b-a4b-it:free",
        visionModel = "google/gemma-4-26b-a4b-it:free",
        defaultText = true
    ),
    ProviderPreset(
        type = "GROK",
        chipLabel = "xAI Grok",
        profileName = "xAI Grok",
        baseUrl = "https://api.x.ai/v1",
        defaultModel = "grok-2-latest",
        visionModel = "grok-2-vision-1212"
    ),
    ProviderPreset(
        type = "CEREBRAS",
        chipLabel = "Cerebras",
        profileName = "Cerebras",
        baseUrl = "https://api.cerebras.ai/v1",
        defaultModel = "gpt-oss-120b"
    ),
    ProviderPreset(
        type = "GROQ",
        chipLabel = "Groq",
        profileName = "Groq",
        baseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "llama-3.3-70b-versatile",
        visionModel = "llama-3.2-11b-vision-preview"
    ),
    ProviderPreset(
        type = "SAMBANOVA",
        chipLabel = "SambaNova",
        profileName = "SambaNova",
        baseUrl = "https://api.sambanova.ai/v1",
        defaultModel = "Meta-Llama-3.3-70B-Instruct",
        visionModel = "Llama-3.2-11B-Vision-Instruct"
    ),
    ProviderPreset(
        type = "DEEPSEEK",
        chipLabel = "DeepSeek",
        profileName = "DeepSeek",
        baseUrl = "https://api.deepseek.com/v1",
        defaultModel = "deepseek-chat",
        visionModel = "deepseek-chat"
    ),
    ProviderPreset(
        type = "CIVITAI",
        chipLabel = "Civitai",
        profileName = "Civitai (Pony V6)",
        baseUrl = "https://orchestration.civitai.com/v2/consumer",
        defaultModel = "urn:air:sdxl:checkpoint:civitai:257201@290640",
        isImage = true,
        defaultNegativePrompt = "score_4, score_5, score_6, ugly, deformed, blurry, bad anatomy",
        defaultResolution = "832x1216"
    )
)

private fun ProviderPreset.toEntity(): AiProviderProfileEntity = AiProviderProfileEntity(
    name = profileName,
    providerType = type,
    baseUrl = baseUrl,
    model = defaultModel,
    visionModel = visionModel,
    isImageProvider = isImage,
    negativePrompt = defaultNegativePrompt,
    imageResolution = defaultResolution,
    isDefaultText = defaultText
)

private data class ProviderPalette(
    val isLight: Boolean,
    val screenBg: Color,
    val cardBg: Color,
    val elevatedBg: Color,
    val hairlineBorder: Color,
    val primaryLabel: Color,
    val secondaryLabel: Color,
    val accentText: Color,
    val accentFill: Color,
    val onAccentFill: Color,
    val errorColor: Color
)

@Composable
private fun rememberProviderPalette(): ProviderPalette {
    val cs = MaterialTheme.colorScheme
    val isLight = cs.background.luminance() > 0.5f
    val screenBg = if (isLight) Color(0xFFF2F2F7) else cs.background
    val cardBg = if (isLight) Color.White else cs.surface
    val elevatedBg = if (isLight) Color(0xFFE5E5EA).copy(alpha = 0.72f) else cs.surfaceVariant.copy(alpha = 0.55f)
    val hairlineBorder = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.09f)
    val primaryLabel = if (isLight) Color(0xFF111827) else cs.onBackground
    val secondaryLabel = if (isLight) Color(0xFF4B5563) else Color(0xFF9CA3AF)
    val rawPrimary = cs.primary
    val accentText = if (isLight && rawPrimary.luminance() > 0.34f) {
        lerp(rawPrimary, Color(0xFF09090B), 0.60f)
    } else rawPrimary
    val accentFill = if (isLight && rawPrimary.luminance() > 0.38f) {
        lerp(rawPrimary, Color(0xFF18181B), 0.54f)
    } else rawPrimary
    val onAccentFill = if (accentFill.luminance() > 0.42f) Color(0xFF09090B) else Color.White
    return ProviderPalette(
        isLight = isLight,
        screenBg = screenBg,
        cardBg = cardBg,
        elevatedBg = elevatedBg,
        hairlineBorder = hairlineBorder,
        primaryLabel = primaryLabel,
        secondaryLabel = secondaryLabel,
        accentText = accentText,
        accentFill = accentFill,
        onAccentFill = onAccentFill,
        errorColor = cs.error
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProvidersScreen(
    profiles: List<AiProviderProfileEntity>,
    onSaveProfile: (AiProviderProfileEntity) -> Unit,
    onDeleteProfile: (AiProviderProfileEntity) -> Unit,
    onSetDefaultText: (Long) -> Unit,
    onSetDefaultImage: (Long) -> Unit,
    onTestConnection: suspend (AiProviderProfileEntity) -> Result<String>,
    onFetchOpenRouterModels: suspend (String) -> Result<List<String>>,
    onSearchCivitaiModels: suspend (String, String) -> Result<List<CivitaiModelItem>>,
    onFetchRemoteModels: (suspend (String, String, String) -> Result<List<String>>)? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingProfile by remember { mutableStateOf<AiProviderProfileEntity?>(null) }
    var isNewProfileDialog by remember { mutableStateOf(false) }
    var showGeminiTutorial by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val isEn = com.example.util.LocalAppLanguage.current.equals("en", ignoreCase = true)

    val palette = rememberProviderPalette()
    val density = LocalDensity.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerHeightDp = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else statusBarTop + 60.dp

    val isTextKeyMissing = profiles.none { !it.isImageProvider && (it.apiKey.isNotBlank() || it.providerType == "CUSTOM") }

    val openNewProvider = {
        editingProfile = QUICK_PROVIDER_PRESETS.first { it.type == "GEMINI" }.toEntity()
        isNewProfileDialog = true
    }

    Surface(
        color = palette.screenBg,
        contentColor = palette.primaryLabel,
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Atmospheric top radial glow in theme accent
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val glowColor = palette.accentFill.copy(alpha = if (palette.isLight) 0.10f else 0.14f)
                        val brush = Brush.radialGradient(
                            colors = listOf(glowColor, Color.Transparent),
                            center = Offset(size.width * 0.5f, 0f),
                            radius = size.width * 0.95f
                        )
                        onDrawBehind { drawRect(brush) }
                    }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = headerHeightDp + 10.dp,
                    bottom = 128.dp + navBarBottom
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Quick add strip (clean capsule pills, no emoji spam)
                item {
                    Column(
                        modifier = Modifier
                            .studioElement("providers_search_filter")
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = if (isEn) "Quick add" else "Быстрое добавление",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.secondaryLabel,
                            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                Surface(
                                    shape = CircleShape,
                                    color = palette.accentFill.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, palette.accentFill.copy(alpha = 0.36f)),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { showGeminiTutorial = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = palette.accentText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (isEn) "Gemini Guide" else "Гайд Gemini",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.accentText
                                        )
                                    }
                                }
                            }
                            items(QUICK_PROVIDER_PRESETS) { preset ->
                                Surface(
                                    shape = CircleShape,
                                    color = palette.cardBg,
                                    border = BorderStroke(1.dp, palette.hairlineBorder),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            editingProfile = preset.toEntity()
                                            isNewProfileDialog = true
                                        }
                                ) {
                                    Text(
                                        text = preset.chipLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.primaryLabel,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Missing Text Key Alert Banner
                if (isTextKeyMissing) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.cardBg,
                            border = BorderStroke(1.dp, palette.errorColor.copy(alpha = 0.42f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VpnKey,
                                        contentDescription = null,
                                        tint = palette.errorColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isEn) "No text AI key yet" else "Нет текстового ключа",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.primaryLabel
                                    )
                                }
                                Text(
                                    text = if (isEn) {
                                        "Add an API key for Gemini, OpenRouter, Groq, DeepSeek or a custom server to start chatting."
                                    } else {
                                        "Добавь API-ключ для Gemini, OpenRouter, Groq, DeepSeek или своего сервера, чтобы общаться с персонажами."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.secondaryLabel
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val firstText = profiles.find { !it.isImageProvider }
                                            if (firstText != null) {
                                                editingProfile = firstText
                                                isNewProfileDialog = false
                                            } else {
                                                openNewProvider()
                                            }
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.accentFill,
                                            contentColor = palette.onAccentFill
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = if (isEn) "Enter key" else "Ввести ключ",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { showGeminiTutorial = true },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, palette.hairlineBorder),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = if (isEn) "Gemini guide" else "Гайд Gemini",
                                            fontSize = 13.sp,
                                            color = palette.primaryLabel
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Provider Cards
                items(profiles, key = { it.id }) { profile ->
                    ProviderProfileCard(
                        profile = profile,
                        onEdit = {
                            editingProfile = profile
                            isNewProfileDialog = false
                        },
                        onSetDefaultText = { onSetDefaultText(profile.id) },
                        onSetDefaultImage = { onSetDefaultImage(profile.id) },
                        onDelete = { onDeleteProfile(profile) }
                    )
                }

                // Subtle BYOK footer note at the bottom (no card/banner)
                item {
                    Text(
                        text = if (isEn) {
                            "BYOK (Bring Your Own Key): keys stay locally on your device in Room and requests go straight to the provider."
                        } else {
                            "BYOK (Bring Your Own Key): ключи хранятся только локально на твоём устройстве в базе Room, а запросы идут напрямую провайдеру."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                        color = palette.secondaryLabel.copy(alpha = 0.78f),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }

            // Floating Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .onGloballyPositioned { headerHeightPx = it.size.height }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.screenBg.copy(alpha = 0.94f),
                                palette.screenBg.copy(alpha = 0.74f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(
                        top = statusBarTop + 10.dp,
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 12.dp
                    )
            ) {
                Row(
                    modifier = Modifier
                        .studioElement("providers_top_bar")
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(palette.cardBg.copy(alpha = 0.9f))
                                .border(1.dp, palette.hairlineBorder, CircleShape)
                                .clickable { onBack() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                                contentDescription = if (isEn) "Back" else "Назад",
                                tint = palette.primaryLabel,
                                modifier = Modifier
                                    .size(16.dp)
                                    .offset(x = 2.dp)
                            )
                        }
                        Text(
                            text = if (isEn) "Providers" else "Провайдеры",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryLabel,
                            letterSpacing = (-0.5).sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .studioElement("providers_add_btn")
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.accentFill)
                            .clickable { openNewProvider() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = if (isEn) "Add Provider" else "Добавить провайдера",
                            tint = palette.onAccentFill,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }

    if (showGeminiTutorial) {
        com.example.ui.components.GeminiTutorialDialog(
            initialStep = 1,
            onDismiss = { showGeminiTutorial = false },
            onCompleteWithApiKey = { apiKey, selectedModel ->
                val cleanModel = selectedModel.ifBlank { "gemini-3.5-flash-lite" }
                val existingGemini = profiles.find { it.providerType.equals("GEMINI", ignoreCase = true) }
                if (existingGemini != null) {
                    val updated = existingGemini.copy(
                        apiKey = apiKey.trim(),
                        model = cleanModel,
                        visionModel = cleanModel,
                        isDefaultText = true,
                        isImageProvider = false
                    )
                    onSaveProfile(updated)
                    onSetDefaultText(existingGemini.id)
                } else {
                    onSaveProfile(
                        AiProviderProfileEntity(
                            name = "Google Gemini",
                            providerType = "GEMINI",
                            baseUrl = "https://generativelanguage.googleapis.com",
                            apiKey = apiKey.trim(),
                            model = cleanModel,
                            visionModel = cleanModel,
                            isDefaultText = true,
                            isImageProvider = false
                        )
                    )
                }
                showGeminiTutorial = false
                Toast.makeText(
                    context,
                    if (isEn) "Google Gemini ($cleanModel) connected!" else "Google Gemini ($cleanModel) подключён!",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    if (editingProfile != null) {
        ProviderEditorDialog(
            profile = editingProfile!!,
            isNew = isNewProfileDialog,
            onDismiss = { editingProfile = null },
            onSave = { saved ->
                onSaveProfile(saved)
                editingProfile = null
            },
            onDelete = if (!isNewProfileDialog) {
                {
                    onDeleteProfile(editingProfile!!)
                    editingProfile = null
                }
            } else null,
            onTestConnection = onTestConnection,
            onFetchOpenRouterModels = onFetchOpenRouterModels,
            onSearchCivitaiModels = onSearchCivitaiModels,
            onFetchRemoteModels = onFetchRemoteModels
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProviderProfileCard(
    profile: AiProviderProfileEntity,
    onEdit: () -> Unit,
    onSetDefaultText: () -> Unit,
    onSetDefaultImage: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val isEn = com.example.util.LocalAppLanguage.current.equals("en", ignoreCase = true)
    val palette = rememberProviderPalette()
    var showMenu by remember { mutableStateOf(false) }

    val isDefault = profile.isDefaultText || profile.isDefaultImage
    val hasKey = profile.apiKey.isNotBlank() || profile.providerType == "CUSTOM"
    val supportsImage = profile.isImageProvider || profile.providerType == "CIVITAI" || profile.providerType == "CUSTOM"
    val typeTint = when (profile.providerType.uppercase()) {
        "GEMINI" -> if (palette.isLight) Color(0xFF0284C7) else Color(0xFF7DD3FC)
        "OPENROUTER" -> if (palette.isLight) Color(0xFF7C3AED) else Color(0xFFC4B5FD)
        "GROK", "XAI" -> if (palette.isLight) Color(0xFF4F46E5) else Color(0xFFA5B4FC)
        "CEREBRAS", "GROQ" -> if (palette.isLight) Color(0xFFD97706) else Color(0xFFFCD34D)
        "SAMBANOVA" -> if (palette.isLight) Color(0xFF9333EA) else Color(0xFFD8B4FE)
        "DEEPSEEK" -> if (palette.isLight) Color(0xFF2563EB) else Color(0xFF93C5FD)
        "CIVITAI" -> if (palette.isLight) Color(0xFFDB2777) else Color(0xFFF9A8D4)
        "OPENAI", "ANTHROPIC" -> if (palette.isLight) Color(0xFF059669) else Color(0xFF6EE7B7)
        else -> palette.accentText
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.cardBg,
        border = BorderStroke(
            width = if (isDefault) 1.5.dp else 1.dp,
            color = if (isDefault) palette.accentFill.copy(alpha = 0.72f) else palette.hairlineBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onEdit,
                onLongClick = { showMenu = true }
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top row: Name + Type Pill + Overflow Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = profile.name.ifBlank { profile.providerType },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = CircleShape,
                        color = typeTint.copy(alpha = if (palette.isLight) 0.14f else 0.18f)
                    ) {
                        Text(
                            text = profile.providerType.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = typeTint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = if (isEn) "Actions" else "Действия",
                            tint = palette.secondaryLabel,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        if (!profile.isImageProvider && !profile.isDefaultText) {
                            DropdownMenuItem(
                                text = { Text(if (isEn) "Set default for chat" else "Основной для чата") },
                                leadingIcon = { Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showMenu = false
                                    onSetDefaultText()
                                }
                            )
                        }
                        if (supportsImage && !profile.isDefaultImage) {
                            DropdownMenuItem(
                                text = { Text(if (isEn) "Set default for images" else "Основной для фото") },
                                leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showMenu = false
                                    onSetDefaultImage()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(if (isEn) "Edit" else "Редактировать") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                showMenu = false
                                onEdit()
                            }
                        )
                        if (onDelete != null) {
                            DropdownMenuItem(
                                text = { Text(if (isEn) "Delete" else "Удалить", color = palette.errorColor) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.errorColor, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            // Model line
            Text(
                text = profile.model.ifBlank { if (isEn) "Default model" else "Модель по умолчанию" },
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Bottom row: Key status + quick default toggle pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (hasKey) typeTint else palette.errorColor)
                    )
                    Text(
                        text = if (hasKey) {
                            if (isEn) "Ready" else "На связи"
                        } else {
                            if (isEn) "Needs key" else "Ждёт ключ"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (hasKey) FontWeight.Medium else FontWeight.SemiBold,
                        color = if (hasKey) palette.secondaryLabel else palette.errorColor
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!profile.isImageProvider) {
                        DefaultRolePill(
                            label = if (isEn) "Chat" else "Чат",
                            selected = profile.isDefaultText,
                            palette = palette,
                            onClick = onSetDefaultText
                        )
                    }
                    if (supportsImage) {
                        DefaultRolePill(
                            label = if (isEn) "Photo" else "Фото",
                            selected = profile.isDefaultImage,
                            palette = palette,
                            onClick = onSetDefaultImage
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DefaultRolePill(
    label: String,
    selected: Boolean,
    palette: ProviderPalette,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (selected) palette.accentFill else palette.elevatedBg,
        border = if (selected) null else BorderStroke(1.dp, palette.hairlineBorder),
        modifier = Modifier
            .clip(CircleShape)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = palette.onAccentFill,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) palette.onAccentFill else palette.secondaryLabel
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderEditorDialog(
    profile: AiProviderProfileEntity,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (AiProviderProfileEntity) -> Unit,
    onDelete: (() -> Unit)?,
    onTestConnection: suspend (AiProviderProfileEntity) -> Result<String>,
    onFetchOpenRouterModels: suspend (String) -> Result<List<String>>,
    onSearchCivitaiModels: suspend (String, String) -> Result<List<CivitaiModelItem>>,
    onFetchRemoteModels: (suspend (String, String, String) -> Result<List<String>>)? = null
) {
    val isEn = com.example.util.LocalAppLanguage.current.equals("en", ignoreCase = true)
    val palette = rememberProviderPalette()

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Main, 1 = Params, 2 = JSON & Test
    var name by remember { mutableStateOf(profile.name) }
    var providerType by remember { mutableStateOf(profile.providerType) }
    var baseUrl by remember { mutableStateOf(profile.baseUrl) }
    var apiKey by remember { mutableStateOf(profile.apiKey) }
    var model by remember { mutableStateOf(profile.model) }
    var temperature by remember { mutableFloatStateOf(profile.temperature) }
    var topP by remember { mutableFloatStateOf(profile.topP) }
    var maxTokens by remember { mutableStateOf(profile.maxTokens.toString()) }
    var isImageProvider by remember { mutableStateOf(profile.isImageProvider || profile.providerType == "CIVITAI") }
    var visionModel by remember { mutableStateOf(profile.visionModel) }
    var negativePrompt by remember { mutableStateOf(profile.negativePrompt) }
    var imageResolution by remember { mutableStateOf(profile.imageResolution) }
    var seedMode by remember { mutableStateOf(profile.seedMode) }

    var thinkingMode by remember { mutableStateOf(profile.thinkingMode) }
    var thinkingBudget by remember { mutableStateOf(if (profile.thinkingBudget > 0) profile.thinkingBudget.toString() else "") }
    var topK by remember { mutableStateOf(if (profile.topK > 0) profile.topK.toString() else "") }
    var frequencyPenalty by remember { mutableFloatStateOf(profile.frequencyPenalty) }
    var presencePenalty by remember { mutableFloatStateOf(profile.presencePenalty) }
    var repetitionPenalty by remember { mutableFloatStateOf(profile.repetitionPenalty) }
    var minP by remember { mutableFloatStateOf(profile.minP) }
    var seedText by remember { mutableStateOf(profile.seed?.toString() ?: "") }
    var stopSequences by remember { mutableStateOf(profile.stopSequences) }
    var responseFormatMode by remember { mutableStateOf(profile.responseFormatMode) }
    var extraHeadersJson by remember { mutableStateOf(profile.extraHeadersJson) }
    var extraBodyJson by remember { mutableStateOf(profile.extraBodyJson) }
    var rawJsonTemplate by remember { mutableStateOf(profile.rawJsonTemplate) }

    var testPrompt by remember { mutableStateOf(profile.testPrompt) }
    var testSystemPrompt by remember { mutableStateOf(profile.testSystemPrompt) }
    var testMaxTokens by remember { mutableStateOf(profile.testMaxTokens.toString()) }
    var testStream by remember { mutableStateOf(profile.testStream) }
    var testCustomBodyJson by remember { mutableStateOf(profile.testCustomBodyJson) }

    var showTestConfigSection by remember { mutableStateOf(false) }
    var showGrok403Hint by remember { mutableStateOf(false) }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var testResultText by remember { mutableStateOf<String?>(null) }
    var isTesting by remember { mutableStateOf(false) }
    var availableModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoadingModels by remember { mutableStateOf(false) }
    var showCivitaiPicker by remember { mutableStateOf(false) }

    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()

    fun buildCurrentCandidate(): AiProviderProfileEntity {
        return profile.copy(
            name = name.trim(),
            providerType = providerType,
            baseUrl = baseUrl.trim(),
            apiKey = apiKey.trim(),
            model = model.trim(),
            visionModel = visionModel.trim(),
            temperature = temperature,
            topP = topP,
            maxTokens = (maxTokens.toIntOrNull() ?: 1500).coerceIn(16, 128000),
            isImageProvider = isImageProvider || providerType == "CIVITAI",
            negativePrompt = negativePrompt.trim(),
            imageResolution = imageResolution,
            seedMode = seedMode,
            thinkingMode = thinkingMode,
            thinkingBudget = thinkingBudget.toIntOrNull()?.coerceAtLeast(0) ?: 0,
            topK = topK.toIntOrNull()?.coerceAtLeast(0) ?: 0,
            frequencyPenalty = frequencyPenalty,
            presencePenalty = presencePenalty,
            repetitionPenalty = repetitionPenalty,
            minP = minP,
            seed = seedText.toIntOrNull(),
            stopSequences = stopSequences.trim(),
            responseFormatMode = responseFormatMode,
            extraHeadersJson = extraHeadersJson.trim().ifBlank { "{}" },
            extraBodyJson = extraBodyJson.trim().ifBlank { "{}" },
            rawJsonTemplate = rawJsonTemplate.trim(),
            testPrompt = testPrompt.trim().ifBlank { "Привет! Ответь одним коротким предложением, что связь работает." },
            testSystemPrompt = testSystemPrompt.trim(),
            testMaxTokens = (testMaxTokens.toIntOrNull() ?: 128).coerceIn(1, 32768),
            testStream = testStream,
            testCustomBodyJson = testCustomBodyJson.trim()
        )
    }

    val providerTypes = listOf(
        "GEMINI" to "Gemini",
        "OPENROUTER" to "OpenRouter",
        "GROK" to "xAI Grok",
        "CEREBRAS" to "Cerebras",
        "GROQ" to "Groq",
        "SAMBANOVA" to "SambaNova",
        "DEEPSEEK" to "DeepSeek",
        "TOGETHER" to "Together",
        "MISTRAL" to "Mistral",
        "FIREWORKS" to "Fireworks",
        "PERPLEXITY" to "Perplexity",
        "OPENAI" to "OpenAI",
        "ANTHROPIC" to "Claude",
        "CIVITAI" to "Civitai",
        "CUSTOM" to if (isEn) "Custom / SD" else "Свой / SD"
    )

    val fieldShape = RoundedCornerShape(14.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.cardBg,
            border = BorderStroke(1.dp, palette.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.90f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isNew) {
                            if (isEn) "New Provider" else "Новый провайдер"
                        } else {
                            if (isEn) "Provider Settings" else "Настройка провайдера"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryLabel
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.elevatedBg)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isEn) "Close" else "Закрыть",
                            tint = palette.secondaryLabel,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Segmented tab control
                val tabs = if (isEn) listOf("General", "Parameters", "JSON & Test") else listOf("Основное", "Параметры", "JSON и тест")
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.elevatedBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tabs.forEachIndexed { idx, title ->
                            val selected = activeTab == idx
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.cardBg else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { activeTab = idx }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) palette.primaryLabel else palette.secondaryLabel,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable body
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        0 -> {
                            // Provider type selector
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (isEn) "Provider" else "Провайдер",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.secondaryLabel
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(providerTypes) { (type, label) ->
                                            val selected = providerType == type
                                            Surface(
                                                shape = CircleShape,
                                                color = if (selected) palette.accentFill else palette.elevatedBg,
                                                border = if (selected) null else BorderStroke(1.dp, palette.hairlineBorder),
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        providerType = type
                                                        val isDefaultName = name.isBlank() || name == "Новый провайдер" || name == "New Provider"
                                                        when (type) {
                                                            "CEREBRAS" -> {
                                                                if (isDefaultName) name = "Cerebras"
                                                                baseUrl = "https://api.cerebras.ai/v1"
                                                                model = "gpt-oss-120b"
                                                                visionModel = ""
                                                                isImageProvider = false
                                                            }
                                                            "GROK" -> {
                                                                if (isDefaultName) name = "xAI Grok"
                                                                baseUrl = "https://api.x.ai/v1"
                                                                model = "grok-2-latest"
                                                                visionModel = "grok-2-vision-1212"
                                                                isImageProvider = false
                                                            }
                                                            "GROQ" -> {
                                                                if (isDefaultName) name = "Groq"
                                                                baseUrl = "https://api.groq.com/openai/v1"
                                                                model = "llama-3.3-70b-versatile"
                                                                visionModel = "llama-3.2-11b-vision-preview"
                                                                isImageProvider = false
                                                            }
                                                            "SAMBANOVA" -> {
                                                                if (isDefaultName) name = "SambaNova"
                                                                baseUrl = "https://api.sambanova.ai/v1"
                                                                model = "Meta-Llama-3.3-70B-Instruct"
                                                                visionModel = "Llama-3.2-11B-Vision-Instruct"
                                                                isImageProvider = false
                                                            }
                                                            "DEEPSEEK" -> {
                                                                if (isDefaultName) name = "DeepSeek"
                                                                baseUrl = "https://api.deepseek.com/v1"
                                                                model = "deepseek-chat"
                                                                visionModel = "deepseek-chat"
                                                                isImageProvider = false
                                                            }
                                                            "OPENROUTER" -> {
                                                                if (isDefaultName) name = "OpenRouter"
                                                                baseUrl = "https://openrouter.ai/api/v1"
                                                                model = "google/gemma-4-26b-a4b-it:free"
                                                                visionModel = "google/gemma-4-26b-a4b-it:free"
                                                                isImageProvider = false
                                                            }
                                                            "CIVITAI" -> {
                                                                if (isDefaultName) name = "Civitai (Pony V6)"
                                                                baseUrl = "https://orchestration.civitai.com/v2/consumer"
                                                                model = "urn:air:sdxl:checkpoint:civitai:257201@290640"
                                                                isImageProvider = true
                                                                negativePrompt = "score_4, score_5, score_6, ugly, deformed, blurry, bad anatomy"
                                                                imageResolution = "832x1216"
                                                            }
                                                            "OPENAI" -> {
                                                                if (isDefaultName) name = "OpenAI"
                                                                baseUrl = "https://api.openai.com/v1"
                                                                model = "gpt-4o-mini"
                                                                isImageProvider = false
                                                            }
                                                            "ANTHROPIC" -> {
                                                                if (isDefaultName) name = "Claude"
                                                                baseUrl = "https://api.anthropic.com/v1"
                                                                model = "claude-3-5-haiku-20241022"
                                                                isImageProvider = false
                                                            }
                                                            "GEMINI" -> {
                                                                if (isDefaultName) name = "Google Gemini"
                                                                baseUrl = "https://generativelanguage.googleapis.com"
                                                                model = "gemini-3.5-flash-lite"
                                                                visionModel = "gemini-3.5-flash-lite"
                                                                isImageProvider = false
                                                            }
                                                            "CUSTOM" -> {
                                                                if (isDefaultName) name = "SD WebUI"
                                                                baseUrl = "http://192.168.1.100:7860/sdapi/v1"
                                                                isImageProvider = true
                                                            }
                                                        }
                                                    }
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) palette.onAccentFill else palette.primaryLabel,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                OutlinedTextField(
                                    value = name,
                                    onValueChange = { name = it },
                                    label = { Text(if (isEn) "Profile Name" else "Название профиля") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = fieldShape
                                )
                            }

                            item {
                                OutlinedTextField(
                                    value = baseUrl,
                                    onValueChange = { baseUrl = it },
                                    label = { Text(if (isEn) "Base Endpoint URL" else "Базовый URL эндпоинта") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = fieldShape
                                )
                            }

                            item {
                                Column {
                                    OutlinedTextField(
                                        value = apiKey,
                                        onValueChange = { apiKey = it },
                                        label = {
                                            Text(
                                                if (providerType == "CIVITAI") {
                                                    if (isEn) "Civitai API Token" else "Civitai API токен"
                                                } else {
                                                    if (isEn) "API Key" else "API-ключ"
                                                }
                                            )
                                        },
                                        singleLine = true,
                                        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                                Icon(
                                                    imageVector = if (isPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = null
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = fieldShape
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        horizontalArrangement = if (providerType == "GROK") Arrangement.SpaceBetween else Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (providerType == "GROK") {
                                            TextButton(
                                                onClick = { showGrok403Hint = !showGrok403Hint },
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = if (showGrok403Hint) {
                                                        if (isEn) "Hide 403 note" else "Скрыть про 403"
                                                    } else {
                                                        if (isEn) "Why 403 happens?" else "Почему бывает 403?"
                                                    },
                                                    fontSize = 12.sp,
                                                    color = palette.secondaryLabel
                                                )
                                            }
                                        }

                                        TextButton(
                                            onClick = {
                                                val url = when (providerType) {
                                                    "CEREBRAS" -> "https://cloud.cerebras.ai/"
                                                    "GROK" -> "https://console.x.ai/"
                                                    "OPENROUTER" -> "https://openrouter.ai/keys"
                                                    "CIVITAI" -> "https://civitai.com/user/account"
                                                    "GEMINI" -> "https://aistudio.google.com/app/apikey"
                                                    "ANTHROPIC" -> "https://console.anthropic.com/settings/keys"
                                                    else -> "https://platform.openai.com/api-keys"
                                                }
                                                try { uriHandler.openUri(url) } catch (_: Exception) {}
                                            },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp), tint = palette.accentText)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = when (providerType) {
                                                    "CEREBRAS" -> if (isEn) "Get key on Cerebras" else "Ключ на cloud.cerebras.ai"
                                                    "GROK" -> if (isEn) "Get key on xAI" else "Ключ на console.x.ai"
                                                    "OPENROUTER" -> if (isEn) "Get key on OpenRouter" else "Ключ на OpenRouter"
                                                    "CIVITAI" -> if (isEn) "Get token on Civitai" else "Токен на Civitai"
                                                    "GEMINI" -> if (isEn) "Get key in AI Studio" else "Ключ в AI Studio"
                                                    else -> if (isEn) "Get key" else "Получить ключ"
                                                },
                                                fontSize = 12.sp,
                                                color = palette.accentText
                                            )
                                        }
                                    }

                                    AnimatedVisibility(visible = providerType == "GROK" && showGrok403Hint) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = palette.elevatedBg,
                                            border = BorderStroke(1.dp, palette.hairlineBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp)
                                        ) {
                                            Text(
                                                text = if (isEn) {
                                                    "403 on xAI API usually means regional restriction, exhausted free tier, missing model access, or unverified account on console.x.ai. X Premium doesn't include API access."
                                                } else {
                                                    "Ошибка 403 у xAI обычно связана с регионом (нужен IP поддерживаемой страны), исчерпанием бесплатной квоты или верификацией на console.x.ai. Подписка X Premium доступ к API не даёт."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.secondaryLabel,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Model + remote fetch / Civitai catalog
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = model,
                                            onValueChange = { model = it },
                                            label = {
                                                Text(
                                                    if (providerType == "CIVITAI") {
                                                        if (isEn) "Civitai Model (AIR / ID)" else "Модель Civitai (AIR / ID)"
                                                    } else {
                                                        if (isEn) "Model" else "Модель"
                                                    }
                                                )
                                            },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = fieldShape
                                        )

                                        if (providerType in listOf("OPENROUTER", "GROK", "GROQ", "CEREBRAS")) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            IconButton(
                                                onClick = {
                                                    coroutineScope.launch {
                                                        isLoadingModels = true
                                                        val res = onFetchRemoteModels?.invoke(providerType, baseUrl, apiKey)
                                                            ?: if (providerType == "OPENROUTER") onFetchOpenRouterModels(apiKey) else Result.success(emptyList())
                                                        availableModels = res.getOrDefault(emptyList())
                                                        isLoadingModels = false
                                                    }
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.elevatedBg)
                                            ) {
                                                if (isLoadingModels) {
                                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                                } else {
                                                    Icon(Icons.Rounded.CloudDownload, contentDescription = if (isEn) "Fetch models" else "Загрузить модели")
                                                }
                                            }
                                        }

                                        if (providerType == "CIVITAI") {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            IconButton(
                                                onClick = { showCivitaiPicker = true },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.elevatedBg)
                                            ) {
                                                Icon(Icons.Rounded.Search, contentDescription = if (isEn) "Browse Civitai" else "Каталог Civitai")
                                            }
                                        }
                                    }

                                    // Quick model presets per provider
                                    val recommendedModels = when (providerType) {
                                        "CEREBRAS" -> listOf(
                                            "gpt-oss-120b" to "gpt-oss-120b",
                                            "llama-3.3-70b" to "llama-3.3-70b",
                                            "llama3.1-8b" to "llama3.1-8b",
                                            "qwen-2.5-coder-32b" to "qwen-2.5-coder-32b"
                                        )
                                        "GROK" -> listOf(
                                            "grok-2-latest" to "grok-2-latest",
                                            "grok-3" to "grok-3",
                                            "grok-3-mini" to "grok-3-mini",
                                            "grok-2-vision-1212" to "grok-2-vision"
                                        )
                                        "OPENROUTER" -> listOf(
                                            "google/gemma-4-26b-a4b-it:free" to "gemma-4-26b:free",
                                            "google/gemma-4-31b-it:free" to "gemma-4-31b:free",
                                            "z-ai/glm-5.2:free" to "glm-5.2:free",
                                            "openai/gpt-oss-2" to "gpt-oss-2"
                                        )
                                        "GEMINI" -> listOf(
                                            "gemini-3.5-flash-lite" to "gemini-3.5-flash-lite",
                                            "gemini-2.5-flash" to "gemini-2.5-flash",
                                            "gemini-2.5-pro" to "gemini-2.5-pro",
                                            "gemini-2.0-flash" to "gemini-2.0-flash"
                                        )
                                        "CIVITAI" -> listOf(
                                            "urn:air:sdxl:checkpoint:civitai:257201@290640" to "Pony Diffusion V6"
                                        )
                                        else -> emptyList()
                                    }

                                    if (recommendedModels.isNotEmpty()) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(recommendedModels) { (modelId, label) ->
                                                ModelChipPill(
                                                    label = label,
                                                    selected = model == modelId,
                                                    palette = palette,
                                                    onClick = {
                                                        model = modelId
                                                        if (providerType == "GEMINI" && modelId == "gemini-3.5-flash-lite") {
                                                            visionModel = modelId
                                                        }
                                                    }
                                                )
                                            }
                                            if (providerType == "CIVITAI") {
                                                item {
                                                    ModelChipPill(
                                                        label = if (isEn) "Open catalog..." else "Открыть каталог...",
                                                        selected = false,
                                                        palette = palette,
                                                        onClick = { showCivitaiPicker = true }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (availableModels.isNotEmpty() && providerType in listOf("OPENROUTER", "GROK", "GROQ", "CEREBRAS")) {
                                        Text(
                                            text = if (isEn) "Loaded models (${availableModels.size}):" else "Загруженные модели (${availableModels.size}):",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.secondaryLabel
                                        )
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(availableModels.take(25)) { m ->
                                                ModelChipPill(
                                                    label = m.substringAfter("/"),
                                                    selected = model == m,
                                                    palette = palette,
                                                    onClick = { model = m }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Vision model (optional)
                            if (providerType in listOf("OPENROUTER", "OPENAI", "GEMINI", "GROK")) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = visionModel,
                                            onValueChange = { visionModel = it },
                                            label = { Text(if (isEn) "Vision model (for photos)" else "Vision-модель (для фото)") },
                                            placeholder = { Text("google/gemini-2.0-flash-001") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = fieldShape
                                        )
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            val visionPresets = listOf(
                                                "google/gemini-2.0-flash-001" to "Gemini 2.0 Flash",
                                                "meta-llama/llama-3.2-11b-vision-instruct:free" to "Llama 3.2 Vision",
                                                "qwen/qwen-2-vl-72b-instruct" to "Qwen2-VL 72B"
                                            )
                                            items(visionPresets) { (id, label) ->
                                                ModelChipPill(
                                                    label = label,
                                                    selected = visionModel == id,
                                                    palette = palette,
                                                    onClick = { visionModel = id }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Image generation settings (Civitai / Custom SD)
                            if (providerType == "CIVITAI" || isImageProvider) {
                                item {
                                    OutlinedTextField(
                                        value = negativePrompt,
                                        onValueChange = { negativePrompt = it },
                                        label = { Text(if (isEn) "Negative Prompt" else "Негативный промпт") },
                                        minLines = 2,
                                        maxLines = 4,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = fieldShape
                                    )
                                }
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = if (isEn) "Resolution" else "Разрешение",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.secondaryLabel
                                        )
                                        val resolutions = listOf("832x1216", "1024x1024", "768x1024", "1216x832", "512x512")
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(resolutions) { res ->
                                                ModelChipPill(
                                                    label = res,
                                                    selected = imageResolution == res,
                                                    palette = palette,
                                                    onClick = { imageResolution = res }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            // Sampling & Thinking parameters
                            if (providerType != "CIVITAI" && !isImageProvider) {
                                item {
                                    SliderParamRow(
                                        label = if (isEn) "Temperature" else "Температура",
                                        valueText = String.format("%.2f", temperature),
                                        value = temperature,
                                        onValueChange = { temperature = it },
                                        valueRange = 0.1f..1.5f,
                                        steps = 27,
                                        palette = palette
                                    )
                                }
                                item {
                                    SliderParamRow(
                                        label = "Top-P",
                                        valueText = String.format("%.2f", topP),
                                        value = topP,
                                        onValueChange = { topP = it },
                                        valueRange = 0.1f..1.0f,
                                        steps = 17,
                                        palette = palette
                                    )
                                }
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isEn) "Max response tokens" else "Лимит токенов ответа",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.primaryLabel
                                            )
                                            OutlinedTextField(
                                                value = maxTokens,
                                                onValueChange = { maxTokens = it.filter { ch -> ch.isDigit() } },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.width(104.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                textStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                        Slider(
                                            value = (maxTokens.toFloatOrNull() ?: 1500f).coerceIn(64f, 16384f),
                                            onValueChange = { maxTokens = it.toInt().toString() },
                                            valueRange = 64f..16384f
                                        )
                                    }
                                }

                                // Thinking mode card (clean, no emoji)
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = palette.elevatedBg,
                                        border = BorderStroke(1.dp, palette.hairlineBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (isEn) "Reasoning (Thinking)" else "Режим размышлений",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.primaryLabel
                                                )
                                                if (thinkingMode == "disabled") {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = palette.errorColor.copy(alpha = 0.16f)
                                                    ) {
                                                        Text(
                                                            text = if (isEn) "OFF" else "ВЫКЛ",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = palette.errorColor,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            val thinkingModes = listOf(
                                                "auto" to (if (isEn) "Auto" else "Авто"),
                                                "disabled" to (if (isEn) "Off" else "Выключить"),
                                                "low" to (if (isEn) "Low" else "Низкий"),
                                                "medium" to (if (isEn) "Medium" else "Средний"),
                                                "high" to (if (isEn) "High" else "Высокий")
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                thinkingModes.forEach { (modeKey, modeLabel) ->
                                                    ModelChipPill(
                                                        label = modeLabel,
                                                        selected = thinkingMode == modeKey,
                                                        palette = palette,
                                                        onClick = { thinkingMode = modeKey }
                                                    )
                                                }
                                            }

                                            if (thinkingMode != "disabled") {
                                                OutlinedTextField(
                                                    value = thinkingBudget,
                                                    onValueChange = { thinkingBudget = it.filter { ch -> ch.isDigit() } },
                                                    label = { Text(if (isEn) "Thinking token budget (0 = auto)" else "Бюджет токенов (0 = авто)") },
                                                    placeholder = { Text("1024 / 4096") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    modifier = Modifier.fillMaxWidth(),
                                                    shape = fieldShape
                                                )
                                            }
                                        }
                                    }
                                }

                                // Advanced sampling parameters
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = topK,
                                            onValueChange = { topK = it.filter { ch -> ch.isDigit() } },
                                            label = { Text(if (isEn) "Top-K (0=auto)" else "Top-K (0=авто)") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f),
                                            shape = fieldShape
                                        )
                                        OutlinedTextField(
                                            value = seedText,
                                            onValueChange = { seedText = it.filter { ch -> ch.isDigit() || ch == '-' } },
                                            label = { Text(if (isEn) "Seed" else "Seed") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f),
                                            shape = fieldShape
                                        )
                                    }
                                }

                                item {
                                    SliderParamRow(
                                        label = "Frequency Penalty",
                                        valueText = String.format("%.2f", frequencyPenalty),
                                        value = frequencyPenalty,
                                        onValueChange = { frequencyPenalty = it },
                                        valueRange = -2.0f..2.0f,
                                        steps = 0,
                                        palette = palette
                                    )
                                }
                                item {
                                    SliderParamRow(
                                        label = "Presence Penalty",
                                        valueText = String.format("%.2f", presencePenalty),
                                        value = presencePenalty,
                                        onValueChange = { presencePenalty = it },
                                        valueRange = -2.0f..2.0f,
                                        steps = 0,
                                        palette = palette
                                    )
                                }
                                item {
                                    SliderParamRow(
                                        label = "Repetition Penalty",
                                        valueText = String.format("%.2f", repetitionPenalty),
                                        value = repetitionPenalty,
                                        onValueChange = { repetitionPenalty = it },
                                        valueRange = 0.8f..1.5f,
                                        steps = 0,
                                        palette = palette
                                    )
                                }
                                item {
                                    SliderParamRow(
                                        label = "Min-P",
                                        valueText = String.format("%.2f", minP),
                                        value = minP,
                                        onValueChange = { minP = it },
                                        valueRange = 0.0f..0.5f,
                                        steps = 0,
                                        palette = palette
                                    )
                                }
                                item {
                                    OutlinedTextField(
                                        value = stopSequences,
                                        onValueChange = { stopSequences = it },
                                        label = { Text(if (isEn) "Stop Sequences (comma separated)" else "Stop-последовательности (через запятую)") },
                                        placeholder = { Text("User:, Player:, <|eot_id|>") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = fieldShape
                                    )
                                }
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = if (isEn) "Response format" else "Формат ответа",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.secondaryLabel
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(
                                                "default" to (if (isEn) "Default" else "Стандарт"),
                                                "text" to "text",
                                                "json_object" to "json_object"
                                            ).forEach { (fmtKey, fmtLabel) ->
                                                ModelChipPill(
                                                    label = fmtLabel,
                                                    selected = responseFormatMode == fmtKey,
                                                    palette = palette,
                                                    onClick = { responseFormatMode = fmtKey }
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                item {
                                    Text(
                                        text = if (isEn) "Image providers use negative prompt and resolution in the General tab." else "Для генерации изображений основные параметры находятся на вкладке «Основное».",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.secondaryLabel
                                    )
                                }
                            }
                        }

                        else -> {
                            // Tab 2: JSON overrides & Connection Test
                            item {
                                OutlinedTextField(
                                    value = extraHeadersJson,
                                    onValueChange = { extraHeadersJson = it },
                                    label = { Text(if (isEn) "Extra HTTP Headers (JSON)" else "Доп. HTTP-заголовки (JSON)") },
                                    placeholder = { Text("{\"X-Custom-Header\": \"value\"}") },
                                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                                    minLines = 2,
                                    maxLines = 5,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = fieldShape
                                )
                            }

                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedTextField(
                                        value = extraBodyJson,
                                        onValueChange = { extraBodyJson = it },
                                        label = { Text(if (isEn) "Extra Body JSON" else "Доп. поля тела JSON (extraBodyJson)") },
                                        placeholder = { Text("{\"provider\": {\"allow_fallbacks\": true}}") },
                                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                                        minLines = 2,
                                        maxLines = 6,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = fieldShape
                                    )
                                    Text(
                                        text = if (isEn) "Set {\"field\": null} to strip a standard parameter." else "Чтобы убрать стандартное поле, передай {\"field\": null}.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.secondaryLabel
                                    )
                                }
                            }

                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedTextField(
                                        value = rawJsonTemplate,
                                        onValueChange = { rawJsonTemplate = it },
                                        label = { Text(if (isEn) "Full raw JSON template" else "Полный JSON-шаблон запроса") },
                                        placeholder = { Text(if (isEn) "Leave blank for auto-build" else "Пусто — авто-сборка") },
                                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                                        minLines = 3,
                                        maxLines = 10,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = fieldShape
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        TextButton(
                                            onClick = {
                                                val candidate = buildCurrentCandidate().copy(rawJsonTemplate = "")
                                                rawJsonTemplate = com.example.ai.engine.AiProviderEngine.buildLiveRequestPreview(candidate, forTest = false)
                                            }
                                        ) {
                                            Text(
                                                text = if (isEn) "Load current JSON" else "Загрузить текущий JSON",
                                                fontSize = 12.sp,
                                                color = palette.accentText
                                            )
                                        }
                                        if (rawJsonTemplate.isNotBlank()) {
                                            TextButton(onClick = { rawJsonTemplate = "" }) {
                                                Text(
                                                    text = if (isEn) "Reset" else "Сбросить",
                                                    fontSize = 12.sp,
                                                    color = palette.errorColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                val livePreview = remember(
                                    providerType, model, temperature, topP, maxTokens,
                                    thinkingMode, thinkingBudget, topK, frequencyPenalty,
                                    presencePenalty, repetitionPenalty, minP, seedText,
                                    stopSequences, responseFormatMode, extraBodyJson, rawJsonTemplate
                                ) {
                                    com.example.ai.engine.AiProviderEngine.buildLiveRequestPreview(
                                        buildCurrentCandidate(),
                                        forTest = false
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (isEn) "Request payload preview" else "Предпросмотр итогового JSON",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.secondaryLabel
                                    )
                                    Surface(
                                        color = if (palette.isLight) Color(0xFF141519) else Color(0xFF0A0B0E),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, palette.hairlineBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = livePreview,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = Color(0xFFD1D5DB),
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }

                            // Test configuration + button
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = palette.elevatedBg,
                                        border = BorderStroke(1.dp, palette.hairlineBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { showTestConfigSection = !showTestConfigSection },
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (isEn) "Test request parameters" else "Параметры тестового запроса",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.primaryLabel
                                                )
                                                Icon(
                                                    imageVector = if (showTestConfigSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                    contentDescription = null,
                                                    tint = palette.secondaryLabel
                                                )
                                            }
                                            AnimatedVisibility(visible = showTestConfigSection) {
                                                Column(
                                                    modifier = Modifier.padding(top = 10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    OutlinedTextField(
                                                        value = testPrompt,
                                                        onValueChange = { testPrompt = it },
                                                        label = { Text(if (isEn) "Test User Prompt" else "Тестовый промпт") },
                                                        minLines = 1,
                                                        maxLines = 4,
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = fieldShape
                                                    )
                                                    OutlinedTextField(
                                                        value = testSystemPrompt,
                                                        onValueChange = { testSystemPrompt = it },
                                                        label = { Text(if (isEn) "Test System Prompt" else "Системный промпт теста") },
                                                        minLines = 1,
                                                        maxLines = 3,
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = fieldShape
                                                    )
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        OutlinedTextField(
                                                            value = testMaxTokens,
                                                            onValueChange = { testMaxTokens = it.filter { ch -> ch.isDigit() } },
                                                            label = { Text(if (isEn) "Max tokens" else "Лимит токенов") },
                                                            singleLine = true,
                                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                            modifier = Modifier.weight(1f),
                                                            shape = fieldShape
                                                        )
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Checkbox(
                                                                checked = testStream,
                                                                onCheckedChange = { testStream = it }
                                                            )
                                                            Text("Stream", style = MaterialTheme.typography.labelSmall)
                                                        }
                                                    }
                                                    OutlinedTextField(
                                                        value = testCustomBodyJson,
                                                        onValueChange = { testCustomBodyJson = it },
                                                        label = { Text(if (isEn) "Custom test JSON" else "Кастомный JSON теста") },
                                                        placeholder = { Text("{\"temperature\": 0.1}") },
                                                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                                                        minLines = 2,
                                                        maxLines = 5,
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = fieldShape
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            coroutineScope.launch {
                                                isTesting = true
                                                testResultText = null
                                                val candidate = buildCurrentCandidate()
                                                val result = onTestConnection(candidate)
                                                testResultText = if (result.isSuccess) {
                                                    result.getOrNull()
                                                } else {
                                                    result.exceptionOrNull()?.message ?: (if (isEn) "Connection error" else "Ошибка соединения")
                                                }
                                                isTesting = false
                                            }
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.elevatedBg,
                                            contentColor = palette.primaryLabel
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                    ) {
                                        if (isTesting) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accentText)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(if (isEn) "Testing..." else "Проверка соединения...")
                                        } else {
                                            Icon(Icons.Rounded.NetworkCheck, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(if (isEn) "Test Connection" else "Проверить подключение", fontWeight = FontWeight.SemiBold)
                                        }
                                    }

                                    if (testResultText != null) {
                                        TestConnectionResultView(
                                            rawText = testResultText!!,
                                            onDismiss = { testResultText = null }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = palette.hairlineBorder)

                // Footer buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onDelete != null) {
                        TextButton(onClick = onDelete) {
                            Text(if (isEn) "Delete" else "Удалить", color = palette.errorColor)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, palette.hairlineBorder)
                        ) {
                            Text(if (isEn) "Cancel" else "Отмена", color = palette.primaryLabel)
                        }
                        Button(
                            onClick = { onSave(buildCurrentCandidate()) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentFill,
                                contentColor = palette.onAccentFill
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Text(if (isEn) "Save" else "Сохранить", maxLines = 1, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (showCivitaiPicker) {
                    CivitaiModelPickerDialog(
                        apiKey = apiKey,
                        onDismiss = { showCivitaiPicker = false },
                        onSelectModel = { selectedAir ->
                            model = selectedAir
                            showCivitaiPicker = false
                        },
                        onSearch = onSearchCivitaiModels
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelChipPill(
    label: String,
    selected: Boolean,
    palette: ProviderPalette,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (selected) palette.accentFill else palette.elevatedBg,
        border = if (selected) null else BorderStroke(1.dp, palette.hairlineBorder),
        modifier = Modifier
            .clip(CircleShape)
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) palette.onAccentFill else palette.primaryLabel,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SliderParamRow(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    palette: ProviderPalette
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = palette.primaryLabel)
            Text(valueText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = palette.accentText)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CivitaiModelPickerDialog(
    apiKey: String,
    onDismiss: () -> Unit,
    onSelectModel: (String) -> Unit,
    onSearch: suspend (String, String) -> Result<List<CivitaiModelItem>>
) {
    var searchQuery by remember { mutableStateOf("") }
    var modelsList by remember { mutableStateOf<List<CivitaiModelItem>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    val isEn = com.example.util.LocalAppLanguage.current.equals("en", ignoreCase = true)
    val palette = rememberProviderPalette()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        isSearching = true
        val res = onSearch("Pony", apiKey)
        modelsList = res.getOrDefault(emptyList())
        isSearching = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.cardBg,
            border = BorderStroke(1.dp, palette.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.84f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEn) "Civitai Models" else "Модели Civitai",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryLabel
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.elevatedBg)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = if (isEn) "Close" else "Закрыть", tint = palette.secondaryLabel, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(if (isEn) "Search: Pony, Anime, Realistic..." else "Поиск: Pony, Anime, Realistic...") },
                    singleLine = true,
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = {
                                coroutineScope.launch {
                                    isSearching = true
                                    val res = onSearch(searchQuery.ifBlank { "Pony" }, apiKey)
                                    modelsList = res.getOrDefault(emptyList())
                                    isSearching = false
                                }
                            }) {
                                Icon(Icons.Rounded.Search, contentDescription = if (isEn) "Search" else "Поиск")
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (isSearching) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(modelsList) { item ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.elevatedBg,
                                border = BorderStroke(1.dp, palette.hairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.primaryLabel
                                    )
                                    if (item.description.isNotBlank()) {
                                        Text(
                                            text = item.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = palette.secondaryLabel
                                        )
                                    }

                                    item.versions.forEach { version ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = palette.cardBg,
                                            border = BorderStroke(1.dp, palette.hairlineBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onSelectModel(version.air) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = version.name,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = palette.primaryLabel
                                                    )
                                                    Text(
                                                        text = "${version.baseModel} · ${version.air}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 11.sp,
                                                        color = palette.secondaryLabel,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Rounded.ChevronRight,
                                                    contentDescription = null,
                                                    tint = palette.secondaryLabel,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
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
fun TestConnectionResultView(
    rawText: String,
    onDismiss: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val isEn = com.example.util.LocalAppLanguage.current.equals("en", ignoreCase = true)
    val palette = rememberProviderPalette()
    var showRawDetails by remember { mutableStateOf(false) }

    val isSuccess = rawText.contains("--- RESULT_STATUS: SUCCESS ---")

    fun extractBetween(startTag: String, endTag: String): String? {
        val sIdx = rawText.indexOf(startTag)
        if (sIdx == -1) return null
        val afterStart = sIdx + startTag.length
        val eIdx = rawText.indexOf(endTag, afterStart)
        if (eIdx == -1) return null
        return rawText.substring(afterStart, eIdx).trim()
    }

    fun extractLine(tag: String): String? {
        val sIdx = rawText.indexOf(tag)
        if (sIdx == -1) return null
        val afterStart = sIdx + tag.length
        val lineEnd = rawText.indexOf("\n", afterStart)
        val value = if (lineEnd == -1) rawText.substring(afterStart) else rawText.substring(afterStart, lineEnd)
        return value.trimEnd('-').trim()
    }

    val status = extractLine("--- STATUS: ") ?: if (isSuccess) (if (isEn) "HTTP 200 OK" else "Подключение успешно (HTTP 200)") else (if (isEn) "Connection error" else "Ошибка соединения")
    val durationMs = extractLine("--- DURATION_MS: ")
    val endpoint = extractLine("--- ENDPOINT: ")
    val model = extractLine("--- MODEL: ")
    val summary = extractLine("--- SUMMARY: ") ?: ""
    val advice = extractBetween("--- ADVICE_START ---", "--- ADVICE_END ---")
    val requestJson = extractBetween("--- REQUEST_JSON_START ---", "--- REQUEST_JSON_END ---")
    val responseJson = extractBetween("--- RESPONSE_JSON_START ---", "--- RESPONSE_JSON_END ---")

    val accent = if (isSuccess) palette.accentText else palette.errorColor

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.elevatedBg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isSuccess) {
                            if (isEn) "Connection successful" else "Подключение успешно"
                        } else {
                            if (isEn) "Connection failed" else "Ошибка подключения"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.secondaryLabel, modifier = Modifier.size(16.dp))
                }
            }

            Text(
                text = buildString {
                    append(status)
                    if (!durationMs.isNullOrBlank()) append(" · ${durationMs} ms")
                    if (!model.isNullOrBlank()) append(" · $model")
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.primaryLabel
            )

            if (summary.isNotBlank()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel
                )
            }

            if (!advice.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.cardBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = advice,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.primaryLabel,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { showRawDetails = !showRawDetails },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (showRawDetails) {
                            if (isEn) "Hide details" else "Скрыть детали"
                        } else {
                            if (isEn) "Show details & JSON" else "Показать детали и JSON"
                        },
                        fontSize = 12.sp,
                        color = palette.accentText
                    )
                }

                TextButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(rawText))
                        Toast.makeText(context, if (isEn) "Copied" else "Лог скопирован", Toast.LENGTH_SHORT).show()
                    },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = palette.secondaryLabel)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isEn) "Copy log" else "Копировать", fontSize = 12.sp, color = palette.secondaryLabel)
                }
            }

            AnimatedVisibility(visible = showRawDetails) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!endpoint.isNullOrBlank()) {
                        Text(
                            text = endpoint,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryLabel
                        )
                    }
                    if (!requestJson.isNullOrBlank()) {
                        JsonLogBox(
                            title = if (isEn) "Request JSON" else "Отправленный JSON",
                            content = requestJson,
                            palette = palette,
                            onCopy = {
                                clipboardManager.setText(AnnotatedString(requestJson))
                                Toast.makeText(context, if (isEn) "Copied" else "Скопировано", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                    if (!responseJson.isNullOrBlank()) {
                        JsonLogBox(
                            title = if (isEn) "Response JSON" else "Полученный JSON",
                            content = responseJson,
                            palette = palette,
                            onCopy = {
                                clipboardManager.setText(AnnotatedString(responseJson))
                                Toast.makeText(context, if (isEn) "Copied" else "Скопировано", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                    if (requestJson.isNullOrBlank() && responseJson.isNullOrBlank()) {
                        JsonLogBox(
                            title = if (isEn) "Raw output" else "Ответ",
                            content = rawText,
                            palette = palette,
                            onCopy = {
                                clipboardManager.setText(AnnotatedString(rawText))
                                Toast.makeText(context, if (isEn) "Copied" else "Скопировано", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JsonLogBox(
    title: String,
    content: String,
    palette: ProviderPalette,
    onCopy: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = palette.secondaryLabel)
            Text(
                text = "Copy",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accentText,
                modifier = Modifier.clickable { onCopy() }
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (palette.isLight) Color(0xFF141519) else Color(0xFF0A0B0E), RoundedCornerShape(10.dp))
                .padding(10.dp)
                .horizontalScroll(rememberScrollState())
        ) {
            Text(
                text = content,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = Color(0xFFD1D5DB)
            )
        }
    }
}
