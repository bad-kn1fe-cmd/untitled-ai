package com.example.data.settings

import com.example.platform.appDataDirPath
import com.example.platform.appLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File

class DesktopPreferencesRepository(
    dataDir: File = File(appDataDirPath())
) {
    private val settingsFile = File(dataDir, "settings.json")
    private val _settings = MutableStateFlow(loadFromDisk())
    val settings: StateFlow<DesktopUserSettings> = _settings.asStateFlow()

    val current: DesktopUserSettings get() = _settings.value

    @Synchronized
    fun update(transform: (DesktopUserSettings) -> DesktopUserSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        saveToDisk(next)
    }

    @Synchronized
    fun replace(newSettings: DesktopUserSettings) {
        _settings.value = newSettings
        saveToDisk(newSettings)
    }

    fun exportToJson(): JSONObject = toJson(_settings.value)

    fun importFromJson(obj: JSONObject) {
        replace(fromJson(obj))
    }

    private fun loadFromDisk(): DesktopUserSettings {
        return try {
            if (!settingsFile.exists()) return DesktopUserSettings()
            val text = settingsFile.readText(Charsets.UTF_8)
            if (text.isBlank()) return DesktopUserSettings()
            fromJson(JSONObject(text))
        } catch (e: Exception) {
            appLog("Preferences", "Failed to load settings.json: ${e.message}", true)
            DesktopUserSettings()
        }
    }

    private fun saveToDisk(s: DesktopUserSettings) {
        try {
            settingsFile.parentFile?.mkdirs()
            val tmp = File(settingsFile.parentFile, "settings.json.tmp")
            tmp.writeText(toJson(s).toString(2), Charsets.UTF_8)
            if (!tmp.renameTo(settingsFile)) {
                settingsFile.writeText(toJson(s).toString(2), Charsets.UTF_8)
                tmp.delete()
            }
        } catch (e: Exception) {
            appLog("Preferences", "Failed to save settings.json: ${e.message}", true)
        }
    }

    private fun toJson(s: DesktopUserSettings): JSONObject = JSONObject().apply {
        put("language", s.language)
        put("themeMode", s.themeMode)
        put("accentPreset", s.accentPreset)
        put("fontFamily", s.fontFamily)
        put("chatFontSize", s.chatFontSize.toDouble())
        put("chatLineHeight", s.chatLineHeight.toDouble())
        put("bubbleCornerRadius", s.bubbleCornerRadius.toDouble())
        put("showAvatarsInChat", s.showAvatarsInChat)
        put("showTimestamps", s.showTimestamps)
        put("showReasoningBlocks", s.showReasoningBlocks)
        put("enableStreaming", s.enableStreaming)
        put("enableResponseCutoffSanitizer", s.enableResponseCutoffSanitizer)
        put("enableAutoSummary", s.enableAutoSummary)
        put("sendOnEnter", s.sendOnEnter)
        put("globalSystemPrompt", s.globalSystemPrompt)
        put("openRouterFallbackModels", s.openRouterFallbackModels)
        put("geminiSafetyThreshold", s.geminiSafetyThreshold)
        put("defaultAtmosphere", s.defaultAtmosphere)
        put("defaultRoleplayMode", s.defaultRoleplayMode)
        put("defaultResponseLength", s.defaultResponseLength)
        put("ageVerified", s.ageVerified)
        put("activePersonaId", s.activePersonaId ?: JSONObject.NULL)
        put("windowWidth", s.windowWidth)
        put("windowHeight", s.windowHeight)
        put("sidebarExpanded", s.sidebarExpanded)
        put("inspectorOpen", s.inspectorOpen)
        put("boxStoreRepoUrl", s.boxStoreRepoUrl)
        put("customBoxSourcesJson", s.customBoxSourcesJson)
    }

    private fun fromJson(o: JSONObject): DesktopUserSettings {
        val def = DesktopUserSettings()
        val personaId = if (o.has("activePersonaId") && !o.isNull("activePersonaId")) {
            o.optLong("activePersonaId", -1L).takeIf { it > 0 }
        } else {
            null
        }
        return DesktopUserSettings(
            language = o.optString("language", def.language),
            themeMode = o.optString("themeMode", def.themeMode),
            accentPreset = o.optString("accentPreset", def.accentPreset),
            fontFamily = o.optString("fontFamily", def.fontFamily),
            chatFontSize = o.optDouble("chatFontSize", def.chatFontSize.toDouble()).toFloat().coerceIn(11f, 26f),
            chatLineHeight = o.optDouble("chatLineHeight", def.chatLineHeight.toDouble()).toFloat().coerceIn(15f, 38f),
            bubbleCornerRadius = o.optDouble("bubbleCornerRadius", def.bubbleCornerRadius.toDouble()).toFloat().coerceIn(0f, 32f),
            showAvatarsInChat = o.optBoolean("showAvatarsInChat", def.showAvatarsInChat),
            showTimestamps = o.optBoolean("showTimestamps", def.showTimestamps),
            showReasoningBlocks = o.optBoolean("showReasoningBlocks", def.showReasoningBlocks),
            enableStreaming = o.optBoolean("enableStreaming", def.enableStreaming),
            enableResponseCutoffSanitizer = o.optBoolean("enableResponseCutoffSanitizer", def.enableResponseCutoffSanitizer),
            enableAutoSummary = o.optBoolean("enableAutoSummary", def.enableAutoSummary),
            sendOnEnter = o.optBoolean("sendOnEnter", def.sendOnEnter),
            globalSystemPrompt = o.optString("globalSystemPrompt", def.globalSystemPrompt),
            openRouterFallbackModels = o.optString("openRouterFallbackModels", def.openRouterFallbackModels),
            geminiSafetyThreshold = o.optString("geminiSafetyThreshold", def.geminiSafetyThreshold),
            defaultAtmosphere = o.optString("defaultAtmosphere", def.defaultAtmosphere),
            defaultRoleplayMode = o.optString("defaultRoleplayMode", def.defaultRoleplayMode),
            defaultResponseLength = o.optString("defaultResponseLength", def.defaultResponseLength),
            ageVerified = o.optBoolean("ageVerified", def.ageVerified),
            activePersonaId = personaId,
            windowWidth = o.optInt("windowWidth", def.windowWidth).coerceIn(800, 3840),
            windowHeight = o.optInt("windowHeight", def.windowHeight).coerceIn(600, 2160),
            sidebarExpanded = o.optBoolean("sidebarExpanded", def.sidebarExpanded),
            inspectorOpen = o.optBoolean("inspectorOpen", def.inspectorOpen),
            boxStoreRepoUrl = o.optString("boxStoreRepoUrl", def.boxStoreRepoUrl),
            customBoxSourcesJson = o.optString("customBoxSourcesJson", def.customBoxSourcesJson)
        )
    }
}
