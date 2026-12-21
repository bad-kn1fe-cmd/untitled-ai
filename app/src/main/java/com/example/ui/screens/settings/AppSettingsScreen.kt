package com.example.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import com.example.ui.components.motionBlurOnScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ai.engine.RoleplayPresets
import com.example.ai.engine.RoleplayPromptBuilder
import com.example.ui.studio.studioElement
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import com.example.data.datastore.UserSettings
import com.example.ui.components.*
import com.example.ui.components.AppLogo
import com.example.ui.components.ParallaxChatWallpaper
import com.example.ui.components.WallpaperPresetsList
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.example.ui.theme.AccentButtonTextDark
import com.example.ui.theme.AccentPresetDetails
import com.example.ui.theme.AccentPresets
import com.example.ui.theme.AvailableBaseFonts
import com.example.ui.theme.FontHelper
import com.example.ui.studio.StudioLayoutManager
import com.example.util.AppStrings
import com.example.util.LanguagePackInfo
import kotlinx.coroutines.launch

data class SettingsTabItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badge: String? = null
)

private fun localizeAccentName(name: String, isEn: Boolean): String {
    if (!isEn) return name
    return name
}

private data class HubCategoryItem(
    val id: Int,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val isExternalNav: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSettingsScreen(
    settings: UserSettings,
    onUpdateSettings: (UserSettings) -> Unit,
    onOpenBackup: () -> Unit,
    onOpenProviders: () -> Unit,
    providers: List<com.example.data.local.entity.AiProviderProfileEntity> = emptyList(),
    activePersona: com.example.data.local.entity.UserPersonaEntity? = null,
    onOpenPersonas: () -> Unit = {},
    onOpenStudioMode: () -> Unit = {},
    onOpenGeminiDebug: () -> Unit = {},
    onOpenVerityGame: (() -> Unit)? = null,
    onOpenPlugins: () -> Unit = {},
    onOpenDeveloperSettings: () -> Unit = {},
    isNewYearActive: Boolean = false,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isEn = com.example.util.LocalAppLanguage.current.equals("en", ignoreCase = true)
    val isFemboy = com.example.util.LocalAppLanguage.current.equals("femboy", ignoreCase = true)
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val isScrolling by remember { derivedStateOf { listState.isScrollInProgress } }
    var showLocalVerityDialog by remember { mutableStateOf(false) }
    var showAndroid11EasterEgg by remember { mutableStateOf(false) }
    var versionTapCount by remember { mutableIntStateOf(0) }
    var lastVersionTapTime by remember { mutableLongStateOf(0L) }

    val launchVerityGame: () -> Unit = {
        if (onOpenVerityGame != null) {
            onOpenVerityGame()
        } else {
            showLocalVerityDialog = true
        }
    }

    if (showLocalVerityDialog) {
        VerityCareGameDialog(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onDismiss = { showLocalVerityDialog = false }
        )
    }

    if (showAndroid11EasterEgg) {
        com.example.ui.components.Android11EasterEggDialog(
            onDismiss = { showAndroid11EasterEgg = false }
        )
    }

    val isGeminiMain = remember(providers, settings.defaultTextProviderId) {
        val defaultTextProfile = providers.find { it.isDefaultText }
        (defaultTextProfile != null && defaultTextProfile.providerType.equals("GEMINI", ignoreCase = true)) ||
                (providers.find { it.id == settings.defaultTextProviderId }?.providerType.equals("GEMINI", ignoreCase = true)) ||
                (providers.none { it.isDefaultText } && settings.defaultTextProviderId == null && providers.any { it.providerType.equals("GEMINI", ignoreCase = true) })
    }

    val customWallpapers = remember(settings.customWallpapersJson) {
        settings.getCustomWallpapersList()
    }

    val geminiExtra = if (isGeminiMain) 1 else 0
    val accountStartIndex = 1
    val appearanceStartIndex = 3
    val chatsWallpapersStartIndex = 8
    val aiProvidersStartIndex = 15
    val behaviorStartIndex = 18 + geminiExtra
    val pluginsStartIndex = 24 + geminiExtra
    val aboutStartIndex = 26 + geminiExtra

    val ultraLazyCategoryMode = settings.settingsCategoryIsolationMode
    var selectedCategoryTab by remember { mutableIntStateOf(0) }
    var clickedTabOverride by remember { mutableStateOf<Int?>(null) }

    val activeTabByScroll by remember(ultraLazyCategoryMode, selectedCategoryTab, appearanceStartIndex, chatsWallpapersStartIndex, aiProvidersStartIndex, behaviorStartIndex, pluginsStartIndex, aboutStartIndex) {
        derivedStateOf {
            if (ultraLazyCategoryMode) {
                selectedCategoryTab
            } else {
                val firstVisible = listState.firstVisibleItemIndex
                val canScrollForward = listState.canScrollForward
                when {
                    !canScrollForward && firstVisible >= pluginsStartIndex -> 6
                    firstVisible >= aboutStartIndex -> 6
                    firstVisible >= pluginsStartIndex -> 5
                    firstVisible >= behaviorStartIndex -> 4
                    firstVisible >= aiProvidersStartIndex -> 3
                    firstVisible >= chatsWallpapersStartIndex -> 2
                    firstVisible >= appearanceStartIndex -> 1
                    else -> 0
                }
            }
        }
    }
    LaunchedEffect(listState.isScrollInProgress) {
        if (!ultraLazyCategoryMode && listState.isScrollInProgress && clickedTabOverride != null) {
            clickedTabOverride = null
        }
    }

    val settingsTabs = remember(isEn) {
        listOf(
            SettingsTabItem(if (isEn) "Data" else "Данные", if (isEn) "Sync & Backup" else "Синк & бэкап", Icons.Default.CloudQueue),
            SettingsTabItem(if (isEn) "Appearance" else "Оформление", if (isEn) "Themes & Glass" else "Темы & стекло", Icons.Default.Palette),
            SettingsTabItem(if (isEn) "Chats" else "Чаты", if (isEn) "Style & Wallpapers" else "Стиль & обои", Icons.Default.Wallpaper),
            SettingsTabItem(if (isEn) "AI & Providers" else "ИИ и провайдеры", if (isEn) "API & Safety" else "API & NSFW", Icons.Default.Psychology),
            SettingsTabItem(if (isEn) "Behavior" else "Поведение", if (isEn) "Prompt & memory" else "Промпт & память", Icons.Default.Forum, badge = "AI"),
            SettingsTabItem(if (isEn) "Plugins" else "Плагины", if (isEn) "Mods & Lua" else "Моды & Lua", Icons.Default.Extension),
            SettingsTabItem(if (isEn) "About" else "О приложении", if (isEn) "Version & Updates" else "Версия & апдейт", Icons.Default.Info)
        )
    }
    val isVaultHub = settings.uiVariant == "vault_hub"
    var vaultHubSection by rememberSaveable { mutableStateOf<Int?>(null) }

    BackHandler(enabled = isVaultHub && vaultHubSection != null) {
        vaultHubSection = null
    }

    var showCustomHexDialog by remember { mutableStateOf(false) }
    var showDefaultPromptDialog by remember { mutableStateOf(false) }
    var showDownloadPromptConfirmDialog by remember { mutableStateOf(false) }
    var isDownloadingPrompt by remember { mutableStateOf(false) }
    var showFrameRepositoryDialog by remember { mutableStateOf(false) }
    var showFeaturesDialog by remember { mutableStateOf(false) }
    var appearanceSubTab by rememberSaveable { mutableStateOf("themes") }
    if (appearanceSubTab !in listOf("themes", "glass", "elements", "effects")) {
        appearanceSubTab = "themes"
    }


    val customWallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = com.example.util.ImageStorageHelper.saveWallpaperFile(context, uri)
            if (savedPath != null) {
                val updated = settings.withAddedCustomWallpaper(savedPath)
                onUpdateSettings(updated)
            }
        }
    }

    val fontFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val res = FontHelper.importCustomFont(context, uri)
            if (res != null) {
                onUpdateSettings(
                    settings.copy(
                        fontFamilyChoice = "custom",
                        customFontPath = res.first,
                        customFontName = res.second
                    )
                )
                Toast.makeText(context, "Шрифт «${res.second}» успешно загружен!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val liveVideoWallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = com.example.util.ImageStorageHelper.saveWallpaperFile(context, uri) ?: uri.toString()
            onUpdateSettings(
                settings.copy(
                    liveVideoWallpaperUri = savedPath,
                    liveVideoWallpaperEnabled = true
                )
            )
            Toast.makeText(context, "Живые видео-обои установлены!", Toast.LENGTH_SHORT).show()
        }
    }

    val customAppBackgroundPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = com.example.util.ImageStorageHelper.saveWallpaperFile(context, uri) ?: uri.toString()
            onUpdateSettings(
                settings.copy(
                    appThemeBackgroundPreset = "custom",
                    appCustomBackgroundUri = savedPath
                )
            )
            Toast.makeText(context, "Фон приложения установлен!", Toast.LENGTH_SHORT).show()
        }
    }

    if (showFrameRepositoryDialog) {
        UserFrameRepositoryDialog(
            userAvatarUri = "",
            currentSelectedFrameUri = settings.userActiveFrameUri,
            rawFramesJson = settings.userFramesJson,
            onDismiss = { showFrameRepositoryDialog = false },
            onSelectFrame = { selectedUri ->
                onUpdateSettings(settings.copy(userActiveFrameUri = selectedUri))
                showFrameRepositoryDialog = false
            },
            onSaveFramesJson = { updatedJson ->
                onUpdateSettings(settings.copy(userFramesJson = updatedJson))
            }
        )
    }

    val cs = MaterialTheme.colorScheme
    val isLight = cs.background.luminance() > 0.5f
    val screenBg = if (isLight) Color(0xFFF2F2F7) else cs.background
    val cardBg = if (isLight) Color.White else cs.surface
    val elevatedBg = if (isLight) Color(0xFFE5E5EA).copy(alpha = 0.72f) else cs.surfaceVariant.copy(alpha = 0.55f)
    val hairlineBorder = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.09f)
    val primaryLabel = if (isLight) Color(0xFF111827) else cs.onBackground
    val secondaryLabel = if (isLight) Color(0xFF4B5563) else Color(0xFF9CA3AF)
    val rawPrimary = cs.primary
    val accentText = if (isLight && rawPrimary.luminance() > 0.34f) lerp(rawPrimary, Color(0xFF09090B), 0.60f) else rawPrimary
    val accentFill = if (isLight && rawPrimary.luminance() > 0.38f) lerp(rawPrimary, Color(0xFF18181B), 0.54f) else rawPrimary
    val onAccentFill = if (accentFill.luminance() > 0.42f) Color(0xFF09090B) else Color.White

    val density = LocalDensity.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerHeightDp = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else statusBarTop + 60.dp

    val settingsDialogBackdrop = rememberLayerBackdrop()

    Surface(
        color = screenBg,
        contentColor = primaryLabel,
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(settingsDialogBackdrop)
            ) {
            // Subtle atmospheric radial glow in theme accent
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val glowColor = accentFill.copy(alpha = if (isLight) 0.10f else 0.14f)
                        val brush = Brush.radialGradient(
                            colors = listOf(glowColor, Color.Transparent),
                            center = Offset(size.width * 0.5f, 0f),
                            radius = size.width * 0.95f
                        )
                        onDrawBehind { drawRect(brush) }
                    }
            )

        if (isVaultHub && vaultHubSection == null) {
            // Authentic iOS InsetGrouped Settings Landing
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = headerHeightDp + 10.dp,
                        bottom = 128.dp + navBarBottom
                    ),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. Persona Header Row (iOS Apple ID style: no border, 14dp radius)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenPersonas() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            AvatarImage(
                                uri = activePersona?.avatarUri ?: "drawable://avatar_app_dark",
                                contentDescription = activePersona?.name ?: "Persona",
                                size = 54.dp,
                                frameUri = activePersona?.avatarFrameUri ?: settings.userActiveFrameUri
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                val defaultPersonaTitle = if (isEn) "Your Persona" else "Ваша персона"
                                val fallbackPersonaTitle = if (isEn) "Main Persona" else "Основная персона"
                                Text(
                                    text = activePersona?.name?.ifBlank { fallbackPersonaTitle } ?: defaultPersonaTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                val ageStr = if (activePersona != null && activePersona.age > 0) "${activePersona.age} ${if (isEn) "y/o" else "лет"}" else ""
                                val genderStr = activePersona?.gender?.ifBlank { null } ?: (if (isEn) "Persona" else "Персона")
                                val descStr = activePersona?.shortDescription?.ifBlank { null }
                                    ?: listOf(genderStr, ageStr).filter { it.isNotBlank() }.joinToString(", ")
                                Text(
                                    text = descStr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = secondaryLabel.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // 2. Category Menu Groups (iOS InsetGrouped with soft pastel indie accents)
                val cBlue = if (isLight) Color(0xFF0284C7) else Color(0xFF7DD3FC)
                val cPurple = if (isLight) Color(0xFF7C3AED) else Color(0xFFC4B5FD)
                val cPink = if (isLight) Color(0xFFDB2777) else Color(0xFFF9A8D4)
                val cGreen = if (isLight) Color(0xFF059669) else Color(0xFF6EE7B7)
                val cAmber = if (isLight) Color(0xFFD97706) else Color(0xFFFCD34D)
                val cIndigo = if (isLight) Color(0xFF4F46E5) else Color(0xFFA5B4FC)
                val cTeal = if (isLight) Color(0xFF0D9488) else Color(0xFF5EEAD4)

                val group1 = listOf(
                    HubCategoryItem(
                        id = 0,
                        title = if (isEn) "Data" else "Данные",
                        subtitle = "",
                        icon = Icons.Rounded.CloudQueue,
                        accentColor = cBlue
                    )
                )
                val group2 = listOf(
                    HubCategoryItem(
                        id = 1,
                        title = if (isEn) "Appearance" else "Оформление",
                        subtitle = "",
                        icon = Icons.Rounded.Palette,
                        accentColor = cPurple
                    ),
                    HubCategoryItem(
                        id = 2,
                        title = if (isEn) "Chats" else "Чаты",
                        subtitle = "",
                        icon = Icons.Rounded.ChatBubbleOutline,
                        accentColor = cPink
                    ),
                    HubCategoryItem(
                        id = 3,
                        title = if (isEn) "AI & Providers" else "ИИ и Провайдеры",
                        subtitle = "",
                        icon = Icons.Rounded.Psychology,
                        accentColor = cGreen
                    ),
                    HubCategoryItem(
                        id = 4,
                        title = if (isEn) "Behavior" else "Поведение",
                        subtitle = "",
                        icon = Icons.Rounded.Tune,
                        accentColor = cAmber
                    ),
                    HubCategoryItem(
                        id = 5,
                        title = if (isEn) "Plugins" else "Плагины",
                        subtitle = "",
                        icon = Icons.Rounded.Extension,
                        accentColor = cIndigo
                    )
                )
                val group3 = listOf(
                    HubCategoryItem(
                        id = 6,
                        title = if (isEn) "About" else "О приложении",
                        subtitle = "",
                        icon = Icons.Rounded.Info,
                        accentColor = cTeal
                    )
                ) + if (settings.developerSettingsUnlocked) {
                    listOf(
                        HubCategoryItem(
                            id = 99,
                            title = if (isEn) "Developer Settings" else "Настройки разработчика",
                            subtitle = "",
                            icon = Icons.Rounded.Code,
                            accentColor = cGreen,
                            isExternalNav = true
                        )
                    )
                } else emptyList()

                listOf(group1, group2, group3).forEach { group ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            group.forEachIndexed { idx, cat ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (cat.id == 99) {
                                                onOpenDeveloperSettings()
                                            } else if (cat.isExternalNav) {
                                                onOpenProviders()
                                            } else {
                                                vaultHubSection = cat.id
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(29.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(cat.accentColor.copy(alpha = if (isLight) 0.14f else 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = cat.icon,
                                                contentDescription = null,
                                                tint = cat.accentColor,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(13.dp))
                                        Text(
                                            text = cat.title,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                            fontWeight = FontWeight.Normal,
                                            color = primaryLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = secondaryLabel.copy(alpha = 0.55f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (idx < group.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = hairlineBorder,
                                        modifier = Modifier.padding(start = 58.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Warm indie footer
                Text(
                    text = if (isEn) {
                        "Untitled · indie roleplay engine, crafted with care"
                    } else {
                        "Untitled · инди-движок для живых историй"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = secondaryLabel.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                if (!isVaultHub) {
                    // Left Navigation Rail / Vertical Tabs for Classic Mode
                    Surface(
                        modifier = Modifier
                            .studioElement("settings_category_nav")
                            .width(82.dp)
                            .fillMaxHeight(),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = headerHeightDp + 8.dp, bottom = 128.dp + navBarBottom, start = 4.dp, end = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            settingsTabs.forEachIndexed { index, tabItem ->
                                val isSelected = if (ultraLazyCategoryMode) selectedCategoryTab == index else (clickedTabOverride ?: activeTabByScroll) == index
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedCategoryTab = index
                                            clickedTabOverride = index
                                            if (ultraLazyCategoryMode) {
                                                coroutineScope.launch {
                                                    listState.scrollToItem(0, 0)
                                                }
                                            } else {
                                                val targetIndex = when (index) {
                                                    0 -> accountStartIndex
                                                    1 -> appearanceStartIndex
                                                    2 -> chatsWallpapersStartIndex
                                                    3 -> aiProvidersStartIndex
                                                    4 -> behaviorStartIndex
                                                    5 -> pluginsStartIndex
                                                    6 -> aboutStartIndex
                                                    else -> 0
                                                }
                                                coroutineScope.launch {
                                                    listState.scrollToItem(targetIndex, 0)
                                                }
                                            }
                                        },
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .padding(vertical = 8.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(contentAlignment = Alignment.TopEnd) {
                                            Icon(
                                                imageVector = tabItem.icon,
                                                contentDescription = tabItem.title,
                                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            if (tabItem.badge != null) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.offset(x = 8.dp, y = (-4).dp)
                                                ) {
                                                    Text(
                                                        text = tabItem.badge,
                                                        fontSize = 7.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = tabItem.title,
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                            maxLines = 2,
                                            lineHeight = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .motionBlurOnScroll(settings.pluginMotionBlurEnabled, listState, settings.pluginMotionBlurIntensity),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = headerHeightDp + 10.dp, bottom = 128.dp + navBarBottom),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Persona Header Card (only in classic mode; VaultHub already has it on root landing)
                if (!isVaultHub) {
                item(key = "persona_profile_header") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenPersonas() }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                AvatarImage(
                                    uri = activePersona?.avatarUri ?: "drawable://avatar_app_dark",
                                    contentDescription = activePersona?.name ?: "Персона",
                                    size = 56.dp,
                                    frameUri = activePersona?.avatarFrameUri ?: ""
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(18.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = "Сменить персону",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(2.5.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val defaultPersonaTitle = if (isEn) "Your Persona" else "Ваша персона"
                                    val fallbackPersonaTitle = if (isEn) "Main Persona" else "Основная персона"
                                    Text(
                                        text = activePersona?.name?.ifBlank { fallbackPersonaTitle } ?: defaultPersonaTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = if (isEn) "PERSONA" else "ПЕРСОНА",
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                val defaultGender = if (isEn) "Persona" else "Персона"
                                val defaultAgeUnit = if (isEn) "y/o" else "лет"
                                val defaultHint = if (isEn) "Tap to configure persona profile..." else "Нажмите, чтобы настроить профиль персоны"
                                val personaDesc = activePersona?.shortDescription?.ifBlank { null }
                                    ?: if (activePersona != null && activePersona.age > 0) "${activePersona.gender.ifBlank { defaultGender }}, ${activePersona.age} $defaultAgeUnit"
                                    else defaultHint
                                Text(
                                    text = personaDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Настроить персону",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                }

                val activeCategorySection: Int? = if (isVaultHub) vaultHubSection else (if (settings.settingsCategoryIsolationMode) selectedCategoryTab else null)

                // 0. Данные (Аккаунт, Синхронизация и Бэкапы)
                if (activeCategorySection == null || activeCategorySection == 0) {
                    item(key = "section_account") {
                        AccountSettingsSection(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings,
                            isEn = isEn,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cardBg,
                            modifier = Modifier
                                .studioElement("settings_backup_card")
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenBackup() }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(29.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(elevatedBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Backup,
                                            contentDescription = null,
                                            tint = primaryLabel,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Text(
                                        text = if (isEn) "Backups & ZIP Export" else "Резервные копии и экспорт ZIP",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp),
                                        color = primaryLabel
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = secondaryLabel.copy(alpha = 0.55f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                }

                // 1. Оформление и Интерфейс (4 подвкладки: Темы и цвета, Стекло и анимации, Элементы и язык, Атмосфера и эффекты)
                if (activeCategorySection == null || activeCategorySection == 1) {
                    item(key = "appearance_subtabs") {
                        val subTabs = listOf(
                            "themes" to (if (isEn) "Themes" else "Темы"),
                            "glass" to (if (isEn) "Glass" else "Стекло"),
                            "elements" to (if (isEn) "Elements" else "Элементы"),
                            "effects" to (if (isEn) "Effects" else "Эффекты")
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = elevatedBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                subTabs.forEach { (key, label) ->
                                    val selected = appearanceSubTab == key
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) cardBg else Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { appearanceSubTab = key }
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) primaryLabel else secondaryLabel,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (appearanceSubTab == "themes") {
                item(key = "section_appearance") {
                    Text(
                        text = if (isEn) "LAYOUT" else "ИНТЕРФЕЙС",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = secondaryLabel,
                        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val variants = listOf(
                                Triple("classic", if (isEn) "Classic Messenger" else "Классический мессенджер", if (isEn) "Tabs and list view" else "Вкладки и список диалогов"),
                                Triple("vault_hub", if (isEn) "New Untitled" else "Новый Untitled", if (isEn) "Showcase hub and floating bar" else "Витрина ботов и плавающий бар")
                            )
                            variants.forEachIndexed { idx, (id, title, desc) ->
                                val isSelected = settings.uiVariant == id || (id == "classic" && settings.uiVariant != "vault_hub")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onUpdateSettings(settings.copy(uiVariant = id)) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp),
                                            fontWeight = FontWeight.Medium,
                                            color = primaryLabel
                                        )
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = secondaryLabel
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = accentText,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                if (idx < variants.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = hairlineBorder,
                                        modifier = Modifier.padding(start = 16.dp)
                                    )
                                }
                            }

                            if (settings.uiVariant == "vault_hub") {
                                HorizontalDivider(thickness = 0.5.dp, color = hairlineBorder)
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (isEn) "Start screen" else "Стартовая вкладка",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = secondaryLabel
                                    )
                                    val startTabs = listOf(
                                        "general" to if (isEn) "General" else "Общее",
                                        "chats" to if (isEn) "Chats" else "Чаты"
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = elevatedBg,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(3.dp),
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            startTabs.forEach { (tabId, label) ->
                                                val isSelected = settings.vaultHubStartTab == tabId
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isSelected) cardBg else Color.Transparent,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { onUpdateSettings(settings.copy(vaultHubStartTab = tabId)) }
                                                ) {
                                                    Box(
                                                        modifier = Modifier.padding(vertical = 7.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                            color = if (isSelected) primaryLabel else secondaryLabel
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


                // 3. Theme and Background Styling
                item {
                    Text(
                        text = if (isEn) "THEME" else "ТЕМА ФОНА",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = secondaryLabel,
                        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        modifier = Modifier
                            .studioElement("settings_theme_card")
                            .fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            // Theme cards grid
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                com.example.ui.theme.AvailableThemes.chunked(2).forEach { rowThemes ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowThemes.forEach { themeOption ->
                                            val isSelected = settings.themeMode == themeOption.id ||
                                                (themeOption.id == "graphite" && (settings.themeMode == "dark" || settings.themeMode == "system"))
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = themeOption.previewSurface,
                                                border = BorderStroke(
                                                    width = if (isSelected) 2.dp else 0.5.dp,
                                                    color = if (isSelected) accentFill else Color.White.copy(alpha = 0.12f)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        onUpdateSettings(settings.copy(themeMode = themeOption.id))
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(22.dp)
                                                            .clip(CircleShape)
                                                            .background(themeOption.previewBg)
                                                            .border(1.5.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(9.dp)
                                                                .clip(CircleShape)
                                                                .background(themeOption.previewSurface)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = themeOption.name,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = Color(0xFFF4F4F5),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = null,
                                                            tint = accentFill,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (rowThemes.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                        item {
                            Column(
                                modifier = Modifier
                                    .studioElement("settings_accent_card")
                                    .fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(if (isEn) "Accent Color Palette" else "Палитра акцентных цветов", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(if (isEn) "Select UI accent or set custom HEX code" else "Выберите акцент интерфейса или задайте свой HEX код", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    FilledTonalButton(
                                        onClick = { showCustomHexDialog = true },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.Colorize, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("HEX", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                val selectedPreset = AccentPresetDetails.find { it.colorLong == settings.accentColorLong }
                                if (selectedPreset != null) {
                                    Text(
                                        text = "${selectedPreset.name} · ${if (isEn) selectedPreset.noteEn else selectedPreset.noteRu}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                }

                                // 10 clean accent swatches in 2 symmetrical rows of 5
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    AccentPresetDetails.chunked(5).forEach { rowPresets ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            rowPresets.forEach { preset ->
                                                val isSelected = settings.accentColorLong == preset.colorLong
                                                val localizedName = localizeAccentName(preset.name, isEn)
                                                val swatchColor = Color(preset.colorLong)
                                                val checkTint = if (swatchColor.red * 0.299 + swatchColor.green * 0.587 + swatchColor.blue * 0.114 > 0.55) {
                                                    Color(preset.buttonTextLong)
                                                } else {
                                                    Color.White
                                                }
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable { onUpdateSettings(settings.copy(accentColorLong = preset.colorLong)) }
                                                        .padding(vertical = 4.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(38.dp)
                                                            .clip(CircleShape)
                                                            .background(swatchColor)
                                                            .then(
                                                                if (isSelected) Modifier.border(
                                                                    BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface),
                                                                    CircleShape
                                                                ) else Modifier
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (isSelected) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = null,
                                                                tint = checkTint,
                                                                modifier = Modifier.size(19.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = localizedName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 10.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                            if (rowPresets.size < 5) {
                                                repeat(5 - rowPresets.size) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        }

                        // Adaptive Accent Tinting for Avatars & Banners
                        item(key = "section_appearance_tinting") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text(
                                                text = if (isFemboy) "🎨 Тонирование аватарок под цвет темы" else if (isEn) "Adaptive Accent Tinting" else "Тонирование аватарок под цвет темы",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = if (isFemboy) "Аватарки ботиков, баннеры и рамочки слегка подкрашиваются в цвет выбранной темы (uwu)" else if (isEn) "Slightly tints bot avatars, banners, and frames in your active theme accent color" else "Аватарки ботов, баннеры и рамки слегка подкрашиваются в выбранный акцентный цвет темы",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${(settings.accentTintIntensity * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Slider(
                                        value = settings.accentTintIntensity,
                                        onValueChange = { onUpdateSettings(settings.copy(accentTintIntensity = it)) },
                                        valueRange = 0.0f..0.40f,
                                        steps = 7
                                    )

                                    // Live Interactive Preview of Tinting
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AvatarImage(
                                                uri = activePersona?.avatarUri ?: "drawable://avatar_app_dark",
                                                contentDescription = null,
                                                size = 48.dp,
                                                accentTintIntensity = settings.accentTintIntensity,
                                                accentColor = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = if (isFemboy) "Предпросмотр тонирования (uwu)" else if (isEn) "Tinting Live Preview" else "Предпросмотр тонирования",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = if (isEn) "Live theme accent overlay effect" else "Наглядный эффект подкраски под тему",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                    } else if (appearanceSubTab == "glass") {
                item(key = "section_appearance_glass") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // 🔮 TRANSPARENCY & LIQUID GLASS CONTROLS
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(if (isEn) "Interface Transparency" else "Прозрачность интерфейса", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(
                                            if (isEn) "Elegant translucency and frosted glass effect for dialogues and panels" else "Элегантная полупрозрачность и матовый эффект для диалогов и панелей",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Switch(
                                    checked = settings.glassmorphismEnabled,
                                    onCheckedChange = { onUpdateSettings(settings.copy(glassmorphismEnabled = it)) }
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // 💧 LIQUID GLASS ENGINE TOGGLE (AndroidLiquidGlass / Backdrop)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.BlurOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            if (isEn) "Liquid Glass Interface" else "Интерфейс Liquid Glass",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            if (isEn) "Real-time backdrop blur, lens refraction and specular rim highlights (Android 12+ / 13+)"
                                            else "Живое размытие фона, преломление линзы и блики граней (Android 12+ / 13+)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Switch(
                                    checked = settings.liquidGlassEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateSettings(
                                            settings.copy(
                                                liquidGlassEnabled = enabled,
                                                glassmorphismEnabled = if (enabled) true else settings.glassmorphismEnabled
                                            )
                                        )
                                    }
                                )
                            }

                            if (settings.glassmorphismEnabled || settings.liquidGlassEnabled) {
                                Spacer(modifier = Modifier.height(12.dp))

                                // ✨ REAL-TIME INTERACTIVE LIQUID GLASS / TRANSPARENCY LIVE PREVIEW CARD
                                val previewBackdrop = rememberLayerBackdrop()
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(136.dp)
                                        .clip(RoundedCornerShape(16.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Background pattern layer captured by AndroidLiquidGlass
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .then(if (settings.liquidGlassEnabled) Modifier.layerBackdrop(previewBackdrop) else Modifier)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        accentFill.copy(alpha = 0.72f),
                                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.58f),
                                                        MaterialTheme.colorScheme.surfaceVariant
                                                    )
                                                )
                                            )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(74.dp)
                                                .align(Alignment.TopStart)
                                                .offset(x = 18.dp, y = 10.dp)
                                                .clip(CircleShape)
                                                .background(accentFill.copy(alpha = 0.45f))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(86.dp)
                                                .align(Alignment.BottomEnd)
                                                .offset(x = (-14).dp, y = 14.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
                                        )
                                        Text(
                                            text = "LIQUID GLASS • 2.0.2 • BLUR & LENS",
                                            color = Color.White.copy(alpha = 0.65f),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .padding(top = 8.dp)
                                        )
                                    }

                                    LiquidGlassSurface(
                                        userSettings = settings,
                                        shape = RoundedCornerShape(16.dp),
                                        backdrop = previewBackdrop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                                Text(
                                                    text = if (settings.liquidGlassEnabled) {
                                                        if (isEn) "Liquid Glass Preview" else "Предпросмотр Liquid Glass"
                                                    } else {
                                                        if (isEn) "Transparency Preview" else "Предпросмотр прозрачности"
                                                    },
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = if (settings.wallpaperTone == "light") Color(0xFF0F172A) else Color.White
                                                )
                                                Text(
                                                    text = if (settings.liquidGlassEnabled) {
                                                        val frostLabel = when (settings.liquidGlassFrostType) {
                                                            "clear" -> if (isEn) "Clear" else "Прозрачное"
                                                            "crystal" -> if (isEn) "Crystal" else "Хрусталь"
                                                            "smoked" -> if (isEn) "Smoked" else "Дымчатое"
                                                            else -> if (isEn) "Frosted" else "Матовое"
                                                        }
                                                        "$frostLabel • ${(settings.liquidGlassEffectStrength * 100).toInt()}% • ${settings.glassBlurRadius.toInt()}dp"
                                                    } else {
                                                        if (isEn) "Smooth translucent surface" else "Плавная полупрозрачная подложка"
                                                    },
                                                    fontSize = 10.5.sp,
                                                    color = if (settings.wallpaperTone == "light") Color(0xFF334155) else Color(0xFFE2E8F0)
                                                )
                                            }
                                            LiquidGlassPillButton(
                                                text = if (isEn) "Test Pill" else "Кнопка",
                                                onClick = {},
                                                userSettings = settings,
                                                backdrop = previewBackdrop,
                                                fontSize = 10.5.sp
                                            )
                                        }
                                    }
                                }

                                if (settings.liquidGlassEnabled) {
                                    Spacer(modifier = Modifier.height(12.dp))

                                    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) {
                                        Text(
                                            text = if (isEn) "Note: Android 12+ is required for backdrop blur and Android 13+ for lens refraction. Fallback glass styling is active."
                                            else "Примечание: для размытия фона нужен Android 12+, а для преломления линзы — Android 13+. На этой версии работает облегчённый режим.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary,
                                            fontSize = 10.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                    } else if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
                                        Text(
                                            text = if (isEn) "Backdrop blur active (Android 12). Lens refraction & chromatic dispersion require Android 13+."
                                            else "Размытие фона активно (Android 12). Линзовое преломление и дисперсия доступны на Android 13+.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 10.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }

                                    // Frost Type (Тип матовости)
                                    Text(
                                        if (isEn) "Frost Material Type:" else "Тип матовости стекла:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        val frostOptions = listOf(
                                            "clear" to (if (isEn) "Clear" else "Прозрачное"),
                                            "frosted" to (if (isEn) "❄️ Frosted" else "❄️ Матовое"),
                                            "crystal" to (if (isEn) "💎 Crystal" else "💎 Хрусталь"),
                                            "smoked" to (if (isEn) "🌫️ Smoked" else "🌫️ Дымчатое")
                                        )
                                        items(frostOptions) { (id, label) ->
                                            FilterChip(
                                                selected = settings.liquidGlassFrostType == id,
                                                onClick = { onUpdateSettings(settings.copy(liquidGlassFrostType = id)) },
                                                label = { Text(label, fontSize = 11.sp) },
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Quick Liquid Glass Presets
                                    Text(
                                        if (isEn) "Liquid Glass Presets:" else "Пресеты Liquid Glass:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        item {
                                            OutlinedButton(
                                                onClick = {
                                                    onUpdateSettings(
                                                        settings.copy(
                                                            liquidGlassFrostType = "clear",
                                                            liquidGlassEffectStrength = 0.80f,
                                                            glassBlurRadius = 6f,
                                                            glassAlpha = 0.38f,
                                                            glassBorderGlow = true,
                                                            glassSpecularIntensity = 0.90f,
                                                            liquidGlassChromaticAberration = false
                                                        )
                                                    )
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(if (isEn) "iOS 26 Clear" else "iOS 26 Чистое", fontSize = 10.5.sp)
                                            }
                                        }
                                        item {
                                            OutlinedButton(
                                                onClick = {
                                                    onUpdateSettings(
                                                        settings.copy(
                                                            liquidGlassFrostType = "frosted",
                                                            liquidGlassEffectStrength = 0.65f,
                                                            glassBlurRadius = 18f,
                                                            glassAlpha = 0.65f,
                                                            glassBorderGlow = true,
                                                            glassSpecularIntensity = 0.75f,
                                                            liquidGlassChromaticAberration = false
                                                        )
                                                    )
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(if (isEn) "Frosted Mist" else "Матовый иней", fontSize = 10.5.sp)
                                            }
                                        }
                                        item {
                                            OutlinedButton(
                                                onClick = {
                                                    onUpdateSettings(
                                                        settings.copy(
                                                            liquidGlassFrostType = "crystal",
                                                            liquidGlassEffectStrength = 0.95f,
                                                            glassBlurRadius = 4f,
                                                            glassAlpha = 0.28f,
                                                            glassBorderGlow = true,
                                                            glassSpecularIntensity = 1.0f,
                                                            liquidGlassChromaticAberration = true
                                                        )
                                                    )
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(if (isEn) "Crystal Prism" else "Хрустальная призма", fontSize = 10.5.sp)
                                            }
                                        }
                                        item {
                                            OutlinedButton(
                                                onClick = {
                                                    onUpdateSettings(
                                                        settings.copy(
                                                            liquidGlassFrostType = "smoked",
                                                            liquidGlassEffectStrength = 0.60f,
                                                            glassBlurRadius = 22f,
                                                            glassAlpha = 0.80f,
                                                            glassBorderGlow = true,
                                                            glassSpecularIntensity = 0.60f,
                                                            liquidGlassChromaticAberration = false
                                                        )
                                                    )
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(if (isEn) "Smoked Velvet" else "Дымчатое стекло", fontSize = 10.5.sp)
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Effect Strength Slider (Сила эффекта)
                                    Text(
                                        if (isEn) "Effect & Refraction Strength: ${(settings.liquidGlassEffectStrength * 100).toInt()}%"
                                        else "Сила эффекта и преломления: ${(settings.liquidGlassEffectStrength * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Slider(
                                        value = settings.liquidGlassEffectStrength,
                                        onValueChange = { onUpdateSettings(settings.copy(liquidGlassEffectStrength = it)) },
                                        valueRange = 0f..1f
                                    )

                                    // Blur Radius Slider (Радиус матовости / размытия)
                                    Text(
                                        if (isEn) "Frost Blur Radius: ${settings.glassBlurRadius.toInt()} dp"
                                        else "Радиус размытия (матовость): ${settings.glassBlurRadius.toInt()} dp",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Slider(
                                        value = settings.glassBlurRadius,
                                        onValueChange = { onUpdateSettings(settings.copy(glassBlurRadius = it)) },
                                        valueRange = 0f..32f
                                    )

                                    // Border Specular Highlight
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            if (isEn) "Edge Specular Highlight" else "Блик и свечение граней",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Switch(
                                            checked = settings.glassBorderGlow,
                                            onCheckedChange = { onUpdateSettings(settings.copy(glassBorderGlow = it)) }
                                        )
                                    }

                                    if (settings.glassBorderGlow) {
                                        Text(
                                            if (isEn) "Highlight Intensity: ${(settings.glassSpecularIntensity * 100).toInt()}%"
                                            else "Яркость блика граней: ${(settings.glassSpecularIntensity * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        Slider(
                                            value = settings.glassSpecularIntensity,
                                            onValueChange = { onUpdateSettings(settings.copy(glassSpecularIntensity = it)) },
                                            valueRange = 0.1f..1f
                                        )
                                    }

                                    // Chromatic Aberration
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text(
                                                if (isEn) "Chromatic Dispersion" else "Хроматическая аберрация",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                if (isEn) "Subtle rainbow prism refraction on edges" else "Лёгкое преломление спектра по краям линзы",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = settings.liquidGlassChromaticAberration,
                                            onCheckedChange = { onUpdateSettings(settings.copy(liquidGlassChromaticAberration = it)) }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Glass Rendering Quality (Auto / Balanced / Max)
                                    Text(
                                        if (isEn) "Glass Performance Quality:" else "Производительность стекла:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        if (isEn) "Keeps real blur & refraction while tuning shader cost for your GPU"
                                        else "Сохраняет настоящее размытие и преломление, снижая нагрузку на GPU",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val qualityOptions = listOf(
                                        "auto" to (if (isEn) "Auto" else "Авто"),
                                        "balanced" to (if (isEn) "Balanced" else "Баланс"),
                                        "max" to (if (isEn) "Max" else "Макс")
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        qualityOptions.forEach { (id, label) ->
                                            FilterChip(
                                                selected = settings.liquidGlassQuality == id,
                                                onClick = { onUpdateSettings(settings.copy(liquidGlassQuality = id)) },
                                                label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                if (!settings.liquidGlassEnabled) {
                                    // Transparency Presets
                                    Text(if (isEn) "Transparency Presets:" else "Пресеты прозрачности:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        val glassPresets = listOf(
                                            (if (isEn) "Minimal" else "Минимальная") to 0.88f,
                                            (if (isEn) "Balanced" else "Сбалансированная") to 0.70f,
                                            (if (isEn) "High" else "Высокая") to 0.50f,
                                            (if (isEn) "Ultra Translucent" else "Ультрапрозрачность") to 0.30f
                                        )
                                        items(glassPresets.size) { idx ->
                                            val (name, value) = glassPresets[idx]
                                            OutlinedButton(
                                                onClick = {
                                                    onUpdateSettings(settings.copy(glassAlpha = value))
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(name, fontSize = 10.5.sp)
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                }

                                // Slider: Alpha
                                Text(
                                    if (isEn) "Surface Density / Opacity: ${(settings.glassAlpha * 100).toInt()}%"
                                    else "Плотность подложки стекла: ${(settings.glassAlpha * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Slider(
                                    value = settings.glassAlpha,
                                    onValueChange = { onUpdateSettings(settings.copy(glassAlpha = it)) },
                                    valueRange = 0.15f..0.95f
                                )

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(if (isEn) "Glass Background Tone:" else "Тон подложки стекла:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    FilterChip(
                                        selected = settings.wallpaperTone != "light",
                                        onClick = { onUpdateSettings(settings.copy(wallpaperTone = "dark")) },
                                        label = { Text(if (isEn) "Dark Tint" else "Тёмная подложка", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = settings.wallpaperTone == "light",
                                        onClick = { onUpdateSettings(settings.copy(wallpaperTone = "light")) },
                                        label = { Text(if (isEn) "Light Tint" else "Светлая подложка", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                    // 5. Interface Animation Settings Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Animation,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isEn) "Tab & Chat Transition Animations" else "Анимации переходов между вкладками и чатом",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = if (isEn) "Transition styles between tabs, vault, and entering/exiting chat with preview" else "Стили переходов между вкладками, хранилищем и входом/выходом из чата с предпросмотром",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Interactive Live Preview for Tab Transitions
                                TabTransitionInteractivePreview(
                                    animationStyle = settings.tabSwitchAnimation,
                                    durationMs = settings.tabSwitchDurationMs,
                                    accentColor = Color(settings.accentColorLong)
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                // Duration Slider & Presets
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = if (isEn) "Transition Animation Duration" else "Длительность анимации перехода",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = if (settings.tabSwitchAnimation == "instant") {
                                                        if (isEn) "Delay is disabled in Instant mode" else "В режиме «Мгновенно» задержка отключена"
                                                    } else {
                                                        if (isEn) "Trigger speed for selected effect (80 – 750 ms)" else "Скорость срабатывания выбранного эффекта (80 – 750 мс)"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = if (settings.tabSwitchAnimation == "instant") "0 ms" else "${settings.tabSwitchDurationMs} ms",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }

                                        Slider(
                                            value = settings.tabSwitchDurationMs.toFloat().coerceIn(80f, 750f),
                                            onValueChange = { newVal ->
                                                val newAnim = if (settings.tabSwitchAnimation == "instant") "smooth_slide" else settings.tabSwitchAnimation
                                                onUpdateSettings(
                                                    settings.copy(
                                                        tabSwitchAnimation = newAnim,
                                                        tabSwitchDurationMs = newVal.toInt()
                                                    )
                                                )
                                            },
                                            valueRange = 80f..750f
                                        )

                                        LazyRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(
                                                listOf(
                                                    (if (isEn) "140 ms (Fast)" else "140 мс (Быстро)") to 140,
                                                    (if (isEn) "260 ms (Standard)" else "260 мс (Стандарт)") to 260,
                                                    (if (isEn) "420 ms (Smooth)" else "420 мс (Плавно)") to 420,
                                                    (if (isEn) "600 ms (Cinema)" else "600 мс (Кино)") to 600
                                                )
                                            ) { (label, ms) ->
                                                val selected = settings.tabSwitchAnimation != "instant" && kotlin.math.abs(settings.tabSwitchDurationMs - ms) <= 20
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = {
                                                        val newAnim = if (settings.tabSwitchAnimation == "instant") "smooth_slide" else settings.tabSwitchAnimation
                                                        onUpdateSettings(
                                                            settings.copy(
                                                                tabSwitchAnimation = newAnim,
                                                                tabSwitchDurationMs = ms
                                                            )
                                                        )
                                                    },
                                                    label = { Text(label, fontSize = 11.sp) }
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = if (isEn) "Tab Transition Animation Variants:" else "Варианты анимаций переключения вкладок:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TabTransitionHelper.availableAnimations.forEach { option ->
                                        val isSelected = settings.tabSwitchAnimation == option.key
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onUpdateSettings(settings.copy(tabSwitchAnimation = option.key)) }
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = { onUpdateSettings(settings.copy(tabSwitchAnimation = option.key)) }
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        com.example.ui.components.AdaptiveIconText(
                                                            text = option.displayTitle(isEn),
                                                            textStyle = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                                        ) {
                                                            Text(
                                                                text = option.displayBadge(isEn),
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = option.displaySubtitle(isEn),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontSize = 11.5.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = if (isEn) "Hotbar Glow Animation:" else "Анимация подсветки хотбара:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                listOf(
                                    "spring" to (if (isEn) "Smooth Spring" else "Плавная пружина"),
                                    "instant" to (if (isEn) "Instant Switch" else "Мгновенно")
                                ).forEach { (key, label) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onUpdateSettings(settings.copy(hotbarAnimation = key)) }
                                            .padding(vertical = 4.dp)
                                    ) {
                                        RadioButton(
                                            selected = settings.hotbarAnimation == key,
                                            onClick = { onUpdateSettings(settings.copy(hotbarAnimation = key)) }
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(label, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }

                        }
                    }
                }

                    } else if (appearanceSubTab == "elements") {
                item(key = "section_appearance_fonts_and_glass") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Typography / Fonts Section
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isEn) "App Fonts:" else "Шрифты приложения:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(AvailableBaseFonts) { fontOpt ->
                                    val isSelected = settings.fontFamilyChoice == fontOpt.id
                                    val fontName = if (isEn) {
                                        when (fontOpt.id) {
                                            "system" -> "System (Default)"
                                            "montserrat" -> "Montserrat (Modern Sans)"
                                            "playfair" -> "Playfair Display (Serif)"
                                            "roboto_mono" -> "Roboto Mono (Monospace)"
                                            "serif" -> "Serif (Classic)"
                                            "sans_serif" -> "Sans-Serif"
                                            else -> fontOpt.nameRu
                                        }
                                    } else fontOpt.nameRu
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { onUpdateSettings(settings.copy(fontFamilyChoice = fontOpt.id)) },
                                        label = { Text(fontName, fontSize = 11.sp, fontFamily = fontOpt.fontFamily) },
                                        leadingIcon = if (isSelected) {
                                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                        } else null,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            val isCustomFont = settings.fontFamilyChoice == "custom"
                            FilledTonalButton(
                                onClick = { fontFilePicker.launch("*/*") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (settings.customFontName.isNotBlank()) {
                                        if (isEn) "Imported: ${settings.customFontName} (Change .TTF)" else "Импортирован: ${settings.customFontName} (Сменить .TTF)"
                                    } else {
                                        if (isEn) "➕ Import Custom Font (.ttf / .otf)" else "➕ Импортировать свой шрифт (.ttf / .otf)"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            if (settings.customFontName.isNotBlank() && !isCustomFont) {
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = { onUpdateSettings(settings.copy(fontFamilyChoice = "custom")) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (isEn) "Activate ${settings.customFontName}" else "Активировать ${settings.customFontName}", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                item(key = "section_icon_packs") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Category, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (isEn) "Icon Pack Style" else "Набор иконок",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (isEn) "Change icon appearance across the entire interface" else "Стиль иконок во всём интерфейсе приложения",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            val emojiDownloads by com.example.ui.components.EmojiPackManager.downloadProgress.collectAsState()

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                com.example.ui.components.EmojiPackManager.AVAILABLE_PACKS.forEach { pack ->
                                    val isSelected = settings.iconPack == pack.id
                                    val title = if (isEn) pack.nameEn else pack.nameRu
                                    val desc = if (isEn) pack.descEn else pack.descRu
                                    val progress = emojiDownloads[pack.id]
                                    val isOfflineReady = remember(pack.id, progress) {
                                        if (pack.supportsDownload) com.example.ui.components.EmojiPackManager.isPackDownloaded(context, pack.id) else true
                                    }

                                    val selectAndDownload = {
                                        onUpdateSettings(settings.copy(iconPack = pack.id))
                                        if (pack.supportsDownload && !isOfflineReady && progress == null) {
                                            com.example.ui.components.EmojiPackManager.downloadPack(context, pack.id)
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectAndDownload() }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = isSelected,
                                                onClick = { selectAndDownload() }
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                    // Живое превью стиля
                                                    CompositionLocalProvider(com.example.ui.components.LocalIconPack provides pack.id) {
                                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                            com.example.ui.components.AdaptiveUiIcon("💬", size = 16.dp)
                                                            com.example.ui.components.AdaptiveUiIcon("🤖", size = 16.dp)
                                                            com.example.ui.components.AdaptiveUiIcon("🎨", size = 16.dp)
                                                            com.example.ui.components.AdaptiveUiIcon("⚙️", size = 16.dp)
                                                        }
                                                    }
                                                }
                                                Text(desc, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                                                if (pack.supportsDownload) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    if (progress != null) {
                                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            LinearProgressIndicator(
                                                                progress = { progress },
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(4.dp)
                                                                    .clip(RoundedCornerShape(2.dp)),
                                                                color = MaterialTheme.colorScheme.primary,
                                                            )
                                                            Text(
                                                                if (isEn) "Downloading for offline... ${(progress * 100).toInt()}%" else "Скачивание в память... ${(progress * 100).toInt()}%",
                                                                fontSize = 10.5.sp,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    } else if (isOfflineReady) {
                                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Icon(Icons.Default.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                                                            Text(
                                                                if (isEn) "Saved to memory (works offline)" else "Сохранено в память (работает оффлайн)",
                                                                fontSize = 10.5.sp,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    } else {
                                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Icon(Icons.Default.CloudDownload, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                                                            Text(
                                                                if (isEn) "Downloads automatically on selection" else "Скачается автоматически при выборе",
                                                                fontSize = 10.5.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            if (pack.supportsDownload && isOfflineReady && progress == null) {
                                                IconButton(
                                                    onClick = {
                                                        com.example.ui.components.EmojiPackManager.downloadPack(context, pack.id, force = true)
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Refresh,
                                                        contentDescription = if (isEn) "Re-download pack" else "Обновить пак",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                        modifier = Modifier.size(16.dp)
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


                item(key = "section_app_launcher_icon") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Apps, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (isEn) "App Launcher Icon" else "Иконка приложения",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (isEn) "Choose default or original launcher icon" else "Выбирайте новую по умолчанию или исходную иконку",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // 1. Classic Icon (Default / Original)
                                val isClassic = settings.appIconStyle != "new"
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isClassic) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                    border = BorderStroke(if (isClassic) 2.dp else 1.dp, if (isClassic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onUpdateSettings(settings.copy(appIconStyle = "classic"))
                                            com.example.util.AppIconHelper.applyLauncherIcon(context, "classic")
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFFEBEBF0),
                                            border = BorderStroke(1.dp, Color(0xFFD0D0D8)),
                                            modifier = Modifier.size(52.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Image(
                                                    painter = painterResource(R.drawable.ic_launcher_foreground),
                                                    contentDescription = "Classic Icon",
                                                    modifier = Modifier.size(38.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = if (isEn) "Classic (Default)" else "Исходная (По умолчанию)",
                                            fontWeight = if (isClassic) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 11.5.sp,
                                            color = if (isClassic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        Text(
                                            text = if (isEn) "Original 'U' frame" else "Фирменная 'U'",
                                            fontSize = 9.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }

                                // 2. New Icon (Optional: File with X)
                                val isNew = settings.appIconStyle == "new"
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isNew) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                    border = BorderStroke(if (isNew) 2.dp else 1.dp, if (isNew) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onUpdateSettings(settings.copy(appIconStyle = "new"))
                                            com.example.util.AppIconHelper.applyLauncherIcon(context, "new")
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
                                            modifier = Modifier.size(52.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Image(
                                                    painter = painterResource(R.drawable.ic_launcher_new_foreground),
                                                    contentDescription = "New Icon",
                                                    modifier = Modifier.size(38.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = if (isEn) "New Icon" else "Новая иконка",
                                            fontWeight = if (isNew) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 11.5.sp,
                                            color = if (isNew) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        Text(
                                            text = if (isEn) "File with X on white" else "Документ с крестиком",
                                            fontSize = 9.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }


                // 2. App Icons in Different Colors
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AppShortcut, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(if (isEn) "App Icon Variants" else "Варианты иконки приложения", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text(if (isEn) "Choose app icon color and style" else "Выберите цвет и стиль значка приложения", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            val iconVariants = listOf(
                                Triple("purple", if (isEn) "Purple Neon" else "Фиолетовый Неон", Color(0xFFC084FC)),
                                Triple("cyan", if (isEn) "Cyber Cyan" else "Кибер Циан", Color(0xFF00F0FF)),
                                Triple("pink", if (isEn) "Sakura Pink" else "Сакура Розовый", Color(0xFFF472B6)),
                                Triple("emerald", if (isEn) "Emerald Jade" else "Изумрудный Нефрит", Color(0xFF34D399)),
                                Triple("crimson", if (isEn) "Royal Ruby" else "Королевский Рубин", Color(0xFFFB7185)),
                                Triple("gold", if (isEn) "Imperial Gold" else "Имперское Золото", Color(0xFFF59E0B)),
                                Triple("dark", if (isEn) "Deep Obsidian" else "Глубокий Обсидиан", Color(0xFF334155)),
                                Triple("arctic", if (isEn) "Arctic Ice" else "Арктический Лёд", Color(0xFF7DD3FC))
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                iconVariants.chunked(2).forEach { rowIcons ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        rowIcons.forEach { (id, label, col) ->
                                            val isSelected = settings.appIconVariant == id
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                                modifier = Modifier.weight(1f).clickable { onUpdateSettings(settings.copy(appIconVariant = id)) }
                                            ) {
                                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Box(
                                                        modifier = Modifier.size(28.dp).clip(CircleShape).background(col),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                                    }
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(label, fontSize = 11.5.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, maxLines = 1, modifier = Modifier.weight(1f))
                                                    if (isSelected) {
                                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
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


                // Controls Style: Classic vs Material 3 Expressive
                item(key = "section_appearance_button_shapes") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Category, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (isFemboy) "Элементы управления (uwu)" else if (isEn) "Controls Style" else "Элементы управления",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isEn) "Choose between Classic buttons or Material 3 Expressive scalloped shapes" else "Выберите стиль кнопок: Классический или Material 3 Expressive",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Style Selector Chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val isClassic = settings.controlStyle != "material3"
                                FilterChip(
                                    selected = isClassic,
                                    onClick = { onUpdateSettings(settings.copy(controlStyle = "classic")) },
                                    label = { Text(if (isEn) "Classic" else "Классический", fontSize = 12.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = !isClassic,
                                    onClick = { onUpdateSettings(settings.copy(controlStyle = "material3")) },
                                    label = { Text(if (isEn) "Material 3 Expressive" else "Material 3 Expressive", fontSize = 12.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            FilterChip(
                                selected = settings.liquidGlassEnabled,
                                onClick = {
                                    val next = !settings.liquidGlassEnabled
                                    onUpdateSettings(
                                        settings.copy(
                                            liquidGlassEnabled = next,
                                            glassmorphismEnabled = if (next) true else settings.glassmorphismEnabled
                                        )
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (isEn) "Liquid Glass" else "Режим Liquid Glass",
                                        fontSize = 12.sp
                                    )
                                },
                                leadingIcon = if (settings.liquidGlassEnabled) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (settings.controlStyle == "material3") {
                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = if (isEn) "Scalloped Shape Presets" else "Пресеты фигурных кнопок",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                // Presets Row
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val presets = listOf(
                                        ("cookie" to (if (isEn) "Cookie 🍪" else "Печенька 🍪")),
                                        ("sun" to (if (isEn) "Sun ☀️" else "Солнце ☀️")),
                                        ("flower" to (if (isEn) "Flower 🌸" else "Цветок 🌸")),
                                        ("clover" to (if (isEn) "Clover 🍀" else "Клевер 🍀")),
                                        ("circle" to (if (isEn) "Circle ⚪" else "Круг ⚪"))
                                    )
                                    items(presets) { (presetKey, presetLabel) ->
                                        val isSelected = settings.buttonShapePreset == presetKey
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                val (waves, depth) = when (presetKey) {
                                                    "cookie" -> 12 to 0.06f
                                                    "sun" -> 8 to 0.08f
                                                    "flower" -> 6 to 0.10f
                                                    "clover" -> 4 to 0.12f
                                                    "circle" -> 12 to 0.00f
                                                    else -> 12 to 0.06f
                                                }
                                                onUpdateSettings(
                                                    settings.copy(
                                                        buttonShapePreset = presetKey,
                                                        buttonShapeWaves = waves,
                                                        buttonShapeDepthPercent = depth
                                                    )
                                                )
                                            },
                                            label = { Text(presetLabel, fontSize = 11.5.sp) },
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Waves Slider
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isEn) "Waves Count: ${settings.buttonShapeWaves}" else "Количество волн: ${settings.buttonShapeWaves}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Slider(
                                    value = settings.buttonShapeWaves.toFloat(),
                                    onValueChange = {
                                        onUpdateSettings(settings.copy(buttonShapePreset = "custom", buttonShapeWaves = it.toInt()))
                                    },
                                    valueRange = 3f..20f,
                                    steps = 16
                                )

                                // Depth Slider
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isEn) "Wave Depth: ${(settings.buttonShapeDepthPercent * 100).toInt()}%" else "Глубина волны: ${(settings.buttonShapeDepthPercent * 100).toInt()}%",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Slider(
                                    value = settings.buttonShapeDepthPercent,
                                    onValueChange = {
                                        onUpdateSettings(settings.copy(buttonShapePreset = "custom", buttonShapeDepthPercent = it))
                                    },
                                    valueRange = 0.0f..0.22f
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Live Scalloped Button Preview
                                Text(
                                    text = if (isEn) "Live Scalloped Button Preview:" else "Живой предпросмотр формы кнопки:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val scallopedShape = com.example.ui.components.WavyScallopedShape(settings.buttonShapeWaves, settings.buttonShapeDepthPercent)
                                    Surface(
                                        shape = scallopedShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                        }
                                    }

                                    Surface(
                                        shape = scallopedShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(22.dp))
                                        }
                                    }

                                    Button(
                                        onClick = {},
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (isEn) "Demo Button" else "Демо кнопка", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "section_appearance_hotbar") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = if (isEn) "Show Navigation Bar (Hotbar)" else "Отображать панель навигации (хотбар)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isEn) "Show or hide bottom floating navigation bar" else "Включить или скрыть нижнюю плавающую панель переключения разделов",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = settings.isHotbarVisible,
                                    onCheckedChange = { onUpdateSettings(settings.copy(isHotbarVisible = it)) }
                                )
                            }
                        }
                    }
                }

                item(key = "section_language") {
                    Text(
                        text = com.example.util.tr("settings_language_section", "Язык интерфейса"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Language, contentDescription = null, tint = accentText, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = com.example.util.tr("settings_language_section", "Язык интерфейса / Localization"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = com.example.util.tr("settings_language_desc", "Выберите язык приложения, импортируйте или экспортируйте JSON перевода"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            val languages = remember(context) { com.example.util.AppStrings.getAvailableLanguages(context) }
                            val currentLang = settings.appLanguage

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                languages.forEach { langInfo ->
                                    val isSelected = currentLang.equals(langInfo.code, ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                        border = BorderStroke(
                                            if (isSelected) 1.5.dp else 1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                onUpdateSettings(settings.copy(appLanguage = langInfo.code))
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(langInfo.iconEmoji, fontSize = 22.sp)
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            text = langInfo.name,
                                                            fontWeight = FontWeight.Bold,
                                                            style = MaterialTheme.typography.bodyMedium
                                                        )
                                                        if (isSelected) {
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Surface(
                                                                shape = RoundedCornerShape(6.dp),
                                                                color = MaterialTheme.colorScheme.primary
                                                            ) {
                                                                Text(
                                                                    text = com.example.util.tr("providers_active_badge", "АКТИВЕН"),
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Text(
                                                        text = langInfo.description,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            RadioButton(
                                                selected = isSelected,
                                                onClick = { onUpdateSettings(settings.copy(appLanguage = langInfo.code)) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                    } else {
                        // Boykisser Screen Companion Pet
                        item(key = "section_appearance_boykisser") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                                        ) {
                                            Text("🐾", fontSize = 22.sp)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = if (isFemboy) "Экранные Питомцы (🐾)" else if (isEn) "Screen Companion Pets" else "Питомцы",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = if (isFemboy) "Миленькие питомцы (Бойкиссер, Почита) бегают по экрану. Тапни, чтобы они подпрыгнули! (uwu)" else if (isEn) "Interactive screen companion pets (Boykisser, Pochita) with walk/sit settings and tap animations" else "Интерактивные экранные питомцы (Бойкиссер, Почита) с настройками бега и реагированием на тапы",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Switch(
                                            checked = settings.boykisserPetEnabled,
                                            onCheckedChange = { onUpdateSettings(settings.copy(boykisserPetEnabled = it)) }
                                        )
                                    }

                                    if (settings.boykisserPetEnabled) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                        Spacer(modifier = Modifier.height(10.dp))

                                        // Animated Live Running Preview Box
                                        Text(
                                            text = if (isFemboy) "Анимированный предпросмотр бега (uwu)" else if (isEn) "Live Pet Running Animation" else "Предпросмотр бега и анимации питомца",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(86.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(MaterialTheme.colorScheme.surface)
                                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(14.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val speedFactor = settings.boykisserPetSpeed
                                            val infiniteTransition = rememberInfiniteTransition(label = "settings_pet_preview_anim")
                                            val previewXFraction by infiniteTransition.animateFloat(
                                                initialValue = 0.08f,
                                                targetValue = 0.82f,
                                                animationSpec = infiniteRepeatable(
                                                    animation = tween(
                                                        durationMillis = (2800 / speedFactor).toInt().coerceIn(600, 5000),
                                                        easing = LinearEasing
                                                    ),
                                                    repeatMode = RepeatMode.Reverse
                                                ),
                                                label = "pet_preview_x"
                                            )

                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Image(
                                                    painter = painterResource(
                                                        if (settings.boykisserPetVariant.equals("pochita", ignoreCase = true)) R.drawable.pochita_classic
                                                        else R.drawable.boykisser_classic
                                                    ),
                                                    contentDescription = "Pet Running Preview",
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .offset(
                                                            x = (previewXFraction * 220).dp,
                                                            y = (kotlin.math.abs(kotlin.math.sin(previewXFraction * 90f)) * -8f).dp
                                                        )
                                                        .size(42.dp)
                                                )

                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(2.dp)
                                                        .align(Alignment.BottomCenter)
                                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(1.dp))
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        // Boykisser Speed Slider
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isEn) "Walking Speed" else "Скорость передвижения",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${(settings.boykisserPetSpeed * 100).toInt()}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Slider(
                                            value = settings.boykisserPetSpeed,
                                            onValueChange = { onUpdateSettings(settings.copy(boykisserPetSpeed = it)) },
                                            valueRange = 0.5f..2.5f,
                                            steps = 19
                                        )

                                        Spacer(modifier = Modifier.height(10.dp))

                                        // Active Companion Pets Selection (Allows unselecting Boykisser or picking any pets)
                                        Text(
                                            text = if (isFemboy) "Выбор активных питомцев (до 3 шт, uwu)" else if (isEn) "Active Pets Selection (up to 3)" else "Выбор активных питомцев на экране (до 3)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val allCatalogPets = remember { com.example.util.PetManager.getCachedPets() }
                                        val activePetsList = settings.getActivePetsList()

                                        androidx.compose.foundation.lazy.LazyRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            items(allCatalogPets, key = { it.id }) { pet ->
                                                val petTitle = if (isEn) pet.nameEn else pet.nameRu
                                                val isSelected = activePetsList.any { it.equals(pet.id, ignoreCase = true) || (pet.id == "boykisser" && it.equals("classic", ignoreCase = true)) }

                                                val togglePet = {
                                                    val currentList = activePetsList.toMutableList()
                                                    val isCurrentlySelected = currentList.any { it.equals(pet.id, ignoreCase = true) || (pet.id == "boykisser" && it.equals("classic", ignoreCase = true)) }
                                                    if (isCurrentlySelected) {
                                                        currentList.removeAll { it.equals(pet.id, ignoreCase = true) || (pet.id == "boykisser" && it.equals("classic", ignoreCase = true)) }
                                                    } else {
                                                        if (currentList.size >= 3) currentList.removeAt(0)
                                                        currentList.add(pet.id)
                                                    }
                                                    val newJson = org.json.JSONArray(currentList).toString()
                                                    val firstPet = currentList.firstOrNull() ?: ""
                                                    val isEnabled = currentList.isNotEmpty()
                                                    onUpdateSettings(settings.copy(
                                                        selectedPetsJson = newJson,
                                                        boykisserPetVariant = firstPet,
                                                        boykisserPetEnabled = isEnabled
                                                    ))
                                                }

                                                FilterChip(
                                                    selected = isSelected,
                                                    onClick = { togglePet() },
                                                    label = {
                                                        Text(
                                                            text = petTitle,
                                                            fontSize = 11.5.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        // Behavior on Main Screens (Tabs)
                                        Text(
                                            text = if (isFemboy) "Поведение на главных экранах (Вкладки)" else if (isEn) "Main Screens Behavior" else "Поведение на главных экранах (Вкладки)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilterChip(
                                                selected = settings.boykisserMainBehavior == "walk",
                                                onClick = { onUpdateSettings(settings.copy(boykisserMainBehavior = "walk")) },
                                                label = { Text(if (isFemboy) "🐾 Ходить" else if (isEn) "🐾 Walk" else "🐾 Ходить") },
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            FilterChip(
                                                selected = settings.boykisserMainBehavior == "sit",
                                                onClick = { onUpdateSettings(settings.copy(boykisserMainBehavior = "sit")) },
                                                label = { Text(if (isFemboy) "🧘 Сидеть" else if (isEn) "🧘 Sit" else "🧘 Сидеть") },
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        // Behavior inside Chat
                                        Text(
                                            text = if (isFemboy) "Поведение внутри чатов" else if (isEn) "In-Chat Behavior" else "Поведение внутри чатов",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilterChip(
                                                selected = settings.boykisserChatBehavior == "walk",
                                                onClick = { onUpdateSettings(settings.copy(boykisserChatBehavior = "walk")) },
                                                label = { Text(if (isFemboy) "🐾 Ходить" else if (isEn) "🐾 Walk" else "🐾 Ходить") },
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            FilterChip(
                                                selected = settings.boykisserChatBehavior == "sit",
                                                onClick = { onUpdateSettings(settings.copy(boykisserChatBehavior = "sit")) },
                                                label = { Text(if (isFemboy) "🧘 Сидеть" else if (isEn) "🧘 Sit" else "🧘 Сидеть") },
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }


                        // Halloween Pumpkin Rain Drop Height Setting with Interactive Preview
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp)
                                        ) {
                                            Text(if (isNewYearActive) "❄️" else "🎃", fontSize = 20.sp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    if (isNewYearActive) {
                                                        if (isEn) "Snowfall Settings (New Year)" else "Настройки снегопада (Новый Год)"
                                                    } else {
                                                        if (isEn) "Pumpkin Rain Settings (Halloween)" else "Настройки дождя тыковок (Halloween)"
                                                    },
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                                Text(
                                                    if (isNewYearActive) {
                                                        if (isEn) "Drop height and transparency of falling snowflakes on screen" else "Высота падения и прозрачность падающего снега на экране"
                                                    } else {
                                                        if (isEn) "Drop height and transparency of falling pumpkins on screen" else "Высота падения и прозрачность падающих тыковок на экране"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    "↕ ${(settings.pumpkinRainDropLimit * 100).toInt()}%",
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    "👁 ${(settings.pumpkinRainAlpha * 100).toInt()}%",
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }

                                    // Interactive Mini Phone Screen Preview
                                    Text(
                                        if (isEn) "Interactive falling & opacity preview:" else "Интерактивный предпросмотр падения и прозрачности:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.Black.copy(alpha = 0.4f))
                                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                                    ) {
                                        // Miniature falling preview (paused during scroll for smooth 60fps list flinging)
                                        if (isNewYearActive) {
                                            SnowfallOverlay(
                                                isActive = !isScrolling,
                                                dropLimit = settings.pumpkinRainDropLimit,
                                                snowAlpha = settings.pumpkinRainAlpha,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            HalloweenPumpkinRainOverlay(
                                                isActive = !isScrolling,
                                                onBlackPumpkinTapped = {},
                                                dropLimit = settings.pumpkinRainDropLimit,
                                                pumpkinAlpha = settings.pumpkinRainAlpha,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }

                                        // Cutoff boundary line indicator
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .fillMaxHeight(settings.pumpkinRainDropLimit)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .height(2.dp)
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(
                                                                Color.Transparent,
                                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                                                MaterialTheme.colorScheme.primary,
                                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                                                Color.Transparent
                                                            )
                                                        )
                                                    )
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .offset(y = (-4).dp)
                                            ) {
                                                Text(
                                                    text = if (isEn) "Despawn limit ${(settings.pumpkinRainDropLimit * 100).toInt()}% • Visibility ${(settings.pumpkinRainAlpha * 100).toInt()}%" else "Лимит исчезновения ${(settings.pumpkinRainDropLimit * 100).toInt()}% • Видимость ${(settings.pumpkinRainAlpha * 100).toInt()}%",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Drop Height Slider
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(if (isEn) "Pumpkin Drop Height" else "Высота падения тыковок", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                            Text(if (isEn) "${(settings.pumpkinRainDropLimit * 100).toInt()}% of screen" else "${(settings.pumpkinRainDropLimit * 100).toInt()}% экрана", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        }
                                        Slider(
                                            value = settings.pumpkinRainDropLimit,
                                            onValueChange = { onUpdateSettings(settings.copy(pumpkinRainDropLimit = it)) },
                                            valueRange = 0.15f..1.0f
                                        )
                                    }

                                    // Drop Height Presets
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(
                                            listOf(
                                                (if (isEn) "35% (Top)" else "35% (Верх)") to 0.35f,
                                                (if (isEn) "55% (Middle)" else "55% (Середина)") to 0.55f,
                                                (if (isEn) "70% (Above Chat)" else "70% (Над чатом)") to 0.70f,
                                                (if (isEn) "100% (Screen)" else "100% (Экран)") to 1.0f
                                            )
                                        ) { (label, value) ->
                                            val isSelected = kotlin.math.abs(settings.pumpkinRainDropLimit - value) < 0.04f
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { onUpdateSettings(settings.copy(pumpkinRainDropLimit = value)) },
                                                label = { Text(label, fontSize = 11.sp) }
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                                    // Pumpkin Opacity Slider
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(if (isEn) "Pumpkin Opacity (Visibility)" else "Прозрачность тыковок (Видимость)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                            Text("${(settings.pumpkinRainAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        }
                                        Slider(
                                            value = settings.pumpkinRainAlpha,
                                            onValueChange = { onUpdateSettings(settings.copy(pumpkinRainAlpha = it)) },
                                            valueRange = 0.10f..1.0f
                                        )
                                    }

                                    // Pumpkin Opacity Presets
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(
                                            listOf(
                                                (if (isEn) "20% (Background)" else "20% (Фон)") to 0.20f,
                                                (if (isEn) "45% (Standard)" else "45% (Стандарт)") to 0.45f,
                                                (if (isEn) "75% (Bright)" else "75% (Ярко)") to 0.75f,
                                                (if (isEn) "100% (Max)" else "100% (Макс)") to 1.0f
                                            )
                                        ) { (label, value) ->
                                            val isSelected = kotlin.math.abs(settings.pumpkinRainAlpha - value) < 0.04f
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { onUpdateSettings(settings.copy(pumpkinRainAlpha = value)) },
                                                label = { Text(label, fontSize = 11.sp) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Чаты (Стиль переписки + Обои и глубина)
                if (activeCategorySection == null || activeCategorySection == 2) {
                        item {
                            Text(
                                text = if (isEn) "CHAT INTERFACE" else "ИНТЕРФЕЙС ЧАТА",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = secondaryLabel,
                                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = cardBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val interfaceOptions = listOf(
                                    "classic" to (if (isEn) "Classic" else "Классика"),
                                    "deepseek" to "DeepSeek",
                                    "gemini" to "Gemini",
                                    "characterai" to "Character AI",
                                    "janitorai" to "Janitor AI"
                                )
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    interfaceOptions.forEachIndexed { idx, (key, label) ->
                                        val isSelected = settings.chatInterfaceTheme == key
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onUpdateSettings(settings.copy(chatInterfaceTheme = key)) }
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp),
                                                fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                                                color = primaryLabel
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = accentText,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        if (idx < interfaceOptions.lastIndex) {
                                            HorizontalDivider(
                                                thickness = 0.5.dp,
                                                color = hairlineBorder,
                                                modifier = Modifier.padding(start = 16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = cardBg,
                                modifier = Modifier
                                    .studioElement("settings_chat_view_card")
                                    .fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Font size row
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 11.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isEn) "Font size · ${settings.fontSizeSp} sp" else "Размер шрифта · ${settings.fontSizeSp} sp",
                                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp),
                                            color = primaryLabel,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(elevatedBg)
                                                    .clickable { if (settings.fontSizeSp > 12) onUpdateSettings(settings.copy(fontSizeSp = settings.fontSizeSp - 1)) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("A-", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = primaryLabel)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(elevatedBg)
                                                    .clickable { if (settings.fontSizeSp < 24) onUpdateSettings(settings.copy(fontSizeSp = settings.fontSizeSp + 1)) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("A+", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = primaryLabel)
                                            }
                                        }
                                    }

                                    HorizontalDivider(thickness = 0.5.dp, color = hairlineBorder, modifier = Modifier.padding(start = 16.dp))

                                    // Dialogue style segmented row
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (isEn) "Dialogue style" else "Стиль диалогов",
                                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp),
                                            color = primaryLabel
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = elevatedBg,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(3.dp),
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                listOf(
                                                    "bubbles" to (if (isEn) "Bubbles" else "Пузыри"),
                                                    "novel" to (if (isEn) "Novel" else "Литературный")
                                                ).forEach { (styleKey, label) ->
                                                    val selected = settings.bubbleStyle == styleKey
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = if (selected) cardBg else Color.Transparent,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable { onUpdateSettings(settings.copy(bubbleStyle = styleKey)) }
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.padding(vertical = 7.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = label,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                                color = if (selected) primaryLabel else secondaryLabel
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(thickness = 0.5.dp, color = hairlineBorder, modifier = Modifier.padding(start = 16.dp))

                                    // Chat avatars switch row
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text(if (isEn) "Chat avatars" else "Аватарки в чате", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp), color = primaryLabel)
                                            Text(if (isEn) "Next to character messages" else "Рядом с репликами персонажа", style = MaterialTheme.typography.bodySmall, color = secondaryLabel)
                                        }
                                        Switch(
                                            checked = settings.showAvatarInChat,
                                            onCheckedChange = { onUpdateSettings(settings.copy(showAvatarInChat = it)) }
                                        )
                                    }
                                }
                            }
                        }

                        // Literary (Novel) Mode Customization Section
                        if (settings.bubbleStyle == "novel") {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = cardBg,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = if (isEn) "Novel Scenario" else "Литературный режим",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryLabel
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))

                                        Text(
                                            text = if (isEn) "Text alignment" else "Выравнивание текста",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = secondaryLabel
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = elevatedBg,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(3.dp),
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                listOf(
                                                    "left" to (if (isEn) "Left" else "Слева"),
                                                    "center" to (if (isEn) "Center" else "По центру"),
                                                    "right" to (if (isEn) "Right" else "Справа")
                                                ).forEach { (alignKey, alignLabel) ->
                                                    val selected = settings.novelTextAlignment == alignKey
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = if (selected) cardBg else Color.Transparent,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable { onUpdateSettings(settings.copy(novelTextAlignment = alignKey)) }
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.padding(vertical = 7.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = alignLabel,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                                color = if (selected) primaryLabel else secondaryLabel
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))
                                        HorizontalDivider(thickness = 0.5.dp, color = hairlineBorder)
                                        Spacer(modifier = Modifier.height(10.dp))

                                        Text(
                                            text = if (isEn) "Separator line" else "Разделитель реплик",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryLabel
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(if (isEn) "Show divider line" else "Отображать полосочку", fontWeight = FontWeight.Medium, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(end = 8.dp))
                                        Switch(
                                            checked = settings.novelDividerEnabled,
                                            onCheckedChange = { onUpdateSettings(settings.copy(novelDividerEnabled = it)) }
                                        )
                                    }

                                    if (settings.novelDividerEnabled) {
                                        Spacer(modifier = Modifier.height(8.dp))

                                        // Width %
                                        Text(
                                            text = if (isEn) "Line width: ${settings.novelDividerWidthPercent}%" else "Ширина полосы: ${settings.novelDividerWidthPercent}%",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Slider(
                                            value = settings.novelDividerWidthPercent.toFloat(),
                                            onValueChange = { onUpdateSettings(settings.copy(novelDividerWidthPercent = it.toInt())) },
                                            valueRange = 10f..100f,
                                            steps = 17
                                        )

                                        // Thickness dp
                                        Text(
                                            text = if (isEn) "Line thickness: ${settings.novelDividerThicknessDp} dp" else "Толщина полосы: ${settings.novelDividerThicknessDp} dp",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Slider(
                                            value = settings.novelDividerThicknessDp.toFloat(),
                                            onValueChange = { onUpdateSettings(settings.copy(novelDividerThicknessDp = it.toInt())) },
                                            valueRange = 1f..5f,
                                            steps = 3
                                        )

                                        // Alpha %
                                        Text(
                                            text = if (isEn) "Opacity: ${(settings.novelDividerAlpha * 100).toInt()}%" else "Прозрачность: ${(settings.novelDividerAlpha * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Slider(
                                            value = settings.novelDividerAlpha,
                                            onValueChange = { onUpdateSettings(settings.copy(novelDividerAlpha = it)) },
                                            valueRange = 0.1f..1.0f
                                        )

                                        // Color Presets
                                        Text(if (isEn) "Divider color" else "Цвет полосочки", style = MaterialTheme.typography.labelMedium)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val colorPresets = if (isEn) listOf(
                                            "#FFFFFF" to "White",
                                            "#D0BCFF" to "Accent",
                                            "#FFD54F" to "Gold",
                                            "#B0BEC5" to "Gray",
                                            "#80CBC4" to "Turquoise",
                                            "#F48FB1" to "Pink"
                                        ) else listOf(
                                            "#FFFFFF" to "Белый",
                                            "#D0BCFF" to "Акцент",
                                            "#FFD54F" to "Золотой",
                                            "#B0BEC5" to "Серый",
                                            "#80CBC4" to "Бирюза",
                                            "#F48FB1" to "Розовый"
                                        )
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(colorPresets.size) { idx ->
                                                val (hex, name) = colorPresets[idx]
                                                val isSelected = settings.novelDividerColorHex.equals(hex, ignoreCase = true)
                                                FilterChip(
                                                    selected = isSelected,
                                                    onClick = { onUpdateSettings(settings.copy(novelDividerColorHex = hex)) },
                                                    label = { Text(name, fontSize = 11.sp) },
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))
                                        // Live Mini-Preview of Divider
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                                .padding(vertical = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val parsedColor = try {
                                                Color(android.graphics.Color.parseColor(settings.novelDividerColorHex))
                                            } catch (_: Exception) { Color.White }

                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(settings.novelDividerWidthPercent / 100f)
                                                    .height(settings.novelDividerThicknessDp.dp)
                                                    .background(
                                                        color = parsedColor.copy(alpha = settings.novelDividerAlpha),
                                                        shape = RoundedCornerShape(2.dp)
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }


                        item {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        }

                        item {
                            Text(if (isEn) "Chat Scroll Animation" else "Анимация прокрутки чата", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(if (isEn) "Auto-scroll effect and animation to new messages" else "Эффект авто-прокрутки и перемещения к новым сообщениям", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))

                            val scrollAnimations = listOf(
                                "spring" to (if (isEn) "🌸 Smooth Spring (Recommended)" else "🌸 Плавная пружина (Spring / Рекомендуется)"),
                                "bounce" to (if (isEn) "Bouncy Spring" else "Упругий отскок"),
                                "cinematic" to (if (isEn) "🎬 Cinematic Glide" else "🎬 Кинематографичная (Cinematic glide)"),
                                "instant" to (if (isEn) "🚀 Instant (No Animation)" else "🚀 Без анимации (Мгновенный переход)")
                            )

                            scrollAnimations.forEach { (key, label) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (settings.chatScrollAnimation == key) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else Color.Transparent,
                                    border = BorderStroke(
                                        1.dp,
                                        if (settings.chatScrollAnimation == key) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clickable { onUpdateSettings(settings.copy(chatScrollAnimation = key)) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = settings.chatScrollAnimation == key,
                                            onClick = { onUpdateSettings(settings.copy(chatScrollAnimation = key)) }
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(label, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }

                        // Режим отображения отношений: Доска отношений (БЕТА) или классическая Таблица отношений
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Hub,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isEn) "Relationship View Mode in History" else "Отображение отношений в истории",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Text(
                                                text = "BETA",
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isEn) "Choose between interactive Relationship Board and classic Relationship Table." else "Выберите между новой интерактивной «Доской отношений» (по умолчанию) и классической «Таблицей отношений».",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val isBoardSelected = settings.relationshipViewMode != "table"
                                        FilterChip(
                                            selected = isBoardSelected,
                                            onClick = { onUpdateSettings(settings.copy(relationshipViewMode = "board")) },
                                            label = { Text(if (isEn) "Relationship Board" else "Доска отношений", fontSize = 12.sp) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        FilterChip(
                                            selected = !isBoardSelected,
                                            onClick = { onUpdateSettings(settings.copy(relationshipViewMode = "table")) },
                                            label = { Text(if (isEn) "Relationship Table" else "Таблица отношений", fontSize = 12.sp) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        // 1. Live Video Wallpaper (BETA) Switch
                        item(key = "section_wallpapers") {
                            Text(
                                text = if (isEn) "Wallpapers & Chat Background" else "Обои и фон чата",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (settings.liveVideoWallpaperEnabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, if (settings.liveVideoWallpaperEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(if (isEn) "Live Video Wallpaper" else "Живые обои (Видеофон)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)

                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                if (isEn) "Allows selecting video files (.mp4 / .webm) as a seamless animated chat background" else "При включении позволяет выбирать видеофайлы (.mp4 / .webm) в качестве бесшовного анимированного фона для диалогов",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = settings.liveVideoWallpaperEnabled,
                                            onCheckedChange = { onUpdateSettings(settings.copy(liveVideoWallpaperEnabled = it)) }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                if (isEn) "Custom Backgrounds" else "Пользовательские фоны",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    "${customWallpapers.size}",
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            if (settings.liveVideoWallpaperEnabled) {
                                                if (isEn) "Upload images or videos (.mp4) for chat background" else "Загружайте изображения или видео (.mp4) для фона диалогов"
                                            } else {
                                                if (isEn) "Upload any images, artwork or photos to use as chat background" else "Загружайте любые картинки, арты или фотографии и применяйте их для диалогов"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            customWallpaperPicker.launch(if (settings.liveVideoWallpaperEnabled) "*/*" else "image/*")
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(if (settings.liveVideoWallpaperEnabled) Icons.Default.VideoLibrary else Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (settings.liveVideoWallpaperEnabled) {
                                                if (isEn) "+ Photo/Video" else "+ Фото/Видео"
                                            } else {
                                                if (isEn) "+ Upload" else "+ Загрузить"
                                            },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (customWallpapers.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            Icons.Default.Wallpaper,
                                            contentDescription = null,
                                            modifier = Modifier.size(48.dp),
                                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            if (isEn) "No uploaded backgrounds yet" else "У вас пока нет загруженных фонов",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            if (settings.liveVideoWallpaperEnabled) {
                                                if (isEn) "Tap '+ Photo/Video' above to choose an image or video file from device." else "Нажмите «+ Фото/Видео» выше, чтобы выбрать картинку или видеофайл из устройства."
                                            } else {
                                                if (isEn) "Tap '+ Upload' above to choose an image from device gallery. It will be saved locally." else "Нажмите «+ Загрузить» выше, чтобы выбрать картинку из галереи устройства. Она сохранится локально и не исчезнет."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            }
                        } else {
                            item {
                                Text(if (isEn) "Your Collection of Uploaded Backgrounds:" else "Ваша коллекция загруженных фонов:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(customWallpapers) { wallpaperPath ->
                                        val isSelected = settings.chatWallpaperPreset == "custom" && settings.customWallpaperUri == wallpaperPath
                                        val isVideo = wallpaperPath.contains("video", ignoreCase = true) || wallpaperPath.endsWith(".mp4", ignoreCase = true) || wallpaperPath.endsWith(".webm", ignoreCase = true)

                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(2.5.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                            modifier = Modifier
                                                .width(130.dp)
                                                .height(180.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    onUpdateSettings(
                                                        settings.copy(
                                                            chatWallpaperPreset = "custom",
                                                            customWallpaperUri = wallpaperPath,
                                                            liveVideoWallpaperUri = if (isVideo) wallpaperPath else settings.liveVideoWallpaperUri
                                                        )
                                                    )
                                                }
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                if (isVideo) {
                                                    LiveVideoWallpaperPlayer(
                                                        videoUri = wallpaperPath,
                                                        alpha = 0.9f,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    AsyncImage(
                                                        model = ImageRequest.Builder(context)
                                                            .data(wallpaperPath)
                                                            .crossfade(true)
                                                            .build(),
                                                        contentDescription = "Custom wallpaper",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }

                                                // Top-right selection badge or Video indicator
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(6.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    if (isVideo) {
                                                        Surface(
                                                            shape = RoundedCornerShape(4.dp),
                                                            color = Color.Black.copy(alpha = 0.7f)
                                                        ) {
                                                            Text(
                                                                if (isEn) "🎬 Video" else "🎬 Видео",
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color.White,
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    } else {
                                                        Spacer(modifier = Modifier.width(1.dp))
                                                    }

                                                    if (isSelected) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(24.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Default.Check,
                                                                contentDescription = if (isEn) "Selected" else "Выбрано",
                                                                tint = Color.White,
                                                                modifier = Modifier.padding(4.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                // Bottom bar with Delete and Select indicator
                                                Surface(
                                                    shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
                                                    color = Color.Black.copy(alpha = 0.75f),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = if (isSelected) (if (isEn) "Active" else "Активен") else (if (isEn) "Select" else "Выбрать"),
                                                            fontSize = 11.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White
                                                        )
                                                        IconButton(
                                                            onClick = {
                                                                com.example.util.ImageStorageHelper.deleteWallpaperFile(wallpaperPath)
                                                                val updated = settings.withRemovedCustomWallpaper(wallpaperPath)
                                                                onUpdateSettings(updated)
                                                            },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Default.Delete,
                                                                contentDescription = if (isEn) "Delete background" else "Удалить фон",
                                                                tint = Color(0xFFFF6B6B),
                                                                modifier = Modifier.size(16.dp)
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
                        item {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        }

                        item {
                            Text(if (isEn) "Built-in Background Presets" else "Встроенные пресеты фонов", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(if (isEn) "Ready-made atmospheric illustrations and minimalist themes:" else "Готовые атмосферные иллюстрации и минималистичные темы:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(WallpaperPresetsList.filter { !it.isCustom }) { preset ->
                                    val isSelected = settings.chatWallpaperPreset == preset.id
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(2.dp, if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent),
                                        modifier = Modifier
                                            .width(110.dp)
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                onUpdateSettings(settings.copy(chatWallpaperPreset = preset.id))
                                            }
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            when {
                                                preset.id == "none" -> {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(MaterialTheme.colorScheme.background),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(Icons.Default.Block, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                                else -> {
                                                    com.example.ui.components.ProceduralWallpaper(
                                                        preset = preset.id,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }

                                            // Label overlay
                                            Surface(
                                                shape = RoundedCornerShape(topStart = 8.dp),
                                                color = Color.Black.copy(alpha = 0.7f),
                                                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = preset.displayName(isEn),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 10.sp,
                                                        color = Color.White,
                                                        maxLines = 1
                                                    )
                                                }
                                            }

                                            if (isSelected) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp)
                                                ) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.padding(2.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            // Parallax Switch & Alpha Slider Card
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.ScreenRotation, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (isEn) "Parallax Effect" else "Параллакс-эффект", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                            }
                                            Text(
                                                if (isEn) "Background tilts smoothly when device moves via accelerometer, creating depth" else "Фон плавно смещается при наклоне устройства благодаря датчику акселерометра, создавая эффект глубины",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = settings.parallaxEnabled,
                                            onCheckedChange = { onUpdateSettings(settings.copy(parallaxEnabled = it)) }
                                        )
                                    }
                                    
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.FilterFrames, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (isEn) "Frame Parallax Effect" else "Параллакс-эффект рамок", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                            }
                                            Text(
                                                if (isEn) "Avatar frames shift on device tilt" else "Рамки аватара смещаются при наклоне устройства",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = settings.frameParallaxEnabled,
                                            onCheckedChange = { onUpdateSettings(settings.copy(frameParallaxEnabled = it)) }
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (isEn) "Frame Repository" else "Хранилище рамок", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                            }
                                            Text(
                                                if (isEn) "Browse all frames including Halloween, and download new ones for bots" else "Просмотр всех рамок, включая Halloween, и загрузка новых для ботов",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            onClick = { showFrameRepositoryDialog = true },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(if (isEn) "Open" else "Открыть", fontSize = 12.sp)
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(if (isEn) "Background Darkening (Opacity)" else "Затемнение фона (Прозрачность)", style = MaterialTheme.typography.bodyMedium)
                                            Text("${(settings.chatWallpaperAlpha * 100).toInt()}%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Slider(
                                            value = settings.chatWallpaperAlpha,
                                            onValueChange = { onUpdateSettings(settings.copy(chatWallpaperAlpha = it)) },
                                            valueRange = 0.1f..0.85f
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            // Live Interactive Preview Box
                            Text(if (isEn) "Live Chat Preview" else "Живой предпросмотр чата", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(if (isEn) "Tilt your phone to appreciate parallax and message contrast:" else "Наклоните телефон, чтобы оценить параллакс и контрастность реплик:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    // Parallax / Video Wallpaper
                                    ParallaxChatWallpaper(
                                        preset = settings.chatWallpaperPreset,
                                        customUri = settings.customWallpaperUri,
                                        alpha = settings.chatWallpaperAlpha,
                                        parallaxEnabled = settings.parallaxEnabled && !isScrolling,
                                        liveVideoWallpaperEnabled = settings.liveVideoWallpaperEnabled && !isScrolling,
                                        liveVideoWallpaperUri = settings.liveVideoWallpaperUri.ifBlank { settings.customWallpaperUri }
                                    )

                                    // Sample chat messages
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        // Character bubble
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            AppLogo(size = 28.dp, shapeRadius = 14.dp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomEnd = 12.dp, bottomStart = 2.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                            ) {
                                                Text(
                                                    text = if (isEn) "*smiled softly* The atmosphere here is truly special..." else "*тихо улыбнулась* Атмосфера здесь действительно особенная...",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }

                                        // User bubble
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 2.dp),
                                                color = Color(settings.accentColorLong).copy(alpha = 0.35f),
                                                border = BorderStroke(1.dp, Color(settings.accentColorLong).copy(alpha = 0.6f))
                                            ) {
                                                Text(
                                                    text = if (isEn) "Yes, the new colors and background look great!" else "Да, новые цвета и фон отлично смотрятся!",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }


                }

                // 3. ИИ и Провайдеры (Провайдеры, порог безопасности Gemini, NSFW 18+, Голосовые)
                if (activeCategorySection == null || activeCategorySection == 3) {
                        item(key = "section_ai_models") {
                            Text(
                                text = if (isEn) "AI & Providers" else "ИИ и Провайдеры",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Button(
                                onClick = onOpenProviders,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Cloud, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isEn) "Configure AI Providers (OpenRouter / DeepSeek / Gemini)" else "Настроить AI-провайдеры (OpenRouter / DeepSeek / Gemini)")
                            }
                        }

                        // Gemini Model Safety Threshold Slider (Shown if main provider is Google Gemini)
                        if (isGeminiMain) {
                            item(key = "gemini_safety_threshold") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Security,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = if (isEn) "Gemini Safety Threshold" else "Порог безопасности Gemini",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                            ) {
                                                Text(
                                                    text = "PROHIBITED_CONTENT FIX",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.sp,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = if (isEn) "Controls safetySettings API filters (Harassment, Hate Speech, Sexually Explicit, Dangerous Content). Set to 'Disabled (BLOCK_NONE)' to prevent empty responses caused by PROHIBITED_CONTENT blocks." else "Управляет фильтрацией safetySettings API (Harassment, Hate Speech, Sexually Explicit, Dangerous Content). Установите 'Отключено (BLOCK_NONE)', чтобы исключить пустые ответы из-за блокировки PROHIBITED_CONTENT.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))

                                        val safetyLevels = listOf(
                                            "BLOCK_NONE" to ((if (isEn) "Disabled (BLOCK_NONE)" else "Отключено (BLOCK_NONE)") to (if (isEn) "Full roleplay freedom, censorship removed" else "Полная свобода ролплея, блокировки сняты")),
                                            "BLOCK_ONLY_HIGH" to ((if (isEn) "Minimal (BLOCK_ONLY_HIGH)" else "Минимальный (BLOCK_ONLY_HIGH)") to (if (isEn) "Block extreme risk only" else "Блокировать только экстремальный риск")),
                                            "BLOCK_MEDIUM_AND_ABOVE" to ((if (isEn) "Standard (BLOCK_MEDIUM_AND_ABOVE)" else "Стандартный (BLOCK_MEDIUM_AND_ABOVE)") to (if (isEn) "Block medium and high risk" else "Блокировать средний и высокий риск")),
                                            "BLOCK_LOW_AND_ABOVE" to ((if (isEn) "Strict (BLOCK_LOW_AND_ABOVE)" else "Строгий (BLOCK_LOW_AND_ABOVE)") to (if (isEn) "Block most controversial themes" else "Блокировать большинство спорных тем"))
                                        )
                                        val currentIdx = safetyLevels.indexOfFirst { it.first == settings.geminiSafetyThreshold }.coerceAtLeast(0)

                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = safetyLevels[currentIdx].second.first,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = safetyLevels[currentIdx].second.second,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        Slider(
                                            value = currentIdx.toFloat(),
                                            onValueChange = { newVal ->
                                                val newIdx = kotlin.math.round(newVal).toInt().coerceIn(0, 3)
                                                val newThreshold = safetyLevels[newIdx].first
                                                if (newThreshold != settings.geminiSafetyThreshold) {
                                                    onUpdateSettings(settings.copy(geminiSafetyThreshold = newThreshold))
                                                }
                                            },
                                            valueRange = 0f..3f,
                                            steps = 2,
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(if (isEn) "Disabled" else "Отключено", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            Text(if (isEn) "Minimal" else "Минимум", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(if (isEn) "Standard" else "Стандарт", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(if (isEn) "Strict" else "Строгий", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (isEn) "Global NSFW 18+" else "Глобальный NSFW 18+", fontWeight = FontWeight.Bold)
                                    Text(if (isEn) "Automatically enable 18+ for mature characters" else "Автоматически включать 18+ для взрослых персонажей", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = settings.globalDefaultNsfw,
                                    onCheckedChange = { onUpdateSettings(settings.copy(globalDefaultNsfw = it)) }
                                )
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                modifier = Modifier
                                    .studioElement("settings_tts_card")
                                    .fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Mic,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(if (isEn) "Voice Messages" else "Голосовые сообщения", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            if (isEn) "Record voice messages with speech recognition. Bot receives transcript and voice player is active in chat" else "Запись голосовых реплик с распознаванием речи. Бот получает распознанный текст, а вам доступен плеер записи в чате",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Switch(
                                        checked = settings.voiceMessagesEnabled,
                                        onCheckedChange = { onUpdateSettings(settings.copy(voiceMessagesEnabled = it)) }
                                    )
                                }
                            }
                        }

                }

                // 4. Поведение и Память (Промпт, Контекст, Генерация, #VERITY)
                if (activeCategorySection == null || activeCategorySection == 4) {
                        // Custom Global System Prompt
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                modifier = Modifier
                                    .studioElement("settings_generation_card")
                                    .fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            if (isEn) "Custom Global System Prompt" else "Пользовательский системный промпт",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            if (isEn) "Additional global directives for all bots (or replace system prompt style)" else "Дополнительные общие директивы для всех ботов (или замена системного стиля)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Small download button proposing to download the system prompt with warning
                                        FilledTonalButton(
                                            onClick = { showDownloadPromptConfirmDialog = true },
                                            enabled = !isDownloadingPrompt,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            if (isDownloadingPrompt) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(14.dp),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            } else {
                                                Icon(
                                                    Icons.Default.CloudDownload,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (isEn) "Download" else "Скачать", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }

                                        if (settings.customSystemPrompt.isNotBlank()) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            TextButton(
                                                onClick = {
                                                    onUpdateSettings(
                                                        settings.copy(
                                                            customSystemPrompt = "",
                                                            systemPromptVersion = "",
                                                            downloadedSystemPrompt = "",
                                                            isSystemPromptUserModified = false
                                                        )
                                                    )
                                                },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                modifier = Modifier.height(32.dp)
                                            ) {
                                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(if (isEn) "Reset" else "Сбросить", fontSize = 11.sp)
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Display version above system prompt ONLY if not modified by user
                                    if (settings.isSystemPromptUnmodified && settings.systemPromptVersion.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                            modifier = Modifier.padding(bottom = 6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Verified,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Версия системного промпта: ${settings.systemPromptVersion}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }

                                    var customPromptInput by remember(settings.customSystemPrompt) {
                                        mutableStateOf(settings.customSystemPrompt)
                                    }

                                    OutlinedTextField(
                                        value = customPromptInput,
                                        onValueChange = { newValue ->
                                            customPromptInput = newValue
                                            val isModified = settings.downloadedSystemPrompt.isNotBlank() &&
                                                newValue.trim() != settings.downloadedSystemPrompt.trim()
                                            onUpdateSettings(
                                                settings.copy(
                                                    customSystemPrompt = newValue,
                                                    isSystemPromptUserModified = isModified
                                                )
                                            )
                                        },
                                        placeholder = {
                                            Text(if (isEn) "Leave empty to use standard high-quality engine prompt..." else "Оставьте пустым для использования стандартного качественного промпта движка...")
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 100.dp, max = 220.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                        )
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    OutlinedButton(
                                        onClick = { showDefaultPromptDialog = true },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(if (isEn) "View Default System Prompt" else "Просмотреть стандартный системный промпт")
                                    }

                                    if (settings.customSystemPrompt.isBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            if (isEn) "Using standard engine system prompt with support for natural thoughts, dialogue, and emotional depth." else "Используется стандартный системный промпт движка с поддержкой естественных мыслей, диалогов и эмоционального погружения.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Text(if (isEn) "System Context Length (Messages)" else "Длина системного контекста (Сообщений)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(if (isEn) "Recent message history sent to model: ${settings.contextWindowSize}" else "Сколько последних реплик передаётся модели в промпте: ${settings.contextWindowSize}", style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = settings.contextWindowSize.toFloat(),
                                onValueChange = { onUpdateSettings(settings.copy(contextWindowSize = it.toInt())) },
                                valueRange = 4f..50f,
                                steps = 45
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (isEn) "Character Card Length Limit" else "Лимит карточки персонажа", fontWeight = FontWeight.Bold)
                                    Text(if (isEn) "Extended bot description mode (up to 50,000 chars)" else "Режим расширенного описания бота (до 50000 символов)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = settings.characterLimitMode == "extended",
                                    onCheckedChange = {
                                        onUpdateSettings(settings.copy(characterLimitMode = if (it) "extended" else "standard"))
                                    }
                                )
                            }
                        }

                        item(key = "section_behavior") {
                            Text(
                                text = if (isEn) "Behavior & Memory" else "Поведение и Память",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Tune,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = if (isEn) "Global Max Output Tokens Limit" else "Глобальный лимит токенов на ответ ИИ",
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = if (isEn) "Universal setting for all chats, characters and models: ${settings.defaultMaxTokens} tokens (~${(settings.defaultMaxTokens * 0.75).toInt()} words)" else "Единая настройка для всех чатов, персонажей и моделей: ${settings.defaultMaxTokens} токенов (~${(settings.defaultMaxTokens * 0.75).toInt()} слов)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Slider(
                                        value = settings.defaultMaxTokens.toFloat().coerceIn(100f, 8192f),
                                        onValueChange = { onUpdateSettings(settings.copy(defaultMaxTokens = it.toInt())) },
                                        valueRange = 100f..8192f,
                                        steps = 80
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = if (isEn) "Quick preset selection:" else "Быстрый выбор пресетов:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))

                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(listOf(250, 500, 1000, 1500, 2048, 4096, 8192)) { preset ->
                                            FilterChip(
                                                selected = settings.defaultMaxTokens == preset,
                                                onClick = { onUpdateSettings(settings.copy(defaultMaxTokens = preset)) },
                                                label = { Text("$preset", fontSize = 11.sp) },
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (isEn) "With a low token limit, the model generates concise, punchy messages while ensuring logical completion of all sentences without cutting off mid-text." else "При низком лимите токенов модель генерирует короткие, ёмкие посты с обязательным логическим завершением всех фраз и предложений, без обрыва текста на середине.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            if (isEn) "Bot Text Appearance Mode" else "Режим появления текста бота",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        if (isEn) "Choose between character typing effect and instant output" else "Выбор между эффектом печати символов и мгновенным выводом ответа",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = settings.botTextAppearanceMode == "typing",
                                            onClick = { onUpdateSettings(settings.copy(botTextAppearanceMode = "typing")) },
                                            label = { Text(if (isEn) "Typing" else "Печатание", fontSize = 12.sp) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        FilterChip(
                                            selected = settings.botTextAppearanceMode == "instant",
                                            onClick = { onUpdateSettings(settings.copy(botTextAppearanceMode = "instant")) },
                                            label = { Text(if (isEn) "Instant" else "Мгновенно", fontSize = 12.sp) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (settings.botTextAppearanceMode == "typing") {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = if (isEn) "Typing speed: ${settings.botTypingSpeedMs} ms/char" else "Скорость печатания: ${settings.botTypingSpeedMs} мс/символ",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Slider(
                                            value = settings.botTypingSpeedMs.toFloat().coerceIn(1f, 100f),
                                            onValueChange = { onUpdateSettings(settings.copy(botTypingSpeedMs = it.toInt())) },
                                            valueRange = 1f..100f,
                                            steps = 20
                                        )
                                        LazyRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            items(listOf(
                                                5 to (if (isEn) "Fast (5ms)" else "Быстро (5мс)"),
                                                15 to (if (isEn) "Standard (15ms)" else "Стандарт (15мс)"),
                                                30 to (if (isEn) "Slow (30ms)" else "Медленно (30мс)"),
                                                60 to (if (isEn) "Smooth (60ms)" else "Плавно (60мс)")
                                            )) { (preset, label) ->
                                                FilterChip(
                                                    selected = settings.botTypingSpeedMs == preset,
                                                    onClick = { onUpdateSettings(settings.copy(botTypingSpeedMs = preset)) },
                                                    label = { Text(label, fontSize = 11.sp) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // RAG Search Settings
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(if (isEn) "Hybrid Search RAG (Lore DB)" else "Гибридный поиск RAG (База знаний)", fontWeight = FontWeight.Bold)
                                            Text(
                                                text = if (isEn) "Contextual retrieval of memory for huge lore bases." else "Автоматическая векторная индексация для гигантских описаний.",
                                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = settings.ragEnabled,
                                            onCheckedChange = { onUpdateSettings(settings.copy(ragEnabled = it)) }
                                        )
                                    }

                                    if (settings.ragEnabled) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedTextField(
                                            value = settings.ragEmbeddingModel,
                                            onValueChange = { onUpdateSettings(settings.copy(ragEmbeddingModel = it)) },
                                            placeholder = {
                                                Text(if (isEn) "Default for current provider" else "По умолчанию для провайдера")
                                            },
                                            label = {
                                                Text(if (isEn) "Embedding Model (optional)" else "Модель эмбеддингов (опционально)")
                                            },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Custom Context Token Limit Setting
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = if (isEn) "Context Token Limit" else "Лимит контекста (токенов)",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (settings.customContextLimit == 0) {
                                            if (isEn) "Auto by model (Gemini 1M, Claude 200k, GPT-4o 128k)" else "Автоопределение по модели (Gemini 1M, Claude 200k, GPT-4o 128k)"
                                        } else {
                                            if (isEn) "Manual limit: ${settings.customContextLimit} tokens" else "Ручной лимит: ${settings.customContextLimit} токенов"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        val presets = listOf(
                                            0 to (if (isEn) "Auto (Model)" else "Авто (По модели)"),
                                            8192 to "8k",
                                            16384 to "16k",
                                            32768 to "32k",
                                            128000 to "128k",
                                            1000000 to "1M"
                                        )
                                        items(presets) { (valTokens, label) ->
                                            FilterChip(
                                                selected = settings.customContextLimit == valTokens,
                                                onClick = { onUpdateSettings(settings.copy(customContextLimit = valTokens)) },
                                                label = { Text(label, fontSize = 11.5.sp) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FastForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(if (isEn) "Continue Story on Empty 'Send'" else "Продолжение по кнопке «Отправить»", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                        Text(if (isEn) "If input field is empty, tapping ⏩ sends an invisible command to continue its thought or story." else "Если поле ввода пустое, нажатие на кнопку ⏩ отправляет невидимую команду боту продолжать свою мысль или историю.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(if (isEn) "Background Generation & Service" else "Генерация в фоне и служба", fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer
                                        ) {
                                            Text(if (isEn) "BACKGROUND" else "ФОН", fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), color = MaterialTheme.colorScheme.tertiary)
                                        }
                                    }
                                    Text(if (isEn) "Continue generation when app is minimized or screen is off, sending a notification when ready" else "Продолжать генерацию при свёрнутом приложении или выключенном экране с присылкой уведомления о готовности", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = settings.backgroundNotificationsEnabled,
                                    onCheckedChange = { onUpdateSettings(settings.copy(backgroundNotificationsEnabled = it)) }
                                )
                            }
                        }

                        // Пасхалка #VERITY (доступна для тех, кто ее ранее активировал)
                        val isVerityUnlockedNow = settings.verityUnlocked || settings.easterEggCode.trim().removePrefix("#").equals("VERITY", ignoreCase = true)
                        if (isVerityUnlockedNow) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFEAB308).copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color(0xFFEAB308).copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .studioElement("settings_easter_egg_card")
                                        .fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = if (isEn) "#VERITY Unlocked" else "Пасхалка #VERITY открыта",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFFFACC15)
                                                )
                                                Text(
                                                    text = if (isEn) "Current Form: ${VerityStage.fromScore(settings.verityFormScore).title} (${settings.verityFormScore})" else "Текущая форма: ${VerityStage.fromScore(settings.verityFormScore).title} (${settings.verityFormScore})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Button(
                                                onClick = { launchVerityGame() },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(0xFFEAB308),
                                                    contentColor = Color.Black
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Text(if (isEn) "Play" else "Играть", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                            }
                                        }

                                        HorizontalDivider(color = Color(0xFFEAB308).copy(alpha = 0.25f))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                                Text(
                                                    text = if (isEn) "Show 😊 button in hotbar" else "Показывать кнопку 😊 в хотбаре",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = if (isEn) "If turned off, emoji button in hotbar will be hidden" else "Если выключить, кнопка со смайликом в хотбаре будет скрыта",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = settings.showVerityInHotbar,
                                                onCheckedChange = { show ->
                                                    onUpdateSettings(
                                                        settings.copy(
                                                            verityUnlocked = true,
                                                            showVerityInHotbar = show,
                                                            isHotbarVisible = if (show) true else settings.isHotbarVisible
                                                        )
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                }

                // 5. Плагины (Плагины и моды Lua + Motion Blur)
                if (activeCategorySection == null || activeCategorySection == 5) {
                    item(key = "section_plugins_entry") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Extension, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = if (isFemboy) "🔌 Плагинчики и Моды (uwu)" else if (isEn) "Plugins & Extensions" else "Плагины и Расширения",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (isEn) "Manage motion blur, import .uplugin scripts and test Lua code" else "Управление Motion Blur, импорт скриптов .uplugin и исполнение Lua-кода",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    onClick = onOpenPlugins,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = if (isEn) "Open Lua Plugin Manager" else "Открыть менеджер плагинов (Lua)",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = if (isEn) "Manage mods, inspect logs, test scripts in IDE" else "Управление модами, оверлеи, слэш-команды и IDE",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Motion Blur Switch
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Text("Motion Blur", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            if (isEn) "Applies dynamic motion blur during rapid list scrolling" else "Динамическое размытие элементов при быстром скролле",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Switch(
                                        checked = settings.pluginMotionBlurEnabled,
                                        onCheckedChange = { onUpdateSettings(settings.copy(pluginMotionBlurEnabled = it)) }
                                    )
                                }

                                if (settings.pluginMotionBlurEnabled) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(if (isEn) "Blur Intensity" else "Сила размытия (Blur)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                        Text("${settings.pluginMotionBlurIntensity.toInt()} dp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                    Slider(
                                        value = settings.pluginMotionBlurIntensity,
                                        onValueChange = { onUpdateSettings(settings.copy(pluginMotionBlurIntensity = it)) },
                                        valueRange = 2f..30f
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. О приложении (Логотип, версия, обновления, Telegram, Особенности)
                if (activeCategorySection == null || activeCategorySection == 6) {
                        item(key = "section_system") {
                            Text(
                                text = if (isEn) "About & Updates" else "О приложении",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    AppLogo(size = 64.dp, shapeRadius = 32.dp)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("Untitled", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (isEn) "Version 1.1.0 • Free Roleplay Engine" else "Версия 1.1.0 • Свободный ролевой движок",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) {
                                                val now = System.currentTimeMillis()
                                                if (now - lastVersionTapTime > 1800L) {
                                                    versionTapCount = 1
                                                } else {
                                                    versionTapCount++
                                                }
                                                lastVersionTapTime = now

                                                if (versionTapCount in 3..6) {
                                                    val stepsLeft = 7 - versionTapCount
                                                    android.widget.Toast.makeText(
                                                        context,
                                                        if (isEn) "Only $stepsLeft taps away from Android 11 Easter Egg!" else "Осталось $stepsLeft нажатий до пасхалки!",
                                                        android.widget.Toast.LENGTH_SHORT
                                                    ).show()
                                                } else if (versionTapCount >= 7) {
                                                    versionTapCount = 0
                                                    showAndroid11EasterEgg = true
                                                }
                                            }
                                    )
                                    
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = if (isEn) "Powerful, independent roleplay engine for communicating with your favorite characters. Uncensored, no strict limits, supporting open AI providers and local data privacy." else "Мощный, независимый ролплей-движок для общения с любимыми персонажами. Без цензуры, без жестких лимитов, с поддержкой открытых ИИ-провайдеров и локальной конфиденциальностью данных.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Remote Update Status & Config Card
                        item {
                            var isCheckingUpdate by remember { mutableStateOf(false) }
                            var updateResultText by remember { mutableStateOf<String?>(if (isEn) "Version ${com.example.util.RemoteUpdateChecker.CURRENT_APP_VERSION} (Current)" else "Версия ${com.example.util.RemoteUpdateChecker.CURRENT_APP_VERSION} (Актуальная)") }
                            var isNewerAvailable by remember { mutableStateOf(false) }
                            val coroutineScope = rememberCoroutineScope()

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                Icons.Default.CloudSync,
                                                contentDescription = null,
                                                tint = if (isNewerAvailable) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = if (isEn) "Remote Updates" else "Дистанционные обновления",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = updateResultText ?: "Версия ${com.example.util.RemoteUpdateChecker.CURRENT_APP_VERSION}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (isNewerAvailable) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }

                                        FilledTonalButton(
                                            onClick = {
                                                isCheckingUpdate = true
                                                coroutineScope.launch {
                                                    val result = com.example.util.RemoteUpdateChecker.checkForUpdates()
                                                    isCheckingUpdate = false
                                                    if (result.isSuccess) {
                                                        val manifest = result.getOrNull()
                                                        if (manifest?.hasUpdate == true) {
                                                            isNewerAvailable = true
                                                            updateResultText = if (isEn) "🚀 New version available: v${manifest.latestVersion}!" else "🚀 Есть новая версия: v${manifest.latestVersion}!"
                                                        } else {
                                                            isNewerAvailable = false
                                                            updateResultText = if (isEn) "✅ Latest version v${com.example.util.RemoteUpdateChecker.CURRENT_APP_VERSION}" else "✅ Актуальная версия v${com.example.util.RemoteUpdateChecker.CURRENT_APP_VERSION}"
                                                        }
                                                    } else {
                                                        isNewerAvailable = false
                                                        updateResultText = if (isEn) "ℹ️ Latest version v${com.example.util.RemoteUpdateChecker.CURRENT_APP_VERSION} (Server did not respond)" else "ℹ️ Актуальная версия v${com.example.util.RemoteUpdateChecker.CURRENT_APP_VERSION} (Сервер не ответил)"
                                                    }
                                                }
                                            },
                                            enabled = !isCheckingUpdate,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            if (isCheckingUpdate) {
                                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                            } else {
                                                Text(if (isEn) "Check" else "Проверить", fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }


                        if (settings.developerSettingsUnlocked) {
                            item {
                                OutlinedButton(
                                    onClick = onOpenDeveloperSettings,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f))
                                ) {
                                    Icon(Icons.Default.Code, contentDescription = null, tint = Color(0xFF10B981))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isEn) "Developer Settings" else "Настройки разработчика",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Telegram Channel Card
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        try {
                                            val intent = android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                Uri.parse("https://t.me/UntitledAI")
                                            )
                                            context.startActivity(intent)
                                        } catch (_: Exception) {
                                            // fallback
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF229ED9),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Send,
                                                contentDescription = "Telegram",
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isEn) "Engine Telegram Channel" else "Telegram-канал движка",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isEn) "@UntitledAI • News, updates, and support" else "@UntitledAI • Новости, обновления и поддержка",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Icon(
                                         imageVector = Icons.Default.OpenInNew,
                                         contentDescription = if (isEn) "Open" else "Открыть",
                                         tint = MaterialTheme.colorScheme.primary,
                                         modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        item {
                            OutlinedButton(
                                onClick = { showFeaturesDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isEn) "Application Features" else "Особенности приложения")
                            }
                        }

                }
            }
        }
        }

        // Floating iOS-style Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .onGloballyPositioned { headerHeightPx = it.size.height }
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            screenBg.copy(alpha = 0.94f),
                            screenBg.copy(alpha = 0.74f),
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
                    .studioElement("settings_top_bar")
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(cardBg.copy(alpha = 0.9f))
                        .border(1.dp, hairlineBorder, CircleShape)
                        .clickable {
                            if (isVaultHub && vaultHubSection != null) {
                                vaultHubSection = null
                            } else {
                                onBack()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                        contentDescription = if (isEn) "Back" else "Назад",
                        tint = primaryLabel,
                        modifier = Modifier
                            .size(16.dp)
                            .offset(x = 2.dp)
                    )
                }
                Text(
                    text = if (isVaultHub && vaultHubSection != null) {
                        when (vaultHubSection) {
                            0 -> if (isEn) "Data" else "Данные"
                            1 -> if (isEn) "Appearance" else "Оформление"
                            2 -> if (isEn) "Chats" else "Чаты"
                            3 -> if (isEn) "AI & Providers" else "ИИ и провайдеры"
                            4 -> if (isEn) "Behavior" else "Поведение"
                            5 -> if (isEn) "Plugins" else "Плагины"
                            6 -> if (isEn) "About" else "О приложении"
                            else -> if (isEn) "Settings" else "Настройки"
                        }
                    } else {
                        if (isEn) "Settings" else "Настройки"
                    },
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryLabel,
                    letterSpacing = (-0.5).sp
                )
            }
        }
        } // end layerBackdrop content Box

        // Glass iOS Overlays for Settings Popups
        if (showCustomHexDialog) {
            var hexInput by remember {
                mutableStateOf(String.format("#%06X", 0xFFFFFF and settings.accentColorLong.toInt()))
            }
            var parseError by remember { mutableStateOf(false) }
            val parsedColor: Color? = remember(hexInput) {
                try {
                    val clean = hexInput.trim().removePrefix("#")
                    if (clean.length == 6) {
                        val colorInt = clean.toLong(16)
                        parseError = false
                        Color(0xFF000000 or colorInt)
                    } else {
                        parseError = true
                        null
                    }
                } catch (_: Exception) {
                    parseError = true
                    null
                }
            }
            SettingsGlassOverlay(
                title = if (isEn) "Custom HEX Color" else "Свой HEX-цвет",
                settings = settings,
                backdrop = settingsDialogBackdrop,
                isLight = isLight,
                cardBg = cardBg,
                elevatedBg = elevatedBg,
                hairlineBorder = hairlineBorder,
                primaryLabel = primaryLabel,
                secondaryLabel = secondaryLabel,
                onDismiss = { showCustomHexDialog = false }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { hexInput = it },
                        label = { Text(if (isEn) "HEX code" else "HEX-код") },
                        placeholder = { Text("#7C3AED") },
                        singleLine = true,
                        isError = parseError,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(if (isEn) "Preview" else "Предпросмотр", style = MaterialTheme.typography.bodyMedium, color = secondaryLabel)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(parsedColor ?: Color.Gray)
                                .border(1.dp, hairlineBorder, CircleShape)
                        )
                    }
                    if (parseError) {
                        Text(if (isEn) "Enter a valid 6-digit HEX (e.g. #9333EA)" else "Введи корректный 6-значный HEX (#9333EA)", color = cs.error, style = MaterialTheme.typography.labelSmall)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showCustomHexDialog = false },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, hairlineBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isEn) "Cancel" else "Отмена", color = primaryLabel)
                        }
                        Button(
                            onClick = {
                                val clean = hexInput.trim().removePrefix("#")
                                try {
                                    val colorLong = 0xFF000000L or clean.toLong(16)
                                    onUpdateSettings(settings.copy(accentColorLong = colorLong))
                                    showCustomHexDialog = false
                                } catch (_: Exception) {}
                            },
                            enabled = !parseError && parsedColor != null,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = accentFill, contentColor = onAccentFill),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isEn) "Apply" else "Применить", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (showDefaultPromptDialog) {
            val defaultTemplate = remember {
                com.example.ai.engine.RoleplayPromptBuilder.getDefaultSystemPromptTemplate("{{char}}")
            }
            SettingsGlassOverlay(
                title = if (isEn) "Default System Prompt" else "Стандартный промпт",
                settings = settings,
                backdrop = settingsDialogBackdrop,
                isLight = isLight,
                cardBg = cardBg,
                elevatedBg = elevatedBg,
                hairlineBorder = hairlineBorder,
                primaryLabel = primaryLabel,
                secondaryLabel = secondaryLabel,
                onDismiss = { showDefaultPromptDialog = false }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isEn) "Used when custom prompt is empty. {{char}} and {{user}} are replaced automatically." else "Используется, когда свой промпт пуст. {{char}} и {{user}} подставляются автоматически.",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryLabel
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 320.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = elevatedBg,
                        border = BorderStroke(1.dp, hairlineBorder)
                    ) {
                        SelectionContainer {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = defaultTemplate,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp
                                    ),
                                    color = primaryLabel
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Default System Prompt", defaultTemplate)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, if (isEn) "Copied" else "Скопировано", Toast.LENGTH_SHORT).show()
                            },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, hairlineBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isEn) "Copy" else "Копировать", color = primaryLabel)
                        }
                        Button(
                            onClick = {
                                onUpdateSettings(settings.copy(customSystemPrompt = defaultTemplate))
                                showDefaultPromptDialog = false
                                Toast.makeText(context, if (isEn) "Inserted" else "Вставлено в поле", Toast.LENGTH_SHORT).show()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = accentFill, contentColor = onAccentFill),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isEn) "Use" else "Вставить", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (showDownloadPromptConfirmDialog) {
            SettingsGlassOverlay(
                title = if (isEn) "Download System Prompt?" else "Скачать системный промпт?",
                settings = settings,
                backdrop = settingsDialogBackdrop,
                isLight = isLight,
                cardBg = cardBg,
                elevatedBg = elevatedBg,
                hairlineBorder = hairlineBorder,
                primaryLabel = primaryLabel,
                secondaryLabel = secondaryLabel,
                onDismiss = { showDownloadPromptConfirmDialog = false }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isEn) "Current custom prompt will be replaced with the latest prompt from GitHub." else "Текущий системный промпт будет заменён на актуальный из репозитория GitHub.",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryLabel
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDownloadPromptConfirmDialog = false },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, hairlineBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isEn) "Cancel" else "Отмена", color = primaryLabel)
                        }
                        Button(
                            onClick = {
                                showDownloadPromptConfirmDialog = false
                                isDownloadingPrompt = true
                                coroutineScope.launch {
                                    val result = com.example.util.SystemPromptManager.fetchRemoteSystemPrompt()
                                    isDownloadingPrompt = false
                                    if (result.isSuccess) {
                                        val remote = result.getOrNull()
                                        if (remote != null && remote.prompt.isNotBlank()) {
                                            onUpdateSettings(
                                                settings.copy(
                                                    customSystemPrompt = remote.prompt,
                                                    systemPromptVersion = remote.version,
                                                    downloadedSystemPrompt = remote.prompt,
                                                    isSystemPromptUserModified = false,
                                                    isSystemPromptFirstLaunchDone = true
                                                )
                                            )
                                            Toast.makeText(context, "Промпт (v${remote.version}) установлен", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "Не удалось разобрать промпт", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        Toast.makeText(context, "Ошибка: ${result.exceptionOrNull()?.localizedMessage ?: "Нет сети"}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isEn) "Replace" else "Заменить", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (showFeaturesDialog) {
            SettingsGlassOverlay(
                title = if (isEn) "Application Features" else "Особенности приложения",
                settings = settings,
                backdrop = settingsDialogBackdrop,
                isLight = isLight,
                cardBg = cardBg,
                elevatedBg = elevatedBg,
                hairlineBorder = hairlineBorder,
                primaryLabel = primaryLabel,
                secondaryLabel = secondaryLabel,
                onDismiss = { showFeaturesDialog = false }
            ) {
                val features = if (isEn) listOf(
                    "Open access to OpenRouter, Polza.ai, Groq, and compatible endpoints",
                    "Full support for roleplay without topic restrictions",
                    "User Personas: choose your identity for each dialogue",
                    "Built-in Untitled Assistant for help and debugging",
                    "Dialogue branching and alternative story paths",
                    "Custom wallpapers, parallax effect and color themes",
                    "Full backup and character export to JSON"
                ) else listOf(
                    "Открытый доступ к OpenRouter, Polza.ai, Groq и совместимым эндпоинтам",
                    "Полное отсутствие ограничений тем",
                    "Персоны пользователя: выбор от чьего лица ведётся диалог",
                    "Встроенный Untitled Ассистент для помощи и отладки",
                    "Ветвление диалогов и альтернативные сюжеты",
                    "Темы, Liquid Glass и живые обои",
                    "Полное резервное копирование в ZIP"
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    features.forEach { feat ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(accentFill)
                            )
                            Text(
                                text = feat,
                                style = MaterialTheme.typography.bodySmall,
                                color = secondaryLabel
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { showFeaturesDialog = false },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = accentFill, contentColor = onAccentFill),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isEn) "Close" else "Закрыть", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun SettingsGlassOverlay(
    title: String,
    settings: UserSettings,
    backdrop: com.kyant.backdrop.Backdrop,
    isLight: Boolean,
    cardBg: Color,
    elevatedBg: Color,
    hairlineBorder: Color,
    primaryLabel: Color,
    secondaryLabel: Color,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isLight) 0.34f else 0.56f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        val shape = RoundedCornerShape(24.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 440.dp)
                .liquidGlassBackdrop(
                    userSettings = settings,
                    shape = shape,
                    backdrop = backdrop,
                    fallbackColor = cardBg,
                    fallbackBorder = BorderStroke(1.dp, hairlineBorder)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = primaryLabel,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(elevatedBg)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = secondaryLabel,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                content()
            }
        }
    }
}
