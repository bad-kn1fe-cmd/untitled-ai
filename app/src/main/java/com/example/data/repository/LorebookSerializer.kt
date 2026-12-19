package com.example.data.repository

import android.util.Base64
import com.example.data.local.entity.LorebookEntity
import com.example.data.local.entity.LorebookEntryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

data class ParsedLorebook(
    val lorebook: LorebookEntity,
    val entries: List<LorebookEntryEntity>
)

object LorebookSerializer {

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    /**
     * Parses raw bytes (JSON, .lorebook, or PNG Character Card V2/V3 with embedded character_book).
     */
    fun parseBytes(bytes: ByteArray, fallbackName: String = "Imported Lorebook"): Result<ParsedLorebook> {
        if (bytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Пустой файл"))
        }

        // Check PNG signature: 89 50 4E 47 0D 0A 1A 0A
        if (bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte()
        ) {
            val jsonFromPng = extractCharacterJsonFromPng(bytes)
                ?: return Result.failure(IllegalArgumentException("В PNG-файле не найдены данные карточки персонажа (chara / ccv3)"))
            return parseJsonString(jsonFromPng, fallbackName)
        }

        val text = bytes.toString(StandardCharsets.UTF_8).trim()
        return parseJsonString(text, fallbackName)
    }

    /**
     * Parses a JSON string in SillyTavern World Info, Character Card V2/V3, NovelAI, Agnai/RisuAI, or Chub format.
     */
    fun parseJsonString(rawJson: String, fallbackName: String = "Imported Lorebook"): Result<ParsedLorebook> {
        val trimmed = rawJson.trim().removePrefix("\uFEFF")
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Пустой JSON"))
        }

        return try {
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                val entries = parseEntriesArray(arr)
                if (entries.isEmpty()) {
                    return Result.failure(IllegalArgumentException("Не найдено ни одной записи лорбука"))
                }
                Result.success(
                    ParsedLorebook(
                        lorebook = LorebookEntity(
                            name = fallbackName,
                            sourceFormat = "sillytavern"
                        ),
                        entries = entries
                    )
                )
            } else {
                val root = JSONObject(trimmed)
                parseRootJsonObject(root, fallbackName)
            }
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Ошибка разбора JSON: ${e.message ?: "некорректный формат"}"))
        }
    }

    private fun parseRootJsonObject(root: JSONObject, fallbackName: String): Result<ParsedLorebook> {
        // 1. Chub API wrapper: { "node": { "name": ..., "definition": ... } }
        if (root.has("node") && root.optJSONObject("node") != null) {
            val node = root.getJSONObject("node")
            val nodeName = node.optString("name", fallbackName).ifBlank { fallbackName }
            val nodeDesc = node.optString("description", "")
            val def = node.optJSONObject("definition")
            if (def != null) {
                val parsed = parseRootJsonObject(def, nodeName)
                return parsed.map {
                    it.copy(
                        lorebook = it.lorebook.copy(
                            name = it.lorebook.name.ifBlank { nodeName },
                            description = it.lorebook.description.ifBlank { nodeDesc },
                            sourceFormat = "chub"
                        )
                    )
                }
            }
        }

        // 2. Character Card V2/V3: data.character_book or character_book
        val dataObj = root.optJSONObject("data")
        val charBookObj = dataObj?.optJSONObject("character_book")
            ?: root.optJSONObject("character_book")
        if (charBookObj != null) {
            val charName = dataObj?.optString("name")?.ifBlank { null }
                ?: root.optString("name").ifBlank { null }
            val bookName = charBookObj.optString("name").ifBlank {
                if (charName != null) "$charName — Lorebook" else fallbackName
            }
            val parsed = parseSillyTavernLikeObject(charBookObj, bookName, "character_card_v2")
            return if (parsed.entries.isEmpty()) {
                Result.failure(IllegalArgumentException("В карточке персонажа пустой character_book"))
            } else {
                Result.success(parsed)
            }
        }

        // 3. NovelAI .lorebook format
        if (root.has("lorebookVersion") && root.has("entries")) {
            val parsed = parseNovelAiObject(root, fallbackName)
            return if (parsed.entries.isEmpty()) {
                Result.failure(IllegalArgumentException("Лорбук NovelAI не содержит записей"))
            } else {
                Result.success(parsed)
            }
        }

        // 4. Standard SillyTavern World Info / Agnai / RisuAI
        if (root.has("entries")) {
            val parsed = parseSillyTavernLikeObject(root, fallbackName, "sillytavern")
            return if (parsed.entries.isEmpty()) {
                Result.failure(IllegalArgumentException("Лорбук не содержит записей (entries пуст)"))
            } else {
                Result.success(parsed)
            }
        }

        return Result.failure(IllegalArgumentException("Неизвестный формат лорбука (не найден блок entries или character_book)"))
    }

    private fun parseSillyTavernLikeObject(
        obj: JSONObject,
        fallbackName: String,
        sourceFormat: String
    ): ParsedLorebook {
        val name = obj.optString("name").ifBlank { fallbackName }
        val description = obj.optString("description", "")
        val scanDepth = optIntMulti(obj, listOf("scanDepth", "scan_depth"), 6).coerceIn(1, 50)
        val tokenBudget = optIntMulti(obj, listOf("tokenBudget", "token_budget"), 1500).coerceAtLeast(0)
        val recursiveScanning = optBoolMulti(obj, listOf("recursiveScanning", "recursive_scanning"), false)
        val caseSensitive = optBoolMulti(obj, listOf("caseSensitive", "case_sensitive"), false)
        val matchWholeWords = optBoolMulti(obj, listOf("matchWholeWords", "match_whole_words"), false)

        val entriesList = when (val rawEntries = obj.opt("entries")) {
            is JSONArray -> parseEntriesArray(rawEntries)
            is JSONObject -> {
                val list = mutableListOf<LorebookEntryEntity>()
                val keysIter = rawEntries.keys()
                while (keysIter.hasNext()) {
                    val k = keysIter.next()
                    val entryObj = rawEntries.optJSONObject(k) ?: continue
                    list.add(parseEntryObject(entryObj, list.size))
                }
                list.sortedBy { it.insertionOrder }
            }
            else -> emptyList()
        }

        return ParsedLorebook(
            lorebook = LorebookEntity(
                name = name,
                description = description,
                scanDepth = scanDepth,
                tokenBudget = tokenBudget,
                recursiveScanning = recursiveScanning,
                caseSensitive = caseSensitive,
                matchWholeWords = matchWholeWords,
                sourceFormat = sourceFormat
            ),
            entries = entriesList
        )
    }

    private fun parseEntriesArray(arr: JSONArray): List<LorebookEntryEntity> {
        val list = mutableListOf<LorebookEntryEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(parseEntryObject(obj, i))
        }
        return list.sortedBy { it.insertionOrder }
    }

    private fun parseEntryObject(obj: JSONObject, index: Int): LorebookEntryEntity {
        val uid = optIntMulti(obj, listOf("uid", "id"), index)
        val comment = obj.optString("comment").ifBlank {
            obj.optString("name").ifBlank {
                obj.optString("displayName", "")
            }
        }
        val primaryKeys = extractKeysString(obj, listOf("key", "keys", "keywords"))
        val secondaryKeys = extractKeysString(obj, listOf("keysecondary", "secondary_keys", "secondaryKeys"))
        val content = obj.optString("content", "").ifBlank { obj.optString("text", "") }

        val isEnabled = when {
            obj.has("disable") -> !obj.optBoolean("disable", false)
            obj.has("enabled") -> obj.optBoolean("enabled", true)
            else -> true
        }
        val isConstant = optBoolMulti(obj, listOf("constant", "alwaysActive", "forceActivation"), false)
        val isSelective = optBoolMulti(obj, listOf("selective"), secondaryKeys.isNotBlank())
        val selectiveLogic = optIntMulti(obj, listOf("selectiveLogic", "selective_logic"), 0).coerceIn(0, 3)
        val order = optIntMulti(obj, listOf("order", "insertion_order", "insertorder", "priority"), 100)
        val depth = optIntMulti(obj, listOf("depth"), 4).coerceIn(0, 50)

        val useProbability = obj.optBoolean("useProbability", true)
        val probability = if (!useProbability) {
            100
        } else {
            optIntMulti(obj, listOf("probability"), 100).coerceIn(0, 100)
        }

        val useRegex = optBoolMulti(obj, listOf("use_regex", "useRegex"), false)
        val caseSensitive = when {
            obj.has("caseSensitive") && !obj.isNull("caseSensitive") -> obj.optBoolean("caseSensitive")
            obj.has("case_sensitive") && !obj.isNull("case_sensitive") -> obj.optBoolean("case_sensitive")
            else -> null
        }
        val matchWholeWords = when {
            obj.has("matchWholeWords") && !obj.isNull("matchWholeWords") -> obj.optBoolean("matchWholeWords")
            obj.has("match_whole_words") && !obj.isNull("match_whole_words") -> obj.optBoolean("match_whole_words")
            else -> null
        }

        val position = mapPosition(obj.opt("position"))

        return LorebookEntryEntity(
            uid = uid,
            name = comment.ifBlank { primaryKeys.substringBefore(",").trim().ifBlank { "Entry #${index + 1}" } },
            keys = primaryKeys,
            secondaryKeys = secondaryKeys,
            content = content,
            isEnabled = isEnabled,
            isConstant = isConstant,
            isSelective = isSelective,
            selectiveLogic = selectiveLogic,
            insertionOrder = order,
            position = position,
            depth = depth,
            probability = probability,
            useRegex = useRegex,
            caseSensitive = caseSensitive,
            matchWholeWords = matchWholeWords
        )
    }

    private fun parseNovelAiObject(root: JSONObject, fallbackName: String): ParsedLorebook {
        val settings = root.optJSONObject("settings")
        val name = root.optString("name").ifBlank { fallbackName }
        val entriesArr = root.optJSONArray("entries") ?: JSONArray()
        val entries = mutableListOf<LorebookEntryEntity>()
        for (i in 0 until entriesArr.length()) {
            val obj = entriesArr.optJSONObject(i) ?: continue
            val keys = extractKeysString(obj, listOf("keys"))
            val displayName = obj.optString("displayName", "")
            val text = obj.optString("text", "")
            val enabled = obj.optBoolean("enabled", true)
            val forceActivation = obj.optBoolean("forceActivation", false)
            val contextCfg = obj.optJSONObject("contextConfig")
            val budgetPriority = contextCfg?.optInt("budgetPriority", 400) ?: 400
            entries.add(
                LorebookEntryEntity(
                    uid = i,
                    name = displayName.ifBlank { keys.substringBefore(",").trim().ifBlank { "Entry #${i + 1}" } },
                    keys = keys,
                    content = text,
                    isEnabled = enabled,
                    isConstant = forceActivation,
                    insertionOrder = budgetPriority,
                    position = "before_char"
                )
            )
        }
        return ParsedLorebook(
            lorebook = LorebookEntity(
                name = name,
                scanDepth = settings?.optInt("searchRange", 6)?.coerceIn(1, 50) ?: 6,
                sourceFormat = "novelai"
            ),
            entries = entries
        )
    }

    private fun mapPosition(rawPos: Any?): String {
        return when (rawPos) {
            is Number -> when (rawPos.toInt()) {
                0 -> "before_char"
                1 -> "after_char"
                2 -> "top"
                3 -> "bottom"
                else -> "before_char"
            }
            is String -> when (rawPos.lowercase()) {
                "before_char", "beforechar", "0" -> "before_char"
                "after_char", "afterchar", "1" -> "after_char"
                "top", "before_an", "2" -> "top"
                "bottom", "after_an", "3", "at_depth", "4" -> "bottom"
                else -> "before_char"
            }
            else -> "before_char"
        }
    }

    private fun extractKeysString(obj: JSONObject, fieldNames: List<String>): String {
        for (name in fieldNames) {
            if (!obj.has(name) || obj.isNull(name)) continue
            val raw = obj.opt(name)
            when (raw) {
                is JSONArray -> {
                    val list = mutableListOf<String>()
                    for (i in 0 until raw.length()) {
                        val s = raw.optString(i, "").trim()
                        if (s.isNotBlank()) list.add(s)
                    }
                    if (list.isNotEmpty()) return list.joinToString(", ")
                }
                is String -> {
                    if (raw.isNotBlank()) return raw.trim()
                }
            }
        }
        return ""
    }

    private fun optIntMulti(obj: JSONObject, names: List<String>, default: Int): Int {
        for (name in names) {
            if (obj.has(name) && !obj.isNull(name)) {
                return obj.optInt(name, default)
            }
        }
        return default
    }

    private fun optBoolMulti(obj: JSONObject, names: List<String>, default: Boolean): Boolean {
        for (name in names) {
            if (obj.has(name) && !obj.isNull(name)) {
                return obj.optBoolean(name, default)
            }
        }
        return default
    }

    /**
     * Extracts base64-encoded Character Card V2/V3 JSON from PNG tEXt/iTXt chunks ('chara' or 'ccv3').
     */
    private fun extractCharacterJsonFromPng(pngBytes: ByteArray): String? {
        return try {
            val dis = DataInputStream(ByteArrayInputStream(pngBytes))
            val sig = ByteArray(8)
            dis.readFully(sig)

            var charaPayload: String? = null
            var ccv3Payload: String? = null

            while (dis.available() >= 12) {
                val length = dis.readInt()
                if (length < 0 || length > pngBytes.size) break
                val typeBytes = ByteArray(4)
                dis.readFully(typeBytes)
                val type = String(typeBytes, StandardCharsets.US_ASCII)
                val data = ByteArray(length)
                if (length > 0) dis.readFully(data)
                dis.readInt() // CRC

                if (type == "tEXt") {
                    val nullIdx = data.indexOf(0.toByte())
                    if (nullIdx > 0) {
                        val key = String(data, 0, nullIdx, StandardCharsets.ISO_8859_1)
                        val valueB64 = String(data, nullIdx + 1, data.size - nullIdx - 1, StandardCharsets.UTF_8)
                        if (key.equals("ccv3", ignoreCase = true)) {
                            ccv3Payload = String(Base64.decode(valueB64, Base64.DEFAULT), StandardCharsets.UTF_8)
                        } else if (key.equals("chara", ignoreCase = true)) {
                            charaPayload = String(Base64.decode(valueB64, Base64.DEFAULT), StandardCharsets.UTF_8)
                        }
                    }
                } else if (type == "iTXt") {
                    val nullIdx = data.indexOf(0.toByte())
                    if (nullIdx > 0) {
                        val key = String(data, 0, nullIdx, StandardCharsets.UTF_8)
                        if (key.equals("ccv3", ignoreCase = true) || key.equals("chara", ignoreCase = true)) {
                            // iTXt: keyword \0 compressionFlag(1) compressionMethod(1) langTag \0 translatedKeyword \0 text
                            var pos = nullIdx + 3
                            while (pos < data.size && data[pos] != 0.toByte()) pos++
                            pos++
                            while (pos < data.size && data[pos] != 0.toByte()) pos++
                            pos++
                            if (pos < data.size) {
                                val valueB64 = String(data, pos, data.size - pos, StandardCharsets.UTF_8).trim()
                                val decoded = try {
                                    String(Base64.decode(valueB64, Base64.DEFAULT), StandardCharsets.UTF_8)
                                } catch (_: Exception) {
                                    valueB64
                                }
                                if (key.equals("ccv3", ignoreCase = true)) ccv3Payload = decoded else charaPayload = decoded
                            }
                        }
                    }
                } else if (type == "IEND") {
                    break
                }
            }
            ccv3Payload ?: charaPayload
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Imports a lorebook from a URL (Chub.ai, GitHub Raw, Rentry, direct JSON/PNG links).
     */
    suspend fun importFromUrl(rawUrl: String): Result<ParsedLorebook> = withContext(Dispatchers.IO) {
        val cleanUrl = rawUrl.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("Некорректная ссылка (должна начинаться с http:// или https://)"))
        }

        // Normalize GitHub blob -> raw, Rentry -> /raw, Chub.ai -> API gateway
        val chubMatch = Regex("""(?:https?://)?(?:www\.)?(?:chub\.ai|characterhub\.org)/lorebooks/([^/?#]+/[^/?#]+)""", RegexOption.IGNORE_CASE)
            .find(cleanUrl)

        val candidateUrls = mutableListOf<String>()
        if (chubMatch != null) {
            val slug = chubMatch.groupValues[1]
            candidateUrls.add("https://gateway.chub.ai/api/lorebooks/$slug?full=true")
            candidateUrls.add("https://api.chub.ai/api/lorebooks/$slug?full=true")
        } else if (cleanUrl.contains("github.com/") && cleanUrl.contains("/blob/")) {
            val rawGh = cleanUrl
                .replace("github.com/", "raw.githubusercontent.com/")
                .replace("/blob/", "/")
            candidateUrls.add(rawGh)
        } else if ((cleanUrl.contains("rentry.co/") || cleanUrl.contains("rentry.org/")) && !cleanUrl.endsWith("/raw")) {
            candidateUrls.add("${cleanUrl.trimEnd('/')}/raw")
        } else {
            candidateUrls.add(cleanUrl)
        }

        var lastError: String? = null
        for (url in candidateUrls) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                    .header("Accept", "application/json, text/plain, */*")
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    val bytes = resp.body?.bytes() ?: ByteArray(0)
                    val contentType = resp.header("Content-Type", "") ?: ""
                    val preview = bytes.take(200).toByteArray().toString(StandardCharsets.UTF_8).trim()

                    if (!resp.isSuccessful) {
                        lastError = if (resp.code == 403 || preview.startsWith("<!DOCTYPE") || preview.startsWith("<html")) {
                            "Сайт вернул защиту Cloudflare/403. Скачай JSON лорбука вручную через браузер и импортируй через «Из файла»."
                        } else {
                            "HTTP ${resp.code}: не удалось загрузить лорбук"
                        }
                        return@use
                    }

                    if (contentType.contains("text/html") || preview.startsWith("<!DOCTYPE") || preview.startsWith("<html")) {
                        lastError = "По ссылке открылась HTML-страница (возможно защита Cloudflare), а не JSON. Скачай файл в браузере и импортируй его."
                        return@use
                    }

                    val fallback = cleanUrl.substringAfterLast("/").substringBefore("?").ifBlank { "URL Lorebook" }
                    val parsed = parseBytes(bytes, fallback)
                    if (parsed.isSuccess) {
                        return@withContext if (chubMatch != null) {
                            parsed.map { it.copy(lorebook = it.lorebook.copy(sourceFormat = "chub")) }
                        } else {
                            parsed
                        }
                    } else {
                        lastError = parsed.exceptionOrNull()?.message
                    }
                }
            } catch (e: Exception) {
                lastError = e.message ?: "Ошибка сети"
            }
        }

        Result.failure(Exception(lastError ?: "Не удалось импортировать лорбук по ссылке"))
    }

    /**
     * Exports a lorebook + entries to standard SillyTavern World Info JSON format.
     */
    fun exportToSillyTavernJson(lorebook: LorebookEntity, entries: List<LorebookEntryEntity>): String {
        val root = JSONObject()
        root.put("name", lorebook.name)
        root.put("description", lorebook.description)
        root.put("scanDepth", lorebook.scanDepth)
        root.put("tokenBudget", lorebook.tokenBudget)
        root.put("recursiveScanning", lorebook.recursiveScanning)
        root.put("caseSensitive", lorebook.caseSensitive)
        root.put("matchWholeWords", lorebook.matchWholeWords)

        val entriesObj = JSONObject()
        entries.forEachIndexed { idx, entry ->
            val eObj = JSONObject()
            val uid = if (entry.uid > 0 || idx == 0) entry.uid else idx
            eObj.put("uid", uid)

            val keysArr = JSONArray()
            entry.keys.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { keysArr.put(it) }
            eObj.put("key", keysArr)

            val secArr = JSONArray()
            entry.secondaryKeys.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { secArr.put(it) }
            eObj.put("keysecondary", secArr)

            eObj.put("comment", entry.name)
            eObj.put("content", entry.content)
            eObj.put("constant", entry.isConstant)
            eObj.put("selective", entry.isSelective)
            eObj.put("selectiveLogic", entry.selectiveLogic)
            eObj.put("order", entry.insertionOrder)
            eObj.put("position", when (entry.position) {
                "after_char" -> 1
                "top" -> 2
                "bottom" -> 3
                else -> 0
            })
            eObj.put("depth", entry.depth)
            eObj.put("disable", !entry.isEnabled)
            eObj.put("probability", entry.probability)
            eObj.put("useProbability", entry.probability < 100)
            eObj.put("use_regex", entry.useRegex)
            if (entry.caseSensitive != null) eObj.put("caseSensitive", entry.caseSensitive)
            if (entry.matchWholeWords != null) eObj.put("matchWholeWords", entry.matchWholeWords)

            entriesObj.put(idx.toString(), eObj)
        }
        root.put("entries", entriesObj)
        return root.toString(2)
    }
}
