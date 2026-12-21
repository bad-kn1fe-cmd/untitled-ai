package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.entity.CharacterEntity
import com.example.util.ImageStorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

data class StoreInfo(
    val ver: String,
    val characterNumber: String
)

data class StoreBotItem(
    val name: String,
    val avatarUri: String,
    val bannerUri: String = "",
    val greetingBannerUri: String = "",
    val avatarFrameUri: String = "",
    val shortDescription: String,
    val appearance: String,
    val personality: String,
    val greetingMessage: String,
    val habits: String,
    val likes: String,
    val dislikes: String,
    val age: Int,
    val birthDate: String,
    val knowledgeCards: String,
    val referenceImages: String,
    val tags: List<String>,
    val voiceStyle: String,
    val isAdult: Boolean,
    val author: String,
    val rawJson: String,
    val communicationFormality: String = "adaptive",
    val startingRelationship: String = "strangers",
    val customRelationship: String = "",
    val initialRelationshipTitle: String = "",
    val initialRelationshipPercent: Int = -1,
    val relationshipBoardJson: String = "",
    val useCustomSystemPrompt: Boolean = false,
    val customSystemPrompt: String = ""
) {
    fun toCharacterEntity(context: Context? = null): CharacterEntity {
        // If avatar is base64, save to local disk to keep SQLite / CursorWindow fast and safe
        val finalAvatar = when {
            avatarUri.isBlank() || avatarUri.equals("null", ignoreCase = true) -> {
                "drawable://app_logo_black"
            }
            context != null && ImageStorageHelper.isBase64Image(avatarUri) -> {
                ImageStorageHelper.saveBase64ImageFile(context, avatarUri, "avatars") ?: avatarUri
            }
            else -> avatarUri
        }

        val finalBanner = when {
            context != null && bannerUri.isNotBlank() && ImageStorageHelper.isBase64Image(bannerUri) -> {
                ImageStorageHelper.saveBase64ImageFile(context, bannerUri, "banners") ?: bannerUri
            }
            else -> bannerUri
        }

        val finalFrame = when {
            context != null && avatarFrameUri.isNotBlank() && ImageStorageHelper.isBase64Image(avatarFrameUri) -> {
                ImageStorageHelper.saveBase64ImageFile(context, avatarFrameUri, "frames") ?: avatarFrameUri
            }
            else -> avatarFrameUri
        }

        // Also sanitize referenceImages if they contain huge base64 strings
        val finalRefImages = if (context != null && referenceImages.isNotBlank() && referenceImages != "[]") {
            try {
                val arr = JSONArray(referenceImages)
                val cleanArr = JSONArray()
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i, "")
                    if (ImageStorageHelper.isBase64Image(item)) {
                        val savedFile = ImageStorageHelper.saveBase64ImageFile(context, item, "references")
                        cleanArr.put(savedFile ?: item)
                    } else if (item.isNotBlank()) {
                        cleanArr.put(item)
                    }
                }
                cleanArr.toString()
            } catch (_: Exception) {
                referenceImages
            }
        } else {
            referenceImages
        }

        val tagsArray = JSONArray()
        tags.forEach { tagsArray.put(it) }

        val finalGreetingBanner = when {
            context != null && greetingBannerUri.isNotBlank() && ImageStorageHelper.isBase64Image(greetingBannerUri) -> {
                ImageStorageHelper.saveBase64ImageFile(context, greetingBannerUri, "banners") ?: greetingBannerUri
            }
            else -> greetingBannerUri
        }

        return CharacterEntity(
            name = name,
            avatarUri = finalAvatar,
            bannerUri = finalBanner,
            greetingBannerUri = finalGreetingBanner,
            avatarFrameUri = finalFrame,
            shortDescription = shortDescription,
            personality = personality,
            appearance = appearance,
            greetingMessage = greetingMessage.ifBlank { "Привет!" },
            habits = habits,
            likes = likes,
            dislikes = dislikes,
            age = age,
            birthDate = birthDate,
            knowledgeCards = knowledgeCards,
            referenceImages = finalRefImages,
            tags = tagsArray.toString(),
            voiceStyle = voiceStyle,
            isAdult = isAdult,
            startingRelationship = startingRelationship,
            customRelationship = customRelationship,
            initialRelationshipTitle = initialRelationshipTitle,
            initialRelationshipPercent = initialRelationshipPercent,
            communicationFormality = communicationFormality,
            author = author.ifBlank { "UntitledAI" },
            relationshipBoardJson = relationshipBoardJson,
            useCustomSystemPrompt = useCustomSystemPrompt,
            customSystemPrompt = customSystemPrompt
        )
    }

    fun parsedKnowledgeCardItems(): List<StoreKnowledgeCardItem> {
        val list = mutableListOf<StoreKnowledgeCardItem>()
        if (knowledgeCards.isBlank() || knowledgeCards == "[]") return list
        try {
            val arr = JSONArray(knowledgeCards)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val isImportant = obj.optBoolean("isImportant", false) ||
                    obj.optBoolean("important", false) ||
                    obj.optBoolean("is_important", false)
                list.add(
                    StoreKnowledgeCardItem(
                        title = obj.optString("title", "").trim(),
                        content = obj.optString("content", "").trim(),
                        isImportant = isImportant
                    )
                )
            }
        } catch (_: Exception) {}
        return list
    }

    fun parsedReferenceImagesList(): List<String> {
        val list = mutableListOf<String>()
        if (referenceImages.isBlank() || referenceImages == "[]") return list
        try {
            val arr = JSONArray(referenceImages)
            for (i in 0 until arr.length()) {
                val item = arr.optString(i, "").trim()
                if (item.isNotBlank()) list.add(item)
            }
        } catch (_: Exception) {}
        return list
    }

    fun parsedRelationshipBoardSummary(): StoreRelationshipBoardSummary? {
        if (relationshipBoardJson.isBlank() || relationshipBoardJson == "{}") return null
        return try {
            val obj = JSONObject(relationshipBoardJson)
            val nodes = obj.optJSONArray("nodes") ?: JSONArray()
            val edges = obj.optJSONArray("edges") ?: JSONArray()
            if (nodes.length() == 0 && edges.length() == 0) return null
            val names = mutableListOf<String>()
            for (i in 0 until nodes.length()) {
                val node = nodes.optJSONObject(i) ?: continue
                val label = node.optString("name", node.optString("title", "")).trim()
                val role = node.optString("relationType", node.optString("role", "")).trim()
                val formatted = when {
                    label.isNotBlank() && role.isNotBlank() -> "$label ($role)"
                    label.isNotBlank() -> label
                    else -> ""
                }
                if (formatted.isNotBlank() && formatted !in names) {
                    names.add(formatted)
                }
            }
            StoreRelationshipBoardSummary(
                nodeCount = nodes.length(),
                edgeCount = edges.length(),
                previewNames = names
            )
        } catch (_: Exception) {
            null
        }
    }

    fun formatStartingRelationship(isEn: Boolean = false): String? {
        if (initialRelationshipTitle.isNotBlank()) {
            return if (initialRelationshipPercent >= 0) {
                "$initialRelationshipTitle ($initialRelationshipPercent%)"
            } else {
                initialRelationshipTitle
            }
        }
        val base = customRelationship.trim().ifBlank {
            when (startingRelationship.lowercase()) {
                "strangers", "" -> if (isEn) "Strangers" else "Незнакомцы"
                "acquaintances" -> if (isEn) "Acquaintances" else "Знакомые"
                "friends" -> if (isEn) "Friends" else "Друзья"
                "best_friends" -> if (isEn) "Best friends" else "Лучшие друзья"
                "crush" -> if (isEn) "Crush" else "Симпатия"
                "dating", "lovers" -> if (isEn) "Lovers" else "Пара"
                "rivals" -> if (isEn) "Rivals" else "Соперники"
                "enemies" -> if (isEn) "Enemies" else "Враги"
                "siblings" -> if (isEn) "Family" else "Семья"
                else -> startingRelationship
            }
        }
        return if (initialRelationshipPercent >= 0) "$base ($initialRelationshipPercent%)" else base
    }
}

data class StoreKnowledgeCardItem(
    val title: String,
    val content: String,
    val isImportant: Boolean
)

data class StoreRelationshipBoardSummary(
    val nodeCount: Int,
    val edgeCount: Int,
    val previewNames: List<String>
)

data class StoreCatalog(
    val info: StoreInfo,
    val characters: List<StoreBotItem>
)

class StoreRepository(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private fun getFreshUrls(): List<String> {
        val ts = System.currentTimeMillis()
        return listOf(
            "https://raw.githubusercontent.com/bad-kn1fe-cmd/box-of-untitledAI/main/box.json?nocache=$ts",
            "https://raw.githubusercontent.com/bad-kn1fe-cmd/box-of-untitledAI/master/box.json?nocache=$ts",
            "https://cdn.jsdelivr.net/gh/bad-kn1fe-cmd/box-of-untitledAI@main/box.json",
            "https://github.com/bad-kn1fe-cmd/box-of-untitledAI/raw/main/box.json"
        )
    }

    fun isOnline(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun checkRepositoryConnection(): Boolean = withContext(Dispatchers.IO) {
        if (!isOnline()) return@withContext false
        val probeClient = httpClient.newBuilder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()
        val probeUrls = listOf(
            "https://raw.githubusercontent.com/bad-kn1fe-cmd/box-of-untitledAI/main/box.json",
            "https://cdn.jsdelivr.net/gh/bad-kn1fe-cmd/box-of-untitledAI@main/box.json",
            "https://github.com/bad-kn1fe-cmd/box-of-untitledAI"
        )
        for (url in probeUrls) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .head()
                    .header("User-Agent", "UntitledAI-Store/1.0")
                    .build()
                val ok = probeClient.newCall(req).execute().use { it.isSuccessful || it.code in 200..399 }
                if (ok) return@withContext true
            } catch (_: Exception) {
                try {
                    val getReq = Request.Builder()
                        .url(url)
                        .header("User-Agent", "UntitledAI-Store/1.0")
                        .build()
                    val ok = probeClient.newCall(getReq).execute().use { it.isSuccessful }
                    if (ok) return@withContext true
                } catch (_: Exception) {}
            }
        }
        false
    }

    suspend fun fetchCatalog(): Result<StoreCatalog> = withContext(Dispatchers.IO) {
        var jsonString: String? = null
        var lastError: Exception? = null

        val urls = getFreshUrls()
        for (url in urls) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "UntitledAI-Store/1.0")
                    .header("Accept", "application/json")
                    .header("Cache-Control", "no-cache, no-store, must-revalidate")
                    .header("Pragma", "no-cache")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string()
                        if (!body.isNullOrBlank()) {
                            jsonString = body
                            return@use
                        }
                    } else {
                        lastError = IOException("HTTP ${response.code}: ${response.message}")
                    }
                }
                if (jsonString != null) break
            } catch (e: Exception) {
                lastError = e
            }
        }

        if (jsonString == null) {
            return@withContext Result.failure(lastError ?: IOException("Не удалось загрузить каталог ботов"))
        }

        try {
            val catalog = parseCatalog(jsonString!!)
            Result.success(catalog)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun sanitizeJson(raw: String): String {
        return BoxJsonParser.repairJsonStructure(raw)
    }

    internal fun parseCatalog(rawJson: String): StoreCatalog {
        val rawClean = rawJson.trim().removePrefix("\uFEFF")
        val root = BoxJsonParser.parseOrRepairRoot(rawClean)
            ?: return parseCatalogFallback(rawClean)

        return try {
            val infoObj = root.optJSONObject("info")
            val ver = infoObj?.optString("ver", "1.0.0") ?: "1.0.0"
            val characterNumber = infoObj?.optString("character_number", "") ?: ""

            val listArray = root.optJSONArray("characters_list") ?: JSONArray()
            val items = mutableListOf<StoreBotItem>()

            for (i in 0 until listArray.length()) {
                val cardObj = listArray.optJSONObject(i) ?: continue
                BoxJsonParser.normalizeCardObject(cardObj)
                val dataObj = if (cardObj.has("data")) cardObj.optJSONObject("data") else cardObj
                if (dataObj == null) continue

                val item = extractStoreBotItem(dataObj, cardObj.toString())
                if (item != null) {
                    items.add(item)
                }
            }

            val finalNumber = if (characterNumber.isNotBlank()) characterNumber else items.size.toString()
            val info = StoreInfo(ver = ver, characterNumber = finalNumber)
            StoreCatalog(info = info, characters = items)
        } catch (_: Exception) {
            parseCatalogFallback(rawClean)
        }
    }

    private fun extractStoreBotItem(dataObj: JSONObject, rawJson: String): StoreBotItem? {
        val name = dataObj.optString("name", dataObj.optString("char_name", "")).trim()
        if (name.isBlank()) return null

        val avatarUri = firstNonBlank(
            dataObj,
            "avatar_uri",
            "avatar_base64",
            "avatar"
        )
        val shortDesc = dataObj.optString("short_description", dataObj.optString("description", "")).trim()
        val appearance = dataObj.optString("appearance", "").trim()
        val personality = dataObj.optString("personality", "").trim()
        val greeting = dataObj.optString("greeting_message", dataObj.optString("first_mes", "")).trim()
        val habits = dataObj.optString("habits", "").trim()
        val likes = dataObj.optString("likes", "").trim()
        val dislikes = dataObj.optString("dislikes", "").trim()
        val age = dataObj.optInt("age", 18)
        val birthDate = dataObj.optString("birth_date", "").trim()

        val knowledgeCardsStr = when {
            dataObj.has("knowledge_cards") -> {
                val v = dataObj.get("knowledge_cards")
                if (v is JSONArray) v.toString() else v.toString()
            }
            else -> "[]"
        }

        val referenceImagesStr = when {
            dataObj.has("reference_images") -> {
                val v = dataObj.get("reference_images")
                if (v is JSONArray) v.toString() else v.toString()
            }
            else -> "[]"
        }

        val tagsList = mutableListOf<String>()
        if (dataObj.has("tags")) {
            val tagsArr = dataObj.optJSONArray("tags")
            if (tagsArr != null) {
                for (t in 0 until tagsArr.length()) {
                    val tag = tagsArr.optString(t, "").trim()
                    if (tag.isNotBlank()) tagsList.add(tag)
                }
            }
        }

        val voiceStyle = dataObj.optString("voice_style", "natural")
        val isAdult = if (dataObj.has("is_adult")) dataObj.optBoolean("is_adult", age >= 18) else (age >= 18)
        val author = dataObj.optString("by", dataObj.optString("author", dataObj.optString("creator", "UntitledAI"))).trim().ifBlank { "UntitledAI" }
        val bannerUri = firstNonBlank(
            dataObj,
            "banner_uri",
            "banner_base64",
            "banner_url",
            "banner"
        )
        val greetingBannerUri = firstNonBlank(
            dataObj,
            "greeting_banner_uri",
            "greeting_banner_base64",
            "welcome_banner_uri",
            "greeting_banner_url",
            "greeting_banner"
        )
        val avatarFrameUri = firstNonBlank(
            dataObj,
            "avatar_frame_base64",
            "avatar_frame_uri",
            "avatar_frame",
            "frame_uri"
        )
        val communicationFormality = dataObj.optString("communication_formality", "adaptive")
        val startingRelationship = dataObj.optString("starting_relationship", "strangers")
        val customRelationship = dataObj.optString("custom_relationship", "")
        val initialRelationshipTitle = dataObj.optString("initial_relationship_title", "")
        val initialRelationshipPercent = dataObj.optInt("initial_relationship_percent", -1)
        val useCustomSystemPrompt = dataObj.optBoolean("use_custom_system_prompt", false)
        val customSystemPrompt = dataObj.optString("custom_system_prompt", "")
        val relationshipBoardJson = when {
            dataObj.has("relationship_board") -> {
                val b = dataObj.get("relationship_board")
                if (b is JSONObject) b.toString() else b.toString()
            }
            else -> dataObj.optString("relationship_board_json", "")
        }

        return StoreBotItem(
            name = name,
            avatarUri = avatarUri,
            bannerUri = bannerUri,
            greetingBannerUri = greetingBannerUri,
            avatarFrameUri = avatarFrameUri,
            shortDescription = shortDesc,
            appearance = appearance,
            personality = personality,
            greetingMessage = greeting,
            habits = habits,
            likes = likes,
            dislikes = dislikes,
            age = age,
            birthDate = birthDate,
            knowledgeCards = knowledgeCardsStr,
            referenceImages = referenceImagesStr,
            tags = tagsList,
            voiceStyle = voiceStyle,
            isAdult = isAdult,
            author = author,
            rawJson = rawJson,
            communicationFormality = communicationFormality,
            startingRelationship = startingRelationship,
            customRelationship = customRelationship,
            initialRelationshipTitle = initialRelationshipTitle,
            initialRelationshipPercent = initialRelationshipPercent,
            relationshipBoardJson = relationshipBoardJson,
            useCustomSystemPrompt = useCustomSystemPrompt,
            customSystemPrompt = customSystemPrompt
        )
    }

    private fun firstNonBlank(obj: JSONObject, vararg keys: String): String {
        for (key in keys) {
            val value = obj.optString(key, "").trim()
            if (value.isNotBlank() && !value.equals("null", ignoreCase = true)) {
                return value
            }
        }
        return ""
    }

    private fun parseCatalogFallback(rawJson: String): StoreCatalog {
        val items = mutableListOf<StoreBotItem>()
        val cards = BoxJsonParser.extractBalancedCardObjects(rawJson)

        for (cardObj in cards) {
            try {
                BoxJsonParser.normalizeCardObject(cardObj)
                val dataObj = if (cardObj.has("data")) cardObj.optJSONObject("data") else cardObj
                if (dataObj != null) {
                    val item = extractStoreBotItem(dataObj, cardObj.toString())
                    if (item != null) items.add(item)
                }
            } catch (_: Exception) {}
        }

        return StoreCatalog(
            info = StoreInfo(ver = "1.0.0", characterNumber = items.size.toString()),
            characters = items
        )
    }
}
