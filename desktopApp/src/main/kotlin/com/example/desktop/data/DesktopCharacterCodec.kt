package com.example.desktop.data

import com.example.data.local.entity.CharacterEntity
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure JVM JSON codec for character cards compatible with Android's CharacterSerializer format.
 */
object DesktopCharacterCodec {
    fun exportToJson(character: CharacterEntity): String {
        val root = JSONObject()
        root.put("spec", "persona_ai_card_v1")
        root.put("spec_version", "1.1.0")

        val data = JSONObject().apply {
            put("name", character.name)
            put("short_description", character.shortDescription)
            put("personality", character.personality)
            put("appearance", character.appearance)
            put("habits", character.habits)
            put("likes", character.likes)
            put("dislikes", character.dislikes)
            put("greeting_message", character.greetingMessage)
            put("age", character.age)
            put("birth_date", character.birthDate)
            put("voice_style", character.voiceStyle)
            put("is_adult", character.isAdult)
            put("starting_relationship", character.startingRelationship)
            put("custom_relationship", character.customRelationship)
            put("initial_relationship_title", character.initialRelationshipTitle)
            put("initial_relationship_percent", character.initialRelationshipPercent)
            put("communication_formality", character.communicationFormality)
            put("relationship_board_json", character.relationshipBoardJson)
            put("avatar_uri", character.avatarUri)
            put("banner_uri", character.bannerUri)
            put("greeting_banner_uri", character.greetingBannerUri)
            put("by", character.author.ifBlank { "UntitledAI" })
            put("tags", parseArrayOrEmpty(character.tags))
            put("knowledge_cards", parseArrayOrEmpty(character.knowledgeCards))
            put("reference_images", parseArrayOrEmpty(character.referenceImages))
        }
        root.put("data", data)
        return root.toString(2)
    }

    fun importFromJson(jsonString: String): Result<CharacterEntity> {
        return try {
            val root = JSONObject(jsonString)
            val data = root.optJSONObject("data") ?: root

            val name = data.optString("name", data.optString("char_name", "")).trim()
            if (name.isBlank()) {
                return Result.failure(IllegalArgumentException("Поле 'name' персонажа обязательно"))
            }

            val age = data.optInt("age", 18).coerceIn(1, 9999)
            val tagsStr = when (val v = data.opt("tags")) {
                is JSONArray -> v.toString()
                is String -> v.ifBlank { "[]" }
                else -> "[]"
            }
            val knowledgeStr = when (val v = data.opt("knowledge_cards")) {
                is JSONArray -> v.toString()
                is String -> v.ifBlank { "[]" }
                else -> "[]"
            }
            val refsStr = when (val v = data.opt("reference_images")) {
                is JSONArray -> v.toString()
                is String -> v.ifBlank { "[]" }
                else -> "[]"
            }

            val entity = CharacterEntity(
                name = name,
                avatarUri = data.optString("avatar_uri", ""),
                shortDescription = data.optString("short_description", data.optString("description", "")),
                personality = data.optString("personality", ""),
                appearance = data.optString("appearance", ""),
                referenceImages = refsStr,
                habits = data.optString("habits", ""),
                likes = data.optString("likes", ""),
                dislikes = data.optString("dislikes", ""),
                greetingMessage = data.optString("greeting_message", data.optString("first_mes", "")),
                age = age,
                birthDate = data.optString("birth_date", ""),
                knowledgeCards = knowledgeStr,
                tags = tagsStr,
                voiceStyle = data.optString("voice_style", "natural"),
                isAdult = true,
                startingRelationship = data.optString("starting_relationship", "strangers"),
                customRelationship = data.optString("custom_relationship", ""),
                initialRelationshipTitle = data.optString("initial_relationship_title", ""),
                initialRelationshipPercent = data.optInt("initial_relationship_percent", -1),
                bannerUri = data.optString("banner_uri", ""),
                communicationFormality = data.optString("communication_formality", "adaptive"),
                greetingBannerUri = data.optString("greeting_banner_uri", ""),
                author = data.optString("by", data.optString("creator", "UntitledAI")),
                relationshipBoardJson = data.optString("relationship_board_json", "")
            )
            Result.success(entity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseArrayOrEmpty(raw: String): JSONArray {
        return try {
            if (raw.isBlank()) JSONArray() else JSONArray(raw)
        } catch (_: Exception) {
            JSONArray()
        }
    }
}
