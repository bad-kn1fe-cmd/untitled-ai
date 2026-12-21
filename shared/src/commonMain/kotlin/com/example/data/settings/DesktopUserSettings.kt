package com.example.data.settings

data class DesktopUserSettings(
    val language: String = "ru", // "ru", "en", "femboy"
    val themeMode: String = "dark", // "dark", "oled", "light"
    val accentPreset: String = "lavender", // silver, ice, mint, coral, cream, lavender, periwinkle, aqua, sage, peach
    val fontFamily: String = "default", // default, montserrat, playfair, roboto_mono
    val chatFontSize: Float = 15f,
    val chatLineHeight: Float = 22f,
    val bubbleCornerRadius: Float = 16f,
    val showAvatarsInChat: Boolean = true,
    val showTimestamps: Boolean = true,
    val showReasoningBlocks: Boolean = true,
    val enableStreaming: Boolean = true,
    val enableResponseCutoffSanitizer: Boolean = true,
    val enableAutoSummary: Boolean = true,
    val sendOnEnter: Boolean = true,
    val globalSystemPrompt: String = "",
    val openRouterFallbackModels: String = "",
    val geminiSafetyThreshold: String = "BLOCK_NONE",
    val defaultAtmosphere: String = "cozy",
    val defaultRoleplayMode: String = "medium",
    val defaultResponseLength: String = "medium",
    val ageVerified: Boolean = true,
    val activePersonaId: Long? = null,
    val windowWidth: Int = 1360,
    val windowHeight: Int = 860,
    val sidebarExpanded: Boolean = true,
    val inspectorOpen: Boolean = true,
    val boxStoreRepoUrl: String = "https://raw.githubusercontent.com/bad-kn1fe-cmd/box-of-untitledAI/main/box.json",
    val customBoxSourcesJson: String = "[]"
)
