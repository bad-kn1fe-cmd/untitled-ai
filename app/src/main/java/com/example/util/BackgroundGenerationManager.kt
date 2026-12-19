package com.example.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.BubbleActivity
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Manages background AI response generation:
 * 1. CPU WakeLock so generation and network calls do not get suspended when screen is locked or app is minimized.
 * 2. Background ongoing status notification during generation.
 * 3. High-priority MessagingStyle + BubbleMetadata notification when character finishes generating,
 *    allowing Android 11+ / MIUI / HyperOS devices to open the chat in a floating Bubble window.
 */
object BackgroundGenerationManager {

    private const val CHANNEL_CHAT_RESPONSES = "ai_chat_responses_channel"
    private const val CHANNEL_GENERATION_PROGRESS = "ai_generation_progress_channel"

    private const val PROGRESS_NOTIFICATION_BASE_ID = 20000
    private const val RESPONSE_NOTIFICATION_BASE_ID = 10000

    private var appContext: Context? = null
    private var powerManager: PowerManager? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private val isAppInForeground = AtomicBoolean(true)
    private val foregroundActivities = ConcurrentHashMap<Int, Long>()
    private val activeGenerations = ConcurrentHashMap<Long, String>() // chatId -> characterName
    private val characterAvatarCache = ConcurrentHashMap<Long, String>() // chatId -> avatarUri

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun init(context: Context) {
        val app = context.applicationContext
        appContext = app
        powerManager = app.getSystemService(Context.POWER_SERVICE) as? PowerManager

        createNotificationChannels(app)
    }

    fun onActivityResumed(activityKey: Int, activeChatId: Long?) {
        foregroundActivities[activityKey] = activeChatId ?: -1L
        syncForegroundState()
    }

    fun updateForegroundChat(activityKey: Int, activeChatId: Long?) {
        if (foregroundActivities.containsKey(activityKey)) {
            foregroundActivities[activityKey] = activeChatId ?: -1L
        }
    }

    fun onActivityStopped(activityKey: Int) {
        foregroundActivities.remove(activityKey)
        syncForegroundState()
    }

    private fun syncForegroundState() {
        val inForeground = foregroundActivities.isNotEmpty()
        setAppForegroundState(inForeground)
    }

    fun setAppForegroundState(inForeground: Boolean) {
        isAppInForeground.set(inForeground)
        if (!inForeground && activeGenerations.isNotEmpty()) {
            // App was minimized while generation is in progress: show progress notification
            activeGenerations.forEach { (chatId, characterName) ->
                showProgressNotification(chatId, characterName)
            }
        } else if (inForeground) {
            // App came back to foreground: clear any lingering progress notifications
            // Note: do NOT cancel response notifications here, as cancelling a notification
            // attached to an active Bubble would dismiss the open Bubble on Android 11+.
            activeGenerations.keys.forEach { chatId ->
                cancelProgressNotification(chatId)
            }
        }
    }

    fun getAppForegroundState(): Boolean {
        return isAppInForeground.get()
    }

    @Synchronized
    fun startGeneration(
        chatId: Long,
        characterName: String,
        characterAvatarUri: String? = null
    ) {
        val ctx = appContext ?: return
        activeGenerations[chatId] = characterName
        if (!characterAvatarUri.isNullOrBlank()) {
            characterAvatarCache[chatId] = characterAvatarUri
        }

        // Start Foreground Service to maintain CPU and unrestricted network connectivity in background
        AiGenerationService.start(ctx, chatId, characterName)

        // Acquire WakeLock (max 3 minutes timeout safety)
        try {
            if (wakeLock == null) {
                wakeLock = powerManager?.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "AiRoleplay:GenerationWakeLock"
                )?.apply {
                    setReferenceCounted(true)
                }
            }
            wakeLock?.acquire(180_000L) // 3 minutes timeout
        } catch (_: Exception) {}

        // If app is currently backgrounded, immediately show progress notification
        if (!isAppInForeground.get()) {
            showProgressNotification(chatId, characterName)
        }
    }

    @Synchronized
    fun endGeneration(
        chatId: Long,
        characterName: String,
        responseText: String?,
        isError: Boolean = false,
        notificationsEnabled: Boolean = true,
        characterAvatarUri: String? = null
    ) {
        val ctx = appContext ?: return
        activeGenerations.remove(chatId)
        val resolvedAvatarUri = characterAvatarUri?.takeIf { it.isNotBlank() } ?: characterAvatarCache[chatId]

        // Stop Foreground Service for this chat
        AiGenerationService.stop(ctx, chatId)

        // Cancel the ongoing progress notification
        cancelProgressNotification(chatId)

        // Release WakeLock safely
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {}

        // If app is in background and answer was successfully generated, post MessagingStyle + Bubble notification
        if (!isAppInForeground.get() && !responseText.isNullOrBlank() && !isError && notificationsEnabled) {
            showResponseNotification(
                chatId = chatId,
                characterName = characterName,
                responseText = responseText,
                characterAvatarUri = resolvedAvatarUri,
                autoExpandBubble = false,
                suppressNotification = false
            )
        }
    }

    /**
     * Triggered manually by the user from inside a chat to pop that chat out into
     * an Android Bubble floating window (Android 11+).
     */
    fun openChatInBubble(
        context: Context,
        chatId: Long,
        characterName: String,
        characterAvatarUri: String?,
        previewText: String?
    ) {
        val app = context.applicationContext
        if (appContext == null) {
            init(app)
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            Toast.makeText(
                context,
                "Плавающие пузырьки (Bubbles) доступны начиная с Android 11",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (!hasNotificationPermission(app)) {
            Toast.makeText(
                context,
                "Разрешите уведомления для приложения, чтобы открывать чаты в пузырьке",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val bubblesAllowed = if (nm == null) {
            false
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            nm.bubblePreference != NotificationManager.BUBBLE_PREFERENCE_NONE
        } else {
            @Suppress("DEPRECATION")
            nm.areBubblesAllowed()
        }

        if (!bubblesAllowed) {
            Toast.makeText(
                context,
                "Включите «Все» в настройках пузырьков для приложения",
                Toast.LENGTH_LONG
            ).show()
            try {
                val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_BUBBLE_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, app.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(settingsIntent)
            } catch (_: Exception) {}
            return
        }

        val bubblePreview = previewText?.takeIf { it.isNotBlank() }
            ?: "Чат с $characterName открыт в плавающем окне"

        showResponseNotification(
            chatId = chatId,
            characterName = characterName,
            responseText = bubblePreview,
            characterAvatarUri = characterAvatarUri,
            autoExpandBubble = true,
            suppressNotification = false
        )
    }

    private fun showProgressNotification(chatId: Long, characterName: String) {
        val ctx = appContext ?: return
        try {
            if (!hasNotificationPermission(ctx)) return

            val intent = Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("target_chat_id", chatId)
            }

            val pendingIntent = PendingIntent.getActivity(
                ctx,
                chatId.toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(ctx, CHANNEL_GENERATION_PROGRESS)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle(characterName)
                .setContentText("Печатает ответ...")
                .setProgress(0, 0, true)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setContentIntent(pendingIntent)
                .setAutoCancel(false)
                .build()

            NotificationManagerCompat.from(ctx).notify(
                PROGRESS_NOTIFICATION_BASE_ID + (chatId % 1000).toInt(),
                notification
            )
        } catch (_: Exception) {}
    }

    private fun cancelProgressNotification(chatId: Long) {
        val ctx = appContext ?: return
        try {
            NotificationManagerCompat.from(ctx).cancel(
                PROGRESS_NOTIFICATION_BASE_ID + (chatId % 1000).toInt()
            )
        } catch (_: Exception) {}
    }

    private fun showResponseNotification(
        chatId: Long,
        characterName: String,
        responseText: String,
        characterAvatarUri: String?,
        autoExpandBubble: Boolean,
        suppressNotification: Boolean
    ) {
        val ctx = appContext ?: return
        if (!hasNotificationPermission(ctx)) return

        ioScope.launch {
            try {
                val bubbleIcon = loadBubbleIcon(ctx, characterAvatarUri)
                val shortcutId = "chat_$chatId"
                val safeCharName = characterName.ifBlank { "Персонаж" }

                val characterPerson = Person.Builder()
                    .setName(safeCharName)
                    .setKey("char_$chatId")
                    .setIcon(bubbleIcon)
                    .setImportant(true)
                    .build()

                val selfPerson = Person.Builder()
                    .setName("Вы")
                    .setKey("self_user")
                    .build()

                val shortcutIntent = Intent(ctx, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = Uri.parse("untitled://chat/$chatId")
                    putExtra("target_chat_id", chatId)
                }

                val shortcut = ShortcutInfoCompat.Builder(ctx, shortcutId)
                    .setLongLived(true)
                    .setShortLabel(safeCharName.take(40))
                    .setPerson(characterPerson)
                    .setIntent(shortcutIntent)
                    .setIcon(bubbleIcon)
                    .build()

                try {
                    ShortcutManagerCompat.pushDynamicShortcut(ctx, shortcut)
                } catch (_: Exception) {}

                val contentIntent = Intent(ctx, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    data = Uri.parse("untitled://chat/$chatId")
                    putExtra("target_chat_id", chatId)
                }

                val contentPendingIntent = PendingIntent.getActivity(
                    ctx,
                    (10000 + (chatId % 10000)).toInt(),
                    contentIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val cleanText = responseText
                    .replace(Regex("""[*_~`#>]"""), "")
                    .replace(Regex("""\s+"""), " ")
                    .trim()
                    .ifBlank { "Новое сообщение" }

                val snippet = if (cleanText.length > 120) cleanText.take(120) + "..." else cleanText

                val messagingStyle = NotificationCompat.MessagingStyle(selfPerson)
                    .setConversationTitle(safeCharName)
                    .setGroupConversation(false)
                    .addMessage(cleanText, System.currentTimeMillis(), characterPerson)

                val builder = NotificationCompat.Builder(ctx, CHANNEL_CHAT_RESPONSES)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle(safeCharName)
                    .setContentText(snippet)
                    .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                    .setShortcutId(shortcutId)
                    .setStyle(messagingStyle)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setDefaults(NotificationCompat.DEFAULT_ALL)
                    .setContentIntent(contentPendingIntent)
                    .setAutoCancel(true)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val bubbleIntent = Intent(ctx, BubbleActivity::class.java).apply {
                        action = Intent.ACTION_VIEW
                        data = Uri.parse("untitled://bubble/$chatId")
                        putExtra("target_chat_id", chatId)
                    }
                    val bubbleFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                    } else {
                        PendingIntent.FLAG_UPDATE_CURRENT
                    }
                    val bubblePendingIntent = PendingIntent.getActivity(
                        ctx,
                        (30000 + (chatId % 10000)).toInt(),
                        bubbleIntent,
                        bubbleFlags
                    )
                    val bubbleMetadata = NotificationCompat.BubbleMetadata.Builder(bubblePendingIntent, bubbleIcon)
                        .setDesiredHeight(600)
                        .setAutoExpandBubble(autoExpandBubble)
                        .setSuppressNotification(suppressNotification)
                        .build()
                    builder.setBubbleMetadata(bubbleMetadata)
                }

                val notifId = RESPONSE_NOTIFICATION_BASE_ID + (chatId % 1000).toInt()
                withContext(Dispatchers.Main) {
                    try {
                        NotificationManagerCompat.from(ctx).notify(notifId, builder.build())
                    } catch (_: Exception) {}
                }
            } catch (_: Exception) {}
        }
    }

    private fun loadBubbleIcon(context: Context, avatarUri: String?): IconCompat {
        val clean = avatarUri?.trim().orEmpty()
        if (clean.isNotBlank()) {
            val bitmap: Bitmap? = try {
                when {
                    clean.startsWith("http://") || clean.startsWith("https://") -> {
                        val conn = (URL(clean).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 1500
                            readTimeout = 1500
                            doInput = true
                        }
                        try {
                            conn.inputStream.use { stream ->
                                BitmapFactory.decodeStream(stream)
                            }
                        } finally {
                            conn.disconnect()
                        }
                    }
                    clean == "drawable://app_logo_black" ||
                        clean == "drawable://ic_app_logo_black" ||
                        clean == "drawable://avatar_app_dark" ||
                        clean == "drawable://app_logo_white" ||
                        clean == "drawable://ic_app_logo_white" ||
                        clean == "drawable://ic_app_logo" -> {
                        BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher)
                    }
                    else -> {
                        ImageStorageHelper.loadCachedBitmap(context, clean, 160)
                    }
                }
            } catch (_: Exception) {
                null
            }

            if (bitmap != null && !bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0) {
                val square = cropCenterSquare(bitmap, 128)
                if (square != null) {
                    return IconCompat.createWithAdaptiveBitmap(square)
                }
            }
        }
        return IconCompat.createWithResource(context, R.mipmap.ic_launcher)
    }

    private fun cropCenterSquare(source: Bitmap, targetSize: Int): Bitmap? {
        return try {
            val side = minOf(source.width, source.height)
            val x = (source.width - side) / 2
            val y = (source.height - side) / 2
            val cropped = Bitmap.createBitmap(source, x, y, side, side)
            if (side == targetSize) {
                cropped
            } else {
                val scaled = Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
                if (cropped != source && cropped != scaled) {
                    cropped.recycle()
                }
                scaled
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    private fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

            // 1. High priority responses channel (with Bubbles enabled on Android 10+)
            val responsesChannel = NotificationChannel(
                CHANNEL_CHAT_RESPONSES,
                "Ответы персонажей",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Уведомления о новых ответах персонажей, когда приложение свёрнуто"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 150, 80, 150)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    setAllowBubbles(true)
                }
            }

            // 2. Silent progress channel for ongoing generation
            val progressChannel = NotificationChannel(
                CHANNEL_GENERATION_PROGRESS,
                "Генерация ответа в фоне",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Индикация фоновой работы генерации AI"
                enableVibration(false)
                setShowBadge(false)
            }

            manager.createNotificationChannel(responsesChannel)
            manager.createNotificationChannel(progressChannel)
        }
    }
}
