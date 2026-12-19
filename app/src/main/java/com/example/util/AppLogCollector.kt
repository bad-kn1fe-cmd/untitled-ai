package com.example.util

import android.app.ActivityManager
import android.content.Context
import android.util.Log
import coil.imageLoader
import com.example.BuildConfig
import com.example.data.datastore.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppDiagnosticsSnapshot(
    val versionName: String,
    val versionCode: Int,
    val buildType: String,
    val heapUsedMb: Long,
    val heapMaxMb: Long,
    val systemAvailRamMb: Long,
    val systemTotalRamMb: Long,
    val roomDbBytes: Long,
    val cacheBytes: Long,
    val imageCacheBytes: Long
)

object AppLogCollector {
    private const val MAX_LINES = 500
    private const val LOG_DIR = "logs"
    private const val LOG_FILE = "app_diagnostics.log"
    private const val CRASH_FILE = "crash_last.log"

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val timeFormat = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)

    private var appContext: Context? = null
    private var isInitialized = false
    private val lock = Any()
    private val buffer = ArrayDeque<String>(MAX_LINES)

    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    private val _lastCrash = MutableStateFlow<String?>(null)
    val lastCrash: StateFlow<String?> = _lastCrash.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (isInitialized) return
        val ctx = context.applicationContext
        appContext = ctx
        isInitialized = true

        // Load existing logs and crash file
        val logsDir = File(ctx.filesDir, LOG_DIR).apply { mkdirs() }
        val logFile = File(logsDir, LOG_FILE)
        val crashFile = File(logsDir, CRASH_FILE)

        if (logFile.exists()) {
            try {
                val lines = logFile.readLines().takeLast(MAX_LINES)
                synchronized(lock) {
                    buffer.clear()
                    buffer.addAll(lines)
                    _logs.value = buffer.toList()
                }
            } catch (_: Exception) {}
        }

        if (crashFile.exists()) {
            try {
                _lastCrash.value = crashFile.readText().takeIf { it.isNotBlank() }
            } catch (_: Exception) {}
        }

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
                val crashReport = buildString {
                    appendLine("=== CRASH REPORT ($timestamp) ===")
                    appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) [${BuildConfig.BUILD_TYPE}]")
                    appendLine("Thread: ${thread.name} (id=${thread.id})")
                    appendLine(sw.toString())
                }
                File(logsDir, CRASH_FILE).writeText(crashReport)
                appendLineSync("CRASH", "Uncaught", "${throwable::class.java.simpleName}: ${throwable.message}")
                flushToDiskSync()
            } catch (_: Exception) {
            } finally {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }

        log("INFO", "AppLog", "Diagnostics initialized (v${BuildConfig.VERSION_NAME}, code=${BuildConfig.VERSION_CODE})")
    }

    fun log(level: String, tag: String, message: String) {
        appendLineSync(level, tag, message)
        scheduleFlush()
    }

    fun logError(tag: String, message: String, throwable: Throwable? = null) {
        val full = if (throwable != null) {
            "$message | ${throwable::class.java.simpleName}: ${throwable.message}"
        } else {
            message
        }
        Log.e(tag, full, throwable)
        appendLineSync("ERROR", tag, full)
        scheduleFlush()
    }

    private fun appendLineSync(level: String, tag: String, message: String) {
        val ts = timeFormat.format(Date())
        val cleanMsg = message.replace("\r", " ").replace("\n", " | ")
        val formatted = "[$ts] [$level/$tag] $cleanMsg"
        synchronized(lock) {
            if (buffer.size >= MAX_LINES) {
                buffer.removeFirst()
            }
            buffer.addLast(formatted)
            _logs.value = buffer.toList()
        }
    }

    private fun scheduleFlush() {
        scope.launch {
            flushToDiskSync()
        }
    }

    private fun flushToDiskSync() {
        val ctx = appContext ?: return
        try {
            val logsDir = File(ctx.filesDir, LOG_DIR).apply { mkdirs() }
            val logFile = File(logsDir, LOG_FILE)
            val snapshot = synchronized(lock) { buffer.toList() }
            logFile.writeText(snapshot.joinToString("\n"))
        } catch (_: Exception) {}
    }

    fun clearLogs() {
        synchronized(lock) {
            buffer.clear()
            _logs.value = emptyList()
        }
        val ctx = appContext ?: return
        scope.launch {
            try {
                File(File(ctx.filesDir, LOG_DIR), LOG_FILE).delete()
            } catch (_: Exception) {}
        }
    }

    fun clearLastCrash() {
        _lastCrash.value = null
        val ctx = appContext ?: return
        scope.launch {
            try {
                File(File(ctx.filesDir, LOG_DIR), CRASH_FILE).delete()
            } catch (_: Exception) {}
        }
    }

    fun getFormattedLogsText(): String {
        val crash = _lastCrash.value
        val lines = synchronized(lock) { buffer.toList() }
        return buildString {
            if (!crash.isNullOrBlank()) {
                appendLine(crash)
                appendLine()
            }
            appendLine("=== LAST ${lines.size} LOG LINES ===")
            lines.forEach { appendLine(it) }
        }
    }

    fun getDiagnosticsSnapshot(context: Context): AppDiagnosticsSnapshot {
        val runtime = Runtime.getRuntime()
        val heapUsedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L)
        val heapMaxMb = runtime.maxMemory() / (1024L * 1024L)

        var availRamMb = 0L
        var totalRamMb = 0L
        try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am != null) {
                val mi = ActivityManager.MemoryInfo()
                am.getMemoryInfo(mi)
                availRamMb = mi.availMem / (1024L * 1024L)
                totalRamMb = mi.totalMem / (1024L * 1024L)
            }
        } catch (_: Exception) {}

        val dbFile = context.getDatabasePath("ai_roleplay.db")
        val dbWal = File(dbFile.path + "-wal")
        val dbShm = File(dbFile.path + "-shm")
        val roomBytes = (if (dbFile.exists()) dbFile.length() else 0L) +
            (if (dbWal.exists()) dbWal.length() else 0L) +
            (if (dbShm.exists()) dbShm.length() else 0L)

        val cacheBytes = dirSize(context.cacheDir)
        val coilCacheDir = File(context.cacheDir, "image_cache")
        val imageCacheBytes = if (coilCacheDir.exists()) dirSize(coilCacheDir) else 0L

        return AppDiagnosticsSnapshot(
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            buildType = BuildConfig.BUILD_TYPE,
            heapUsedMb = heapUsedMb,
            heapMaxMb = heapMaxMb,
            systemAvailRamMb = availRamMb,
            systemTotalRamMb = totalRamMb,
            roomDbBytes = roomBytes,
            cacheBytes = cacheBytes,
            imageCacheBytes = imageCacheBytes
        )
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun clearImageCaches(context: Context): Long {
        var freed = 0L
        try {
            val loader = context.imageLoader
            loader.memoryCache?.clear()
            loader.diskCache?.clear()
        } catch (_: Exception) {}

        val coilDir = File(context.cacheDir, "image_cache")
        if (coilDir.exists()) {
            freed += dirSize(coilDir)
            coilDir.deleteRecursively()
        }

        // Also remove temporary image files in cacheDir
        context.cacheDir.listFiles()?.forEach { file ->
            if (file.isFile && (file.name.endsWith(".png", true) || file.name.endsWith(".jpg", true) || file.name.endsWith(".jpeg", true) || file.name.endsWith(".webp", true))) {
                freed += file.length()
                file.delete()
            }
        }
        log("INFO", "Cache", "Cleared image/avatar caches (~${formatBytes(freed)})")
        return freed
    }

    fun exportUserSettingsJson(settings: UserSettings, maskSecrets: Boolean = true): String {
        val json = JSONObject()
        json.put("themeMode", settings.themeMode)
        json.put("accentColorLong", settings.accentColorLong)
        json.put("chatWallpaperPreset", settings.chatWallpaperPreset)
        json.put("parallaxEnabled", settings.parallaxEnabled)
        json.put("chatWallpaperAlpha", settings.chatWallpaperAlpha.toDouble())
        json.put("fontSizeSp", settings.fontSizeSp)
        json.put("bubbleStyle", settings.bubbleStyle)
        json.put("chatInterfaceTheme", settings.chatInterfaceTheme)
        json.put("showAvatarInChat", settings.showAvatarInChat)
        json.put("characterLimitMode", settings.characterLimitMode)
        json.put("contextWindowSize", settings.contextWindowSize)
        json.put("showInternalReasoningDebug", settings.showInternalReasoningDebug)
        json.put("globalDefaultNsfw", settings.globalDefaultNsfw)
        json.put("streamingEnabled", settings.streamingEnabled)
        json.put("defaultTextProviderId", settings.defaultTextProviderId ?: JSONObject.NULL)
        json.put("defaultAtmosphere", settings.defaultAtmosphere)
        json.put("defaultRoleplayMode", settings.defaultRoleplayMode)
        json.put("defaultResponseLength", settings.defaultResponseLength)
        json.put("defaultMaxTokens", settings.defaultMaxTokens)
        json.put("appLanguage", settings.appLanguage)
        json.put("geminiDebugEnabled", settings.geminiDebugEnabled)
        json.put("globalRagDebugEnabled", settings.globalRagDebugEnabled)
        json.put("geminiSafetyThreshold", settings.geminiSafetyThreshold)
        json.put("ragEnabled", settings.ragEnabled)
        json.put("ragEmbeddingModel", settings.ragEmbeddingModel)
        json.put("ragTopK", settings.ragTopK)
        json.put("customContextLimit", settings.customContextLimit)
        json.put("autoMemoryInterval", settings.autoMemoryInterval)
        json.put("autoChronicleInterval", settings.autoChronicleInterval)
        json.put("openRouterFallbackModels", settings.openRouterFallbackModels)
        json.put("boykisserPetEnabled", settings.boykisserPetEnabled)
        json.put("selectedPetsJson", settings.selectedPetsJson)
        json.put("developerSettingsUnlocked", settings.developerSettingsUnlocked)
        json.put("githubUsername", settings.githubUsername)
        json.put("githubRepoWriteAccess", settings.githubRepoWriteAccess)
        json.put("githubTargetOwner", settings.githubTargetOwner)
        json.put("githubTargetRepo", settings.githubTargetRepo)
        json.put("githubTargetBranch", settings.githubTargetBranch)
        json.put(
            "githubAccessToken",
            if (maskSecrets && settings.githubAccessToken.isNotBlank()) "***MASKED***" else settings.githubAccessToken
        )
        return json.toString(2)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB", mb)
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        var total = 0L
        dir.listFiles()?.forEach { child ->
            total += if (child.isDirectory) dirSize(child) else child.length()
        }
        return total
    }
}
