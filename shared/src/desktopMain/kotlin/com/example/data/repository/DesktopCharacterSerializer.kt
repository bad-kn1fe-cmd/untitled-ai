package com.example.data.repository

import com.example.data.local.entity.CharacterEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object DesktopCharacterSerializer {

    fun exportToJsonObject(character: CharacterEntity): JSONObject {
        val avatarVal = DesktopImageStorage.fileToBase64DataUrl(character.avatarUri)
        val bannerVal = DesktopImageStorage.fileToBase64DataUrl(character.bannerUri)
        val greetingBannerVal = DesktopImageStorage.fileToBase64DataUrl(character.greetingBannerUri)
        val frameVal = DesktopImageStorage.fileToBase64DataUrl(character.avatarFrameUri)
        val refsOut = JSONArray()
        val rawRefs = try { JSONArray(character.referenceImages) } catch (_: Exception) { JSONArray() }
        for (i in 0 until rawRefs.length()) {
            val item = rawRefs.optString(i, "").trim()
            if (item.isNotBlank()) refsOut.put(DesktopImageStorage.fileToBase64DataUrl(item))
        }

        val data = JSONObject().apply {
            put("name", character.name)
            put("display_name", character.displayName)
            put("avatar_uri", avatarVal)
            put("short_description", character.shortDescription)
            put("appearance", character.appearance)
            put("personality", character.personality)
            put("greeting_message", character.greetingMessage)
            put("habits", character.habits)
            put("likes", character.likes)
            put("dislikes", character.dislikes)
            put("age", character.age)
            put("birth_date", character.birthDate)
            put("knowledge_cards", try { JSONArray(character.knowledgeCards) } catch (_: Exception) { JSONArray() })
            put("reference_images", refsOut)
            put("tags", try { JSONArray(character.tags) } catch (_: Exception) { JSONArray() })
            put("voice_style", character.voiceStyle)
            put("is_adult", character.isAdult)
            put("banner_uri", bannerVal)
            put("greeting_banner_uri", greetingBannerVal)
            put("communication_formality", character.communicationFormality)
            put("starting_relationship", character.startingRelationship)
            put("custom_relationship", character.customRelationship)
            put("initial_relationship_title", character.initialRelationshipTitle)
            put("initial_relationship_percent", character.initialRelationshipPercent)
            if (character.relationshipBoardJson.isNotBlank()) {
                put("relationship_board", try { JSONObject(character.relationshipBoardJson) } catch (_: Exception) { character.relationshipBoardJson })
            }
            put("avatar_frame", frameVal)
            put("by", character.author.ifBlank { "UntitledAI" })
            put("use_custom_system_prompt", character.useCustomSystemPrompt)
            if (character.customSystemPrompt.isNotBlank()) {
                put("custom_system_prompt", character.customSystemPrompt)
            }
        }
        return JSONObject().apply {
            put("spec", "untitled_ai_character_card")
            put("spec_version", "1.0")
            put("data", data)
        }
    }

    fun exportToJson(character: CharacterEntity): String = exportToJsonObject(character).toString(2)

    fun importFromFile(file: File): Result<CharacterEntity> {
        return try {
            val bytes = file.readBytes()
            val isPng = bytes.size >= 8 &&
                bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
                bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
            if (isPng) {
                val jsonText = LorebookSerializer.extractCharacterJsonFromPng(bytes)
                    ?: return Result.failure(IllegalArgumentException("No chara/ccv3 metadata found in PNG card"))
                val avatarPath = DesktopImageStorage.importLocalFile(file.absolutePath, "avatars") ?: ""
                importFromJson(jsonText).map { char ->
                    if (char.avatarUri.isBlank() || char.avatarUri.startsWith("drawable://")) {
                        char.copy(avatarUri = avatarPath)
                    } else {
                        char
                    }
                }
            } else {
                importFromJson(bytes.toString(Charsets.UTF_8))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun importFromJson(jsonString: String): Result<CharacterEntity> {
        return try {
            val root = JSONObject(jsonString.trim().removePrefix("\uFEFF"))
            BoxJsonParser.normalizeCardObject(root)
            val data = if (root.has("data") && root.optJSONObject("data") != null) {
                root.getJSONObject("data")
            } else {
                root
            }
            val name = data.optString("name", data.optString("char_name", "")).trim()
            if (name.isBlank()) {
                return Result.failure(IllegalArgumentException("Character 'name' field is required"))
            }
            val age = data.optInt("age", 18).coerceIn(1, 9999)
            val isAdult = if (data.has("is_adult")) data.optBoolean("is_adult", age >= 18) else age >= 18

            fun saveIfBase64(raw: String, subdir: String): String {
                if (raw.isBlank() || raw.equals("null", ignoreCase = true)) return ""
                return if (DesktopImageStorage.isBase64Image(raw)) {
                    DesktopImageStorage.saveBase64Image(raw, subdir) ?: raw
                } else {
                    raw
                }
            }

            val rawAvatar = firstNonBlank(data, "avatar_uri", "avatar_base64", "avatar")
            val finalAvatar = saveIfBase64(rawAvatar, "avatars").ifBlank { "drawable://untitled_logo_default" }
            val finalBanner = saveIfBase64(firstNonBlank(data, "banner_uri", "banner_base64", "banner_url", "banner"), "banners")
            val finalGreetingBanner = saveIfBase64(firstNonBlank(data, "greeting_banner_uri", "greeting_banner_base64", "greeting_banner"), "banners")
            val finalFrame = saveIfBase64(firstNonBlank(data, "avatar_frame_base64", "avatar_frame_uri", "avatar_frame", "frame_uri"), "frames")

            val refOut = JSONArray()
            val rawRefs = data.opt("reference_images")
            if (rawRefs is JSONArray) {
                for (i in 0 until rawRefs.length()) {
                    val saved = saveIfBase64(rawRefs.optString(i, ""), "references")
                    if (saved.isNotBlank()) refOut.put(saved)
                }
            }

            val tagsStr = when (val v = data.opt("tags")) {
                is JSONArray -> v.toString()
                is String -> try {
                    JSONArray(v).toString()
                } catch (_: Exception) {
                    val arr = JSONArray()
                    v.split(",", ";").map { it.trim() }.filter { it.isNotBlank() }.forEach { arr.put(it) }
                    arr.toString()
                }
                else -> "[]"
            }

            val knowledgeCardsStr = when (val v = data.opt("knowledge_cards")) {
                is JSONArray -> v.toString()
                is String -> v
                else -> "[]"
            }

            val shortDesc = data.optString("short_description", data.optString("description", "")).trim()
            var personality = data.optString("personality", "").trim()
            val scenario = data.optString("scenario", "").trim()
            if (scenario.isNotBlank() && !personality.contains(scenario)) {
                personality = if (personality.isBlank()) scenario else "$personality\n\n[Сценарий]: $scenario"
            }

            val boardJson = when {
                data.has("relationship_board") -> {
                    val b = data.get("relationship_board")
                    if (b is JSONObject) b.toString() else b.toString()
                }
                else -> data.optString("relationship_board_json", "")
            }

            Result.success(
                CharacterEntity(
                    name = name,
                    displayName = data.optString("display_name", "").trim(),
                    avatarUri = finalAvatar,
                    shortDescription = shortDesc,
                    appearance = data.optString("appearance", ""),
                    personality = personality,
                    greetingMessage = data.optString("greeting_message", data.optString("first_mes", "Привет!")).trim().ifBlank { "Привет!" },
                    habits = data.optString("habits", ""),
                    likes = data.optString("likes", ""),
                    dislikes = data.optString("dislikes", ""),
                    age = age,
                    birthDate = data.optString("birth_date", ""),
                    knowledgeCards = knowledgeCardsStr,
                    referenceImages = refOut.toString(),
                    tags = tagsStr,
                    voiceStyle = data.optString("voice_style", "natural"),
                    isAdult = isAdult,
                    startingRelationship = data.optString("starting_relationship", "strangers"),
                    customRelationship = data.optString("custom_relationship", ""),
                    initialRelationshipTitle = data.optString("initial_relationship_title", ""),
                    initialRelationshipPercent = data.optInt("initial_relationship_percent", -1),
                    bannerUri = finalBanner,
                    communicationFormality = data.optString("communication_formality", "adaptive"),
                    avatarFrameUri = finalFrame,
                    greetingBannerUri = finalGreetingBanner,
                    author = data.optString("by", data.optString("author", data.optString("creator", "UntitledAI"))).ifBlank { "UntitledAI" },
                    relationshipBoardJson = boardJson,
                    useCustomSystemPrompt = data.optBoolean("use_custom_system_prompt", false),
                    customSystemPrompt = data.optString("custom_system_prompt", "")
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun firstNonBlank(obj: JSONObject, vararg keys: String): String {
        for (k in keys) {
            val v = obj.optString(k, "").trim()
            if (v.isNotBlank() && !v.equals("null", ignoreCase = true)) return v
        }
        return ""
    }
}
