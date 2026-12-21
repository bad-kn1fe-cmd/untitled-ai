package com.example.desktop.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File

data class DesktopSettings(
    val themeMode: String = "dark",
    val accentColorLong: Long = 0xFFD0BCFFL,
    val appLanguage: String = "ru",
    val fontSizeSp: Int = 15,
    val bubbleStyle: String = "novel",
    val streamingEnabled: Boolean = true,
    val contextWindowSize: Int = 24,
    val defaultMaxTokens: Int = 1000,
    val defaultRoleplayMode: String = "medium",
    val defaultResponseLength: String = "medium",
    val defaultAtmosphere: String = "cozy",
    val globalDefaultNsfw: Boolean = false,
    val showInternalReasoningDebug: Boolean = false,
    val autoMemoryInterval: Int = 5,
    val autoChronicleInterval: Int = 10,
    val openRouterFallbackModels: String = "google/gemma-4-31b-it:free,google/gemma-4-26b-a4b-it:free,z-ai/glm-5.2:free,openai/gpt-oss-20b:free",
    val geminiSafetyThreshold: String = "BLOCK_NONE",
    val customSystemPrompt: String = "",
    val windowWidthDp: Int = 1280,
    val windowHeightDp: Int = 820,
    val showInspectorPanel: Boolean = true
)

class DesktopPreferences(private val file: File = DesktopPaths.settingsFile) {
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<DesktopSettings> = _settings.asStateFlow()

    val current: DesktopSettings get() = _settings.value

    fun update(transform: (DesktopSettings) -> DesktopSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        save(next)
    }

    private fun load(): DesktopSettings {
        return try {
            if (!file.exists()) return DesktopSettings()
            val json = JSONObject(file.readText(Charsets.UTF_8))
            DesktopSettings(
                themeMode = json.optString("themeMode", "dark"),
                accentColorLong = json.optLong("accentColorLong", 0xFFD0BCFFL),
                appLanguage = json.optString("appLanguage", "ru"),
                fontSizeSp = json.optInt("fontSizeSp", 15).coerceIn(11, 26),
                bubbleStyle = json.optString("bubbleStyle", "novel"),
                streamingEnabled = json.optBoolean("streamingEnabled", true),
                contextWindowSize = json.optInt("contextWindowSize", 24).coerceIn(4, 120),
                defaultMaxTokens = json.optInt("defaultMaxTokens", 1000).coerceIn(128, 16384),
                defaultRoleplayMode = json.optString("defaultRoleplayMode", "medium"),
                defaultResponseLength = json.optString("defaultResponseLength", "medium"),
                defaultAtmosphere = json.optString("defaultAtmosphere", "cozy"),
                globalDefaultNsfw = json.optBoolean("globalDefaultNsfw", false),
                showInternalReasoningDebug = json.optBoolean("showInternalReasoningDebug", false),
                autoMemoryInterval = json.optInt("autoMemoryInterval", 5).coerceIn(2, 50),
                autoChronicleInterval = json.optInt("autoChronicleInterval", 10).coerceIn(4, 100),
                openRouterFallbackModels = json.optString(
                    "openRouterFallbackModels",
                    "google/gemma-4-31b-it:free,google/gemma-4-26b-a4b-it:free,z-ai/glm-5.2:free,openai/gpt-oss-20b:free"
                ),
                geminiSafetyThreshold = json.optString("geminiSafetyThreshold", "BLOCK_NONE"),
                customSystemPrompt = json.optString("customSystemPrompt", ""),
                windowWidthDp = json.optInt("windowWidthDp", 1280).coerceIn(800, 3840),
                windowHeightDp = json.optInt("windowHeightDp", 820).coerceIn(560, 2160),
                showInspectorPanel = json.optBoolean("showInspectorPanel", true)
            )
        } catch (_: Exception) {
            DesktopSettings()
        }
    }

    private fun save(s: DesktopSettings) {
        try {
            file.parentFile?.mkdirs()
            val json = JSONObject().apply {
                put("themeMode", s.themeMode)
                put("accentColorLong", s.accentColorLong)
                put("appLanguage", s.appLanguage)
                put("fontSizeSp", s.fontSizeSp)
                put("bubbleStyle", s.bubbleStyle)
                put("streamingEnabled", s.streamingEnabled)
                put("contextWindowSize", s.contextWindowSize)
                put("defaultMaxTokens", s.defaultMaxTokens)
                put("defaultRoleplayMode", s.defaultRoleplayMode)
                put("defaultResponseLength", s.defaultResponseLength)
                put("defaultAtmosphere", s.defaultAtmosphere)
                put("globalDefaultNsfw", s.globalDefaultNsfw)
                put("showInternalReasoningDebug", s.showInternalReasoningDebug)
                put("autoMemoryInterval", s.autoMemoryInterval)
                put("autoChronicleInterval", s.autoChronicleInterval)
                put("openRouterFallbackModels", s.openRouterFallbackModels)
                put("geminiSafetyThreshold", s.geminiSafetyThreshold)
                put("customSystemPrompt", s.customSystemPrompt)
                put("windowWidthDp", s.windowWidthDp)
                put("windowHeightDp", s.windowHeightDp)
                put("showInspectorPanel", s.showInspectorPanel)
            }
            file.writeText(json.toString(2), Charsets.UTF_8)
        } catch (e: Exception) {
            System.err.println("Failed to save desktop settings: ${e.message}")
        }
    }
}
