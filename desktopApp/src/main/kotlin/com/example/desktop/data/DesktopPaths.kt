package com.example.desktop.data

import java.io.File

object DesktopPaths {
    private const val APP_DIR_WIN = "UntitledAI"
    private const val APP_DIR_UNIX = "untitled-ai"

    val dataDir: File by lazy {
        val os = System.getProperty("os.name", "").lowercase()
        val base = when {
            os.contains("win") -> {
                val appData = System.getenv("APPDATA")?.takeIf { it.isNotBlank() }
                if (appData != null) File(appData, APP_DIR_WIN)
                else File(System.getProperty("user.home"), ".$APP_DIR_UNIX")
            }
            os.contains("mac") -> {
                File(System.getProperty("user.home"), "Library/Application Support/$APP_DIR_WIN")
            }
            else -> {
                val xdg = System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }
                if (xdg != null) File(xdg, APP_DIR_UNIX)
                else File(System.getProperty("user.home"), ".local/share/$APP_DIR_UNIX")
            }
        }
        if (!base.exists()) base.mkdirs()
        base
    }

    val databaseFile: File by lazy { File(dataDir, "untitled_ai.db") }
    val settingsFile: File by lazy { File(dataDir, "settings.json") }
    val avatarsDir: File by lazy {
        File(dataDir, "avatars").apply { if (!exists()) mkdirs() }
    }
    val backupsDir: File by lazy {
        File(dataDir, "backups").apply { if (!exists()) mkdirs() }
    }
}
