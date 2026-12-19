package com.example.util

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.SystemClock
import com.example.BuildConfig
import com.example.data.local.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max

data class YearWrap2026Stats(
    val firstInstallTimeMs: Long,
    val lastUpdateTimeMs: Long,
    val lastActiveTimeMs: Long,
    val firstMessageTimeMs: Long?,
    val daysSinceInstall: Int,
    val versionName: String,
    val versionCode: Long,
    val deviceModel: String,
    val androidVersion: String,
    val sdkInt: Int,
    val cpuCores: Int,
    val totalRamMb: Long,
    val appStorageMb: Float,
    val estimatedMinutesInApp: Long,
    val isUsageStatsExact: Boolean,
    val totalMessages: Int,
    val userMessages: Int,
    val botMessages: Int,
    val totalCharsWritten: Long,
    val totalChats: Int,
    val totalCharacters: Int,
    val totalStories: Int,
    val totalComics: Int,
    val generatedImagesCount: Int,
    val voiceMessagesCount: Int,
    val voiceTotalSeconds: Int,
    val reactionsCount: Int,
    val favoriteCharacterName: String?,
    val favoriteCharacterMessages: Int,
    val nightMessagesCount: Int,
    val peakHour: Int?
) {
    val estimatedHoursInApp: Double
        get() = estimatedMinutesInApp / 60.0
}

object YearWrapStatsCollector {

    fun hasUsageStatsPermission(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    suspend fun collect(context: Context, db: AppDatabase): YearWrap2026Stats = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val pkgName = context.packageName
        val pkgInfo = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkgName, 0)
            }
        } catch (_: Exception) {
            null
        }

        val now = System.currentTimeMillis()
        val firstInstall = pkgInfo?.firstInstallTime ?: now
        val lastUpdate = pkgInfo?.lastUpdateTime ?: now
        val versionName = pkgInfo?.versionName ?: BuildConfig.VERSION_NAME
        val versionCode = if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode
            else @Suppress("DEPRECATION") pkgInfo.versionCode.toLong()
        } else {
            BuildConfig.VERSION_CODE.toLong()
        }
        val daysSinceInstall = max(1, ((now - firstInstall) / (1000L * 60 * 60 * 24)).toInt() + 1)

        // Device & System info
        val manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val model = if (Build.MODEL.startsWith(manufacturer, ignoreCase = true)) {
            Build.MODEL
        } else {
            "$manufacturer ${Build.MODEL}"
        }

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)

        val storageBytes = dirSize(context.filesDir) +
            dirSize(context.cacheDir) +
            dirSize(context.getDatabasePath("app_database").parentFile)
        val appStorageMb = storageBytes / (1024f * 1024f)

        // Database stats (read-only on existing tables)
        val messageStats = try {
            db.messageDao().getAllMessageStats()
        } catch (_: Exception) {
            emptyList()
        }

        val characters = try {
            db.characterDao().getAllCharactersList()
        } catch (_: Exception) {
            emptyList()
        }

        val totalStories = try { db.storyDao().getStoryCount() } catch (_: Exception) { 0 }
        val totalComics = try { db.comicDao().getComicCount() } catch (_: Exception) { 0 }

        // Read chats via cursor/query without collecting a Flow indefinitely
        val chatToChar = HashMap<Long, Long>()
        var latestChatUpdate = 0L
        try {
            val writableDb = db.openHelper.readableDatabase
            writableDb.query("SELECT id, characterId, updatedAt FROM chats").use { c ->
                while (c.moveToNext()) {
                    val chatId = c.getLong(0)
                    val charId = c.getLong(1)
                    val updatedAt = c.getLong(2)
                    chatToChar[chatId] = charId
                    if (updatedAt > latestChatUpdate) latestChatUpdate = updatedAt
                }
            }
        } catch (_: Exception) { }

        val charNames = characters.associateBy({ it.id }, { it.name })
        val msgCountByChar = HashMap<Long, Int>()
        val hourCounts = IntArray(24)
        val cal = Calendar.getInstance()

        var userMsgs = 0
        var botMsgs = 0
        var totalCharsWritten = 0L
        var generatedImages = 0
        var voiceCount = 0
        var voiceSec = 0
        var reactions = 0
        var nightMsgs = 0
        var firstMsgTime: Long? = null
        var lastMsgTime = 0L

        // Estimate session duration from message timestamps (gaps <= 15 min count as active session)
        var sessionMinutes = 0L
        var prevTs = 0L
        val maxGapMs = 15L * 60L * 1000L

        for (m in messageStats) {
            if (firstMsgTime == null || m.timestamp < firstMsgTime) firstMsgTime = m.timestamp
            if (m.timestamp > lastMsgTime) lastMsgTime = m.timestamp

            if (m.sender == "user") {
                userMsgs++
                totalCharsWritten += m.contentLength
            } else if (m.sender == "character") {
                botMsgs++
            }
            if (m.hasImage) generatedImages++
            if (m.audioDurationSec > 0) {
                voiceCount++
                voiceSec += m.audioDurationSec
            }
            if (!m.reaction.isNullOrBlank()) reactions++

            cal.timeInMillis = m.timestamp
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            hourCounts[hour]++
            if (hour in 0..4) nightMsgs++

            val charId = chatToChar[m.chatId]
            if (charId != null) {
                msgCountByChar[charId] = (msgCountByChar[charId] ?: 0) + 1
            }

            if (prevTs == 0L) {
                sessionMinutes += 2L
            } else {
                val gap = m.timestamp - prevTs
                if (gap in 1..maxGapMs) {
                    sessionMinutes += max(1L, gap / 60_000L)
                } else if (gap > maxGapMs) {
                    sessionMinutes += 2L
                }
            }
            prevTs = m.timestamp
        }

        // Try Android UsageStatsManager (exact foreground time if user granted Usage Access)
        var usageMinutes = 0L
        var isExact = false
        try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            if (usm != null) {
                val start2026 = Calendar.getInstance().apply {
                    set(2026, Calendar.JANUARY, 1, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_YEARLY, start2026, now)
                val appStat = stats?.filter { it.packageName == pkgName }?.sumOf { it.totalTimeInForeground } ?: 0L
                if (appStat > 60_000L) {
                    usageMinutes = appStat / 60_000L
                    isExact = true
                }
            }
        } catch (_: Exception) { }

        val currentProcessMinutes = max(1L, (SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()) / 60_000L)
        val finalMinutes = if (isExact) usageMinutes else max(sessionMinutes, currentProcessMinutes)

        val favEntry = msgCountByChar.maxByOrNull { it.value }
        val favCharName = favEntry?.let { charNames[it.key] }
        val favCharMsgs = favEntry?.value ?: 0

        val peakHour = if (messageStats.isNotEmpty()) {
            hourCounts.indices.maxByOrNull { hourCounts[it] }
        } else null

        val lastActive = maxOf(lastMsgTime, latestChatUpdate, lastUpdate)

        YearWrap2026Stats(
            firstInstallTimeMs = firstInstall,
            lastUpdateTimeMs = lastUpdate,
            lastActiveTimeMs = lastActive,
            firstMessageTimeMs = firstMsgTime,
            daysSinceInstall = daysSinceInstall,
            versionName = versionName,
            versionCode = versionCode,
            deviceModel = model,
            androidVersion = Build.VERSION.RELEASE ?: "?",
            sdkInt = Build.VERSION.SDK_INT,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            totalRamMb = totalRamMb,
            appStorageMb = appStorageMb,
            estimatedMinutesInApp = finalMinutes,
            isUsageStatsExact = isExact,
            totalMessages = messageStats.size,
            userMessages = userMsgs,
            botMessages = botMsgs,
            totalCharsWritten = totalCharsWritten,
            totalChats = chatToChar.size,
            totalCharacters = characters.size,
            totalStories = totalStories,
            totalComics = totalComics,
            generatedImagesCount = generatedImages,
            voiceMessagesCount = voiceCount,
            voiceTotalSeconds = voiceSec,
            reactionsCount = reactions,
            favoriteCharacterName = favCharName,
            favoriteCharacterMessages = favCharMsgs,
            nightMessagesCount = nightMsgs,
            peakHour = peakHour
        )
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        var sum = 0L
        dir.listFiles()?.forEach { child ->
            sum += dirSize(child)
        }
        return sum
    }

    fun formatDateTime(ms: Long, lang: String): String {
        val locale = if (lang == "en") Locale.ENGLISH else Locale("ru")
        val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", locale)
        return fmt.format(Date(ms))
    }

    fun formatDate(ms: Long, lang: String): String {
        val locale = if (lang == "en") Locale.ENGLISH else Locale("ru")
        val fmt = SimpleDateFormat("dd MMMM yyyy", locale)
        return fmt.format(Date(ms))
    }
}
