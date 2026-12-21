package com.example.data.repository

import android.content.Context
import com.example.data.local.entity.CharacterEntity
import com.example.util.ImageStorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object CharacterSerializer {

    /**
     * Serializes a CharacterEntity into a portable JSONObject (converting local images to Base64).
     */
    fun exportToJsonObject(character: CharacterEntity, context: Context? = null): JSONObject {
        val avatarBase64 = ImageStorageHelper.uriOrPathToBase64DataUrl(
            context = context,
            source = character.avatarUri,
            preserveTransparency = true,
            maxDimension = 1024
        )
        val bannerBase64 = ImageStorageHelper.uriOrPathToBase64DataUrl(
            context = context,
            source = character.bannerUri,
            preserveTransparency = false,
            maxDimension = 1280
        )
        val greetingBannerBase64 = ImageStorageHelper.uriOrPathToBase64DataUrl(
            context = context,
            source = character.greetingBannerUri,
            preserveTransparency = false,
            maxDimension = 1280
        )
        val frameBase64 = ImageStorageHelper.uriOrPathToBase64DataUrl(
            context = context,
            source = character.avatarFrameUri,
            preserveTransparency = true,
            maxDimension = 1024
        )
        val refImagesArray = encodeReferenceImagesSync(character.referenceImages, context)
        return buildCharacterCardJson(
            character = character,
            avatarValue = avatarBase64,
            bannerValue = bannerBase64,
            greetingBannerValue = greetingBannerBase64,
            frameValue = frameBase64,
            refImagesArray = refImagesArray
        )
    }

    /**
     * Async serializer that also resolves http(s) image URLs to Base64 off the main thread.
     */
    suspend fun exportToJsonObjectAsync(character: CharacterEntity, context: Context? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val avatarBase64 = ImageStorageHelper.resolveImageToBase64DataUrl(
                context = context,
                source = character.avatarUri,
                preserveTransparency = true,
                maxDimension = 1024
            )
            val bannerBase64 = ImageStorageHelper.resolveImageToBase64DataUrl(
                context = context,
                source = character.bannerUri,
                preserveTransparency = false,
                maxDimension = 1280
            )
            val greetingBannerBase64 = ImageStorageHelper.resolveImageToBase64DataUrl(
                context = context,
                source = character.greetingBannerUri,
                preserveTransparency = false,
                maxDimension = 1280
            )
            val frameBase64 = ImageStorageHelper.resolveImageToBase64DataUrl(
                context = context,
                source = character.avatarFrameUri,
                preserveTransparency = true,
                maxDimension = 1024
            )
            val refImagesArray = JSONArray()
            val rawRefs = try { JSONArray(character.referenceImages) } catch (_: Exception) { JSONArray() }
            for (i in 0 until rawRefs.length()) {
                val item = rawRefs.optString(i, "").trim()
                if (item.isNotBlank()) {
                    refImagesArray.put(
                        ImageStorageHelper.resolveImageToBase64DataUrl(
                            context = context,
                            source = item,
                            preserveTransparency = false,
                            maxDimension = 1280
                        )
                    )
                }
            }
            buildCharacterCardJson(
                character = character,
                avatarValue = avatarBase64,
                bannerValue = bannerBase64,
                greetingBannerValue = greetingBannerBase64,
                frameValue = frameBase64,
                refImagesArray = refImagesArray
            )
        }

    private fun encodeReferenceImagesSync(referenceImagesJson: String, context: Context?): JSONArray {
        val out = JSONArray()
        val raw = try { JSONArray(referenceImagesJson) } catch (_: Exception) { JSONArray() }
        for (i in 0 until raw.length()) {
            val item = raw.optString(i, "").trim()
            if (item.isNotBlank()) {
                out.put(
                    ImageStorageHelper.uriOrPathToBase64DataUrl(
                        context = context,
                        source = item,
                        preserveTransparency = false,
                        maxDimension = 1280
                    )
                )
            }
        }
        return out
    }

    private fun buildCharacterCardJson(
        character: CharacterEntity,
        avatarValue: String,
        bannerValue: String,
        greetingBannerValue: String,
        frameValue: String,
        refImagesArray: JSONArray
    ): JSONObject {
        val root = JSONObject()
        root.put("spec", "untitled_ai_character_card")
        root.put("spec_version", "1.0")

        val data = JSONObject()
        data.put("name", character.name)
        data.put("avatar_uri", avatarValue)
        data.put("short_description", character.shortDescription)
        data.put("appearance", character.appearance)
        data.put("personality", character.personality)
        data.put("greeting_message", character.greetingMessage)
        data.put("habits", character.habits)
        data.put("likes", character.likes)
        data.put("dislikes", character.dislikes)
        data.put("age", character.age)
        data.put("birth_date", character.birthDate)
        data.put("knowledge_cards", try { JSONArray(character.knowledgeCards) } catch (_: Exception) { JSONArray() })
        data.put("reference_images", refImagesArray)
        data.put("tags", try { JSONArray(character.tags) } catch (_: Exception) { JSONArray() })
        data.put("voice_style", character.voiceStyle)
        data.put("is_adult", character.isAdult)
        data.put("banner_uri", bannerValue)
        data.put("greeting_banner_uri", greetingBannerValue)
        data.put("communication_formality", character.communicationFormality)
        data.put("starting_relationship", character.startingRelationship)
        data.put("custom_relationship", character.customRelationship)
        data.put("initial_relationship_title", character.initialRelationshipTitle)
        data.put("initial_relationship_percent", character.initialRelationshipPercent)
        if (character.relationshipBoardJson.isNotBlank()) {
            data.put("relationship_board", try { JSONObject(character.relationshipBoardJson) } catch (_: Exception) { character.relationshipBoardJson })
        }

        data.put("avatar_frame", frameValue)
        data.put("avatar_frame_base64", frameValue)

        data.put("by", character.author.ifBlank { "UntitledAI" })
        data.put("use_custom_system_prompt", character.useCustomSystemPrompt)
        if (character.customSystemPrompt.isNotBlank()) {
            data.put("custom_system_prompt", character.customSystemPrompt)
        }

        root.put("data", data)
        return root
    }

    /**
     * Serializes a CharacterEntity to a portable JSON string.
     */
    fun exportToJson(character: CharacterEntity, context: Context? = null): String {
        return exportToJsonObject(character, context).toString(2)
    }

    suspend fun exportToJsonAsync(character: CharacterEntity, context: Context? = null): String {
        return exportToJsonObjectAsync(character, context).toString(2)
    }

    /**
     * Imports a CharacterEntity from JSON string.
     */
    fun importFromJson(jsonString: String, context: android.content.Context? = null): Result<CharacterEntity> {
        return try {
            val root = JSONObject(jsonString)
            BoxJsonParser.normalizeCardObject(root)
            val data = if (root.has("data") && root.optJSONObject("data") != null) {
                root.getJSONObject("data")
            } else {
                root // fallback to flat JSON
            }

            val name = data.optString("name", data.optString("char_name", "")).trim()
            if (name.isBlank()) {
                return Result.failure(IllegalArgumentException("Поле 'name' персонажа обязательно"))
            }

            val age = data.optInt("age", 18).coerceIn(1, 9999)
            val isAdult = if (data.has("is_adult")) data.optBoolean("is_adult", age >= 18) else (age >= 18)

            val knowledgeCardsStr = when {
                data.has("knowledge_cards") -> {
                    val v = data.get("knowledge_cards")
                    if (v is JSONArray) v.toString() else v.toString()
                }
                else -> "[]"
            }

            val rawRefImages = when {
                data.has("reference_images") -> {
                    val v = data.get("reference_images")
                    if (v is JSONArray) v.toString() else v.toString()
                }
                else -> "[]"
            }

            val referenceImagesStr = if (context != null && rawRefImages.isNotBlank() && rawRefImages != "[]") {
                try {
                    val arr = JSONArray(rawRefImages)
                    val cleanArr = JSONArray()
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i, "")
                        if (com.example.util.ImageStorageHelper.isBase64Image(item)) {
                            val saved = com.example.util.ImageStorageHelper.saveBase64ImageFile(context, item, "references")
                            cleanArr.put(saved ?: item)
                        } else if (item.isNotBlank()) {
                            cleanArr.put(item)
                        }
                    }
                    cleanArr.toString()
                } catch (_: Exception) {
                    rawRefImages
                }
            } else {
                rawRefImages
            }

            val tagsStr = when {
                data.has("tags") -> {
                    val v = data.get("tags")
                    if (v is JSONArray) {
                        v.toString()
                    } else if (v is String) {
                        try {
                            JSONArray(v).toString()
                        } catch (_: Exception) {
                            val arr = JSONArray()
                            v.split(",", ";").map { it.trim() }.filter { it.isNotBlank() }.forEach { arr.put(it) }
                            arr.toString()
                        }
                    } else {
                        "[]"
                    }
                }
                else -> "[]"
            }

            val author = data.optString("by", data.optString("author", data.optString("creator", "UntitledAI"))).ifBlank { "UntitledAI" }
            val rawAvatarUri = firstNonBlank(data, "avatar_uri", "avatar_base64", "avatar")
            val finalAvatarUri = when {
                rawAvatarUri.isBlank() || rawAvatarUri.equals("null", ignoreCase = true) -> {
                    "drawable://app_logo_black"
                }
                context != null && com.example.util.ImageStorageHelper.isBase64Image(rawAvatarUri) -> {
                    com.example.util.ImageStorageHelper.saveBase64ImageFile(context, rawAvatarUri, "avatars") ?: rawAvatarUri
                }
                else -> {
                    rawAvatarUri
                }
            }

            val rawBannerUri = firstNonBlank(data, "banner_uri", "banner_base64", "banner_url", "banner")
            val finalBannerUri = when {
                context != null && com.example.util.ImageStorageHelper.isBase64Image(rawBannerUri) -> {
                    com.example.util.ImageStorageHelper.saveBase64ImageFile(context, rawBannerUri, "banners") ?: rawBannerUri
                }
                else -> rawBannerUri
            }

            val rawGreetingBannerUri = firstNonBlank(
                data,
                "greeting_banner_uri",
                "greeting_banner_base64",
                "welcome_banner_uri",
                "greeting_banner_url",
                "greeting_banner"
            )
            val finalGreetingBannerUri = when {
                context != null && com.example.util.ImageStorageHelper.isBase64Image(rawGreetingBannerUri) -> {
                    com.example.util.ImageStorageHelper.saveBase64ImageFile(context, rawGreetingBannerUri, "banners") ?: rawGreetingBannerUri
                }
                else -> rawGreetingBannerUri
            }

            val rawFrameUri = firstNonBlank(data, "avatar_frame_base64", "avatar_frame_uri", "avatar_frame", "frame_uri")
            val finalFrameUri = when {
                rawFrameUri.isBlank() || rawFrameUri.equals("null", ignoreCase = true) -> ""
                context != null && com.example.util.ImageStorageHelper.isBase64Image(rawFrameUri) -> {
                    com.example.util.ImageStorageHelper.saveBase64ImageFile(context, rawFrameUri, "frames") ?: rawFrameUri
                }
                else -> rawFrameUri
            }

            val shortDesc = data.optString("short_description", data.optString("description", "")).trim()
            var personality = data.optString("personality", "").trim()
            val scenario = data.optString("scenario", "").trim()
            if (scenario.isNotBlank() && !personality.contains(scenario)) {
                personality = if (personality.isBlank()) scenario else "$personality\n\n[Сценарий]: $scenario"
            }

            val greeting = data.optString("greeting_message", data.optString("first_mes", "Привет!")).trim()

            val character = CharacterEntity(
                name = name,
                avatarUri = finalAvatarUri,
                shortDescription = shortDesc,
                appearance = data.optString("appearance", ""),
                personality = personality,
                greetingMessage = greeting.ifBlank { "Привет!" },
                habits = data.optString("habits", ""),
                likes = data.optString("likes", ""),
                dislikes = data.optString("dislikes", ""),
                age = age,
                birthDate = data.optString("birth_date", ""),
                knowledgeCards = knowledgeCardsStr,
                referenceImages = referenceImagesStr,
                tags = tagsStr,
                voiceStyle = data.optString("voice_style", "natural"),
                isAdult = isAdult,
                startingRelationship = data.optString("starting_relationship", "strangers"),
                customRelationship = data.optString("custom_relationship", ""),
                initialRelationshipTitle = data.optString("initial_relationship_title", ""),
                initialRelationshipPercent = data.optInt("initial_relationship_percent", -1),
                bannerUri = finalBannerUri,
                communicationFormality = data.optString("communication_formality", "adaptive"),
                avatarFrameUri = finalFrameUri,
                greetingBannerUri = finalGreetingBannerUri,
                author = author,
                relationshipBoardJson = when {
                    data.has("relationship_board") -> {
                        val b = data.get("relationship_board")
                        if (b is JSONObject) b.toString() else b.toString()
                    }
                    else -> data.optString("relationship_board_json", "")
                },
                useCustomSystemPrompt = data.optBoolean("use_custom_system_prompt", false),
                customSystemPrompt = data.optString("custom_system_prompt", "")
            )
            Result.success(character)
        } catch (e: Exception) {
            Result.failure(e)
        }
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
}
