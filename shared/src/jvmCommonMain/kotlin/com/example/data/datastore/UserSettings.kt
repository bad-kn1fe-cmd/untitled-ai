package com.example.data.datastore

data class CustomChatFolder(
    val id: String,
    val name: String,
    val icon: String = "folder",
    val characterIds: List<Long> = emptyList()
)

data class UserSettings(
    val themeMode: String = "dark", // "dark", "light", "system"
    val accentColorLong: Long = 0xFFD0BCFFL, // Sophisticated Lavender
    val chatWallpaperPreset: String = "pattern_chat_icons", // "none", "pattern_chat_icons", "pattern_stars_constellation", "pattern_geometric_mesh", "pattern_aurora_gradient", "custom"
    val customWallpaperUri: String = "",
    val customWallpapersJson: String = "[]",
    val parallaxEnabled: Boolean = true, // Parallax accelerometer sensor movement
    val chatWallpaperAlpha: Float = 0.28f,
    val fontSizeSp: Int = 15,
    val bubbleStyle: String = "novel", // "bubbles", "novel"
    val chatInterfaceTheme: String = "classic", // "classic", "deepseek", "gemini", "characterai", "janitorai"
    val showAvatarInChat: Boolean = true,
    val characterLimitMode: String = "standard", // "standard" (50000), "extended" (50000)
    val contextWindowSize: Int = 24,
    val showInternalReasoningDebug: Boolean = false,
    val globalDefaultNsfw: Boolean = false,
    val textingModeDelayPreset: String = "normal", // "fast", "normal", "slow", "custom", "instant"
    val textingModeCustomSeconds: Int = 4,
    val showTypingIndicator: Boolean = true,
    val showTextingModeSystemMessages: Boolean = true,
    val isAgeConfirmed: Boolean = false,
    val eternalAssistantMode: Boolean = false,
    val naturalHapticsEnabled: Boolean = true,
    val backgroundNotificationsEnabled: Boolean = true,
    val civitaiBlueBuzz: Int = 1000,
    val civitaiOrangeBuzz: Int = 5000,
    val civitaiGreenBuzz: Int = 2500,
    val customSystemPrompt: String = "",
    val systemPromptVersion: String = "",
    val downloadedSystemPrompt: String = "",
    val isSystemPromptUserModified: Boolean = false,
    val isSystemPromptFirstLaunchDone: Boolean = false,
    val openRouterFallbackModels: String = "google/gemma-4-31b-it:free,google/gemma-4-26b-a4b-it:free,z-ai/glm-5.2:free,openai/gpt-oss-20b:free",
    val defaultTextProviderId: Long? = null,
    val chatScrollAnimation: String = "spring", // "spring", "bounce", "cinematic", "instant"
    val streamingEnabled: Boolean = true, // Beta streaming tokens real-time
    val animationPerformanceMode: String = "smooth", // "smooth", "fast", "off"
    val novelDividerEnabled: Boolean = true,
    val novelDividerWidthPercent: Int = 35, // 10% - 100%
    val novelDividerThicknessDp: Int = 1, // 1 - 5 dp
    val novelDividerAlpha: Float = 0.35f, // 0.1f - 1.0f
    val novelDividerColorHex: String = "#FFFFFF",
    val novelTextAlignment: String = "left", // "left", "center", "right"
    val atmosphereSelectionEnabled: Boolean = false, // Включение выбора атмосферы
    val defaultAtmosphere: String = "cozy", // cozy, noir, fantasy, cyberpunk, romance, thriller, mystic_forest, space, none
    val defaultRoleplayMode: String = "medium", // light, medium, hard, cinematic, psychological
    val defaultResponseLength: String = "medium", // short, medium, long, epic
    val defaultMaxTokens: Int = 1000, // Среднее количество токенов на ответ
    val tabSwitchAnimation: String = "smooth_slide", // "smooth_slide", "spring_slide", "depth_stack", "zoom_fade", "cube_3d", "vertical_lift", "shared_axis", "fade", "instant"
    val tabSwitchDurationMs: Int = 260, // 80 - 750 ms
    val hotbarAnimation: String = "spring", // "spring", "instant"
    val isHotbarVisible: Boolean = false,
    val voiceMessagesEnabled: Boolean = false,
    val botTextAppearanceMode: String = "typing", // "typing", "instant"
    val botTypingSpeedMs: Int = 15, // 1 - 100 ms per char
    val appLanguage: String = "ru", // "ru", "en"
    val geminiDebugEnabled: Boolean = false,
    val uiVariant: String = "vault_hub", // "vault_hub" (Хранилище с витриной), "classic" (Классический)
    val fontFamilyChoice: String = "system", // "system", "sans_serif", "serif", "monospace", "cursive", "custom"
    val customFontPath: String = "",
    val customFontName: String = "",
    val glassmorphismEnabled: Boolean = true, // "Жидкое стекло" в чате
    val wallpaperTone: String = "dark", // "dark", "light"
    val autoMemoryInterval: Int = 5, // Автоматическое обновление памяти каждые N сообщений
    val autoChronicleInterval: Int = 10, // Автоматическая хронизация/самари каждые N сообщений
    val appIconVariant: String = "purple", // "purple", "cyan", "pink", "emerald", "crimson", "gold", "dark", "arctic"
    val liveVideoWallpaperUri: String = "", // BETA: Живые видео-обои (.mp4 / .webm)
    val liveVideoWallpaperEnabled: Boolean = false,
    val glassBlurRadius: Float = 16f, // Радиус размытия жидкого стекла
    val glassAlpha: Float = 0.75f, // Прозрачность стекла
    val glassBorderGlow: Boolean = true, // Блик и свечение граней стекла в стиле iOS 26
    val glassSpecularIntensity: Float = 0.8f, // Интенсивность глянцевых бликов
    val appThemeBackgroundPreset: String = "dark_space", // "dark_space", "cyberpunk_neon", "sakura_gradient", "deep_ocean", "oled_black", "warm_sunset", "custom"
    val appCustomBackgroundUri: String = "",
    val appCustomBackgroundAlpha: Float = 0.15f,
    val vaultHubStartTab: String = "general", // "general" (Общее), "chats" (Чаты)
    val geminiSafetyThreshold: String = "BLOCK_NONE", // "BLOCK_NONE", "BLOCK_ONLY_HIGH", "BLOCK_MEDIUM_AND_ABOVE", "BLOCK_LOW_AND_ABOVE"
    val frameParallaxEnabled: Boolean = false, // По умолчанию выключена
    val frameParallaxSensitivity: Float = 1.0f, // Чувствительность 0.5x - 2.5x
    val frameParallaxMaxOffset: Float = 12f, // Максимальное смещение в dp (4 - 24)
    val userActiveFrameUri: String = "", // Текущая выбранная рамка пользователя
    val userFramesJson: String = "[]", // JSON список рамок пользователя
    val pumpkinRainDropLimit: Float = 0.7f, // 0.1f - 1.0f
    val pumpkinRainAlpha: Float = 0.45f, // 0.1f - 1.0f
    val customChatFoldersJson: String = "[]", // JSON список пользовательских вкладок/папок в диалогах
    val easterEggCode: String = "", // Поле ввода пасхалки
    val relationshipViewMode: String = "board", // "board" (Доска отношений БЕТА) или "table" (Таблица отношений)
    val customRelationshipTypesJson: String = "[]", // Пользовательские типы/цвета отношений для Доски отношений
    val isGeminiTutorialShown: Boolean = true, // true before DataStore emission, false on fresh install
    val verityUnlocked: Boolean = false, // Открыта ли пасхалка #VERITY
    val showVerityInHotbar: Boolean = true, // Показывать ли кнопку со смайликом в хотбаре
    val verityFormScore: Int = 0, // Баланс формы от -100 (Обессити) до +100 (Моггити), 0 = Верити
    val veritySatiety: Int = 75, // Сытость (0..100)
    val verityEnergy: Int = 85, // Бодрость (0..100)
    val verityMood: Int = 90, // Настроение (0..100)
    val verityMuscleMass: Int = 20, // Мышцы / Сигма-уровень (0..100)
    val verityFatMass: Int = 20, // Жирок / Чилл-уровень (0..100)
    val verityTotalActions: Int = 0, // Счётчик действий заботы
    val settingsCategoryIsolationMode: Boolean = true, // Изоляция вкладок в настройках
    val skibidiUnlocked: Boolean = false, // Открыта ли пасхалка SKIBIDILEAVE
    val accentTintIntensity: Float = 0.0f, // 0.0f - 0.40f Тонирование аватарок/баннеров под цвет темы
    val boykisserPetEnabled: Boolean = false, // Питомец Бойкиссер на экране
    val boykisserPetVariant: String = "classic", // "classic" или "3d"
    val boykisserPetSpeed: Float = 1.0f, // 0.5f - 2.5f Скорость бега
    val boykisserMainBehavior: String = "walk", // "walk" (Ходить) или "sit" (Сидеть)
    val boykisserChatBehavior: String = "walk", // "walk" (Ходить) или "sit" (Сидеть)
    val selectedPetsJson: String = "[\"boykisser\"]", // JSON до 3 питомцев одновременно
    val lastSeenWhatsNewVersion: String = "", // Последняя увиденная версия для "Что нового"
    val controlStyle: String = "classic", // "classic" (Классический) или "material3" (Material 3 Expressive)
    val buttonShapePreset: String = "cookie", // "standard", "cookie", "sun", "flower", "clover", "circle", "custom"
    val buttonShapeWaves: Int = 12,
    val buttonShapeDepthPercent: Float = 0.06f,
    val pluginMotionBlurEnabled: Boolean = false,
    val pluginMotionBlurIntensity: Float = 12f,
    val pluginBubblesEnabled: Boolean = false,
    val pluginBubblesCount: Int = 15,
    val ragEnabled: Boolean = true,
    val ragEmbeddingModel: String = "",
    val ragTopK: Int = 3,
    val customContextLimit: Int = 0, // 0 = Auto by model, else manual token limit
    val iconPack: String = "vector", // "vector", "system", "twemoji"
    val appIconStyle: String = "classic" // "classic" (Default original glowing U) or "new" (bi-file-earmark-x on white)
) {
    fun getEffectiveContextLimit(modelName: String): Int {
        if (customContextLimit > 0) return customContextLimit
        val m = modelName.lowercase()
        return when {
            m.contains("gemini") -> 1_000_000
            m.contains("claude") -> 200_000
            m.contains("gpt-4o") -> 128_000
            m.contains("deepseek") -> 64_000
            m.contains("llama-3.3") || m.contains("70b") -> 128_000
            else -> 32_768
        }
    }
    fun getActivePetsList(): List<String> {
        if (selectedPetsJson.trim() == "[]") {
            return emptyList()
        }
        if (selectedPetsJson.isBlank()) {
            val fallback = if (boykisserPetVariant.isBlank() || boykisserPetVariant.equals("classic", ignoreCase = true)) "boykisser" else boykisserPetVariant
            return listOf(fallback)
        }
        return try {
            val arr = org.json.JSONArray(selectedPetsJson)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                var item = arr.getString(i).trim()
                if (item.equals("classic", ignoreCase = true)) item = "boykisser"
                if (item.isNotBlank() && !list.contains(item)) list.add(item)
            }
            list.take(3)
        } catch (_: Exception) {
            emptyList()
        }
    }
    fun getCustomChatFolders(): List<CustomChatFolder> {
        val list = mutableListOf<CustomChatFolder>()
        try {
            val jsonArray = org.json.JSONArray(customChatFoldersJson)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i) ?: continue
                val id = obj.optString("id", "")
                val name = obj.optString("name", "")
                val icon = obj.optString("icon", "folder")
                val charIdsJson = obj.optJSONArray("characterIds")
                val charIds = mutableListOf<Long>()
                if (charIdsJson != null) {
                    for (j in 0 until charIdsJson.length()) {
                        charIds.add(charIdsJson.optLong(j))
                    }
                }
                if (id.isNotBlank() && name.isNotBlank()) {
                    list.add(CustomChatFolder(id = id, name = name, icon = icon, characterIds = charIds))
                }
            }
        } catch (_: Exception) {}
        return list
    }

    fun withAddedCustomChatFolder(folder: CustomChatFolder): UserSettings {
        val current = getCustomChatFolders().filter { it.id != folder.id }.toMutableList()
        current.add(folder)
        return copy(customChatFoldersJson = customFoldersToJson(current))
    }

    fun withUpdatedCustomChatFolder(folder: CustomChatFolder): UserSettings {
        val current = getCustomChatFolders().map { if (it.id == folder.id) folder else it }
        return copy(customChatFoldersJson = customFoldersToJson(current))
    }

    fun withRemovedCustomChatFolder(folderId: String): UserSettings {
        val current = getCustomChatFolders().filter { it.id != folderId }
        return copy(customChatFoldersJson = customFoldersToJson(current))
    }

    fun withBotInFolder(folderId: String, charId: Long, add: Boolean): UserSettings {
        val current = getCustomChatFolders().map { folder ->
            if (folder.id == folderId) {
                val newCharIds = if (add) {
                    if (folder.characterIds.contains(charId)) folder.characterIds else folder.characterIds + charId
                } else {
                    folder.characterIds.filter { it != charId }
                }
                folder.copy(characterIds = newCharIds)
            } else {
                folder
            }
        }
        return copy(customChatFoldersJson = customFoldersToJson(current))
    }

    private fun customFoldersToJson(list: List<CustomChatFolder>): String {
        val arr = org.json.JSONArray()
        for (item in list) {
            val obj = org.json.JSONObject()
            obj.put("id", item.id)
            obj.put("name", item.name)
            obj.put("icon", item.icon)
            val charArr = org.json.JSONArray()
            item.characterIds.forEach { charArr.put(it) }
            obj.put("characterIds", charArr)
            arr.put(obj)
        }
        return arr.toString()
    }
    val isSystemPromptUnmodified: Boolean
        get() {
            if (customSystemPrompt.isBlank()) return false
            if (isSystemPromptUserModified) return false
            if (downloadedSystemPrompt.isBlank()) return false
            return customSystemPrompt.trim() == downloadedSystemPrompt.trim()
        }

    fun getCustomWallpapersList(): List<String> {
        val list = mutableListOf<String>()
        try {
            val jsonArray = org.json.JSONArray(customWallpapersJson)
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.optString(i)
                if (!item.isNullOrBlank() && !list.contains(item)) {
                    list.add(item)
                }
            }
        } catch (_: Exception) {}
        if (customWallpaperUri.isNotBlank() && !list.contains(customWallpaperUri)) {
            list.add(0, customWallpaperUri)
        }
        return list
    }

    fun withAddedCustomWallpaper(uri: String): UserSettings {
        val current = getCustomWallpapersList().toMutableList()
        if (!current.contains(uri)) {
            current.add(0, uri)
        }
        val jsonArray = org.json.JSONArray(current)
        return this.copy(
            customWallpaperUri = uri,
            chatWallpaperPreset = "custom",
            customWallpapersJson = jsonArray.toString()
        )
    }

    fun withRemovedCustomWallpaper(uri: String): UserSettings {
        val current = getCustomWallpapersList().toMutableList()
        current.remove(uri)
        val jsonArray = org.json.JSONArray(current)
        val newSelected = if (customWallpaperUri == uri) {
            current.firstOrNull() ?: ""
        } else {
            customWallpaperUri
        }
        val newPreset = if (newSelected.isBlank() && chatWallpaperPreset == "custom") "pattern_chat_icons" else chatWallpaperPreset
        return this.copy(
            customWallpaperUri = newSelected,
            chatWallpaperPreset = newPreset,
            customWallpapersJson = jsonArray.toString()
        )
    }
}

