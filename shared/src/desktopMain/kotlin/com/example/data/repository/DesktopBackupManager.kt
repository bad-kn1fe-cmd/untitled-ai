package com.example.data.repository

import com.example.data.local.DesktopDatabase
import com.example.data.local.entity.*
import com.example.data.settings.DesktopPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupSummary(
    val characters: Int,
    val chats: Int,
    val messages: Int,
    val lorebooks: Int,
    val personas: Int,
    val stories: Int,
    val providers: Int
)

class DesktopBackupManager(
    private val db: DesktopDatabase,
    private val prefs: DesktopPreferencesRepository
) {
    suspend fun exportBackupJson(
        targetFile: File,
        includeProviders: Boolean = true,
        includeSettings: Boolean = true
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        try {
            val characters = db.characterDao.getAllCharactersList()
            val chats = db.getAllChatsSnapshot()
            val messages = db.getAllMessagesSnapshot()
            val lorebooks = db.lorebookDao.getAllLorebooksList()
            val entries = db.getAllLorebookEntriesSnapshot()
            val links = db.getAllLorebookLinksSnapshot()
            val personas = db.getAllPersonasSnapshot()
            val stories = db.storyDao.getAllStoriesList()
            val summaries = db.getAllSummariesSnapshot()
            val relationships = db.getAllRelationshipsSnapshot()
            val providers = if (includeProviders) db.aiProviderDao.getAllProfilesList() else emptyList()

            val root = JSONObject().apply {
                put("format", "untitled_ai_desktop_backup")
                put("version", 1)
                put("exportedAt", System.currentTimeMillis())
                put("characters", JSONArray().apply { characters.forEach { put(charToJson(it)) } })
                put("chats", JSONArray().apply { chats.forEach { put(chatToJson(it)) } })
                put("messages", JSONArray().apply { messages.forEach { put(msgToJson(it)) } })
                put("lorebooks", JSONArray().apply { lorebooks.forEach { put(lbToJson(it)) } })
                put("lorebook_entries", JSONArray().apply { entries.forEach { put(lbEntryToJson(it)) } })
                put("lorebook_links", JSONArray().apply { links.forEach { put(lbLinkToJson(it)) } })
                put("personas", JSONArray().apply { personas.forEach { put(personaToJson(it)) } })
                put("stories", JSONArray().apply { stories.forEach { put(storyToJson(it)) } })
                put("summaries", JSONArray().apply { summaries.forEach { put(summaryToJson(it)) } })
                put("relationships", JSONArray().apply { relationships.forEach { put(relToJson(it)) } })
                if (includeProviders) {
                    put("providers", JSONArray().apply { providers.forEach { put(providerToJson(it)) } })
                }
                if (includeSettings) {
                    put("settings", prefs.exportToJson())
                }
            }

            targetFile.parentFile?.mkdirs()
            if (targetFile.extension.equals("zip", ignoreCase = true)) {
                ZipOutputStream(targetFile.outputStream()).use { zos ->
                    zos.putNextEntry(ZipEntry("backup.json"))
                    zos.write(root.toString(2).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
            } else {
                targetFile.writeText(root.toString(2), Charsets.UTF_8)
            }

            Result.success(
                BackupSummary(characters.size, chats.size, messages.size, lorebooks.size, personas.size, stories.size, providers.size)
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importBackup(file: File): Result<BackupSummary> = withContext(Dispatchers.IO) {
        try {
            val jsonText = if (file.extension.equals("zip", ignoreCase = true)) {
                var found: String? = null
                ZipInputStream(file.inputStream()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (entry.name.endsWith(".json", ignoreCase = true)) {
                            found = zis.readBytes().toString(Charsets.UTF_8)
                            break
                        }
                        entry = zis.nextEntry
                    }
                }
                found ?: return@withContext Result.failure(IllegalArgumentException("No JSON backup found in ZIP archive"))
            } else {
                file.readText(Charsets.UTF_8)
            }

            val root = JSONObject(jsonText.trim().removePrefix("\uFEFF"))
            val charMap = mutableMapOf<Long, Long>()
            val chatMap = mutableMapOf<Long, Long>()
            val lbMap = mutableMapOf<Long, Long>()
            val personaMap = mutableMapOf<Long, Long>()
            val providerMap = mutableMapOf<Long, Long>()

            val providersArr = root.optJSONArray("providers") ?: JSONArray()
            for (i in 0 until providersArr.length()) {
                val o = providersArr.getJSONObject(i)
                val oldId = o.optLong("id", 0L)
                val newId = db.aiProviderDao.insertProfile(providerFromJson(o))
                if (oldId > 0) providerMap[oldId] = newId
            }

            val personasArr = root.optJSONArray("personas") ?: JSONArray()
            for (i in 0 until personasArr.length()) {
                val o = personasArr.getJSONObject(i)
                val oldId = o.optLong("id", 0L)
                val newId = db.userPersonaDao.insertPersona(personaFromJson(o))
                if (oldId > 0) personaMap[oldId] = newId
            }

            val charsArr = root.optJSONArray("characters") ?: JSONArray()
            for (i in 0 until charsArr.length()) {
                val o = charsArr.getJSONObject(i)
                val oldId = o.optLong("id", 0L)
                val newId = db.characterDao.insertCharacter(charFromJson(o))
                if (oldId > 0) charMap[oldId] = newId
            }

            val chatsArr = root.optJSONArray("chats") ?: JSONArray()
            for (i in 0 until chatsArr.length()) {
                val o = chatsArr.getJSONObject(i)
                val oldId = o.optLong("id", 0L)
                val oldCharId = o.optLong("characterId", 0L)
                val mappedCharId = charMap[oldCharId] ?: continue
                val oldProvId = if (o.has("providerProfileId") && !o.isNull("providerProfileId")) o.optLong("providerProfileId") else null
                val oldPersonaId = if (o.has("personaId") && !o.isNull("personaId")) o.optLong("personaId") else null
                val newId = db.chatDao.insertChat(
                    chatFromJson(o, mappedCharId, oldProvId?.let { providerMap[it] }, oldPersonaId?.let { personaMap[it] })
                )
                if (oldId > 0) chatMap[oldId] = newId
            }

            val msgsArr = root.optJSONArray("messages") ?: JSONArray()
            val msgsToInsert = mutableListOf<MessageEntity>()
            for (i in 0 until msgsArr.length()) {
                val o = msgsArr.getJSONObject(i)
                val mappedChat = chatMap[o.optLong("chatId", 0L)] ?: continue
                msgsToInsert.add(msgFromJson(o, mappedChat))
            }
            if (msgsToInsert.isNotEmpty()) db.messageDao.insertMessages(msgsToInsert)

            val lbsArr = root.optJSONArray("lorebooks") ?: JSONArray()
            for (i in 0 until lbsArr.length()) {
                val o = lbsArr.getJSONObject(i)
                val oldId = o.optLong("id", 0L)
                val newId = db.lorebookDao.insertLorebook(lbFromJson(o))
                if (oldId > 0) lbMap[oldId] = newId
            }

            val lbEntriesArr = root.optJSONArray("lorebook_entries") ?: JSONArray()
            val entriesToInsert = mutableListOf<LorebookEntryEntity>()
            for (i in 0 until lbEntriesArr.length()) {
                val o = lbEntriesArr.getJSONObject(i)
                val mappedLb = lbMap[o.optLong("lorebookId", 0L)] ?: continue
                entriesToInsert.add(lbEntryFromJson(o, mappedLb))
            }
            if (entriesToInsert.isNotEmpty()) db.lorebookDao.insertEntries(entriesToInsert)

            val lbLinksArr = root.optJSONArray("lorebook_links") ?: JSONArray()
            for (i in 0 until lbLinksArr.length()) {
                val o = lbLinksArr.getJSONObject(i)
                val mappedLb = lbMap[o.optLong("lorebookId", 0L)] ?: continue
                val cId = if (o.has("characterId") && !o.isNull("characterId")) charMap[o.optLong("characterId")] else null
                val chId = if (o.has("chatId") && !o.isNull("chatId")) chatMap[o.optLong("chatId")] else null
                if (cId != null || chId != null) {
                    db.lorebookDao.insertLink(LorebookLinkEntity(lorebookId = mappedLb, characterId = cId, chatId = chId))
                }
            }

            val storiesArr = root.optJSONArray("stories") ?: JSONArray()
            for (i in 0 until storiesArr.length()) {
                db.storyDao.insertStory(storyFromJson(storiesArr.getJSONObject(i)))
            }

            val sumsArr = root.optJSONArray("summaries") ?: JSONArray()
            for (i in 0 until sumsArr.length()) {
                val o = sumsArr.getJSONObject(i)
                val mappedChat = chatMap[o.optLong("chatId", 0L)] ?: continue
                db.summaryDao.insertSummary(summaryFromJson(o, mappedChat))
            }

            val relsArr = root.optJSONArray("relationships") ?: JSONArray()
            for (i in 0 until relsArr.length()) {
                val o = relsArr.getJSONObject(i)
                val mappedChat = chatMap[o.optLong("chatId", 0L)] ?: continue
                db.relationshipDao.insertRelationshipTable(relFromJson(o, mappedChat))
            }

            root.optJSONObject("settings")?.let { prefs.importFromJson(it) }

            Result.success(
                BackupSummary(charsArr.length(), chatMap.size, msgsToInsert.size, lbMap.size, personasArr.length(), storiesArr.length(), providersArr.length())
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun charToJson(c: CharacterEntity) = JSONObject().apply {
        put("id", c.id); put("name", c.name); put("displayName", c.displayName); put("avatarUri", c.avatarUri)
        put("shortDescription", c.shortDescription); put("personality", c.personality); put("appearance", c.appearance)
        put("referenceImages", c.referenceImages); put("habits", c.habits); put("likes", c.likes); put("dislikes", c.dislikes)
        put("greetingMessage", c.greetingMessage); put("age", c.age); put("birthDate", c.birthDate)
        put("knowledgeCards", c.knowledgeCards); put("tags", c.tags); put("voiceStyle", c.voiceStyle)
        put("isAdult", c.isAdult); put("startingRelationship", c.startingRelationship)
        put("customRelationship", c.customRelationship); put("initialRelationshipTitle", c.initialRelationshipTitle)
        put("initialRelationshipPercent", c.initialRelationshipPercent); put("bannerUri", c.bannerUri)
        put("communicationFormality", c.communicationFormality); put("avatarFrameUri", c.avatarFrameUri)
        put("greetingBannerUri", c.greetingBannerUri); put("isPinned", c.isPinned); put("isArchived", c.isArchived)
        put("isHidden", c.isHidden); put("lastInteractedAt", c.lastInteractedAt); put("createdAt", c.createdAt)
        put("author", c.author); put("relationshipBoardJson", c.relationshipBoardJson)
        put("useCustomSystemPrompt", c.useCustomSystemPrompt); put("customSystemPrompt", c.customSystemPrompt)
    }

    private fun charFromJson(o: JSONObject) = CharacterEntity(
        id = 0, name = o.optString("name", "Unnamed"), displayName = o.optString("displayName", ""),
        avatarUri = o.optString("avatarUri", ""), shortDescription = o.optString("shortDescription", ""),
        personality = o.optString("personality", ""), appearance = o.optString("appearance", ""),
        referenceImages = o.optString("referenceImages", "[]"), habits = o.optString("habits", ""),
        likes = o.optString("likes", ""), dislikes = o.optString("dislikes", ""),
        greetingMessage = o.optString("greetingMessage", ""), age = o.optInt("age", 18),
        birthDate = o.optString("birthDate", ""), knowledgeCards = o.optString("knowledgeCards", "[]"),
        tags = o.optString("tags", "[]"), voiceStyle = o.optString("voiceStyle", "natural"),
        isAdult = o.optBoolean("isAdult", true), startingRelationship = o.optString("startingRelationship", "strangers"),
        customRelationship = o.optString("customRelationship", ""), initialRelationshipTitle = o.optString("initialRelationshipTitle", ""),
        initialRelationshipPercent = o.optInt("initialRelationshipPercent", -1), bannerUri = o.optString("bannerUri", ""),
        communicationFormality = o.optString("communicationFormality", "adaptive"), avatarFrameUri = o.optString("avatarFrameUri", ""),
        greetingBannerUri = o.optString("greetingBannerUri", ""), isPinned = o.optBoolean("isPinned", false),
        isArchived = o.optBoolean("isArchived", false), isHidden = o.optBoolean("isHidden", false),
        lastInteractedAt = o.optLong("lastInteractedAt", 0L), createdAt = o.optLong("createdAt", System.currentTimeMillis()),
        author = o.optString("author", "UntitledAI"), relationshipBoardJson = o.optString("relationshipBoardJson", ""),
        useCustomSystemPrompt = o.optBoolean("useCustomSystemPrompt", false), customSystemPrompt = o.optString("customSystemPrompt", "")
    )

    private fun chatToJson(c: ChatEntity) = JSONObject().apply {
        put("id", c.id); put("characterId", c.characterId); put("title", c.title)
        put("relationshipType", c.relationshipType); put("customRelationship", c.customRelationship)
        put("formalityDistance", c.formalityDistance); put("isNsfwEnabled", c.isNsfwEnabled)
        put("isTextingMode", c.isTextingMode); put("isPinned", c.isPinned); put("isArchived", c.isArchived)
        put("providerProfileId", c.providerProfileId ?: JSONObject.NULL); put("personaId", c.personaId ?: JSONObject.NULL)
        put("draftText", c.draftText); put("notes", c.notes); put("summaryFrequency", c.summaryFrequency)
        put("roleplayMode", c.roleplayMode); put("responseLength", c.responseLength); put("atmosphere", c.atmosphere)
        put("createdAt", c.createdAt); put("updatedAt", c.updatedAt)
    }

    private fun chatFromJson(o: JSONObject, characterId: Long, providerId: Long?, personaId: Long?) = ChatEntity(
        id = 0, characterId = characterId, title = o.optString("title", "Chat"),
        relationshipType = o.optString("relationshipType", "strangers"), customRelationship = o.optString("customRelationship", ""),
        formalityDistance = o.optString("formalityDistance", "informal"), isNsfwEnabled = o.optBoolean("isNsfwEnabled", false),
        isTextingMode = o.optBoolean("isTextingMode", false), isPinned = o.optBoolean("isPinned", false),
        isArchived = o.optBoolean("isArchived", false), providerProfileId = providerId, personaId = personaId,
        draftText = o.optString("draftText", ""), notes = o.optString("notes", ""),
        summaryFrequency = o.optInt("summaryFrequency", 18), roleplayMode = o.optString("roleplayMode", "medium"),
        responseLength = o.optString("responseLength", "medium"), atmosphere = o.optString("atmosphere", "default"),
        createdAt = o.optLong("createdAt", System.currentTimeMillis()), updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
    )

    private fun msgToJson(m: MessageEntity) = JSONObject().apply {
        put("chatId", m.chatId); put("sender", m.sender); put("content", m.content)
        put("imageUrl", m.imageUrl ?: JSONObject.NULL); put("imagePrompt", m.imagePrompt ?: JSONObject.NULL)
        put("internalReasoning", m.internalReasoning ?: JSONObject.NULL); put("isChunked", m.isChunked)
        put("isTextingMode", m.isTextingMode); put("variantsJson", m.variantsJson ?: JSONObject.NULL)
        put("currentVariantIndex", m.currentVariantIndex); put("reaction", m.reaction ?: JSONObject.NULL)
        put("timestamp", m.timestamp)
    }

    private fun msgFromJson(o: JSONObject, chatId: Long) = MessageEntity(
        id = 0, chatId = chatId, sender = o.optString("sender", "user"), content = o.optString("content", ""),
        imageUrl = o.optString("imageUrl", "").takeIf { it.isNotBlank() && it != "null" },
        imagePrompt = o.optString("imagePrompt", "").takeIf { it.isNotBlank() && it != "null" },
        internalReasoning = o.optString("internalReasoning", "").takeIf { it.isNotBlank() && it != "null" },
        isChunked = o.optBoolean("isChunked", false), isTextingMode = o.optBoolean("isTextingMode", false),
        variantsJson = o.optString("variantsJson", "").takeIf { it.isNotBlank() && it != "null" },
        currentVariantIndex = o.optInt("currentVariantIndex", 0),
        reaction = o.optString("reaction", "").takeIf { it.isNotBlank() && it != "null" },
        timestamp = o.optLong("timestamp", System.currentTimeMillis())
    )

    private fun lbToJson(l: LorebookEntity) = JSONObject().apply {
        put("id", l.id); put("name", l.name); put("description", l.description)
        put("scanDepth", l.scanDepth); put("tokenBudget", l.tokenBudget); put("recursiveScanning", l.recursiveScanning)
        put("caseSensitive", l.caseSensitive); put("matchWholeWords", l.matchWholeWords)
        put("isGlobal", l.isGlobal); put("isEnabled", l.isEnabled); put("sourceFormat", l.sourceFormat)
    }

    private fun lbFromJson(o: JSONObject) = LorebookEntity(
        id = 0, name = o.optString("name", "Lorebook"), description = o.optString("description", ""),
        scanDepth = o.optInt("scanDepth", 6), tokenBudget = o.optInt("tokenBudget", 1500),
        recursiveScanning = o.optBoolean("recursiveScanning", false), caseSensitive = o.optBoolean("caseSensitive", false),
        matchWholeWords = o.optBoolean("matchWholeWords", false), isGlobal = o.optBoolean("isGlobal", false),
        isEnabled = o.optBoolean("isEnabled", true), sourceFormat = o.optString("sourceFormat", "native")
    )

    private fun lbEntryToJson(e: LorebookEntryEntity) = JSONObject().apply {
        put("lorebookId", e.lorebookId); put("uid", e.uid); put("name", e.name); put("keys", e.keys)
        put("secondaryKeys", e.secondaryKeys); put("content", e.content); put("isEnabled", e.isEnabled)
        put("isConstant", e.isConstant); put("isSelective", e.isSelective); put("selectiveLogic", e.selectiveLogic)
        put("insertionOrder", e.insertionOrder); put("position", e.position); put("depth", e.depth)
        put("probability", e.probability); put("useRegex", e.useRegex)
    }

    private fun lbEntryFromJson(o: JSONObject, lorebookId: Long) = LorebookEntryEntity(
        id = 0, lorebookId = lorebookId, uid = o.optInt("uid", 0), name = o.optString("name", ""),
        keys = o.optString("keys", ""), secondaryKeys = o.optString("secondaryKeys", ""),
        content = o.optString("content", ""), isEnabled = o.optBoolean("isEnabled", true),
        isConstant = o.optBoolean("isConstant", false), isSelective = o.optBoolean("isSelective", false),
        selectiveLogic = o.optInt("selectiveLogic", 0), insertionOrder = o.optInt("insertionOrder", 100),
        position = o.optString("position", "before_char"), depth = o.optInt("depth", 4),
        probability = o.optInt("probability", 100), useRegex = o.optBoolean("useRegex", false)
    )

    private fun lbLinkToJson(l: LorebookLinkEntity) = JSONObject().apply {
        put("lorebookId", l.lorebookId)
        put("characterId", l.characterId ?: JSONObject.NULL)
        put("chatId", l.chatId ?: JSONObject.NULL)
    }

    private fun personaToJson(p: UserPersonaEntity) = JSONObject().apply {
        put("id", p.id); put("name", p.name); put("avatarUri", p.avatarUri)
        put("shortDescription", p.shortDescription); put("personality", p.personality); put("appearance", p.appearance)
        put("habits", p.habits); put("likes", p.likes); put("dislikes", p.dislikes)
        put("age", p.age); put("gender", p.gender); put("isSelected", p.isSelected)
    }

    private fun personaFromJson(o: JSONObject) = UserPersonaEntity(
        id = 0, name = o.optString("name", "Player"), avatarUri = o.optString("avatarUri", ""),
        shortDescription = o.optString("shortDescription", ""), personality = o.optString("personality", ""),
        appearance = o.optString("appearance", ""), habits = o.optString("habits", ""),
        likes = o.optString("likes", ""), dislikes = o.optString("dislikes", ""),
        age = o.optInt("age", 20), gender = o.optString("gender", ""), isSelected = o.optBoolean("isSelected", false)
    )

    private fun storyToJson(s: StoryEntity) = JSONObject().apply {
        put("title", s.title); put("shortDescription", s.shortDescription); put("lore", s.lore)
        put("worldRules", s.worldRules); put("characterIdsJson", s.characterIdsJson); put("coverUri", s.coverUri)
        put("tags", s.tags); put("customSystemPrompt", s.customSystemPrompt)
        put("isPinned", s.isPinned); put("isArchived", s.isArchived)
    }

    private fun storyFromJson(o: JSONObject) = StoryEntity(
        id = 0, title = o.optString("title", "Story"), shortDescription = o.optString("shortDescription", ""),
        lore = o.optString("lore", ""), worldRules = o.optString("worldRules", ""),
        characterIdsJson = o.optString("characterIdsJson", "[]"), coverUri = o.optString("coverUri", ""),
        tags = o.optString("tags", "[]"), customSystemPrompt = o.optString("customSystemPrompt", ""),
        isPinned = o.optBoolean("isPinned", false), isArchived = o.optBoolean("isArchived", false)
    )

    private fun summaryToJson(s: SummaryEntity) = JSONObject().apply {
        put("chatId", s.chatId); put("messageRange", s.messageRange); put("summaryText", s.summaryText); put("timestamp", s.timestamp)
    }

    private fun summaryFromJson(o: JSONObject, chatId: Long) = SummaryEntity(
        id = 0, chatId = chatId, messageRange = o.optString("messageRange", ""),
        summaryText = o.optString("summaryText", ""), timestamp = o.optLong("timestamp", System.currentTimeMillis())
    )

    private fun relToJson(r: RelationshipTableEntity) = JSONObject().apply {
        put("chatId", r.chatId); put("status", r.status); put("trustScore", r.trustScore); put("mood", r.mood)
        put("keyEvents", r.keyEvents); put("openPlotThreads", r.openPlotThreads); put("boardJson", r.boardJson); put("timestamp", r.timestamp)
    }

    private fun relFromJson(o: JSONObject, chatId: Long) = RelationshipTableEntity(
        id = 0, chatId = chatId, status = o.optString("status", "Незнакомцы"), trustScore = o.optInt("trustScore", 10),
        mood = o.optString("mood", "Нейтральное"), keyEvents = o.optString("keyEvents", "[]"),
        openPlotThreads = o.optString("openPlotThreads", "[]"), boardJson = o.optString("boardJson", ""),
        timestamp = o.optLong("timestamp", System.currentTimeMillis())
    )

    private fun providerToJson(p: AiProviderProfileEntity) = JSONObject().apply {
        put("id", p.id); put("name", p.name); put("providerType", p.providerType); put("baseUrl", p.baseUrl)
        put("apiKey", p.apiKey); put("model", p.model); put("visionModel", p.visionModel); put("imageModel", p.imageModel)
        put("temperature", p.temperature.toDouble()); put("topP", p.topP.toDouble()); put("maxTokens", p.maxTokens)
        put("systemPromptTemplate", p.systemPromptTemplate); put("systemPromptPrefix", p.systemPromptPrefix)
        put("extraHeadersJson", p.extraHeadersJson); put("isDefaultText", p.isDefaultText); put("isDefaultImage", p.isDefaultImage)
        put("isImageProvider", p.isImageProvider); put("thinkingMode", p.thinkingMode); put("thinkingBudget", p.thinkingBudget)
        put("topK", p.topK); put("frequencyPenalty", p.frequencyPenalty.toDouble())
        put("presencePenalty", p.presencePenalty.toDouble()); put("repetitionPenalty", p.repetitionPenalty.toDouble())
        put("minP", p.minP.toDouble()); put("stopSequences", p.stopSequences)
        put("responseFormatMode", p.responseFormatMode); put("extraBodyJson", p.extraBodyJson); put("rawJsonTemplate", p.rawJsonTemplate)
    }

    private fun providerFromJson(o: JSONObject) = AiProviderProfileEntity(
        id = 0, name = o.optString("name", "Provider"), providerType = o.optString("providerType", "OPENAI_COMPATIBLE"),
        baseUrl = o.optString("baseUrl", "https://openrouter.ai/api/v1"), apiKey = o.optString("apiKey", ""),
        model = o.optString("model", ""), visionModel = o.optString("visionModel", ""), imageModel = o.optString("imageModel", ""),
        temperature = o.optDouble("temperature", 0.85).toFloat(), topP = o.optDouble("topP", 0.95).toFloat(),
        maxTokens = o.optInt("maxTokens", 1500), systemPromptTemplate = o.optString("systemPromptTemplate", ""),
        systemPromptPrefix = o.optString("systemPromptPrefix", ""), extraHeadersJson = o.optString("extraHeadersJson", "{}"),
        isDefaultText = o.optBoolean("isDefaultText", false), isDefaultImage = o.optBoolean("isDefaultImage", false),
        isImageProvider = o.optBoolean("isImageProvider", false), thinkingMode = o.optString("thinkingMode", "auto"),
        thinkingBudget = o.optInt("thinkingBudget", 0), topK = o.optInt("topK", 0),
        frequencyPenalty = o.optDouble("frequencyPenalty", 0.0).toFloat(),
        presencePenalty = o.optDouble("presencePenalty", 0.0).toFloat(),
        repetitionPenalty = o.optDouble("repetitionPenalty", 1.0).toFloat(),
        minP = o.optDouble("minP", 0.0).toFloat(), stopSequences = o.optString("stopSequences", ""),
        responseFormatMode = o.optString("responseFormatMode", "default"),
        extraBodyJson = o.optString("extraBodyJson", "{}"), rawJsonTemplate = o.optString("rawJsonTemplate", "")
    )
}
