package com.example.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "user_settings")

class UserPreferencesRepository(private val context: Context) {
    companion object {
        val KEY_THEME = stringPreferencesKey("theme")
        val KEY_ACCENT_COLOR = longPreferencesKey("accent_color")
        val KEY_WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val KEY_CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val KEY_CUSTOM_WALLPAPERS_JSON = stringPreferencesKey("custom_wallpapers_json")
        val KEY_PARALLAX_ENABLED = booleanPreferencesKey("parallax_enabled")
        val KEY_WALLPAPER_ALPHA = floatPreferencesKey("wallpaper_alpha")
        val KEY_FONT_SIZE = intPreferencesKey("font_size")
        val KEY_BUBBLE_STYLE = stringPreferencesKey("bubble_style")
val KEY_CHAT_INTERFACE_THEME = stringPreferencesKey("chat_interface_theme")
        val KEY_SHOW_AVATAR = booleanPreferencesKey("show_avatar")
        val KEY_CHARACTER_LIMIT = stringPreferencesKey("character_limit_mode")
        val KEY_CONTEXT_WINDOW = intPreferencesKey("context_window")
        val KEY_SHOW_REASONING = booleanPreferencesKey("show_reasoning")
        val KEY_DEFAULT_NSFW = booleanPreferencesKey("default_nsfw")
        val KEY_TEXTING_DELAY_PRESET = stringPreferencesKey("texting_delay_preset")
        val KEY_TEXTING_CUSTOM_SECONDS = intPreferencesKey("texting_custom_seconds")
        val KEY_SHOW_TYPING = booleanPreferencesKey("show_typing")
        val KEY_SHOW_TEXTING_SYSTEM_MSGS = booleanPreferencesKey("show_texting_system_msgs")
        val KEY_AGE_CONFIRMED = booleanPreferencesKey("age_confirmed")
        val KEY_ETERNAL_ASSISTANT = booleanPreferencesKey("eternal_assistant")
        val KEY_NATURAL_HAPTICS = booleanPreferencesKey("natural_haptics")
        val KEY_BG_NOTIFICATIONS = booleanPreferencesKey("background_notifications")
        val KEY_CIVITAI_BLUE_BUZZ = intPreferencesKey("civitai_blue_buzz")
        val KEY_CIVITAI_ORANGE_BUZZ = intPreferencesKey("civitai_orange_buzz")
        val KEY_CIVITAI_GREEN_BUZZ = intPreferencesKey("civitai_green_buzz")
        val KEY_CUSTOM_SYSTEM_PROMPT = stringPreferencesKey("custom_system_prompt")
        val KEY_SYSTEM_PROMPT_VERSION = stringPreferencesKey("system_prompt_version")
        val KEY_DOWNLOADED_SYSTEM_PROMPT = stringPreferencesKey("downloaded_system_prompt")
        val KEY_SYSTEM_PROMPT_USER_MODIFIED = booleanPreferencesKey("system_prompt_user_modified")
        val KEY_SYSTEM_PROMPT_FIRST_LAUNCH = booleanPreferencesKey("system_prompt_first_launch")
        val KEY_OPENROUTER_FALLBACKS = stringPreferencesKey("openrouter_fallbacks")
        val KEY_DEFAULT_TEXT_PROVIDER_ID = longPreferencesKey("default_text_provider_id")
        val KEY_CHAT_SCROLL_ANIMATION = stringPreferencesKey("chat_scroll_animation")
        val KEY_STREAMING_ENABLED = booleanPreferencesKey("streaming_enabled")
        val KEY_ANIMATION_PERFORMANCE_MODE = stringPreferencesKey("animation_perf_mode")
        val KEY_NOVEL_DIVIDER_ENABLED = booleanPreferencesKey("novel_divider_enabled")
        val KEY_NOVEL_DIVIDER_WIDTH = intPreferencesKey("novel_divider_width")
        val KEY_NOVEL_DIVIDER_THICKNESS = intPreferencesKey("novel_divider_thickness")
        val KEY_NOVEL_DIVIDER_ALPHA = floatPreferencesKey("novel_divider_alpha")
        val KEY_NOVEL_DIVIDER_COLOR = stringPreferencesKey("novel_divider_color")
        val KEY_NOVEL_TEXT_ALIGNMENT = stringPreferencesKey("novel_text_alignment")
        val KEY_ATMOSPHERE_SELECTION_ENABLED = booleanPreferencesKey("atmosphere_selection_enabled")
        val KEY_DEFAULT_ATMOSPHERE = stringPreferencesKey("default_atmosphere")
        val KEY_DEFAULT_ROLEPLAY_MODE = stringPreferencesKey("default_roleplay_mode")
        val KEY_DEFAULT_RESPONSE_LENGTH = stringPreferencesKey("default_response_length")
        val KEY_DEFAULT_MAX_TOKENS = intPreferencesKey("default_max_tokens")
        val KEY_TAB_SWITCH_ANIMATION = stringPreferencesKey("tab_switch_animation")
        val KEY_HOTBAR_ANIMATION = stringPreferencesKey("hotbar_animation")
        val KEY_IS_HOTBAR_VISIBLE = booleanPreferencesKey("is_hotbar_visible")
        val KEY_VOICE_MESSAGES_ENABLED = booleanPreferencesKey("voice_messages_enabled")
        val KEY_BOT_TEXT_APPEARANCE_MODE = stringPreferencesKey("bot_text_appearance_mode")
        val KEY_BOT_TYPING_SPEED_MS = intPreferencesKey("bot_typing_speed_ms")
        val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
        val KEY_GEMINI_DEBUG_ENABLED = booleanPreferencesKey("gemini_debug_enabled")
        val KEY_UI_VARIANT = stringPreferencesKey("ui_variant")
        val KEY_FONT_FAMILY_CHOICE = stringPreferencesKey("font_family_choice")
        val KEY_CUSTOM_FONT_PATH = stringPreferencesKey("custom_font_path")
        val KEY_CUSTOM_FONT_NAME = stringPreferencesKey("custom_font_name")
        val KEY_GLASSMORPHISM_ENABLED = booleanPreferencesKey("glassmorphism_enabled")
        val KEY_WALLPAPER_TONE = stringPreferencesKey("wallpaper_tone")
        val KEY_AUTO_MEMORY_INTERVAL = intPreferencesKey("auto_memory_interval")
        val KEY_AUTO_CHRONICLE_INTERVAL = intPreferencesKey("auto_chronicle_interval")
        val KEY_APP_ICON_VARIANT = stringPreferencesKey("app_icon_variant")
        val KEY_LIVE_VIDEO_WALLPAPER_URI = stringPreferencesKey("live_video_wallpaper_uri")
        val KEY_LIVE_VIDEO_WALLPAPER_ENABLED = booleanPreferencesKey("live_video_wallpaper_enabled")
        val KEY_GLASS_BLUR_RADIUS = floatPreferencesKey("glass_blur_radius")
        val KEY_GLASS_ALPHA = floatPreferencesKey("glass_alpha")
        val KEY_GLASS_BORDER_GLOW = booleanPreferencesKey("glass_border_glow")
        val KEY_GLASS_SPECULAR_INTENSITY = floatPreferencesKey("glass_specular_intensity")
        val KEY_APP_THEME_BG_PRESET = stringPreferencesKey("app_theme_bg_preset")
        val KEY_APP_CUSTOM_BG_URI = stringPreferencesKey("app_custom_bg_uri")
        val KEY_APP_CUSTOM_BG_ALPHA = floatPreferencesKey("app_custom_bg_alpha")
        val KEY_VAULT_HUB_START_TAB = stringPreferencesKey("vault_hub_start_tab")
        val KEY_GEMINI_SAFETY_THRESHOLD = stringPreferencesKey("gemini_safety_threshold")
        val KEY_FRAME_PARALLAX_ENABLED = booleanPreferencesKey("frame_parallax_enabled")
        val KEY_FRAME_PARALLAX_SENSITIVITY = floatPreferencesKey("frame_parallax_sensitivity")
        val KEY_FRAME_PARALLAX_MAX_OFFSET = floatPreferencesKey("frame_parallax_max_offset")
        val KEY_USER_ACTIVE_FRAME_URI = stringPreferencesKey("user_active_frame_uri")
        val KEY_USER_FRAMES_JSON = stringPreferencesKey("user_frames_json")
        val KEY_PUMPKIN_RAIN_DROP_LIMIT = floatPreferencesKey("pumpkin_rain_drop_limit")
        val KEY_PUMPKIN_RAIN_ALPHA = floatPreferencesKey("pumpkin_rain_alpha")
        val KEY_TAB_SWITCH_DURATION_MS = intPreferencesKey("tab_switch_duration_ms")
        val KEY_CUSTOM_CHAT_FOLDERS_JSON = stringPreferencesKey("custom_chat_folders_json")
        val KEY_EASTER_EGG_CODE = stringPreferencesKey("easter_egg_code")
        val KEY_RELATIONSHIP_VIEW_MODE = stringPreferencesKey("relationship_view_mode")
        val KEY_CUSTOM_REL_TYPES_JSON = stringPreferencesKey("custom_rel_types_json")
        val KEY_GEMINI_TUTORIAL_SHOWN = booleanPreferencesKey("gemini_tutorial_shown")
        val KEY_VERITY_UNLOCKED = booleanPreferencesKey("verity_unlocked")
        val KEY_SHOW_VERITY_IN_HOTBAR = booleanPreferencesKey("show_verity_in_hotbar")
        val KEY_VERITY_FORM_SCORE = intPreferencesKey("verity_form_score")
        val KEY_VERITY_SATIETY = intPreferencesKey("verity_satiety")
        val KEY_VERITY_ENERGY = intPreferencesKey("verity_energy")
        val KEY_VERITY_MOOD = intPreferencesKey("verity_mood")
        val KEY_VERITY_MUSCLE_MASS = intPreferencesKey("verity_muscle_mass")
        val KEY_VERITY_FAT_MASS = intPreferencesKey("verity_fat_mass")
        val KEY_VERITY_TOTAL_ACTIONS = intPreferencesKey("verity_total_actions")
        val KEY_SETTINGS_CATEGORY_ISOLATION = booleanPreferencesKey("settings_category_isolation")
        val KEY_SKIBIDI_UNLOCKED = booleanPreferencesKey("skibidi_unlocked")
        val KEY_ACCENT_TINT_INTENSITY = floatPreferencesKey("accent_tint_intensity")
        val KEY_BOYKISSER_PET_ENABLED = booleanPreferencesKey("boykisser_pet_enabled")
        val KEY_BOYKISSER_PET_VARIANT = stringPreferencesKey("boykisser_pet_variant")
        val KEY_BOYKISSER_PET_SPEED = floatPreferencesKey("boykisser_pet_speed")
        val KEY_BOYKISSER_MAIN_BEHAVIOR = stringPreferencesKey("boykisser_main_behavior")
        val KEY_BOYKISSER_CHAT_BEHAVIOR = stringPreferencesKey("boykisser_chat_behavior")
        val KEY_SELECTED_PETS_JSON = stringPreferencesKey("selected_pets_json")
        val KEY_LAST_SEEN_WHATS_NEW_VERSION = stringPreferencesKey("last_seen_whats_new_version")
        val KEY_CONTROL_STYLE = stringPreferencesKey("control_style")
        val KEY_BUTTON_SHAPE_PRESET = stringPreferencesKey("button_shape_preset")
        val KEY_BUTTON_SHAPE_WAVES = intPreferencesKey("button_shape_waves")
        val KEY_BUTTON_SHAPE_DEPTH = floatPreferencesKey("button_shape_depth")
        val KEY_PLUGIN_MOTION_BLUR_ENABLED = booleanPreferencesKey("plugin_motion_blur_enabled")
        val KEY_PLUGIN_MOTION_BLUR_INTENSITY = floatPreferencesKey("plugin_motion_blur_intensity")
        val KEY_PLUGIN_BUBBLES_ENABLED = booleanPreferencesKey("plugin_bubbles_enabled")
        val KEY_PLUGIN_BUBBLES_COUNT = intPreferencesKey("plugin_bubbles_count")
        val KEY_RAG_ENABLED = booleanPreferencesKey("rag_enabled")
        val KEY_RAG_EMBEDDING_MODEL = stringPreferencesKey("rag_embedding_model")
        val KEY_RAG_TOP_K = intPreferencesKey("rag_top_k")
        val KEY_CUSTOM_CONTEXT_LIMIT = intPreferencesKey("custom_context_limit")
        val KEY_ICON_PACK = stringPreferencesKey("icon_pack")
        val KEY_APP_ICON_STYLE = stringPreferencesKey("app_icon_style")
    }

    val userSettingsFlow: Flow<UserSettings> = context.dataStore.data.map { pref ->
        UserSettings(
            themeMode = pref[KEY_THEME] ?: "dark",
            accentColorLong = pref[KEY_ACCENT_COLOR] ?: 0xFFD0BCFFL,
            chatWallpaperPreset = pref[KEY_WALLPAPER_PRESET] ?: "pattern_chat_icons",
            customWallpaperUri = pref[KEY_CUSTOM_WALLPAPER_URI] ?: "",
            customWallpapersJson = pref[KEY_CUSTOM_WALLPAPERS_JSON] ?: "[]",
            parallaxEnabled = pref[KEY_PARALLAX_ENABLED] ?: true,
            chatWallpaperAlpha = pref[KEY_WALLPAPER_ALPHA] ?: 0.28f,
            fontSizeSp = pref[KEY_FONT_SIZE] ?: 15,
            bubbleStyle = pref[KEY_BUBBLE_STYLE] ?: "bubbles",
        chatInterfaceTheme = pref[KEY_CHAT_INTERFACE_THEME] ?: "classic",
        showAvatarInChat = pref[KEY_SHOW_AVATAR] ?: true,
            characterLimitMode = pref[KEY_CHARACTER_LIMIT] ?: "standard",
            contextWindowSize = pref[KEY_CONTEXT_WINDOW] ?: 24,
            showInternalReasoningDebug = pref[KEY_SHOW_REASONING] ?: false,
            globalDefaultNsfw = pref[KEY_DEFAULT_NSFW] ?: false,
            textingModeDelayPreset = pref[KEY_TEXTING_DELAY_PRESET] ?: "normal",
            textingModeCustomSeconds = pref[KEY_TEXTING_CUSTOM_SECONDS] ?: 4,
            showTypingIndicator = pref[KEY_SHOW_TYPING] ?: true,
            showTextingModeSystemMessages = pref[KEY_SHOW_TEXTING_SYSTEM_MSGS] ?: true,
            isAgeConfirmed = pref[KEY_AGE_CONFIRMED] ?: false,
            eternalAssistantMode = pref[KEY_ETERNAL_ASSISTANT] ?: true,
            naturalHapticsEnabled = false,
            backgroundNotificationsEnabled = pref[KEY_BG_NOTIFICATIONS] ?: true,
            civitaiBlueBuzz = pref[KEY_CIVITAI_BLUE_BUZZ] ?: 1000,
            civitaiOrangeBuzz = pref[KEY_CIVITAI_ORANGE_BUZZ] ?: 5000,
            civitaiGreenBuzz = pref[KEY_CIVITAI_GREEN_BUZZ] ?: 2500,
            customSystemPrompt = pref[KEY_CUSTOM_SYSTEM_PROMPT] ?: "",
            systemPromptVersion = pref[KEY_SYSTEM_PROMPT_VERSION] ?: "",
            downloadedSystemPrompt = pref[KEY_DOWNLOADED_SYSTEM_PROMPT] ?: "",
            isSystemPromptUserModified = pref[KEY_SYSTEM_PROMPT_USER_MODIFIED] ?: false,
            isSystemPromptFirstLaunchDone = pref[KEY_SYSTEM_PROMPT_FIRST_LAUNCH] ?: false,
            openRouterFallbackModels = pref[KEY_OPENROUTER_FALLBACKS] ?: "google/gemma-4-31b-it:free,google/gemma-4-26b-a4b-it:free,z-ai/glm-5.2:free,openai/gpt-oss-20b:free",
            defaultTextProviderId = pref[KEY_DEFAULT_TEXT_PROVIDER_ID],
            chatScrollAnimation = pref[KEY_CHAT_SCROLL_ANIMATION] ?: "spring",
            streamingEnabled = false,
            animationPerformanceMode = pref[KEY_ANIMATION_PERFORMANCE_MODE] ?: "smooth",
            novelDividerEnabled = pref[KEY_NOVEL_DIVIDER_ENABLED] ?: true,
            novelDividerWidthPercent = pref[KEY_NOVEL_DIVIDER_WIDTH] ?: 35,
            novelDividerThicknessDp = pref[KEY_NOVEL_DIVIDER_THICKNESS] ?: 1,
            novelDividerAlpha = pref[KEY_NOVEL_DIVIDER_ALPHA] ?: 0.35f,
            novelDividerColorHex = pref[KEY_NOVEL_DIVIDER_COLOR] ?: "#FFFFFF",
            novelTextAlignment = pref[KEY_NOVEL_TEXT_ALIGNMENT] ?: "left",
            atmosphereSelectionEnabled = false,
            defaultAtmosphere = pref[KEY_DEFAULT_ATMOSPHERE] ?: "cozy",
            defaultRoleplayMode = pref[KEY_DEFAULT_ROLEPLAY_MODE] ?: "medium",
            defaultResponseLength = pref[KEY_DEFAULT_RESPONSE_LENGTH] ?: "medium",
            defaultMaxTokens = pref[KEY_DEFAULT_MAX_TOKENS] ?: 1000,
            tabSwitchAnimation = pref[KEY_TAB_SWITCH_ANIMATION] ?: "smooth_slide",
            tabSwitchDurationMs = (pref[KEY_TAB_SWITCH_DURATION_MS] ?: 260).coerceIn(60, 1200),
            hotbarAnimation = pref[KEY_HOTBAR_ANIMATION] ?: "spring",
            isHotbarVisible = pref[KEY_IS_HOTBAR_VISIBLE] ?: false,
            voiceMessagesEnabled = pref[KEY_VOICE_MESSAGES_ENABLED] ?: false,
            botTextAppearanceMode = pref[KEY_BOT_TEXT_APPEARANCE_MODE] ?: "typing",
            botTypingSpeedMs = pref[KEY_BOT_TYPING_SPEED_MS] ?: 15,
            appLanguage = pref[KEY_APP_LANGUAGE] ?: "ru",
            geminiDebugEnabled = pref[KEY_GEMINI_DEBUG_ENABLED] ?: false,
            uiVariant = pref[KEY_UI_VARIANT] ?: "vault_hub",
            fontFamilyChoice = pref[KEY_FONT_FAMILY_CHOICE] ?: "system",
            customFontPath = pref[KEY_CUSTOM_FONT_PATH] ?: "",
            customFontName = pref[KEY_CUSTOM_FONT_NAME] ?: "",
            glassmorphismEnabled = pref[KEY_GLASSMORPHISM_ENABLED] ?: true,
            wallpaperTone = pref[KEY_WALLPAPER_TONE] ?: "dark",
            autoMemoryInterval = pref[KEY_AUTO_MEMORY_INTERVAL] ?: 5,
            autoChronicleInterval = pref[KEY_AUTO_CHRONICLE_INTERVAL] ?: 10,
            appIconVariant = pref[KEY_APP_ICON_VARIANT] ?: "purple",
            liveVideoWallpaperUri = pref[KEY_LIVE_VIDEO_WALLPAPER_URI] ?: "",
            liveVideoWallpaperEnabled = pref[KEY_LIVE_VIDEO_WALLPAPER_ENABLED] ?: false,
            glassBlurRadius = pref[KEY_GLASS_BLUR_RADIUS] ?: 16f,
            glassAlpha = pref[KEY_GLASS_ALPHA] ?: 0.75f,
            glassBorderGlow = pref[KEY_GLASS_BORDER_GLOW] ?: true,
            glassSpecularIntensity = pref[KEY_GLASS_SPECULAR_INTENSITY] ?: 0.8f,
            appThemeBackgroundPreset = pref[KEY_APP_THEME_BG_PRESET] ?: "dark_space",
            appCustomBackgroundUri = pref[KEY_APP_CUSTOM_BG_URI] ?: "",
            appCustomBackgroundAlpha = pref[KEY_APP_CUSTOM_BG_ALPHA] ?: 0.15f,
            vaultHubStartTab = pref[KEY_VAULT_HUB_START_TAB] ?: "general",
            geminiSafetyThreshold = pref[KEY_GEMINI_SAFETY_THRESHOLD] ?: "BLOCK_NONE",
            frameParallaxEnabled = pref[KEY_FRAME_PARALLAX_ENABLED] ?: false,
            frameParallaxSensitivity = pref[KEY_FRAME_PARALLAX_SENSITIVITY] ?: 1.0f,
            frameParallaxMaxOffset = pref[KEY_FRAME_PARALLAX_MAX_OFFSET] ?: 12f,
            userActiveFrameUri = pref[KEY_USER_ACTIVE_FRAME_URI] ?: "",
            userFramesJson = pref[KEY_USER_FRAMES_JSON] ?: "[]",
            pumpkinRainDropLimit = pref[KEY_PUMPKIN_RAIN_DROP_LIMIT] ?: 0.7f,
            pumpkinRainAlpha = (pref[KEY_PUMPKIN_RAIN_ALPHA] ?: 0.45f).coerceIn(0.05f, 1.0f),
            customChatFoldersJson = pref[KEY_CUSTOM_CHAT_FOLDERS_JSON] ?: "[]",
            easterEggCode = pref[KEY_EASTER_EGG_CODE] ?: "",
            relationshipViewMode = pref[KEY_RELATIONSHIP_VIEW_MODE] ?: "board",
            customRelationshipTypesJson = pref[KEY_CUSTOM_REL_TYPES_JSON] ?: "[]",
            isGeminiTutorialShown = pref[KEY_GEMINI_TUTORIAL_SHOWN] ?: false,
            verityUnlocked = (pref[KEY_VERITY_UNLOCKED] ?: false) || (pref[KEY_EASTER_EGG_CODE]?.trim()?.removePrefix("#")?.equals("VERITY", ignoreCase = true) == true),
            showVerityInHotbar = pref[KEY_SHOW_VERITY_IN_HOTBAR] ?: true,
            verityFormScore = (pref[KEY_VERITY_FORM_SCORE] ?: 0).coerceIn(-100, 100),
            veritySatiety = (pref[KEY_VERITY_SATIETY] ?: 75).coerceIn(0, 100),
            verityEnergy = (pref[KEY_VERITY_ENERGY] ?: 85).coerceIn(0, 100),
            verityMood = (pref[KEY_VERITY_MOOD] ?: 90).coerceIn(0, 100),
            verityMuscleMass = (pref[KEY_VERITY_MUSCLE_MASS] ?: 20).coerceIn(0, 100),
            verityFatMass = (pref[KEY_VERITY_FAT_MASS] ?: 20).coerceIn(0, 100),
            verityTotalActions = (pref[KEY_VERITY_TOTAL_ACTIONS] ?: 0).coerceAtLeast(0),
            settingsCategoryIsolationMode = pref[KEY_SETTINGS_CATEGORY_ISOLATION] ?: true,
            skibidiUnlocked = (pref[KEY_SKIBIDI_UNLOCKED] ?: false) || (pref[KEY_EASTER_EGG_CODE]?.trim()?.removePrefix("#")?.equals("SKIBIDILEAVE", ignoreCase = true) == true),
            accentTintIntensity = (pref[KEY_ACCENT_TINT_INTENSITY] ?: 0.0f).coerceIn(0.0f, 0.40f),
            boykisserPetEnabled = pref[KEY_BOYKISSER_PET_ENABLED] ?: false,
            boykisserPetVariant = pref[KEY_BOYKISSER_PET_VARIANT] ?: "classic",
            boykisserPetSpeed = (pref[KEY_BOYKISSER_PET_SPEED] ?: 1.0f).coerceIn(0.5f, 2.5f),
            boykisserMainBehavior = pref[KEY_BOYKISSER_MAIN_BEHAVIOR] ?: "walk",
            boykisserChatBehavior = pref[KEY_BOYKISSER_CHAT_BEHAVIOR] ?: "walk",
            selectedPetsJson = pref[KEY_SELECTED_PETS_JSON] ?: "[\"boykisser\"]",
            lastSeenWhatsNewVersion = pref[KEY_LAST_SEEN_WHATS_NEW_VERSION] ?: "",
            controlStyle = pref[KEY_CONTROL_STYLE] ?: "classic",
            buttonShapePreset = pref[KEY_BUTTON_SHAPE_PRESET] ?: "cookie",
            buttonShapeWaves = pref[KEY_BUTTON_SHAPE_WAVES] ?: 12,
            buttonShapeDepthPercent = (pref[KEY_BUTTON_SHAPE_DEPTH] ?: 0.06f).coerceIn(0f, 0.25f),
            pluginMotionBlurEnabled = pref[KEY_PLUGIN_MOTION_BLUR_ENABLED] ?: false,
            pluginMotionBlurIntensity = (pref[KEY_PLUGIN_MOTION_BLUR_INTENSITY] ?: 12f).coerceIn(1f, 30f),
            pluginBubblesEnabled = pref[KEY_PLUGIN_BUBBLES_ENABLED] ?: false,
            pluginBubblesCount = (pref[KEY_PLUGIN_BUBBLES_COUNT] ?: 15).coerceIn(5, 50),
            ragEnabled = pref[KEY_RAG_ENABLED] ?: true,
            ragEmbeddingModel = pref[KEY_RAG_EMBEDDING_MODEL] ?: "",
            ragTopK = pref[KEY_RAG_TOP_K] ?: 3,
            customContextLimit = pref[KEY_CUSTOM_CONTEXT_LIMIT] ?: 0,
            iconPack = pref[KEY_ICON_PACK] ?: "vector",
            appIconStyle = pref[KEY_APP_ICON_STYLE] ?: "classic"
        )
    }

    val userSettings: Flow<UserSettings> = userSettingsFlow

    suspend fun updateSettings(settings: UserSettings) {
        context.dataStore.edit { pref ->
            pref[KEY_THEME] = settings.themeMode
            pref[KEY_ACCENT_COLOR] = settings.accentColorLong
            pref[KEY_WALLPAPER_PRESET] = settings.chatWallpaperPreset
            pref[KEY_CUSTOM_WALLPAPER_URI] = settings.customWallpaperUri
            pref[KEY_CUSTOM_WALLPAPERS_JSON] = settings.customWallpapersJson
            pref[KEY_PARALLAX_ENABLED] = settings.parallaxEnabled
            pref[KEY_WALLPAPER_ALPHA] = settings.chatWallpaperAlpha
            pref[KEY_FONT_SIZE] = settings.fontSizeSp
            pref[KEY_BUBBLE_STYLE] = settings.bubbleStyle
        pref[KEY_CHAT_INTERFACE_THEME] = settings.chatInterfaceTheme
        pref[KEY_SHOW_AVATAR] = settings.showAvatarInChat
            pref[KEY_CHARACTER_LIMIT] = settings.characterLimitMode
            pref[KEY_CONTEXT_WINDOW] = settings.contextWindowSize
            pref[KEY_SHOW_REASONING] = settings.showInternalReasoningDebug
            pref[KEY_DEFAULT_NSFW] = settings.globalDefaultNsfw
            pref[KEY_TEXTING_DELAY_PRESET] = settings.textingModeDelayPreset
            pref[KEY_TEXTING_CUSTOM_SECONDS] = settings.textingModeCustomSeconds
            pref[KEY_SHOW_TYPING] = settings.showTypingIndicator
            pref[KEY_SHOW_TEXTING_SYSTEM_MSGS] = settings.showTextingModeSystemMessages
            pref[KEY_AGE_CONFIRMED] = settings.isAgeConfirmed
            pref[KEY_ETERNAL_ASSISTANT] = settings.eternalAssistantMode
            pref[KEY_NATURAL_HAPTICS] = false
            pref[KEY_BG_NOTIFICATIONS] = settings.backgroundNotificationsEnabled
            pref[KEY_CIVITAI_BLUE_BUZZ] = settings.civitaiBlueBuzz
            pref[KEY_CIVITAI_ORANGE_BUZZ] = settings.civitaiOrangeBuzz
            pref[KEY_CIVITAI_GREEN_BUZZ] = settings.civitaiGreenBuzz
            pref[KEY_CUSTOM_SYSTEM_PROMPT] = settings.customSystemPrompt
            pref[KEY_SYSTEM_PROMPT_VERSION] = settings.systemPromptVersion
            pref[KEY_DOWNLOADED_SYSTEM_PROMPT] = settings.downloadedSystemPrompt
            pref[KEY_SYSTEM_PROMPT_USER_MODIFIED] = settings.isSystemPromptUserModified
            pref[KEY_SYSTEM_PROMPT_FIRST_LAUNCH] = settings.isSystemPromptFirstLaunchDone
            pref[KEY_OPENROUTER_FALLBACKS] = settings.openRouterFallbackModels
            pref[KEY_CHAT_SCROLL_ANIMATION] = settings.chatScrollAnimation
            pref[KEY_STREAMING_ENABLED] = false
            pref[KEY_ANIMATION_PERFORMANCE_MODE] = settings.animationPerformanceMode
            pref[KEY_NOVEL_DIVIDER_ENABLED] = settings.novelDividerEnabled
            pref[KEY_NOVEL_DIVIDER_WIDTH] = settings.novelDividerWidthPercent
            pref[KEY_NOVEL_DIVIDER_THICKNESS] = settings.novelDividerThicknessDp
            pref[KEY_NOVEL_DIVIDER_ALPHA] = settings.novelDividerAlpha
            pref[KEY_NOVEL_DIVIDER_COLOR] = settings.novelDividerColorHex
            pref[KEY_NOVEL_TEXT_ALIGNMENT] = settings.novelTextAlignment
            pref[KEY_ATMOSPHERE_SELECTION_ENABLED] = false
            pref[KEY_DEFAULT_ATMOSPHERE] = settings.defaultAtmosphere
            pref[KEY_DEFAULT_ROLEPLAY_MODE] = settings.defaultRoleplayMode
            pref[KEY_DEFAULT_RESPONSE_LENGTH] = settings.defaultResponseLength
            pref[KEY_DEFAULT_MAX_TOKENS] = settings.defaultMaxTokens
            pref[KEY_TAB_SWITCH_ANIMATION] = settings.tabSwitchAnimation
            pref[KEY_TAB_SWITCH_DURATION_MS] = settings.tabSwitchDurationMs.coerceIn(60, 1200)
            pref[KEY_HOTBAR_ANIMATION] = settings.hotbarAnimation
            pref[KEY_IS_HOTBAR_VISIBLE] = settings.isHotbarVisible
            pref[KEY_VOICE_MESSAGES_ENABLED] = settings.voiceMessagesEnabled
            pref[KEY_BOT_TEXT_APPEARANCE_MODE] = settings.botTextAppearanceMode
            pref[KEY_BOT_TYPING_SPEED_MS] = settings.botTypingSpeedMs
            pref[KEY_APP_LANGUAGE] = settings.appLanguage
            pref[KEY_GEMINI_DEBUG_ENABLED] = settings.geminiDebugEnabled
            pref[KEY_UI_VARIANT] = settings.uiVariant
            pref[KEY_FONT_FAMILY_CHOICE] = settings.fontFamilyChoice
            pref[KEY_CUSTOM_FONT_PATH] = settings.customFontPath
            pref[KEY_CUSTOM_FONT_NAME] = settings.customFontName
            pref[KEY_GLASSMORPHISM_ENABLED] = settings.glassmorphismEnabled
            pref[KEY_WALLPAPER_TONE] = settings.wallpaperTone
            pref[KEY_AUTO_MEMORY_INTERVAL] = settings.autoMemoryInterval
            pref[KEY_AUTO_CHRONICLE_INTERVAL] = settings.autoChronicleInterval
            pref[KEY_APP_ICON_VARIANT] = settings.appIconVariant
            pref[KEY_LIVE_VIDEO_WALLPAPER_URI] = settings.liveVideoWallpaperUri
            pref[KEY_LIVE_VIDEO_WALLPAPER_ENABLED] = settings.liveVideoWallpaperEnabled
            pref[KEY_GLASS_BLUR_RADIUS] = settings.glassBlurRadius
            pref[KEY_GLASS_ALPHA] = settings.glassAlpha
            pref[KEY_GLASS_BORDER_GLOW] = settings.glassBorderGlow
            pref[KEY_GLASS_SPECULAR_INTENSITY] = settings.glassSpecularIntensity
            pref[KEY_APP_THEME_BG_PRESET] = settings.appThemeBackgroundPreset
            pref[KEY_APP_CUSTOM_BG_URI] = settings.appCustomBackgroundUri
            pref[KEY_APP_CUSTOM_BG_ALPHA] = settings.appCustomBackgroundAlpha
            pref[KEY_VAULT_HUB_START_TAB] = settings.vaultHubStartTab
            pref[KEY_GEMINI_SAFETY_THRESHOLD] = settings.geminiSafetyThreshold
            pref[KEY_FRAME_PARALLAX_ENABLED] = settings.frameParallaxEnabled
            pref[KEY_FRAME_PARALLAX_SENSITIVITY] = settings.frameParallaxSensitivity
            pref[KEY_FRAME_PARALLAX_MAX_OFFSET] = settings.frameParallaxMaxOffset
            pref[KEY_USER_ACTIVE_FRAME_URI] = settings.userActiveFrameUri
            pref[KEY_USER_FRAMES_JSON] = settings.userFramesJson
            pref[KEY_PUMPKIN_RAIN_DROP_LIMIT] = settings.pumpkinRainDropLimit
            pref[KEY_PUMPKIN_RAIN_ALPHA] = settings.pumpkinRainAlpha.coerceIn(0.05f, 1.0f)
            pref[KEY_CUSTOM_CHAT_FOLDERS_JSON] = settings.customChatFoldersJson
            pref[KEY_EASTER_EGG_CODE] = settings.easterEggCode
            pref[KEY_RELATIONSHIP_VIEW_MODE] = settings.relationshipViewMode
            pref[KEY_CUSTOM_REL_TYPES_JSON] = settings.customRelationshipTypesJson
            pref[KEY_GEMINI_TUTORIAL_SHOWN] = settings.isGeminiTutorialShown
            pref[KEY_VERITY_UNLOCKED] = settings.verityUnlocked || settings.easterEggCode.trim().removePrefix("#").equals("VERITY", ignoreCase = true)
            pref[KEY_SHOW_VERITY_IN_HOTBAR] = settings.showVerityInHotbar
            pref[KEY_VERITY_FORM_SCORE] = settings.verityFormScore.coerceIn(-100, 100)
            pref[KEY_VERITY_SATIETY] = settings.veritySatiety.coerceIn(0, 100)
            pref[KEY_VERITY_ENERGY] = settings.verityEnergy.coerceIn(0, 100)
            pref[KEY_VERITY_MOOD] = settings.verityMood.coerceIn(0, 100)
            pref[KEY_VERITY_MUSCLE_MASS] = settings.verityMuscleMass.coerceIn(0, 100)
            pref[KEY_VERITY_FAT_MASS] = settings.verityFatMass.coerceIn(0, 100)
            pref[KEY_VERITY_TOTAL_ACTIONS] = settings.verityTotalActions.coerceAtLeast(0)
            pref[KEY_SETTINGS_CATEGORY_ISOLATION] = settings.settingsCategoryIsolationMode
            pref[KEY_SKIBIDI_UNLOCKED] = settings.skibidiUnlocked || settings.easterEggCode.trim().removePrefix("#").equals("SKIBIDILEAVE", ignoreCase = true)
            pref[KEY_ACCENT_TINT_INTENSITY] = settings.accentTintIntensity
            pref[KEY_BOYKISSER_PET_ENABLED] = settings.boykisserPetEnabled
            pref[KEY_BOYKISSER_PET_VARIANT] = settings.boykisserPetVariant
            pref[KEY_BOYKISSER_PET_SPEED] = settings.boykisserPetSpeed
            pref[KEY_BOYKISSER_MAIN_BEHAVIOR] = settings.boykisserMainBehavior
            pref[KEY_BOYKISSER_CHAT_BEHAVIOR] = settings.boykisserChatBehavior
            pref[KEY_SELECTED_PETS_JSON] = settings.selectedPetsJson
            pref[KEY_LAST_SEEN_WHATS_NEW_VERSION] = settings.lastSeenWhatsNewVersion
            pref[KEY_CONTROL_STYLE] = settings.controlStyle
            pref[KEY_BUTTON_SHAPE_PRESET] = settings.buttonShapePreset
            pref[KEY_BUTTON_SHAPE_WAVES] = settings.buttonShapeWaves
            pref[KEY_BUTTON_SHAPE_DEPTH] = settings.buttonShapeDepthPercent
            pref[KEY_PLUGIN_MOTION_BLUR_ENABLED] = settings.pluginMotionBlurEnabled
            pref[KEY_PLUGIN_MOTION_BLUR_INTENSITY] = settings.pluginMotionBlurIntensity
            pref[KEY_PLUGIN_BUBBLES_ENABLED] = settings.pluginBubblesEnabled
            pref[KEY_PLUGIN_BUBBLES_COUNT] = settings.pluginBubblesCount
            pref[KEY_RAG_ENABLED] = settings.ragEnabled
            pref[KEY_RAG_EMBEDDING_MODEL] = settings.ragEmbeddingModel
            pref[KEY_RAG_TOP_K] = settings.ragTopK
            pref[KEY_CUSTOM_CONTEXT_LIMIT] = settings.customContextLimit
            pref[KEY_ICON_PACK] = settings.iconPack
            pref[KEY_APP_ICON_STYLE] = settings.appIconStyle
            val defaultProviderId = settings.defaultTextProviderId
            if (defaultProviderId != null) {
                pref[KEY_DEFAULT_TEXT_PROVIDER_ID] = defaultProviderId
            } else {
                pref.remove(KEY_DEFAULT_TEXT_PROVIDER_ID)
            }
        }
    }

    suspend fun markGeminiTutorialShown() {
        context.dataStore.edit { it[KEY_GEMINI_TUTORIAL_SHOWN] = true }
    }

    suspend fun updateUserActiveFrame(uri: String) {
        context.dataStore.edit { it[KEY_USER_ACTIVE_FRAME_URI] = uri }
    }

    suspend fun updateUserFramesJson(json: String) {
        context.dataStore.edit { it[KEY_USER_FRAMES_JSON] = json }
    }

    suspend fun updateTheme(theme: String) {
        context.dataStore.edit { it[KEY_THEME] = theme }
    }

    suspend fun updateAccentColor(color: Long) {
        context.dataStore.edit { it[KEY_ACCENT_COLOR] = color }
    }
}
