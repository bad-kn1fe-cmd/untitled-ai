package com.example.data.repository

import com.example.data.local.entity.CharacterEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class BoxStoreItem(
    val id: String,
    val name: String,
    val description: String,
    val author: String,
    val tags: List<String>,
    val avatarUrl: String,
    val downloadUrl: String,
    val rawJson: JSONObject? = null
)

class DesktopBoxStoreClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun fetchCatalog(url: String): Result<List<BoxStoreItem>> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url(url.trim())
                .header("Accept", "application/json")
                .header("User-Agent", "UntitledAI-Desktop-KMP/1.1.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}: ${resp.message}"))
                }
                val body = resp.body?.string().orEmpty()
                val items = parseCatalogBody(body)
                Result.success(items)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadCharacter(item: BoxStoreItem): Result<CharacterEntity> = withContext(Dispatchers.IO) {
        try {
            if (item.rawJson != null) {
                return@withContext DesktopCharacterSerializer.importFromJson(item.rawJson.toString())
            }
            if (item.downloadUrl.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Item has no download URL"))
            }
            val req = Request.Builder()
                .url(item.downloadUrl)
                .header("User-Agent", "UntitledAI-Desktop-KMP/1.1.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}: ${resp.message}"))
                }
                val body = resp.body?.string().orEmpty()
                DesktopCharacterSerializer.importFromJson(body)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseCatalogBody(raw: String): List<BoxStoreItem> {
        val trimmed = raw.trim().removePrefix("\uFEFF")
        val arr = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                root.optJSONArray("bots")
                    ?: root.optJSONArray("characters")
                    ?: root.optJSONArray("items")
                    ?: root.optJSONArray("cards")
                    ?: JSONArray()
            }
            else -> JSONArray()
        }
        val out = mutableListOf<BoxStoreItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val data = obj.optJSONObject("data") ?: obj
            val name = data.optString("name", obj.optString("name", "")).trim()
            if (name.isBlank()) continue
            val desc = data.optString("short_description", data.optString("description", obj.optString("description", ""))).trim()
            val author = data.optString("by", data.optString("author", obj.optString("author", "Community"))).trim()
            val avatar = data.optString("avatar_uri", data.optString("avatar", obj.optString("avatar_url", ""))).trim()
            val dlUrl = obj.optString("download_url", obj.optString("url", obj.optString("card_url", ""))).trim()
            val tags = mutableListOf<String>()
            val tagsArr = data.optJSONArray("tags") ?: obj.optJSONArray("tags")
            if (tagsArr != null) {
                for (j in 0 until tagsArr.length()) {
                    val t = tagsArr.optString(j, "").trim()
                    if (t.isNotBlank()) tags.add(t)
                }
            }
            out.add(
                BoxStoreItem(
                    id = obj.optString("id", "$author-$name-$i"),
                    name = name,
                    description = desc,
                    author = author,
                    tags = tags,
                    avatarUrl = avatar,
                    downloadUrl = dlUrl,
                    rawJson = if (data.has("greeting_message") || data.has("personality") || data.has("first_mes")) obj else null
                )
            )
        }
        return out
    }
}
