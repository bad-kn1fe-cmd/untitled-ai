package com.example.ui.screens.vault

import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.R
import com.example.ui.components.motionBlurOnScroll
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.data.datastore.CustomChatFolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.datastore.UserSettings
import com.example.data.local.entity.AiProviderProfileEntity
import com.example.data.local.entity.CharacterEntity
import com.example.data.local.entity.ChatEntity
import com.example.data.local.entity.RelationshipTableEntity
import com.example.data.local.entity.StoryEntity
import com.example.data.local.entity.UserPersonaEntity
import com.example.data.repository.StoreBotItem
import com.example.ui.components.AppAsyncImage
import com.example.ui.components.AvatarImage
import com.example.ui.components.FontPickerDialog
import com.example.ui.components.AdaptiveIconText
import com.example.ui.components.AdaptiveUiIcon
import com.example.ui.components.liquidGlassBackdrop
import com.example.ui.components.rememberLiquidGlassStyle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import com.example.ui.screens.characters.ChatSelectionDialog
import com.example.ui.viewmodels.MainViewModel
import com.example.ui.viewmodels.MainViewModel.StoreUiState
import kotlinx.coroutines.launch
import org.json.JSONArray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultHubScreen(
    characters: List<CharacterEntity>,
    providers: List<AiProviderProfileEntity>,
    stories: List<StoryEntity>,
    chats: List<ChatEntity>,
    latestRelationshipsByChat: Map<Long, RelationshipTableEntity> = emptyMap(),
    activePersona: UserPersonaEntity?,
    userSettings: UserSettings,
    storeState: StoreUiState,
    onRefreshStore: () -> Unit,
    onDownloadStoreBot: (StoreBotItem, (CharacterEntity) -> Unit, (String) -> Unit) -> Unit,
    onUpdateSettings: (UserSettings) -> Unit,
    onCharacterClick: (Long) -> Unit,
    onSelectChat: (Long) -> Unit,
    onCreateNewChatForCharacter: (Long, String, (Long) -> Unit) -> Unit = { _, _, _ -> },
    onTogglePinChat: (Long, Boolean) -> Unit = { _, _ -> },
    onToggleArchiveChat: (Long, Boolean) -> Unit = { _, _ -> },
    onRenameChat: (Long, String) -> Unit = { _, _ -> },
    onDeleteChat: (Long) -> Unit = {},
    onEditCharacter: (Long) -> Unit,
    onCreateCharacter: () -> Unit,
    onImportCharacterJson: (String) -> Unit,
    onTogglePinCharacter: (Long, Boolean) -> Unit,
    onToggleArchiveCharacter: (Long, Boolean) -> Unit,
    onDeleteCharacter: (CharacterEntity) -> Unit,
    onOpenProviders: () -> Unit,
    onOpenPlugins: () -> Unit = {},
    onOpenLorebooks: () -> Unit = {},
    onOpenPersonas: () -> Unit,
    onOpenStore: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenDeveloperSettings: () -> Unit = {},
    onSwitchToClassic: () -> Unit,
    selectedTab: Int? = null,
    fixedTab: Int? = null,
    onTabChange: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var untitledTapCount by remember { mutableIntStateOf(0) }
    var lastUntitledTapTimeMs by remember { mutableLongStateOf(0L) }
    var activeDevTapToast by remember { mutableStateOf<Toast?>(null) }
    
    val initialTab = remember(userSettings.vaultHubStartTab) {
        if (userSettings.vaultHubStartTab == "chats") 1 else 0
    }
    var internalVaultTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val currentVaultTab = fixedTab ?: selectedTab ?: internalVaultTab
    val onVaultTabSelect: (Int) -> Unit = { newTab ->
        internalVaultTab = newTab
        onTabChange?.invoke(newTab)
    }

    var searchQuery by remember { mutableStateOf("") }
    var pageSize by rememberSaveable { mutableIntStateOf(5) }
    var currentPage by rememberSaveable { mutableIntStateOf(0) }
    var showPageSizeMenu by remember { mutableStateOf(false) }
    var showCreateMenu by remember { mutableStateOf(false) }
    var inspectBot by remember { mutableStateOf<StoreBotItem?>(null) }
    var downloadingBotName by remember { mutableStateOf<String?>(null) }
    var showFontDialog by remember { mutableStateOf(false) }
    var showFramesVaultDialog by remember { mutableStateOf(false) }
    var selectedCharacterForChats by remember { mutableStateOf<CharacterEntity?>(null) }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val json = stream.bufferedReader().use { it.readText() }
                    onImportCharacterJson(json)
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Ошибка импорта: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    if (showFontDialog) {
        FontPickerDialog(
            currentChoice = userSettings.fontFamilyChoice,
            customFontName = userSettings.customFontName,
            glassmorphismEnabled = userSettings.glassmorphismEnabled,
            wallpaperTone = userSettings.wallpaperTone,
            onSelectChoice = { choice ->
                onUpdateSettings(userSettings.copy(fontFamilyChoice = choice))
            },
            onCustomFontImported = { path, name ->
                onUpdateSettings(
                    userSettings.copy(
                        fontFamilyChoice = "custom",
                        customFontPath = path,
                        customFontName = name
                    )
                )
                Toast.makeText(context, "Шрифт «$name» успешно применён!", Toast.LENGTH_SHORT).show()
            },
            onToggleGlassmorphism = { enabled ->
                onUpdateSettings(userSettings.copy(glassmorphismEnabled = enabled))
            },
            onSelectWallpaperTone = { tone ->
                onUpdateSettings(userSettings.copy(wallpaperTone = tone))
            },
            liquidGlassEnabled = userSettings.liquidGlassEnabled,
            onToggleLiquidGlass = { enabled ->
                onUpdateSettings(
                    userSettings.copy(
                        liquidGlassEnabled = enabled,
                        glassmorphismEnabled = if (enabled) true else userSettings.glassmorphismEnabled
                    )
                )
            },
            onDismiss = { showFontDialog = false }
        )
    }

    if (showFramesVaultDialog) {
        com.example.ui.components.UserFrameRepositoryDialog(
            userAvatarUri = characters.firstOrNull()?.avatarUri ?: "drawable://avatar_alice",
            currentSelectedFrameUri = userSettings.userActiveFrameUri,
            rawFramesJson = userSettings.userFramesJson,
            onDismiss = { showFramesVaultDialog = false },
            onSelectFrame = { selectedUri ->
                onUpdateSettings(userSettings.copy(userActiveFrameUri = selectedUri))
            },
            onSaveFramesJson = { updatedJson ->
                onUpdateSettings(userSettings.copy(userFramesJson = updatedJson))
            }
        )
    }

    var chatSortMode by rememberSaveable { mutableStateOf("recent") } // "recent", "name", "newest"
    var showChatSortMenu by remember { mutableStateOf(false) }
    var createFolderTrigger by remember { mutableIntStateOf(0) }

    val appLang = com.example.util.LocalAppLanguage.current
    val isEn = appLang.equals("en", ignoreCase = true)
    val isFemboy = appLang.equals("femboy", ignoreCase = true)

    // O(1) lookup maps to eliminate O(N*M) list scans during tab switches on low-end devices
    val charactersByLowerName = remember(characters) {
        characters.associateBy { it.name.trim().lowercase() }
    }
    val chatsByCharacterId = remember(chats) {
        chats.groupBy { it.characterId }
    }

    // Top-level remember state for online catalog (only computed when on Tab 0)
    val allBots = remember(storeState, currentVaultTab) {
        if (currentVaultTab == 0 && storeState is StoreUiState.Success) storeState.catalog.characters else emptyList()
    }

    val filteredBots = remember(allBots, searchQuery) {
        if (allBots.isEmpty()) emptyList()
        else {
            val q = searchQuery.trim()
            val qWithoutAt = q.removePrefix("@").trim()
            if (q.isBlank()) {
                allBots
            } else {
                val filterAuthorOnly = q.startsWith("@")
                allBots.filter { bot ->
                    val authorMatch = bot.author.contains(qWithoutAt, ignoreCase = true)
                    if (filterAuthorOnly) {
                        authorMatch
                    } else {
                        bot.name.contains(q, ignoreCase = true) ||
                            authorMatch ||
                            bot.shortDescription.contains(q, ignoreCase = true)
                    }
                }
            }
        }
    }

    val totalPages = remember(filteredBots.size, pageSize) {
        if (filteredBots.isEmpty()) 1
        else if (pageSize == Int.MAX_VALUE) 1
        else ((filteredBots.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    }

    val safePage = currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    LaunchedEffect(filteredBots.size, pageSize) {
        if (currentPage >= totalPages) {
            currentPage = 0
        }
    }

    val pagedBots = remember(filteredBots, safePage, pageSize) {
        if (pageSize == Int.MAX_VALUE) filteredBots
        else {
            val fromIndex = (safePage * pageSize).coerceIn(0, filteredBots.size)
            val toIndex = (fromIndex + pageSize).coerceIn(fromIndex, filteredBots.size)
            filteredBots.subList(fromIndex, toIndex)
        }
    }

    var remotePetsCatalog by remember { mutableStateOf(com.example.util.PetManager.getCachedPets()) }
    LaunchedEffect(Unit) {
        val cat = com.example.util.PetManager.fetchPetCatalog()
        if (cat.pets.isNotEmpty()) {
            remotePetsCatalog = cat.pets
        }
    }

    val isLiquidGlass = userSettings.liquidGlassEnabled
    // Dedicated backdrop for scrolled content only — avoids RenderNode self-recursion
    // when VaultHubScreen is nested inside MainActivity's rootBackdrop.
    val vaultPageBackdrop = rememberLayerBackdrop()
    val density = LocalDensity.current
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val headerHeightDp = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else statusBarTop + 60.dp
    val glassStyle = rememberLiquidGlassStyle(userSettings)

    // Semantic iOS-inspired tokens with guaranteed light/dark contrast
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f || glassStyle.isLight
    val screenBg = if (isLight) Color(0xFFF2F2F7) else MaterialTheme.colorScheme.background
    val cardBg = if (isLight) Color.White else MaterialTheme.colorScheme.surface
    val fieldBg = if (isLight) Color(0xFFE5E5EA).copy(alpha = 0.78f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    val hairlineBorder = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.09f)
    val primaryLabel = if (isLight) Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
    val secondaryLabel = if (isLight) Color(0xFF4B5563) else Color(0xFF9CA3AF)
    val rawPrimary = MaterialTheme.colorScheme.primary
    val accentTextColor = if (isLight && rawPrimary.luminance() > 0.34f) {
        lerp(rawPrimary, Color(0xFF09090B), 0.60f)
    } else {
        rawPrimary
    }
    val accentFillColor = if (isLight && rawPrimary.luminance() > 0.38f) {
        lerp(rawPrimary, Color(0xFF18181B), 0.54f)
    } else {
        rawPrimary
    }
    val onAccentFillColor = if (accentFillColor.luminance() > 0.42f) Color(0xFF09090B) else Color.White

    Surface(
        color = screenBg,
        contentColor = primaryLabel,
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle atmospheric glow from the top in theme accent color (6-10% opacity)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val glowBrush = Brush.radialGradient(
                            colors = listOf(
                                accentFillColor.copy(alpha = if (isLight) 0.08f else 0.10f),
                                accentFillColor.copy(alpha = if (isLight) 0.03f else 0.04f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, 0f),
                            radius = size.width * 1.15f
                        )
                        onDrawBehind {
                            drawRect(glowBrush)
                        }
                    }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isLiquidGlass) Modifier.layerBackdrop(vaultPageBackdrop) else Modifier)
            ) {
                when (currentVaultTab) {
                    0 -> {
                        val vaultListState = rememberLazyListState()
                        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        val catalogHeaderIndex = remember(providers.isEmpty(), characters.isNotEmpty()) {
                            var idx = 1 // Compact studio attraction card is always present
                            if (providers.isEmpty()) idx++
                            if (characters.isNotEmpty()) idx++
                            idx
                        }
                        LazyColumn(
                            state = vaultListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .motionBlurOnScroll(userSettings.pluginMotionBlurEnabled, vaultListState, userSettings.pluginMotionBlurIntensity),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = headerHeightDp + 6.dp,
                                bottom = 140.dp + navBarBottom
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // 1. Contextual AI setup prompt ONLY when no provider is configured yet
                            if (providers.isEmpty()) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = cardBg,
                                        border = BorderStroke(0.5.dp, hairlineBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onOpenProviders() }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Bolt,
                                                contentDescription = null,
                                                tint = accentTextColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (isEn) "Connect an AI provider" else "Подключите провайдер ИИ",
                                                    color = primaryLabel,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = if (isEn) "Required to start conversations" else "Нужен для запуска диалогов с персонажами",
                                                    color = secondaryLabel,
                                                    fontSize = 12.sp
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null,
                                                tint = secondaryLabel,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 2. Continue row: User's own characters with story highlight on first two + dashed "+ New" slot
                            if (characters.isNotEmpty()) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isEn) "Your Heroes" else "Твои герои",
                                                color = primaryLabel,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = if (isEn) "All chats" else "Все чаты",
                                                color = accentTextColor,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onVaultTabSelect(1) }
                                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                            )
                                        }

                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            itemsIndexed(
                                                items = characters.take(12),
                                                key = { _, char -> "quick_char_${char.id}" }
                                            ) { index, char ->
                                                val charChats = chatsByCharacterId[char.id].orEmpty()
                                                val hasStoryGlow = index < 2
                                                val storyBrush = Brush.linearGradient(
                                                    listOf(
                                                        accentFillColor,
                                                        MaterialTheme.colorScheme.tertiary,
                                                        accentTextColor
                                                    )
                                                )
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .width(68.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .clickable {
                                                            if (charChats.size > 1) {
                                                                selectedCharacterForChats = char
                                                            } else {
                                                                onCharacterClick(char.id)
                                                            }
                                                        }
                                                        .padding(vertical = 2.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(64.dp)
                                                            .then(
                                                                if (hasStoryGlow) {
                                                                    Modifier.border(
                                                                        width = 2.dp,
                                                                        brush = storyBrush,
                                                                        shape = CircleShape
                                                                    )
                                                                } else {
                                                                    Modifier.border(
                                                                        width = 0.5.dp,
                                                                        color = hairlineBorder,
                                                                        shape = CircleShape
                                                                    )
                                                                }
                                                            )
                                                            .padding(if (hasStoryGlow) 3.5.dp else 1.5.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        AvatarImage(
                                                            uri = char.avatarUri,
                                                            contentDescription = char.uiName,
                                                            size = if (hasStoryGlow) 56.dp else 59.dp,
                                                            frameUri = char.avatarFrameUri
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                        text = char.uiName,
                                                        color = primaryLabel,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (hasStoryGlow) FontWeight.SemiBold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            // Dashed "+ New" tactile tile only when user has fewer than 4 heroes
                                            if (characters.size < 4) {
                                                item(key = "quick_char_new_dashed") {
                                                    val dashColor = secondaryLabel.copy(alpha = 0.65f)
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        modifier = Modifier
                                                            .width(68.dp)
                                                            .clip(RoundedCornerShape(16.dp))
                                                            .clickable { onCreateCharacter() }
                                                            .padding(vertical = 2.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.size(64.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Canvas(modifier = Modifier.size(60.dp)) {
                                                                drawCircle(
                                                                    color = dashColor,
                                                                    style = Stroke(
                                                                        width = 1.5.dp.toPx(),
                                                                        pathEffect = PathEffect.dashPathEffect(
                                                                            floatArrayOf(10f, 8f),
                                                                            0f
                                                                        )
                                                                    )
                                                                )
                                                            }
                                                            Icon(
                                                                imageVector = Icons.Default.Add,
                                                                contentDescription = if (isEn) "New hero" else "Новый",
                                                                tint = accentTextColor,
                                                                modifier = Modifier.size(22.dp)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.height(6.dp))
                                                        Text(
                                                            text = if (isEn) "New" else "Новый",
                                                            color = secondaryLabel,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. One compact living studio card (focal accent gradient without heavy SaaS carousel slop)
                            item(key = "compact_hero_studio_card") {
                                val heroGradient = Brush.linearGradient(
                                    colors = if (isLight) {
                                        listOf(
                                            accentFillColor.copy(alpha = 0.14f),
                                            cardBg
                                        )
                                    } else {
                                        listOf(
                                            accentFillColor.copy(alpha = 0.24f),
                                            cardBg
                                        )
                                    }
                                )
                                Surface(
                                    shape = RoundedCornerShape(28.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(0.75.dp, accentFillColor.copy(alpha = if (isLight) 0.22f else 0.30f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(28.dp))
                                        .background(heroGradient)
                                        .clickable { onCreateCharacter() }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val scallopedShape = remember {
                                            androidx.compose.foundation.shape.GenericShape { size, _ ->
                                                val cx = size.width / 2f
                                                val cy = size.height / 2f
                                                val outerR = minOf(cx, cy)
                                                val innerR = outerR * 0.84f
                                                val lobes = 12
                                                val steps = lobes * 8
                                                for (i in 0..steps) {
                                                    val angle = (i.toDouble() / steps) * 2.0 * kotlin.math.PI
                                                    val r = innerR + (outerR - innerR) * (0.5 + 0.5 * kotlin.math.cos(lobes * angle)).toFloat()
                                                    val x = cx + r * kotlin.math.cos(angle).toFloat()
                                                    val y = cy + r * kotlin.math.sin(angle).toFloat()
                                                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                                                }
                                                close()
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(scallopedShape)
                                                .background(accentFillColor.copy(alpha = if (isLight) 0.18f else 0.24f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonAddAlt1,
                                                contentDescription = null,
                                                tint = accentTextColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isFemboy) "Создать нового милашку" else if (isEn) "Craft a new character" else "Заселить нового героя",
                                                color = primaryLabel,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = if (isEn) "Personality, voice, and banner in a minute" else "Характер, голос и баннер за минуту",
                                                color = secondaryLabel,
                                                fontSize = 12.sp,
                                                lineHeight = 15.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Surface(
                                            shape = CircleShape,
                                            color = accentFillColor.copy(alpha = if (isLight) 0.14f else 0.22f)
                                        ) {
                                            Text(
                                                text = if (isEn) "Create" else "Создать",
                                                color = accentTextColor,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 4. Clean Catalog Header + Page Size Selector + Author/Name Search + Paged List
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isEn) "Character Box" else "Витрина ботов",
                                            color = primaryLabel,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box {
                                                val sizeLabel = if (pageSize == Int.MAX_VALUE) {
                                                    if (isEn) "All" else "Все"
                                                } else {
                                                    if (isEn) "$pageSize / page" else "По $pageSize"
                                                }
                                                Surface(
                                                    shape = CircleShape,
                                                    color = fieldBg,
                                                    modifier = Modifier
                                                        .height(32.dp)
                                                        .clip(CircleShape)
                                                        .clickable { showPageSizeMenu = true }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 11.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = sizeLabel,
                                                            color = primaryLabel,
                                                            fontSize = 12.5.sp,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Default.KeyboardArrowDown,
                                                            contentDescription = if (isEn) "Items per page" else "Ботов на странице",
                                                            tint = secondaryLabel,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }

                                                DropdownMenu(
                                                    expanded = showPageSizeMenu,
                                                    onDismissRequest = { showPageSizeMenu = false },
                                                    shape = RoundedCornerShape(20.dp),
                                                    containerColor = cardBg.copy(alpha = 0.96f),
                                                    tonalElevation = 0.dp,
                                                    shadowElevation = 12.dp,
                                                    border = BorderStroke(0.75.dp, hairlineBorder)
                                                ) {
                                                    listOf(3, 5, 10, 20, Int.MAX_VALUE).forEach { option ->
                                                        val optionLabel = when (option) {
                                                            Int.MAX_VALUE -> if (isEn) "Show all" else "Показать всех"
                                                            else -> if (isEn) "$option per page" else "По $option на странице"
                                                        }
                                                        val isSelected = pageSize == option
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(
                                                                    text = optionLabel,
                                                                    color = if (isSelected) primaryLabel else secondaryLabel,
                                                                    fontSize = 14.sp,
                                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                                                )
                                                            },
                                                            trailingIcon = if (isSelected) {
                                                                {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Check,
                                                                        contentDescription = null,
                                                                        tint = accentTextColor,
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                }
                                                            } else null,
                                                            onClick = {
                                                                pageSize = option
                                                                currentPage = 0
                                                                showPageSizeMenu = false
                                                            },
                                                            modifier = Modifier
                                                                .padding(horizontal = 6.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                        )
                                                    }
                                                }
                                            }

                                            IconButton(
                                                onClick = onRefreshStore,
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Refresh,
                                                    contentDescription = if (isEn) "Refresh catalog" else "Обновить каталог",
                                                    tint = secondaryLabel,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Search input bar replacing tag chips (supports name and @author)
                                    Surface(
                                        shape = CircleShape,
                                        color = fieldBg,
                                        border = if (isLiquidGlass) BorderStroke(0.5.dp, hairlineBorder) else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(42.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = null,
                                                tint = secondaryLabel,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Box(
                                                modifier = Modifier.weight(1f),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                if (searchQuery.isEmpty()) {
                                                    Text(
                                                        text = if (isEn) "Find a bot or @author..." else "Найти бота или @автора...",
                                                        color = secondaryLabel,
                                                        fontSize = 14.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                BasicTextField(
                                                    value = searchQuery,
                                                    onValueChange = {
                                                        searchQuery = it
                                                        currentPage = 0
                                                    },
                                                    singleLine = true,
                                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                        color = primaryLabel,
                                                        fontSize = 14.5.sp
                                                    ),
                                                    cursorBrush = SolidColor(accentTextColor),
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                            if (searchQuery.isNotEmpty()) {
                                                IconButton(
                                                    onClick = {
                                                        searchQuery = ""
                                                        currentPage = 0
                                                    },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = if (isEn) "Clear" else "Очистить",
                                                        tint = secondaryLabel,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            when (storeState) {
                                is StoreUiState.Idle, is StoreUiState.Loading -> {
                                    item {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = cardBg,
                                            border = BorderStroke(0.5.dp, hairlineBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(18.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    color = accentTextColor,
                                                    modifier = Modifier.size(20.dp),
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text(
                                                    text = if (isEn) "Loading catalog..." else "Загрузка каталога...",
                                                    color = secondaryLabel,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }

                                is StoreUiState.Error, is StoreUiState.Offline -> {
                                    val errMessage = if (storeState is StoreUiState.Offline) storeState.message else (storeState as StoreUiState.Error).message
                                    item {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = cardBg,
                                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = if (isEn) "Couldn't load catalog" else "Не удалось загрузить каталог",
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = primaryLabel,
                                                    fontSize = 15.sp
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = errMessage,
                                                    fontSize = 13.sp,
                                                    color = secondaryLabel
                                                )
                                                Spacer(modifier = Modifier.height(12.dp))
                                                Button(
                                                    onClick = onRefreshStore,
                                                    shape = CircleShape,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = accentFillColor,
                                                        contentColor = onAccentFillColor
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                                ) {
                                                    Text(if (isEn) "Try again" else "Повторить", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                    }
                                }

                                is StoreUiState.Success -> {
                                    if (pagedBots.isEmpty()) {
                                        item {
                                            Surface(
                                                shape = RoundedCornerShape(18.dp),
                                                color = cardBg,
                                                border = BorderStroke(0.5.dp, hairlineBorder),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(24.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Search,
                                                        contentDescription = null,
                                                        tint = secondaryLabel,
                                                        modifier = Modifier.size(28.dp)
                                                    )
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(
                                                        text = if (isEn) "No characters found" else "Персонажи не найдены",
                                                        color = primaryLabel,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 15.sp
                                                    )
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = if (isEn) "Try another name or @author" else "Попробуйте другое имя или @автора",
                                                        fontSize = 13.sp,
                                                        color = secondaryLabel
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        items(
                                            items = pagedBots,
                                            key = { "${it.name}_${it.author}" },
                                            contentType = { "store_bot_card" }
                                        ) { bot ->
                                            val isImporting = downloadingBotName == bot.name
                                            val existingChar = charactersByLowerName[bot.name.trim().lowercase()]
                                            val botChats = if (existingChar != null) {
                                                chatsByCharacterId[existingChar.id].orEmpty()
                                            } else {
                                                emptyList()
                                            }
                                            val botRelStatus = remember(existingChar, botChats, latestRelationshipsByChat) {
                                                if (existingChar != null) {
                                                    val latestRel = botChats.mapNotNull { latestRelationshipsByChat[it.id] }
                                                        .maxByOrNull { it.timestamp }
                                                    val title = latestRel?.status?.takeIf { it.isNotBlank() }
                                                        ?: existingChar.getEffectiveInitialRelTitle()
                                                    val pct = latestRel?.trustScore
                                                        ?: existingChar.getEffectiveInitialRelPercent()
                                                    val sign = if (pct > 0) "+" else ""
                                                    "$title $sign$pct%"
                                                } else null
                                            }

                                            StoreBotCardItem(
                                                bot = bot,
                                                isAlreadyImported = existingChar != null,
                                                chatsCount = botChats.size,
                                                relationshipBadge = botRelStatus,
                                                isDownloading = isImporting,
                                                userSettings = userSettings,
                                                isLightTheme = isLight,
                                                cardColor = cardBg,
                                                borderColor = hairlineBorder,
                                                primaryTextColor = primaryLabel,
                                                secondaryTextColor = secondaryLabel,
                                                accentTextColor = accentTextColor,
                                                accentFillColor = accentFillColor,
                                                onInspect = { inspectBot = bot },
                                                onStartOrDownload = {
                                                    if (existingChar != null) {
                                                        if (botChats.size > 1) {
                                                            selectedCharacterForChats = existingChar
                                                        } else {
                                                            onCharacterClick(existingChar.id)
                                                        }
                                                    } else {
                                                        downloadingBotName = bot.name
                                                        onDownloadStoreBot(bot, { newChar ->
                                                            downloadingBotName = null
                                                            Toast.makeText(context, "Бот «${newChar.name}» добавлен", Toast.LENGTH_SHORT).show()
                                                            onCharacterClick(newChar.id)
                                                        }, { err ->
                                                            downloadingBotName = null
                                                            Toast.makeText(context, "Ошибка импорта: $err", Toast.LENGTH_LONG).show()
                                                        })
                                                    }
                                                }
                                            )
                                        }

                                        if (totalPages > 1) {
                                            item(key = "catalog_pagination_bar") {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(top = 2.dp),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = fieldBg,
                                                        border = if (isLiquidGlass) BorderStroke(0.5.dp, hairlineBorder) else null
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                        ) {
                                                            IconButton(
                                                                onClick = {
                                                                    if (safePage > 0) {
                                                                        currentPage = safePage - 1
                                                                        coroutineScope.launch {
                                                                            vaultListState.animateScrollToItem(catalogHeaderIndex)
                                                                        }
                                                                    }
                                                                },
                                                                enabled = safePage > 0,
                                                                modifier = Modifier.size(34.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.ChevronLeft,
                                                                    contentDescription = if (isEn) "Previous page" else "Предыдущая страница",
                                                                    tint = if (safePage > 0) primaryLabel else secondaryLabel.copy(alpha = 0.35f),
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            }

                                                            Text(
                                                                text = "${safePage + 1} / $totalPages",
                                                                color = primaryLabel,
                                                                fontSize = 13.5.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                modifier = Modifier.padding(horizontal = 6.dp)
                                                            )

                                                            IconButton(
                                                                onClick = {
                                                                    if (safePage < totalPages - 1) {
                                                                        currentPage = safePage + 1
                                                                        coroutineScope.launch {
                                                                            vaultListState.animateScrollToItem(catalogHeaderIndex)
                                                                        }
                                                                    }
                                                                },
                                                                enabled = safePage < totalPages - 1,
                                                                modifier = Modifier.size(34.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.ChevronRight,
                                                                    contentDescription = if (isEn) "Next page" else "Следующая страница",
                                                                    tint = if (safePage < totalPages - 1) primaryLabel else secondaryLabel.copy(alpha = 0.35f),
                                                                    modifier = Modifier.size(20.dp)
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

                            // 5. Screen Companions section (flat, clean grouped cells without card-inside-card nesting)
                            if (remotePetsCatalog.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Column {
                                            Text(
                                                text = if (isFemboy) "Мелкие милашки" else if (isEn) "Pocket Companions" else "Мелкие спутники",
                                                color = primaryLabel,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = if (isEn) "Wander on screen, pick up to 3" else "Бегают поверх экрана, можно выбрать до трёх",
                                                color = secondaryLabel,
                                                fontSize = 13.sp
                                            )
                                        }

                                        LazyRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            items(remotePetsCatalog, key = { it.id }) { pet ->
                                                val petTitle = if (isEn) pet.nameEn else pet.nameRu
                                                val activePetsList = userSettings.getActivePetsList()
                                                val isSelected = activePetsList.any {
                                                    it.equals(pet.id, ignoreCase = true) || (pet.id == "boykisser" && it.equals("classic", ignoreCase = true))
                                                }

                                                val togglePet = {
                                                    val currentList = activePetsList.toMutableList()
                                                    val currentlySelected = currentList.any {
                                                        it.equals(pet.id, ignoreCase = true) || (pet.id == "boykisser" && it.equals("classic", ignoreCase = true))
                                                    }
                                                    if (currentlySelected) {
                                                        currentList.removeAll {
                                                            it.equals(pet.id, ignoreCase = true) || (pet.id == "boykisser" && it.equals("classic", ignoreCase = true))
                                                        }
                                                    } else {
                                                        if (currentList.size >= 3) currentList.removeAt(0)
                                                        currentList.add(pet.id)
                                                    }
                                                    val newJson = JSONArray(currentList).toString()
                                                    val firstPet = currentList.firstOrNull() ?: ""
                                                    onUpdateSettings(
                                                        userSettings.copy(
                                                            selectedPetsJson = newJson,
                                                            boykisserPetVariant = firstPet,
                                                            boykisserPetEnabled = currentList.isNotEmpty()
                                                        )
                                                    )
                                                }

                                                Surface(
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = cardBg,
                                                    border = BorderStroke(
                                                        if (isSelected) 1.5.dp else 0.5.dp,
                                                        if (isSelected) accentFillColor else hairlineBorder
                                                    ),
                                                    modifier = Modifier
                                                        .width(108.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .clickable { togglePet() }
                                                ) {
                                                    Box(modifier = Modifier.padding(10.dp)) {
                                                        if (isSelected) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(18.dp)
                                                                    .align(Alignment.TopEnd)
                                                                    .clip(CircleShape)
                                                                    .background(accentFillColor),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Check,
                                                                    contentDescription = null,
                                                                    tint = onAccentFillColor,
                                                                    modifier = Modifier.size(12.dp)
                                                                )
                                                            }
                                                        }
                                                        Column(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalAlignment = Alignment.CenterHorizontally
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(52.dp)
                                                                    .clip(RoundedCornerShape(12.dp))
                                                                    .background(fieldBg),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                AppAsyncImage(
                                                                    model = pet.imageUrl,
                                                                    contentDescription = petTitle,
                                                                    modifier = Modifier.size(44.dp)
                                                                )
                                                            }
                                                            Spacer(modifier = Modifier.height(6.dp))
                                                            Text(
                                                                text = petTitle,
                                                                color = if (isSelected) accentTextColor else primaryLabel,
                                                                fontSize = 12.5.sp,
                                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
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

                    1 -> {
                        VaultChatsTab(
                            chats = chats,
                            characters = characters,
                            latestRelationshipsByChat = latestRelationshipsByChat,
                            searchQuery = searchQuery,
                            sortMode = chatSortMode,
                            createFolderTrigger = createFolderTrigger,
                            userSettings = userSettings,
                            topContentPadding = headerHeightDp,
                            onUpdateSettings = onUpdateSettings,
                            onTogglePinCharacter = onTogglePinCharacter,
                            onSearchChange = { searchQuery = it },
                            onSelectChat = onSelectChat,
                            onOpenChatChooser = { char -> selectedCharacterForChats = char },
                            onCreateCharacter = onCreateCharacter,
                            onEditCharacter = onEditCharacter,
                            onCharacterClick = onCharacterClick
                        )
                    }
                }
            }

            // Floating iOS-style Navigation Header with smooth fade-to-transparent backdrop
            val edgeFadeBrush = remember(screenBg, isLiquidGlass) {
                Brush.verticalGradient(
                    0.00f to screenBg,
                    0.64f to screenBg.copy(alpha = if (isLiquidGlass) 0.94f else 0.97f),
                    0.86f to screenBg.copy(alpha = if (isLiquidGlass) 0.72f else 0.80f),
                    1.00f to Color.Transparent
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(edgeFadeBrush)
                    .onGloballyPositioned { coords ->
                        if (coords.size.height > 0 && coords.size.height != headerHeightPx) {
                            headerHeightPx = coords.size.height
                        }
                    }
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (currentVaultTab == 1) (if (isEn) "Chats" else "Чаты") else "Untitled",
                    color = primaryLabel,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val now = System.currentTimeMillis()
                        untitledTapCount = if (now - lastUntitledTapTimeMs > 3000L) 1 else untitledTapCount + 1
                        lastUntitledTapTimeMs = now

                        if (untitledTapCount >= 15) {
                            untitledTapCount = 0
                            activeDevTapToast?.cancel()
                            activeDevTapToast = Toast.makeText(
                                context,
                                if (isEn) "Developer settings opened!" else "Настройки разработчика открыты!",
                                Toast.LENGTH_SHORT
                            ).also { it.show() }
                            if (!userSettings.developerSettingsUnlocked) {
                                onUpdateSettings(userSettings.copy(developerSettingsUnlocked = true))
                            }
                            onOpenDeveloperSettings()
                        } else if (untitledTapCount >= 10) {
                            val remaining = 15 - untitledTapCount
                            activeDevTapToast?.cancel()
                            activeDevTapToast = Toast.makeText(
                                context,
                                if (isEn) "Tap $remaining more times for Developer Settings" else "Осталось $remaining нажатий до настроек разработчика",
                                Toast.LENGTH_SHORT
                            ).also { it.show() }
                        }
                    }
                )

                if (currentVaultTab == 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Sort button with rounded popup menu
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(cardBg.copy(alpha = if (isLight) 0.90f else 0.86f))
                                    .border(0.75.dp, hairlineBorder, CircleShape)
                                    .clickable { showChatSortMenu = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = if (isEn) "Sort chats" else "Сортировка",
                                    tint = if (chatSortMode != "recent") accentTextColor else primaryLabel,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = showChatSortMenu,
                                onDismissRequest = { showChatSortMenu = false },
                                shape = RoundedCornerShape(20.dp),
                                containerColor = cardBg.copy(alpha = 0.96f),
                                tonalElevation = 0.dp,
                                shadowElevation = 14.dp,
                                border = BorderStroke(0.75.dp, hairlineBorder)
                            ) {
                                val sortOptions = listOf(
                                    "recent" to (if (isEn) "Recent activity" else "По последнему чату"),
                                    "name" to (if (isEn) "Name (A–Z)" else "По имени (А–Я)"),
                                    "newest" to (if (isEn) "Newest added" else "Сначала новые")
                                )
                                sortOptions.forEach { (id, label) ->
                                    val selected = chatSortMode == id
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label,
                                                color = if (selected) primaryLabel else secondaryLabel,
                                                fontSize = 14.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        },
                                        trailingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = accentTextColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            chatSortMode = id
                                            showChatSortMenu = false
                                        },
                                        modifier = Modifier
                                            .padding(horizontal = 6.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                            }
                        }

                        // Create Folder button in header
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(cardBg.copy(alpha = if (isLight) 0.90f else 0.86f))
                                .border(0.75.dp, hairlineBorder, CircleShape)
                                .clickable { createFolderTrigger++ },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CreateNewFolder,
                                contentDescription = if (isEn) "New folder" else "Новая папка",
                                tint = primaryLabel,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // Floating thumb-zone Universal "+" Menu (New character, Import JSON/Card, Create Lorebook)
            if (currentVaultTab == 0) {
                val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 92.dp + navBottomInset)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .then(
                                if (isLiquidGlass) {
                                    Modifier.liquidGlassBackdrop(
                                        userSettings = userSettings,
                                        shape = CircleShape,
                                        backdrop = vaultPageBackdrop,
                                        surfaceTintOverride = accentFillColor.copy(alpha = 0.88f),
                                        blurScale = 0.75f,
                                        refractionScale = 0.9f,
                                        enableShadow = true,
                                        enableInnerShadow = false
                                    )
                                } else {
                                    Modifier
                                        .clip(CircleShape)
                                        .background(accentFillColor)
                                }
                            )
                            .clip(CircleShape)
                            .clickable { showCreateMenu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = if (isEn) "Add" else "Добавить",
                            tint = onAccentFillColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showCreateMenu,
                        onDismissRequest = { showCreateMenu = false },
                        shape = RoundedCornerShape(20.dp),
                        containerColor = cardBg.copy(alpha = 0.96f),
                        tonalElevation = 0.dp,
                        shadowElevation = 14.dp,
                        border = BorderStroke(0.75.dp, hairlineBorder)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isEn) "New character" else "Новый персонаж",
                                    color = primaryLabel,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.PersonAdd,
                                    contentDescription = null,
                                    tint = secondaryLabel,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                showCreateMenu = false
                                onCreateCharacter()
                            },
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isEn) "Import JSON / card" else "Импорт JSON / карточки",
                                    color = primaryLabel,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.UploadFile,
                                    contentDescription = null,
                                    tint = secondaryLabel,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                showCreateMenu = false
                                importFileLauncher.launch("*/*")
                            },
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isEn) "Create lorebook" else "Создать лорбук",
                                    color = primaryLabel,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.AutoStories,
                                    contentDescription = null,
                                    tint = secondaryLabel,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                showCreateMenu = false
                                onOpenLorebooks()
                            },
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
        }
    }

    // Bot Detailed Profile Modal
    if (inspectBot != null) {
        val bot = inspectBot!!
        val existingChar = characters.find { it.name.trim().equals(bot.name.trim(), ignoreCase = true) }
        val botChats = remember(chats, existingChar?.id) {
            if (existingChar != null) chats.filter { it.characterId == existingChar.id } else emptyList()
        }

        VaultBotInspectDialog(
            bot = bot,
            isAlreadyImported = existingChar != null,
            onDismiss = { inspectBot = null },
            onEditCharacter = { existingChar?.let { onEditCharacter(it.id) } },
            onImportAndChat = {
                inspectBot = null
                if (existingChar != null) {
                    if (botChats.size > 1) {
                        selectedCharacterForChats = existingChar
                    } else {
                        onCharacterClick(existingChar.id)
                    }
                } else {
                    downloadingBotName = bot.name
                    onDownloadStoreBot(bot, { newChar ->
                        downloadingBotName = null
                        Toast.makeText(context, "Бот «${newChar.name}» импортирован!", Toast.LENGTH_SHORT).show()
                        onCharacterClick(newChar.id)
                    }, { err ->
                        downloadingBotName = null
                        Toast.makeText(context, "Ошибка: $err", Toast.LENGTH_LONG).show()
                    })
                }
            }
        )
    }

    // Multi-Chat Choice Dialog for a Character
    if (selectedCharacterForChats != null) {
        val targetCharacter = selectedCharacterForChats!!
        val characterChats = remember(chats, targetCharacter.id) {
            chats.filter { it.characterId == targetCharacter.id }
        }

        ChatSelectionDialog(
            character = targetCharacter,
            chats = characterChats,
            onDismiss = { selectedCharacterForChats = null },
            onSelectChat = { chatId ->
                selectedCharacterForChats = null
                onSelectChat(chatId)
            },
            onCreateNewChat = { title ->
                onCreateNewChatForCharacter(targetCharacter.id, title) { newId ->
                    selectedCharacterForChats = null
                    onSelectChat(newId)
                }
            },
            onTogglePinChat = onTogglePinChat,
            onToggleArchiveChat = onToggleArchiveChat,
            onRenameChat = onRenameChat,
            onDeleteChat = onDeleteChat,
            onEditCharacter = {
                onEditCharacter(targetCharacter.id)
            }
        )
    }
}

@Composable
fun StoreBotCardItem(
    bot: StoreBotItem,
    isAlreadyImported: Boolean,
    chatsCount: Int = 0,
    relationshipBadge: String? = null,
    isDownloading: Boolean,
    userSettings: UserSettings? = null,
    isLightTheme: Boolean = MaterialTheme.colorScheme.background.luminance() > 0.5f,
    cardColor: Color = if (isLightTheme) Color.White else MaterialTheme.colorScheme.surface,
    borderColor: Color = if (isLightTheme) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.09f),
    primaryTextColor: Color = if (isLightTheme) Color(0xFF111827) else MaterialTheme.colorScheme.onSurface,
    secondaryTextColor: Color = if (isLightTheme) Color(0xFF4B5563) else Color(0xFF9CA3AF),
    accentTextColor: Color = MaterialTheme.colorScheme.primary,
    accentFillColor: Color = MaterialTheme.colorScheme.primary,
    onInspect: () -> Unit,
    onStartOrDownload: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onEdit: (() -> Unit)? = null
) {
    val isEn = com.example.util.LocalAppLanguage.current.equals("en", ignoreCase = true)
    val backdropUri = bot.bannerUri.ifBlank { bot.avatarUri }
    val hasArtwork = backdropUri.isNotBlank()

    val resolvedTitleColor = if (hasArtwork) Color.White else primaryTextColor
    val resolvedSecondaryColor = if (hasArtwork) Color.White.copy(alpha = 0.78f) else secondaryTextColor
    val resolvedActionBg = if (hasArtwork) {
        Color.White.copy(alpha = 0.16f)
    } else {
        accentFillColor.copy(alpha = if (isLightTheme) 0.12f else 0.20f)
    }
    val resolvedActionBorder = if (hasArtwork) BorderStroke(0.5.dp, Color.White.copy(alpha = 0.24f)) else null
    val resolvedActionText = if (hasArtwork) Color.White else accentTextColor

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardColor,
        border = BorderStroke(0.5.dp, if (hasArtwork) Color.White.copy(alpha = 0.12f) else borderColor),
        shadowElevation = if (isLightTheme) 1.5.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onInspect() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 104.dp)
                .height(IntrinsicSize.Min)
        ) {
            if (hasArtwork) {
                // Layer 1: Crisp character banner behind the avatar on the left
                AppAsyncImage(
                    model = backdropUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )

                // Layer 2: Progressive blur starting after the avatar under the text area (Android 12+)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    AppAsyncImage(
                        model = backdropUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                compositingStrategy = CompositingStrategy.Offscreen
                            }
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        0.00f to Color.Transparent,
                                        0.14f to Color.Transparent,
                                        0.24f to Color.Black.copy(alpha = 0.65f),
                                        0.38f to Color.Black,
                                        1.00f to Color.Black
                                    ),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                            .blur(16.dp)
                    )
                }

                // Layer 3: Dense matte vignette beneath text & CTA for crisp readability over bright art
                val scrimBase = if (isLightTheme) Color(0xFF18191D) else lerp(MaterialTheme.colorScheme.surface, Color.Black, 0.22f)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                0.00f to scrimBase.copy(alpha = 0.20f),
                                0.14f to scrimBase.copy(alpha = 0.38f),
                                0.24f to scrimBase.copy(alpha = 0.76f),
                                0.36f to scrimBase.copy(alpha = 0.90f),
                                0.56f to scrimBase.copy(alpha = 0.93f),
                                1.00f to scrimBase.copy(alpha = 0.95f)
                            )
                        )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(62.dp)
                ) {
                    AvatarImage(
                        uri = bot.avatarUri,
                        contentDescription = bot.name,
                        size = 62.dp,
                        frameUri = bot.avatarFrameUri
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = bot.name,
                        color = resolvedTitleColor,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val authorLabel = bot.author.takeIf { it.isNotBlank() }?.let { "@$it" }
                    val primaryTag = bot.tags.firstOrNull()?.takeIf { it.isNotBlank() }
                    val branchLabel = if (chatsCount > 1) {
                        if (isEn) "$chatsCount chats" else "$chatsCount ветки"
                    } else null
                    val metaParts = buildList {
                        if (authorLabel != null) add(authorLabel)
                        if (primaryTag != null) add(primaryTag)
                        if (branchLabel != null) add(branchLabel)
                    }
                    if (metaParts.isNotEmpty()) {
                        Text(
                            text = metaParts.joinToString(", "),
                            color = resolvedSecondaryColor,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (bot.shortDescription.isNotBlank()) {
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = bot.shortDescription,
                            color = resolvedSecondaryColor,
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                val actionLabel = if (isAlreadyImported) {
                    if (isEn) "Open" else "Открыть"
                } else {
                    if (isEn) "Get" else "Загрузить"
                }
                Surface(
                    shape = CircleShape,
                    color = resolvedActionBg,
                    border = resolvedActionBorder,
                    modifier = Modifier
                        .height(34.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isDownloading) { onStartOrDownload() }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = resolvedActionText
                            )
                        } else {
                            Text(
                                text = actionLabel,
                                color = resolvedActionText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VaultChatsTab(
    chats: List<ChatEntity>,
    characters: List<CharacterEntity>,
    latestRelationshipsByChat: Map<Long, RelationshipTableEntity> = emptyMap(),
    searchQuery: String,
    sortMode: String = "recent",
    createFolderTrigger: Int = 0,
    userSettings: UserSettings,
    topContentPadding: androidx.compose.ui.unit.Dp = 0.dp,
    onUpdateSettings: (UserSettings) -> Unit = {},
    onTogglePinCharacter: (Long, Boolean) -> Unit = { _, _ -> },
    onSearchChange: (String) -> Unit,
    onSelectChat: (Long) -> Unit,
    onOpenChatChooser: (CharacterEntity) -> Unit,
    onCreateCharacter: () -> Unit,
    onEditCharacter: (Long) -> Unit = {},
    onCharacterClick: (Long) -> Unit = {}
) {
    val isEn = com.example.util.LocalAppLanguage.current.equals("en", ignoreCase = true)
    var selectedCategory by remember { mutableStateOf("all") } // "all", "pinned", "folder:{id}", "assistants", "archived"
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var editingFolderId by remember { mutableStateOf<String?>(null) }
    var folderNameInput by remember { mutableStateOf("") }
    var folderSelectedBotIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var botForFolderAssign by remember { mutableStateOf<CharacterEntity?>(null) }

    LaunchedEffect(createFolderTrigger) {
        if (createFolderTrigger > 0) {
            editingFolderId = null
            folderNameInput = ""
            folderSelectedBotIds = emptySet()
            showCreateFolderDialog = true
        }
    }

    val customFolders = remember(userSettings.customChatFoldersJson) {
        userSettings.getCustomChatFolders()
    }

    val chatsByCharId = remember(chats) {
        chats.groupBy { it.characterId }.mapValues { (_, list) -> list.sortedByDescending { it.updatedAt } }
    }

    // Group chats by CharacterEntity using O(1) map lookup with REAL pinned items on top
    val groupedCharacterChats = remember(chatsByCharId, characters, searchQuery, selectedCategory, customFolders, sortMode) {
        val q = searchQuery.trim()
        val comparator = when (sortMode) {
            "name" -> compareByDescending<Pair<CharacterEntity, List<ChatEntity>>> { (char, botChats) ->
                char.isPinned || botChats.any { it.isPinned }
            }.thenBy { (char, _) -> char.uiName.lowercase() }
            "newest" -> compareByDescending<Pair<CharacterEntity, List<ChatEntity>>> { (char, botChats) ->
                char.isPinned || botChats.any { it.isPinned }
            }.thenByDescending { (char, _) -> char.createdAt }
            else -> compareByDescending<Pair<CharacterEntity, List<ChatEntity>>> { (char, botChats) ->
                char.isPinned || botChats.any { it.isPinned }
            }.thenByDescending { (char, botChats) ->
                botChats.firstOrNull()?.updatedAt ?: char.createdAt
            }
        }
        characters.mapNotNull { char ->
            val botChats = chatsByCharId[char.id].orEmpty()
            val matchesQuery = q.isBlank() ||
                    (char.uiName.contains(q, ignoreCase = true) || char.name.contains(q, ignoreCase = true)) ||
                    botChats.any { it.title.contains(q, ignoreCase = true) }

            val matchesCategory = when {
                selectedCategory == "pinned" -> char.isPinned || botChats.any { it.isPinned }
                selectedCategory == "assistants" -> char.isAssistant
                selectedCategory == "archived" -> char.isArchived || (botChats.isNotEmpty() && botChats.all { it.isArchived })
                selectedCategory.startsWith("folder:") -> {
                    val fId = selectedCategory.removePrefix("folder:")
                    customFolders.find { it.id == fId }?.characterIds?.contains(char.id) == true
                }
                else -> !char.isArchived && !char.isHidden
            }
            if (matchesQuery && matchesCategory) Pair(char, botChats) else null
        }.sortedWith(comparator)
    }

    val categories = remember(chatsByCharId, characters, customFolders, isEn) {
        val list = mutableListOf(
            "all" to (if (isEn) "All · ${characters.size}" else "Все · ${characters.size}"),
            "pinned" to (if (isEn) "Pinned · ${characters.count { char -> val cChats = chatsByCharId[char.id].orEmpty(); char.isPinned || cChats.any { it.isPinned } }}" else "Закреплённые · ${characters.count { char -> val cChats = chatsByCharId[char.id].orEmpty(); char.isPinned || cChats.any { it.isPinned } }}")
        )
        customFolders.forEach { folder ->
            val count = characters.count { folder.characterIds.contains(it.id) }
            list.add("folder:${folder.id}" to "${folder.name} · $count")
        }
        list.add("assistants" to (if (isEn) "Assistants · ${characters.count { it.isAssistant }}" else "Ассистенты · ${characters.count { it.isAssistant }}"))
        list.add("archived" to (if (isEn) "Archive · ${characters.count { char -> val cChats = chatsByCharId[char.id].orEmpty(); char.isArchived || (cChats.isNotEmpty() && cChats.all { it.isArchived }) }}" else "Архив · ${characters.count { char -> val cChats = chatsByCharId[char.id].orEmpty(); char.isArchived || (cChats.isNotEmpty() && cChats.all { it.isArchived }) }}"))
        list.toList()
    }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f || userSettings.wallpaperTone == "light"
    val cardBg = if (isLight) Color.White else MaterialTheme.colorScheme.surface
    val fieldBg = if (isLight) Color(0xFFE5E5EA).copy(alpha = 0.78f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    val hairlineBorder = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.09f)
    val primaryLabel = if (isLight) Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
    val secondaryLabel = if (isLight) Color(0xFF4B5563) else Color(0xFF9CA3AF)
    val rawPrimary = MaterialTheme.colorScheme.primary
    val accentTextColor = if (isLight && rawPrimary.luminance() > 0.34f) {
        lerp(rawPrimary, Color(0xFF09090B), 0.60f)
    } else {
        rawPrimary
    }
    val accentFillColor = if (isLight && rawPrimary.luminance() > 0.38f) {
        lerp(rawPrimary, Color(0xFF18181B), 0.54f)
    } else {
        rawPrimary
    }
    val onAccentFillColor = if (accentFillColor.luminance() > 0.42f) Color(0xFF09090B) else Color.White
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topContentPadding + 10.dp)
            .padding(horizontal = 16.dp)
    ) {
        // Capsule search bar with generous top breathing room below floating header
        Surface(
            shape = CircleShape,
            color = fieldBg,
            border = if (userSettings.liquidGlassEnabled) BorderStroke(0.5.dp, hairlineBorder) else null,
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = secondaryLabel,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = if (isEn) "Search dialogue or character..." else "Поиск диалога или персонажа...",
                            color = secondaryLabel,
                            fontSize = 14.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = primaryLabel,
                            fontSize = 14.5.sp
                        ),
                        cursorBrush = SolidColor(accentTextColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isEn) "Clear" else "Очистить",
                            tint = secondaryLabel,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Clean capsule category filters (no emoji clutter)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(categories, key = { (id, _) -> id }, contentType = { "chat_category_chip" }) { (id, label) ->
                val isSelected = selectedCategory == id
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) accentFillColor else fieldBg,
                    border = if (isSelected) null else BorderStroke(0.5.dp, hairlineBorder),
                    modifier = Modifier
                        .height(32.dp)
                        .clip(CircleShape)
                        .clickable { selectedCategory = id }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 13.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) onAccentFillColor else primaryLabel,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
            item {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(0.75.dp, hairlineBorder),
                    modifier = Modifier
                        .height(32.dp)
                        .clip(CircleShape)
                        .clickable {
                            editingFolderId = null
                            folderNameInput = ""
                            folderSelectedBotIds = emptySet()
                            showCreateFolderDialog = true
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 11.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = accentTextColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isEn) "Folder" else "Папка",
                            color = accentTextColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Active Custom Folder Info Bar
        val currentFolder = customFolders.find { "folder:${it.id}" == selectedCategory }
        if (currentFolder != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accentFillColor.copy(alpha = if (isLight) 0.10f else 0.14f),
                border = BorderStroke(0.5.dp, accentFillColor.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isEn) "Folder «${currentFolder.name}» · ${currentFolder.characterIds.size}"
                        else "Папка «${currentFolder.name}» · ${currentFolder.characterIds.size}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = accentTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            editingFolderId = currentFolder.id
                            folderNameInput = currentFolder.name
                            folderSelectedBotIds = currentFolder.characterIds.toSet()
                            showCreateFolderDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(if (isEn) "Manage" else "Изменить", fontSize = 12.sp, color = accentTextColor)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (groupedCharacterChats.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = secondaryLabel.copy(alpha = 0.45f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isEn) "No conversations here" else "Нет диалогов в этой категории",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = primaryLabel
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isEn) "Create a character or add one to this folder" else "Создай персонажа или добавь его в папку",
                        fontSize = 12.5.sp,
                        color = secondaryLabel
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 128.dp + navBarBottom)
            ) {
                items(groupedCharacterChats, key = { (char, _) -> char.id }, contentType = { "character_chat_card" }) { (char, botChats) ->
                    val latestChat = botChats.firstOrNull()
                    val chatCount = botChats.size
                    val isPinned = char.isPinned || latestChat?.isPinned == true
                    val hasBanner = char.bannerUri.isNotBlank()
                    val inFolder = customFolders.any { it.characterIds.contains(char.id) }
                    var showRowMenu by remember { mutableStateOf(false) }

                    val latestRel = remember(botChats, latestRelationshipsByChat) {
                        botChats.mapNotNull { latestRelationshipsByChat[it.id] }
                            .maxByOrNull { it.timestamp }
                    }
                    val relText = remember(char, latestRel) {
                        val relTitle = latestRel?.status?.takeIf { it.isNotBlank() }
                            ?: char.getEffectiveInitialRelTitle()
                        val relPercent = latestRel?.trustScore
                            ?: char.getEffectiveInitialRelPercent()
                        val sign = if (relPercent > 0) "+" else ""
                        "$relTitle · $sign$relPercent%"
                    }
                    val subtitleText = remember(chatCount, latestChat, char.greetingMessage, isEn) {
                        when {
                            latestChat != null && latestChat.title.isNotBlank() -> latestChat.title
                            char.greetingMessage.isNotBlank() -> char.greetingMessage
                            else -> if (isEn) "Tap to start a conversation" else "Нажми, чтобы начать диалог"
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cardBg,
                            border = BorderStroke(
                                width = if (isPinned) 1.dp else 0.5.dp,
                                color = if (isPinned) accentFillColor.copy(alpha = 0.50f) else hairlineBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .combinedClickable(
                                    onClick = {
                                        if (chatCount > 1) {
                                            onOpenChatChooser(char)
                                        } else if (latestChat != null) {
                                            onSelectChat(latestChat.id)
                                        } else {
                                            onCharacterClick(char.id)
                                        }
                                    },
                                    onLongClick = {
                                        showRowMenu = true
                                    }
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                // Sharp artwork behind avatar + progressive light blur only under text area (no muddy full-card blur)
                                val cardBgArt = char.bannerUri.ifBlank { char.avatarUri }
                                if (cardBgArt.isNotBlank()) {
                                    // Layer 1: Crisp, vivid artwork
                                    AppAsyncImage(
                                        model = cardBgArt,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.matchParentSize()
                                    )

                                    // Layer 2: Soft right-side blur only beneath text (keeps avatar side crisp)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        AppAsyncImage(
                                            model = cardBgArt,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .matchParentSize()
                                                .graphicsLayer {
                                                    compositingStrategy = CompositingStrategy.Offscreen
                                                }
                                                .drawWithContent {
                                                    drawContent()
                                                    drawRect(
                                                        brush = Brush.horizontalGradient(
                                                            0.00f to Color.Transparent,
                                                            0.18f to Color.Transparent,
                                                            0.30f to Color.Black.copy(alpha = 0.70f),
                                                            0.46f to Color.Black,
                                                            1.00f to Color.Black
                                                        ),
                                                        blendMode = BlendMode.DstIn
                                                    )
                                                }
                                                .blur(if (hasBanner) 6.dp else 10.dp)
                                        )
                                    }

                                    // Layer 3: Balanced vignette so artwork stays vibrant while text pops
                                    val scrimColor = if (isLight) Color(0xFFFFFFFF) else lerp(cardBg, Color.Black, 0.18f)
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .background(
                                                Brush.horizontalGradient(
                                                    0.00f to scrimColor.copy(alpha = if (isLight) 0.22f else 0.10f),
                                                    0.26f to scrimColor.copy(alpha = if (isLight) 0.70f else 0.56f),
                                                    0.62f to scrimColor.copy(alpha = if (isLight) 0.84f else 0.74f),
                                                    1.00f to scrimColor.copy(alpha = if (isLight) 0.90f else 0.82f)
                                                )
                                            )
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .then(
                                                if (char.avatarFrameUri.isBlank()) {
                                                    Modifier.border(
                                                        width = 1.dp,
                                                        color = if (isLight) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.26f),
                                                        shape = CircleShape
                                                    )
                                                } else Modifier
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AvatarImage(
                                            uri = char.avatarUri,
                                            contentDescription = char.uiName,
                                            size = 52.dp,
                                            frameUri = char.avatarFrameUri,
                                            accentTintIntensity = userSettings.accentTintIntensity
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = char.uiName,
                                                color = primaryLabel,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isPinned) {
                                                Icon(
                                                    imageVector = Icons.Default.PushPin,
                                                    contentDescription = null,
                                                    tint = accentTextColor,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            if (chatCount > 1) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = accentFillColor.copy(alpha = if (isLight) 0.16f else 0.24f)
                                                ) {
                                                    Text(
                                                        text = if (isEn) "$chatCount" else "$chatCount вет.",
                                                        color = accentTextColor,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(2.dp))

                                        Text(
                                            text = subtitleText,
                                            color = if (isLight) primaryLabel.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.78f),
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Spacer(modifier = Modifier.height(5.dp))

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            val relPercent = latestRel?.trustScore ?: char.getEffectiveInitialRelPercent()
                                            val relTint = when {
                                                relPercent >= 50 -> if (isLight) Color(0xFFE11D48) else Color(0xFFFDA4AF)
                                                relPercent > 0 -> if (isLight) Color(0xFF059669) else Color(0xFF6EE7B7)
                                                relPercent < 0 -> if (isLight) Color(0xFFDC2626) else Color(0xFFFCA5A5)
                                                else -> null
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = if (relTint != null) {
                                                    relTint.copy(alpha = if (isLight) 0.14f else 0.18f)
                                                } else if (isLight) {
                                                    Color.Black.copy(alpha = 0.07f)
                                                } else {
                                                    Color.White.copy(alpha = 0.12f)
                                                },
                                                border = BorderStroke(
                                                    0.5.dp,
                                                    if (relTint != null) {
                                                        relTint.copy(alpha = 0.32f)
                                                    } else if (isLight) {
                                                        Color.Black.copy(alpha = 0.08f)
                                                    } else {
                                                        Color.White.copy(alpha = 0.14f)
                                                    }
                                                )
                                            ) {
                                                Text(
                                                    text = relText,
                                                    color = relTint ?: if (isLight) primaryLabel.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.90f),
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (char.author.isNotBlank()) {
                                                Text(
                                                    text = "@${char.author.removePrefix("@")}",
                                                    color = if (isLight) secondaryLabel else Color.White.copy(alpha = 0.62f),
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = if (isLight) secondaryLabel.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.55f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Actions moved out of the row into a clean long-press popup menu
                        DropdownMenu(
                            expanded = showRowMenu,
                            onDismissRequest = { showRowMenu = false },
                            shape = RoundedCornerShape(20.dp),
                            containerColor = cardBg.copy(alpha = 0.96f),
                            tonalElevation = 0.dp,
                            shadowElevation = 14.dp,
                            border = BorderStroke(0.75.dp, hairlineBorder)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (char.isPinned) (if (isEn) "Unpin" else "Открепить") else (if (isEn) "Pin" else "Закрепить"),
                                        color = primaryLabel,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (char.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = null,
                                        tint = if (char.isPinned) accentTextColor else secondaryLabel,
                                        modifier = Modifier.size(19.dp)
                                    )
                                },
                                onClick = {
                                    showRowMenu = false
                                    onTogglePinCharacter(char.id, !char.isPinned)
                                },
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isEn) "Folders" else "Папки",
                                        color = primaryLabel,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (inFolder) Icons.Default.Folder else Icons.Outlined.Folder,
                                        contentDescription = null,
                                        tint = if (inFolder) accentTextColor else secondaryLabel,
                                        modifier = Modifier.size(19.dp)
                                    )
                                },
                                onClick = {
                                    showRowMenu = false
                                    botForFolderAssign = char
                                },
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isEn) "Edit character" else "Редактировать",
                                        color = primaryLabel,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = null,
                                        tint = secondaryLabel,
                                        modifier = Modifier.size(19.dp)
                                    )
                                },
                                onClick = {
                                    showRowMenu = false
                                    onEditCharacter(char.id)
                                },
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialog: Create or Edit Custom Folder
    if (showCreateFolderDialog) {
        val isEditing = editingFolderId != null
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = {
                Text(
                    text = if (isEditing) (if (isEn) "Folder Settings" else "Настройка папки") else (if (isEn) "New Folder" else "Новая вкладка / папка"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = folderNameInput,
                        onValueChange = { folderNameInput = it },
                        label = { Text(if (isEn) "Folder Name" else "Название папки") },
                        placeholder = { Text(if (isEn) "e.g. Favorites, RPG, Work" else "например: Избранное, RPG, Работа") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Выберите ботов для этой папки (${folderSelectedBotIds.size}/${characters.size}):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    ) {
                        LazyColumn(modifier = Modifier.padding(6.dp)) {
                            items(characters, key = { it.id }, contentType = { "vault_bot_picker_row" }) { bot ->
                                val isSelected = folderSelectedBotIds.contains(bot.id)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            folderSelectedBotIds = if (isSelected) {
                                                folderSelectedBotIds - bot.id
                                            } else {
                                                folderSelectedBotIds + bot.id
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            folderSelectedBotIds = if (checked) {
                                                folderSelectedBotIds + bot.id
                                            } else {
                                                folderSelectedBotIds - bot.id
                                            }
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    AvatarImage(uri = bot.avatarUri, frameUri = bot.avatarFrameUri, contentDescription = bot.name, size = 28.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = bot.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (isEditing) {
                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(
                            onClick = {
                                onUpdateSettings(userSettings.withRemovedCustomChatFolder(editingFolderId!!))
                                if (selectedCategory == "folder:$editingFolderId") {
                                    selectedCategory = "all"
                                }
                                showCreateFolderDialog = false
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Удалить эту папку")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = folderNameInput.trim().ifBlank { "Папка" }
                        val id = editingFolderId ?: System.currentTimeMillis().toString()
                        val folder = CustomChatFolder(
                            id = id,
                            name = name,
                            icon = "folder",
                            characterIds = folderSelectedBotIds.toList()
                        )
                        val updatedSettings = if (isEditing) {
                            userSettings.withUpdatedCustomChatFolder(folder)
                        } else {
                            userSettings.withAddedCustomChatFolder(folder)
                        }
                        onUpdateSettings(updatedSettings)
                        selectedCategory = "folder:$id"
                        showCreateFolderDialog = false
                    },
                    enabled = folderNameInput.isNotBlank()
                ) {
                    Text(if (isEditing) "Сохранить" else "Создать")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    // Dialog: Assign Bot to Folders
    if (botForFolderAssign != null) {
        val bot = botForFolderAssign!!
        AlertDialog(
            onDismissRequest = { botForFolderAssign = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarImage(uri = bot.avatarUri, frameUri = bot.avatarFrameUri, contentDescription = bot.name, size = 32.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = "Папки: ${bot.name}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (customFolders.isEmpty()) {
                        Text(
                            text = "У вас пока нет созданных папок. Создайте первую вкладку/папку, чтобы распределять ботов!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Отметьте папки, в которых должен отображаться этот персонаж:",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            customFolders.forEach { folder ->
                                val isInFolder = folder.characterIds.contains(bot.id)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isInFolder) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else Color.Transparent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            onUpdateSettings(userSettings.withBotInFolder(folder.id, bot.id, !isInFolder))
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Checkbox(
                                            checked = isInFolder,
                                            onCheckedChange = { checked ->
                                                onUpdateSettings(userSettings.withBotInFolder(folder.id, bot.id, checked))
                                            }
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        AdaptiveIconText(
                                            text = "📁 ${folder.name}",
                                            fontWeight = if (isInFolder) FontWeight.Bold else FontWeight.Normal,
                                            textStyle = MaterialTheme.typography.bodyMedium,
                                            iconSize = 16.dp,
                                            spacing = 6.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { botForFolderAssign = null }) {
                    Text("Готово")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        botForFolderAssign = null
                        editingFolderId = null
                        folderNameInput = ""
                        folderSelectedBotIds = setOf(bot.id)
                        showCreateFolderDialog = true
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Новая папка")
                }
            }
        )
    }
}

@Composable
fun VaultBotInspectDialog(
    bot: StoreBotItem,
    isAlreadyImported: Boolean,
    onDismiss: () -> Unit,
    onImportAndChat: () -> Unit,
    onEditCharacter: (() -> Unit)? = null
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 540.dp)
                .fillMaxHeight(0.86f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Banner
                Box(modifier = Modifier.fillMaxWidth().height(152.dp)) {
                    if (bot.bannerUri.isNotBlank()) {
                        AppAsyncImage(
                            model = bot.bannerUri,
                            contentDescription = bot.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize().background(
                                Brush.linearGradient(
                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                                )
                            )
                        )
                    }
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)))
                        )
                    )

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = Color.White)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvatarImage(
                            uri = bot.avatarUri,
                            frameUri = bot.avatarFrameUri,
                            contentDescription = bot.name,
                            size = 68.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bot.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Автор: ${bot.author.ifBlank { "UntitledAI" }}",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                val parsedKnowledgeCards = remember(bot.knowledgeCards) { bot.parsedKnowledgeCardItems() }
                val boardSummary = remember(bot.relationshipBoardJson) { bot.parsedRelationshipBoardSummary() }
                val refImages = remember(bot.referenceImages) { bot.parsedReferenceImagesList() }
                val relationLabel = remember(
                    bot.startingRelationship,
                    bot.customRelationship,
                    bot.initialRelationshipTitle,
                    bot.initialRelationshipPercent
                ) { bot.formatStartingRelationship(isEn = false) }
                var collapsedKnowledgeIndices by remember(bot.name) { mutableStateOf(setOf<Int>()) }

                // Scrollable details
                LazyColumn(
                    modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (bot.shortDescription.isNotBlank()) {
                        item {
                            Text("Описание", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(bot.shortDescription, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    if (bot.greetingBannerUri.isNotBlank() || bot.greetingMessage.isNotBlank()) {
                        item {
                            Text("Приветствие", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(6.dp))
                            if (bot.greetingBannerUri.isNotBlank()) {
                                AppAsyncImage(
                                    model = bot.greetingBannerUri,
                                    contentDescription = "Приветственный баннер ${bot.name}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                if (bot.greetingMessage.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                            if (bot.greetingMessage.isNotBlank()) {
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                                    Text(bot.greetingMessage, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    if (bot.personality.isNotBlank()) {
                        item {
                            Text("Характер и лор", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(bot.personality, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    if (bot.appearance.isNotBlank()) {
                        item {
                            Text("Внешность", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(bot.appearance, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    if (bot.habits.isNotBlank()) {
                        item {
                            Text("Привычки и поведение", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(bot.habits, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    if (bot.likes.isNotBlank() || bot.dislikes.isNotBlank()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (bot.likes.isNotBlank()) {
                                    Text("Что любит", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                    Text(bot.likes, style = MaterialTheme.typography.bodySmall)
                                }
                                if (bot.dislikes.isNotBlank()) {
                                    Text("Что не любит", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                    Text(bot.dislikes, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    if (relationLabel != null || boardSummary != null) {
                        item {
                            Text("Отношения и связи", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (relationLabel != null) {
                                        Text(
                                            text = "Стартовые отношения: $relationLabel",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    if (boardSummary != null) {
                                        Text(
                                            text = "Доска связей: ${boardSummary.nodeCount} узл., ${boardSummary.edgeCount} связ.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (boardSummary.previewNames.isNotEmpty()) {
                                            Text(
                                                text = boardSummary.previewNames.take(6).joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (refImages.isNotEmpty()) {
                        item {
                            Text("Референсы (${refImages.size})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                refImages.take(6).forEach { imgModel ->
                                    AppAsyncImage(
                                        model = imgModel,
                                        contentDescription = "Референс ${bot.name}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(82.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                        }
                    }

                    if (parsedKnowledgeCards.isNotEmpty()) {
                        item {
                            val allCollapsed = collapsedKnowledgeIndices.size >= parsedKnowledgeCards.size
                            val importantCount = parsedKnowledgeCards.count { it.isImportant }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (importantCount > 0) {
                                        "Карточки знаний (${parsedKnowledgeCards.size}, важных: $importantCount)"
                                    } else {
                                        "Карточки знаний (${parsedKnowledgeCards.size})"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                TextButton(
                                    onClick = {
                                        collapsedKnowledgeIndices = if (allCollapsed) emptySet() else parsedKnowledgeCards.indices.toSet()
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = if (allCollapsed) Icons.Default.UnfoldMore else Icons.Default.UnfoldLess,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (allCollapsed) "Развернуть все" else "Свернуть все",
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                parsedKnowledgeCards.forEachIndexed { idx, card ->
                                    val isCardCollapsed = idx in collapsedKnowledgeIndices
                                    val cardBg = if (card.isImportant) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    }
                                    val cardBorder = if (card.isImportant) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = cardBg,
                                        border = BorderStroke(1.dp, cardBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                collapsedKnowledgeIndices = if (isCardCollapsed) collapsedKnowledgeIndices - idx else collapsedKnowledgeIndices + idx
                                            }
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (card.isImportant) {
                                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                                        } else {
                                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
                                                        }
                                                    ) {
                                                        Text(
                                                            text = if (card.isImportant) "Важная" else "Лор",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (card.isImportant) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = card.title.ifBlank { "Карточка #${idx + 1}" },
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                }
                                                Icon(
                                                    imageVector = if (isCardCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            AnimatedVisibility(visible = !isCardCollapsed) {
                                                Column {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = card.content,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (bot.tags.isNotEmpty()) {
                        item {
                            Text("Теги", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                bot.tags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = "#$tag",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onImportAndChat,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (isAlreadyImported) Icons.AutoMirrored.Filled.Chat else Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isAlreadyImported) "Перейти в чат" else "Забрать и начать чат",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Закрыть",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isAlreadyImported && onEditCharacter != null) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onEditCharacter()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Изменить",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
