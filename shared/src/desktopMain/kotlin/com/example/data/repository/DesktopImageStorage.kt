package com.example.data.repository

import com.example.platform.appDataDirPath
import com.example.platform.base64Decode
import com.example.platform.base64Encode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit

object DesktopImageStorage {

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun mediaDir(subdir: String = "images"): File {
        val dir = File(File(appDataDirPath(), "media"), subdir)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun isBase64Image(source: String): Boolean {
        val trimmed = source.trim()
        return trimmed.startsWith("data:image/", ignoreCase = true) ||
            (trimmed.length > 200 && !trimmed.startsWith("http", ignoreCase = true) &&
                !trimmed.startsWith("file://", ignoreCase = true) &&
                !trimmed.startsWith("drawable://", ignoreCase = true) &&
                !File(trimmed).exists())
    }

    fun importLocalFile(sourcePath: String, subdir: String = "avatars"): String? {
        return try {
            val clean = sourcePath.removePrefix("file://").trim()
            val src = File(clean)
            if (!src.exists() || !src.isFile) return null
            val ext = src.extension.lowercase().ifBlank { "png" }
            val dest = File(mediaDir(subdir), "${UUID.randomUUID()}.$ext")
            src.copyTo(dest, overwrite = true)
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun saveBase64Image(dataOrUrl: String, subdir: String = "avatars"): String? {
        return try {
            val trimmed = dataOrUrl.trim()
            val mime: String
            val b64: String
            if (trimmed.startsWith("data:", ignoreCase = true)) {
                val comma = trimmed.indexOf(',')
                if (comma == -1) return null
                val header = trimmed.substring(5, comma)
                mime = header.substringBefore(';').lowercase()
                b64 = trimmed.substring(comma + 1)
            } else {
                mime = "image/png"
                b64 = trimmed
            }
            val bytes = base64Decode(b64)
            if (bytes.isEmpty()) return null
            val ext = when {
                mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
                mime.contains("webp") -> "webp"
                mime.contains("gif") -> "gif"
                else -> "png"
            }
            val dest = File(mediaDir(subdir), "${UUID.randomUUID()}.$ext")
            dest.writeBytes(bytes)
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun fileToBase64DataUrl(source: String): String {
        val trimmed = source.trim()
        if (trimmed.isBlank() || trimmed.startsWith("drawable://") || trimmed.startsWith("data:image/")) {
            return trimmed
        }
        val path = trimmed.removePrefix("file://")
        val file = File(path)
        if (!file.exists() || !file.isFile) return trimmed
        return try {
            val bytes = file.readBytes()
            val mime = when (file.extension.lowercase()) {
                "jpg", "jpeg" -> "image/jpeg"
                "webp" -> "image/webp"
                "gif" -> "image/gif"
                else -> "image/png"
            }
            "data:$mime;base64,${base64Encode(bytes)}"
        } catch (_: Exception) {
            trimmed
        }
    }

    suspend fun loadBytesForDisplay(source: String): ByteArray? = withContext(Dispatchers.IO) {
        val trimmed = source.trim()
        if (trimmed.isBlank() || trimmed.startsWith("drawable://")) return@withContext null

        if (trimmed.startsWith("data:image/", ignoreCase = true)) {
            val comma = trimmed.indexOf(',')
            if (comma == -1) return@withContext null
            return@withContext try {
                base64Decode(trimmed.substring(comma + 1))
            } catch (_: Exception) {
                null
            }
        }

        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            val hash = sha256Short(trimmed)
            val cacheDir = mediaDir("cache")
            val cached = File(cacheDir, hash)
            if (cached.exists() && cached.length() > 0) {
                return@withContext try { cached.readBytes() } catch (_: Exception) { null }
            }
            return@withContext try {
                val req = Request.Builder().url(trimmed).build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val bytes = resp.body?.bytes() ?: return@use null
                    if (bytes.isNotEmpty()) {
                        try { cached.writeBytes(bytes) } catch (_: Exception) {}
                    }
                    bytes
                }
            } catch (_: Exception) {
                null
            }
        }

        val localFile = File(trimmed.removePrefix("file://"))
        if (localFile.exists() && localFile.isFile) {
            return@withContext try { localFile.readBytes() } catch (_: Exception) { null }
        }
        null
    }

    private fun sha256Short(value: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(value.toByteArray(Charsets.UTF_8))
            .take(16)
            .joinToString("") { "%02x".format(it) }
    }
}
