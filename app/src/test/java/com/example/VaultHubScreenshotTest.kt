package com.example

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.datastore.UserSettings
import com.example.data.local.entity.AiProviderProfileEntity
import com.example.data.local.entity.CharacterEntity
import com.example.data.local.entity.ChatEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.repository.StoreCatalog
import com.example.data.repository.StoreRepository
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.PillNavigationHotbar
import com.example.ui.components.SnowfallOverlay
import com.example.ui.components.TypingIndicator
import com.example.ui.components.YearWrapPresentationContent
import com.example.ui.components.YearWrapReplayButton
import com.example.ui.screens.chat.ChatScreen
import com.example.ui.screens.vault.VaultHubScreen
import com.example.ui.theme.AiRoleplayTheme
import com.example.ui.viewmodels.MainViewModel
import com.example.util.ImageStorageHelper
import com.example.util.YearWrap2026Stats
import com.github.takahirom.roborazzi.captureRoboImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class VaultHubScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun loadRealCatalog(context: Context): StoreCatalog {
        val boxFile = File("/home/bad_kn1fe/.gemini/antigravity/brain/365179b1-02b8-4b5d-a2ff-ba9d29b718e2/scratch/real_box.json")
        val raw = boxFile.readText()
        val catalog = StoreRepository(context).parseCatalog(raw)
        catalog.characters.forEach { bot ->
            if (bot.avatarUri.isNotBlank()) {
                ImageStorageHelper.loadCachedBitmap(context, bot.avatarUri, 160)
                ImageStorageHelper.loadCachedBitmap(context, bot.avatarUri, 1024)
            }
            if (bot.bannerUri.isNotBlank()) {
                ImageStorageHelper.loadCachedBitmap(context, bot.bannerUri, 1024)
            }
        }
        return catalog
    }

    private fun realSampleCharacters(catalog: StoreCatalog): List<CharacterEntity> {
        return catalog.characters.take(2).mapIndexed { index, bot ->
            CharacterEntity(
                id = (index + 1).toLong(),
                name = bot.name,
                avatarUri = bot.avatarUri,
                shortDescription = bot.shortDescription,
                personality = bot.personality
            )
        }
    }

    private fun realSampleChats(characters: List<CharacterEntity>): List<ChatEntity> {
        if (characters.isEmpty()) return emptyList()
        val list = mutableListOf(
            ChatEntity(id = 10L, characterId = characters[0].id, title = "Основной чат", updatedAt = 1_700_000_000L),
            ChatEntity(id = 11L, characterId = characters[0].id, title = "Ветка 2", updatedAt = 1_690_000_000L)
        )
        if (characters.size > 1) {
            list.add(ChatEntity(id = 12L, characterId = characters[1].id, title = "Диалог", updatedAt = 1_680_000_000L))
        }
        return list
    }

    private fun renderVault(settings: UserSettings, outPath: String) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = loadRealCatalog(context)
        val chars = realSampleCharacters(catalog)
        val chats = realSampleChats(chars)
        val storeState = MainViewModel.StoreUiState.Success(catalog)

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            val darkTheme = settings.wallpaperTone == "dark"
            AiRoleplayTheme(themeMode = if (darkTheme) "dark" else "light", darkTheme = darkTheme) {
                val rootBackdrop = rememberLayerBackdrop()
                CompositionLocalProvider(LocalLiquidBackdrop provides rootBackdrop) {
                    Box(modifier = Modifier.size(412.dp, 915.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .layerBackdrop(rootBackdrop)
                        ) {
                            VaultHubScreen(
                                characters = chars,
                                providers = listOf(AiProviderProfileEntity(id = 1L, name = "OpenRouter", isDefaultText = true)),
                                stories = emptyList(),
                                chats = chats,
                                activePersona = null,
                                userSettings = settings,
                                storeState = storeState,
                                onRefreshStore = {},
                                onDownloadStoreBot = { _, _, _ -> },
                                onUpdateSettings = {},
                                onCharacterClick = {},
                                onSelectChat = {},
                                onEditCharacter = {},
                                onCreateCharacter = {},
                                onImportCharacterJson = {},
                                onTogglePinCharacter = { _, _ -> },
                                onToggleArchiveCharacter = { _, _ -> },
                                onDeleteCharacter = {},
                                onOpenProviders = {},
                                onOpenPersonas = {},
                                onOpenStore = {},
                                onOpenSettings = {},
                                onOpenBackup = {},
                                onSwitchToClassic = {}
                            )
                        }
                        YearWrapReplayButton(
                            appLanguage = "ru",
                            onClick = {},
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 12.dp, end = 16.dp)
                        )
                        PillNavigationHotbar(
                            currentRoute = "vault_general",
                            onNavigate = {},
                            showSnowCap = true,
                            userSettings = settings,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                        SnowfallOverlay(
                            isActive = true,
                            dropLimit = 0.85f,
                            snowAlpha = 0.65f,
                            isLightTheme = !darkTheme
                        )
                    }
                }
            }
        }
        repeat(6) {
            composeTestRule.mainClock.advanceTimeByFrame()
        }
        composeTestRule.mainClock.advanceTimeBy(300)
        File(outPath).parentFile?.mkdirs()
        composeTestRule.onRoot().captureRoboImage(filePath = outPath)
    }

    private fun baseGlassSettings(tone: String) = UserSettings(
        wallpaperTone = tone,
        glassmorphismEnabled = true,
        liquidGlassEnabled = true,
        liquidGlassFrostType = "frosted",
        liquidGlassEffectStrength = 0.8f,
        glassBlurRadius = 16f,
        glassAlpha = 0.65f,
        glassBorderGlow = true,
        glassSpecularIntensity = 0.85f,
        liquidGlassChromaticAberration = true
    )

    @Test
    fun renderVaultHub_darkGlass() {
        val baseDir = "/home/bad_kn1fe/.gemini/antigravity/brain/365179b1-02b8-4b5d-a2ff-ba9d29b718e2/scratch"
        renderVault(baseGlassSettings("dark"), "$baseDir/vault_real_dark.png")
    }

    @Test
    fun renderVaultHub_lightGlass() {
        val baseDir = "/home/bad_kn1fe/.gemini/antigravity/brain/365179b1-02b8-4b5d-a2ff-ba9d29b718e2/scratch"
        renderVault(baseGlassSettings("light"), "$baseDir/vault_real_light.png")
    }

    @Test
    fun renderVaultHub_popupMenu() {
        val baseDir = "/home/bad_kn1fe/.gemini/antigravity/brain/365179b1-02b8-4b5d-a2ff-ba9d29b718e2/scratch"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = loadRealCatalog(context)
        val chars = realSampleCharacters(catalog)
        val chats = realSampleChats(chars)
        val settings = baseGlassSettings("dark")
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            AiRoleplayTheme(themeMode = "graphite", darkTheme = true) {
                val rootBackdrop = rememberLayerBackdrop()
                CompositionLocalProvider(LocalLiquidBackdrop provides rootBackdrop) {
                    Box(modifier = Modifier.size(412.dp, 915.dp)) {
                        VaultHubScreen(
                            characters = chars,
                            providers = listOf(AiProviderProfileEntity(id = 1L, name = "OpenRouter", isDefaultText = true)),
                            stories = emptyList(),
                            chats = chats,
                            activePersona = null,
                            userSettings = settings,
                            storeState = MainViewModel.StoreUiState.Success(catalog),
                            onRefreshStore = {},
                            onDownloadStoreBot = { _, _, _ -> },
                            onUpdateSettings = {},
                            onCharacterClick = {},
                            onSelectChat = {},
                            onEditCharacter = {},
                            onCreateCharacter = {},
                            onImportCharacterJson = {},
                            onTogglePinCharacter = { _, _ -> },
                            onToggleArchiveCharacter = { _, _ -> },
                            onDeleteCharacter = {},
                            onOpenProviders = {},
                            onOpenPersonas = {},
                            onOpenStore = {},
                            onOpenSettings = {},
                            onOpenBackup = {},
                            onSwitchToClassic = {}
                        )
                    }
                }
            }
        }
        repeat(4) { composeTestRule.mainClock.advanceTimeByFrame() }
        composeTestRule.onNodeWithContentDescription("Добавить").performClick()
        repeat(6) { composeTestRule.mainClock.advanceTimeByFrame() }
        composeTestRule.mainClock.advanceTimeBy(250)
        val popups = composeTestRule.onAllNodes(isPopup())
        if (popups.fetchSemanticsNodes().isNotEmpty()) {
            popups[0].captureRoboImage(filePath = "$baseDir/vault_popup_menu.png")
        } else {
            composeTestRule.onRoot().captureRoboImage(filePath = "$baseDir/vault_popup_menu.png")
        }
    }

    @Test
    fun renderYearWrap_dark() {
        val baseDir = "/home/bad_kn1fe/.gemini/antigravity/brain/365179b1-02b8-4b5d-a2ff-ba9d29b718e2/scratch"
        val sampleStats = YearWrap2026Stats(
            firstInstallTimeMs = 1735689600000L,
            lastUpdateTimeMs = 1766000000000L,
            lastActiveTimeMs = 1766100000000L,
            daysSinceInstall = 352,
            estimatedMinutesInApp = 1842,
            isUsageStatsExact = true,
            totalCharacters = 14,
            totalChats = 38,
            totalMessages = 2410,
            userMessages = 1190,
            botMessages = 1220,
            totalCharsWritten = 94200L,
            totalStories = 5,
            totalComics = 2,
            generatedImagesCount = 19,
            voiceMessagesCount = 7,
            voiceTotalSeconds = 185,
            firstMessageTimeMs = 1735700000000L,
            reactionsCount = 84,
            favoriteCharacterName = "жужа",
            favoriteCharacterMessages = 640,
            nightMessagesCount = 118,
            peakHour = 23,
            deviceModel = "24040RN64Y",
            androidVersion = "14",
            sdkInt = 34,
            cpuCores = 8,
            totalRamMb = 7680L,
            appStorageMb = 142.4f,
            versionName = "1.1.0",
            versionCode = 11
        )
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            AiRoleplayTheme(themeMode = "graphite", darkTheme = true) {
                Box(modifier = Modifier.size(412.dp, 915.dp)) {
                    YearWrapPresentationContent(
                        stats = sampleStats,
                        appLanguage = "ru",
                        continuousTime = 1.2f,
                        hasUsagePermission = true,
                        onRequestUsagePermission = {},
                        onFinish = {}
                    )
                }
            }
        }
        repeat(6) { composeTestRule.mainClock.advanceTimeByFrame() }
        composeTestRule.mainClock.advanceTimeBy(250)
        composeTestRule.onRoot().captureRoboImage(filePath = "$baseDir/year_wrap_dark.png")
    }

    private fun renderChats(settings: UserSettings, outPath: String) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = loadRealCatalog(context)
        val chars = catalog.characters.mapIndexed { idx, bot ->
            CharacterEntity(
                id = (idx + 1).toLong(),
                name = bot.name,
                author = bot.author,
                avatarUri = bot.avatarUri,
                avatarFrameUri = bot.avatarFrameUri,
                bannerUri = bot.bannerUri,
                shortDescription = bot.shortDescription,
                personality = bot.personality,
                greetingMessage = bot.greetingMessage,
                isPinned = idx == 0,
                tags = if (idx == 0) "[\"Ассистент\",\"Помощник\"]" else "[]"
            )
        }
        val chats = mutableListOf<ChatEntity>()
        if (chars.isNotEmpty()) {
            chats.add(ChatEntity(id = 100L, characterId = chars[0].id, title = "Основная ветка диалога", updatedAt = 1_710_000_000L, isPinned = true))
            chats.add(ChatEntity(id = 101L, characterId = chars[0].id, title = "Альтернативный сюжет", updatedAt = 1_705_000_000L))
        }
        if (chars.size > 1) {
            chats.add(ChatEntity(id = 102L, characterId = chars[1].id, title = "Где-то на окраинах 15-ой Вселенной...", updatedAt = 1_700_000_000L))
        }
        if (chars.size > 2) {
            chats.add(ChatEntity(id = 103L, characterId = chars[2].id, title = "Лето обещало стать беззаботным", updatedAt = 1_695_000_000L))
        }

        val darkTheme = settings.wallpaperTone == "dark"
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            AiRoleplayTheme(themeMode = if (darkTheme) "graphite" else "light", darkTheme = darkTheme) {
                val rootBackdrop = rememberLayerBackdrop()
                CompositionLocalProvider(LocalLiquidBackdrop provides rootBackdrop) {
                    Box(modifier = Modifier.size(412.dp, 915.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .layerBackdrop(rootBackdrop)
                        ) {
                            VaultHubScreen(
                                characters = chars,
                                providers = listOf(AiProviderProfileEntity(id = 1L, name = "OpenRouter", isDefaultText = true)),
                                stories = emptyList(),
                                chats = chats,
                                activePersona = null,
                                userSettings = settings,
                                storeState = MainViewModel.StoreUiState.Success(catalog),
                                fixedTab = 1,
                                onRefreshStore = {},
                                onDownloadStoreBot = { _, _, _ -> },
                                onUpdateSettings = {},
                                onCharacterClick = {},
                                onSelectChat = {},
                                onEditCharacter = {},
                                onCreateCharacter = {},
                                onImportCharacterJson = {},
                                onTogglePinCharacter = { _, _ -> },
                                onToggleArchiveCharacter = { _, _ -> },
                                onDeleteCharacter = {},
                                onOpenProviders = {},
                                onOpenPersonas = {},
                                onOpenStore = {},
                                onOpenSettings = {},
                                onOpenBackup = {},
                                onSwitchToClassic = {}
                            )
                        }
                        PillNavigationHotbar(
                            currentRoute = "vault_chats",
                            onNavigate = {},
                            showSnowCap = true,
                            userSettings = settings,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
        repeat(6) { composeTestRule.mainClock.advanceTimeByFrame() }
        composeTestRule.mainClock.advanceTimeBy(300)
        File(outPath).parentFile?.mkdirs()
        composeTestRule.onRoot().captureRoboImage(filePath = outPath)
    }

    @Test
    fun renderVaultChats_dark() {
        val baseDir = "/home/bad_kn1fe/.gemini/antigravity/brain/365179b1-02b8-4b5d-a2ff-ba9d29b718e2/scratch"
        renderChats(baseGlassSettings("dark"), "$baseDir/vault_chats_dark.png")
    }

    @Test
    fun renderVaultChats_light() {
        val baseDir = "/home/bad_kn1fe/.gemini/antigravity/brain/365179b1-02b8-4b5d-a2ff-ba9d29b718e2/scratch"
        renderChats(baseGlassSettings("light"), "$baseDir/vault_chats_light.png")
    }

    @Test
    fun renderTypingIndicator() {
        val baseDir = "/home/bad_kn1fe/.gemini/antigravity/brain/365179b1-02b8-4b5d-a2ff-ba9d29b718e2/scratch"
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            AiRoleplayTheme(themeMode = "graphite", darkTheme = true) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .size(412.dp, 220.dp)
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 16.dp, vertical = 20.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        Surface(
                            shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = "привет, как дела?",
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 14.5.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                    TypingIndicator(characterName = "жужа")
                }
            }
        }
        repeat(4) { composeTestRule.mainClock.advanceTimeByFrame() }
        composeTestRule.mainClock.advanceTimeBy(350)
        composeTestRule.onRoot().captureRoboImage(filePath = "$baseDir/chat_typing_dark.png")
    }

    @Test
    fun renderClassicChat_dark() {
        val baseDir = "/home/bad_kn1fe/.gemini/antigravity/brain/365179b1-02b8-4b5d-a2ff-ba9d29b718e2/scratch"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = loadRealCatalog(context)
        val firstBot = catalog.characters.first()
        val char = CharacterEntity(
            id = 1L,
            name = firstBot.name,
            author = firstBot.author,
            avatarUri = firstBot.avatarUri,
            avatarFrameUri = firstBot.avatarFrameUri,
            bannerUri = firstBot.bannerUri,
            shortDescription = firstBot.shortDescription
        )
        val chat = ChatEntity(id = 10L, characterId = 1L, title = "Ночной разговор")
        val msgs = listOf(
            MessageEntity(id = 1L, chatId = 10L, sender = "bot", content = "Привет! Как твой день прошёл?"),
            MessageEntity(id = 2L, chatId = 10L, sender = "user", content = "Да вот чистим весь ии-слоп в интерфейсе, уже на финишной прямой."),
            MessageEntity(id = 3L, chatId = 10L, sender = "bot", content = "Ого, солидно. Тогда смотри, как аккуратно теперь выглядят пузыри и инпут-бар.")
        )
        val settings = baseGlassSettings("dark").copy(
            chatInterfaceTheme = "classic",
            bubbleStyle = "bubbles",
            liquidGlassEnabled = true
        )
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            AiRoleplayTheme(themeMode = "graphite", darkTheme = true) {
                Box(modifier = Modifier.size(412.dp, 915.dp)) {
                    ChatScreen(
                        character = char,
                        chat = chat,
                        allChatsForCharacter = listOf(chat),
                        messages = msgs,
                        summaries = emptyList(),
                        latestRelationship = null,
                        userSettings = settings,
                        providerProfiles = listOf(AiProviderProfileEntity(id = 1L, name = "OpenRouter", isDefaultText = true)),
                        isGeneratingResponse = true,
                        streamingMessage = null,
                        onSendMessage = { _, _ -> },
                        onStopGeneration = {},
                        onRegenerateVariant = {},
                        onSwitchVariant = { _, _ -> },
                        onEditUserMessageAndRegenerate = { _, _ -> },
                        onEditMessage = { _, _ -> },
                        onDeleteMessage = {},
                        onClearChat = {},
                        onToggleTextingMode = {},
                        onSwitchChat = {},
                        onCreateNewChat = {},
                        onOpenChatSettings = {},
                        onOpenRelationshipHistory = {},
                        onBack = {}
                    )
                }
            }
        }
        repeat(6) { composeTestRule.mainClock.advanceTimeByFrame() }
        composeTestRule.mainClock.advanceTimeBy(350)
        composeTestRule.onRoot().captureRoboImage(filePath = "$baseDir/chat_classic_dark.png")
    }

    @Test
    fun renderDeepSeekChat_dark() {
        val baseDir = "/home/bad_kn1fe/.gemini/antigravity/brain/365179b1-02b8-4b5d-a2ff-ba9d29b718e2/scratch"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = loadRealCatalog(context)
        val firstBot = catalog.characters.first()
        val char = CharacterEntity(
            id = 1L,
            name = firstBot.name,
            author = firstBot.author,
            avatarUri = firstBot.avatarUri,
            avatarFrameUri = firstBot.avatarFrameUri,
            bannerUri = firstBot.bannerUri,
            shortDescription = firstBot.shortDescription
        )
        val chat = ChatEntity(id = 10L, characterId = 1L, title = "Ночной разговор")
        val msgs = listOf(
            MessageEntity(id = 1L, chatId = 10L, sender = "bot", content = "Привет! Чем займёмся сегодня?"),
            MessageEntity(id = 2L, chatId = 10L, sender = "user", content = "Проверим, как теперь выглядит DeepSeek-тема в стиле iOS."),
            MessageEntity(id = 3L, chatId = 10L, sender = "bot", content = "Без кислотного синего, с мягкими капсулами и чистой типографикой.")
        )
        val settings = baseGlassSettings("dark").copy(
            chatInterfaceTheme = "deepseek",
            bubbleStyle = "bubbles",
            liquidGlassEnabled = true
        )
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            AiRoleplayTheme(themeMode = "graphite", darkTheme = true) {
                Box(modifier = Modifier.size(412.dp, 915.dp)) {
                    ChatScreen(
                        character = char,
                        chat = chat,
                        allChatsForCharacter = listOf(chat),
                        messages = msgs,
                        summaries = emptyList(),
                        latestRelationship = null,
                        userSettings = settings,
                        providerProfiles = listOf(AiProviderProfileEntity(id = 1L, name = "OpenRouter", isDefaultText = true)),
                        isGeneratingResponse = false,
                        streamingMessage = null,
                        initialDraftText = "Выглядит реально чисто",
                        onSendMessage = { _, _ -> },
                        onStopGeneration = {},
                        onRegenerateVariant = {},
                        onSwitchVariant = { _, _ -> },
                        onEditUserMessageAndRegenerate = { _, _ -> },
                        onEditMessage = { _, _ -> },
                        onDeleteMessage = {},
                        onClearChat = {},
                        onToggleTextingMode = {},
                        onSwitchChat = {},
                        onCreateNewChat = {},
                        onOpenChatSettings = {},
                        onOpenRelationshipHistory = {},
                        onBack = {}
                    )
                }
            }
        }
        repeat(6) { composeTestRule.mainClock.advanceTimeByFrame() }
        composeTestRule.mainClock.advanceTimeBy(350)
        composeTestRule.onRoot().captureRoboImage(filePath = "$baseDir/chat_deepseek_dark.png")
    }

    @Test
    fun renderGeminiChat_dark() {
        val baseDir = "/home/bad_kn1fe/.gemini/antigravity/brain/365179b1-02b8-4b5d-a2ff-ba9d29b718e2/scratch"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = loadRealCatalog(context)
        val firstBot = catalog.characters.first()
        val char = CharacterEntity(
            id = 1L,
            name = firstBot.name,
            author = firstBot.author,
            avatarUri = firstBot.avatarUri,
            avatarFrameUri = firstBot.avatarFrameUri,
            bannerUri = firstBot.bannerUri,
            shortDescription = firstBot.shortDescription
        )
        val chat = ChatEntity(id = 10L, characterId = 1L, title = "Ночной разговор")
        val msgs = listOf(
            MessageEntity(id = 1L, chatId = 10L, sender = "bot", content = "Привет! Чем помочь?"),
            MessageEntity(id = 2L, chatId = 10L, sender = "user", content = "Зацени обновлённую Gemini-тему в стиле iOS."),
            MessageEntity(id = 3L, chatId = 10L, sender = "bot", content = "Лёгкий топ-бар, капсульный инпут и ноль лишнего хардкода.")
        )
        val settings = baseGlassSettings("dark").copy(
            chatInterfaceTheme = "gemini",
            bubbleStyle = "bubbles",
            liquidGlassEnabled = true
        )
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            AiRoleplayTheme(themeMode = "graphite", darkTheme = true) {
                Box(modifier = Modifier.size(412.dp, 915.dp)) {
                    ChatScreen(
                        character = char,
                        chat = chat,
                        allChatsForCharacter = listOf(chat),
                        messages = msgs,
                        summaries = emptyList(),
                        latestRelationship = null,
                        userSettings = settings,
                        providerProfiles = listOf(AiProviderProfileEntity(id = 1L, name = "Gemini", isDefaultText = true)),
                        isGeneratingResponse = false,
                        streamingMessage = null,
                        onSendMessage = { _, _ -> },
                        onStopGeneration = {},
                        onRegenerateVariant = {},
                        onSwitchVariant = { _, _ -> },
                        onEditUserMessageAndRegenerate = { _, _ -> },
                        onEditMessage = { _, _ -> },
                        onDeleteMessage = {},
                        onClearChat = {},
                        onToggleTextingMode = {},
                        onSwitchChat = {},
                        onCreateNewChat = {},
                        onOpenChatSettings = {},
                        onOpenRelationshipHistory = {},
                        onBack = {}
                    )
                }
            }
        }
        repeat(6) { composeTestRule.mainClock.advanceTimeByFrame() }
        composeTestRule.mainClock.advanceTimeBy(350)
        composeTestRule.onRoot().captureRoboImage(filePath = "$baseDir/chat_gemini_dark.png")
    }

    @Test
    fun renderCharacterAiChat_dark() {
        val baseDir = "/home/bad_kn1fe/.gemini/antigravity/brain/365179b1-02b8-4b5d-a2ff-ba9d29b718e2/scratch"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = loadRealCatalog(context)
        val firstBot = catalog.characters.first()
        val char = CharacterEntity(
            id = 1L,
            name = firstBot.name,
            author = firstBot.author,
            avatarUri = firstBot.avatarUri,
            avatarFrameUri = firstBot.avatarFrameUri,
            bannerUri = firstBot.bannerUri,
            shortDescription = firstBot.shortDescription
        )
        val chat = ChatEntity(id = 10L, characterId = 1L, title = "Ночной разговор")
        val msgs = listOf(
            MessageEntity(id = 1L, chatId = 10L, sender = "bot", content = "Привет! Рад тебя видеть."),
            MessageEntity(id = 2L, chatId = 10L, sender = "user", content = "Как теперь выглядит Character.AI без слопа?"),
            MessageEntity(id = 3L, chatId = 10L, sender = "bot", content = "Чистый топ-бар, ноль обрезанного дисклеймера и мягкая капсула ввода.")
        )
        val settings = baseGlassSettings("dark").copy(
            chatInterfaceTheme = "characterai",
            bubbleStyle = "bubbles",
            liquidGlassEnabled = true
        )
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            AiRoleplayTheme(themeMode = "graphite", darkTheme = true) {
                Box(modifier = Modifier.size(412.dp, 915.dp)) {
                    ChatScreen(
                        character = char,
                        chat = chat,
                        allChatsForCharacter = listOf(chat),
                        messages = msgs,
                        summaries = emptyList(),
                        latestRelationship = null,
                        userSettings = settings,
                        providerProfiles = listOf(AiProviderProfileEntity(id = 1L, name = "OpenRouter", isDefaultText = true)),
                        isGeneratingResponse = false,
                        streamingMessage = null,
                        onSendMessage = { _, _ -> },
                        onStopGeneration = {},
                        onRegenerateVariant = {},
                        onSwitchVariant = { _, _ -> },
                        onEditUserMessageAndRegenerate = { _, _ -> },
                        onEditMessage = { _, _ -> },
                        onDeleteMessage = {},
                        onClearChat = {},
                        onToggleTextingMode = {},
                        onSwitchChat = {},
                        onCreateNewChat = {},
                        onOpenChatSettings = {},
                        onOpenRelationshipHistory = {},
                        onBack = {}
                    )
                }
            }
        }
        repeat(6) { composeTestRule.mainClock.advanceTimeByFrame() }
        composeTestRule.mainClock.advanceTimeBy(350)
        composeTestRule.onRoot().captureRoboImage(filePath = "$baseDir/chat_characterai_dark.png")
    }

    @Test
    fun renderJanitorAiChat_dark() {
        val baseDir = "/home/bad_kn1fe/.gemini/antigravity/brain/365179b1-02b8-4b5d-a2ff-ba9d29b718e2/scratch"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = loadRealCatalog(context)
        val firstBot = catalog.characters.first()
        val char = CharacterEntity(
            id = 1L,
            name = firstBot.name,
            author = firstBot.author,
            avatarUri = firstBot.avatarUri,
            avatarFrameUri = firstBot.avatarFrameUri,
            bannerUri = firstBot.bannerUri,
            shortDescription = firstBot.shortDescription
        )
        val chat = ChatEntity(id = 10L, characterId = 1L, title = "Ночной разговор")
        val msgs = listOf(
            MessageEntity(id = 1L, chatId = 10L, sender = "bot", content = "Привет! Готов продолжать историю?"),
            MessageEntity(id = 2L, chatId = 10L, sender = "user", content = "Проверяем JanitorAI в единой палитре."),
            MessageEntity(id = 3L, chatId = 10L, sender = "bot", content = "Без фиолетового хардкода и обрезанного плейсхолдера.")
        )
        val settings = baseGlassSettings("dark").copy(
            chatInterfaceTheme = "janitorai",
            bubbleStyle = "bubbles",
            liquidGlassEnabled = true
        )
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            AiRoleplayTheme(themeMode = "graphite", darkTheme = true) {
                Box(modifier = Modifier.size(412.dp, 915.dp)) {
                    ChatScreen(
                        character = char,
                        chat = chat,
                        allChatsForCharacter = listOf(chat),
                        messages = msgs,
                        summaries = emptyList(),
                        latestRelationship = null,
                        userSettings = settings,
                        providerProfiles = listOf(AiProviderProfileEntity(id = 1L, name = "OpenRouter", isDefaultText = true)),
                        isGeneratingResponse = false,
                        streamingMessage = null,
                        onSendMessage = { _, _ -> },
                        onStopGeneration = {},
                        onRegenerateVariant = {},
                        onSwitchVariant = { _, _ -> },
                        onEditUserMessageAndRegenerate = { _, _ -> },
                        onEditMessage = { _, _ -> },
                        onDeleteMessage = {},
                        onClearChat = {},
                        onToggleTextingMode = {},
                        onSwitchChat = {},
                        onCreateNewChat = {},
                        onOpenChatSettings = {},
                        onOpenRelationshipHistory = {},
                        onBack = {}
                    )
                }
            }
        }
        repeat(6) { composeTestRule.mainClock.advanceTimeByFrame() }
        composeTestRule.mainClock.advanceTimeBy(350)
        composeTestRule.onRoot().captureRoboImage(filePath = "$baseDir/chat_janitorai_dark.png")
    }
}
