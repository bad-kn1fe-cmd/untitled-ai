package com.example.platform

import java.awt.Desktop
import java.io.File
import java.net.URI
import java.util.Base64
import java.util.Locale

actual fun currentOs(): AppOs {
    val osName = System.getProperty("os.name").orEmpty().lowercase(Locale.US)
    return when {
        osName.contains("win") -> AppOs.WINDOWS
        osName.contains("nux") || osName.contains("nix") -> AppOs.LINUX
        osName.contains("mac") -> AppOs.MACOS
        else -> AppOs.OTHER
    }
}

actual fun platformName(): String {
    val os = System.getProperty("os.name").orEmpty()
    val arch = System.getProperty("os.arch").orEmpty()
    return "$os ($arch)"
}

actual fun appDataDirPath(): String {
    val dir = when (currentOs()) {
        AppOs.WINDOWS -> {
            val appData = System.getenv("APPDATA")?.takeIf { it.isNotBlank() }
                ?: File(System.getProperty("user.home"), "AppData/Roaming").absolutePath
            File(appData, "UntitledAI")
        }
        AppOs.LINUX -> {
            val xdg = System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }
                ?: File(System.getProperty("user.home"), ".local/share").absolutePath
            File(xdg, "untitled-ai")
        }
        AppOs.MACOS -> {
            File(System.getProperty("user.home"), "Library/Application Support/UntitledAI")
        }
        AppOs.OTHER -> {
            File(System.getProperty("user.home"), ".untitled-ai")
        }
    }
    if (!dir.exists()) {
        dir.mkdirs()
    }
    return dir.absolutePath
}

actual fun appLog(tag: String, message: String, isError: Boolean) {
    val line = "[$tag] $message"
    if (isError) {
        System.err.println(line)
    } else {
        println(line)
    }
}

actual fun base64Decode(input: String): ByteArray {
    val cleaned = input.trim().replace("\n", "").replace("\r", "")
    return try {
        Base64.getDecoder().decode(cleaned)
    } catch (_: Exception) {
        Base64.getMimeDecoder().decode(cleaned)
    }
}

actual fun base64Encode(input: ByteArray): String {
    return Base64.getEncoder().encodeToString(input)
}

actual fun openUrlInBrowser(url: String): Boolean {
    return try {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(URI(url))
            true
        } else if (currentOs() == AppOs.LINUX) {
            ProcessBuilder("xdg-open", url).start()
            true
        } else if (currentOs() == AppOs.WINDOWS) {
            ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start()
            true
        } else {
            false
        }
    } catch (_: Exception) {
        false
    }
}

actual fun openFolderInFileManager(path: String): Boolean {
    return try {
        val folder = File(path)
        if (!folder.exists()) folder.mkdirs()
        when (currentOs()) {
            AppOs.WINDOWS -> {
                ProcessBuilder("explorer.exe", folder.absolutePath).start()
                true
            }
            AppOs.LINUX -> {
                ProcessBuilder("xdg-open", folder.absolutePath).start()
                true
            }
            else -> {
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                    Desktop.getDesktop().open(folder)
                    true
                } else {
                    false
                }
            }
        }
    } catch (_: Exception) {
        false
    }
}
