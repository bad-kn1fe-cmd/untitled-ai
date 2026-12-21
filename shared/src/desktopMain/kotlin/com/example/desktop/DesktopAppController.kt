package com.example.desktop

import com.example.ai.debug.GeminiDebugLogger
import com.example.ai.debug.GeminiDebugSession
import com.example.ai.engine.*
import com.example.data.datastore.UserSettings
import com.example.data.local.DesktopDatabase
import com.example.data.local.entity.*
import com.example.data.repository.*
import com.example.data.settings.DesktopPreferencesRepository
import com.example.data.settings.DesktopUserSettings
import com.example.platform.appDataDirPath
import com.example.platform.appLog
import com.example.util.AppLogCollector
import com.example.util.AppLogEntry
import com.example.util.RemoteEventManager
import com.example.util.SystemPromptManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.JSONArray
import java.io.File

data class GenerationState(
    val activeChatId: Long? = null,
    val isGenerating: Boolean = false,
    val streamingText: String = "",
    val statusText: String = ""
)

class DesktopAppController(
    val db: DesktopDatabase = DesktopDatabase(),
    val prefs: DesktopPreferencesRepository = DesktopPreferencesRepository()
) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val backupManager = DesktopBackupManager(db, prefs)
    val boxStoreClient = DesktopBoxStoreClient()

    val settings: StateFlow<DesktopUserSettings> = prefs.settings
    val characters: StateFlow<List<CharacterEntity>> =
        db.characterDao.getAllCharacters().stateIn(scope, SharingStarted.Eagerly, emptyList())
    val allChats: StateFlow<List<ChatEntity>> =
        db.chatDao.getAllChats().stateIn(scope, SharingStarted.Eagerly, emptyList())
    val providers: StateFlow<List<AiProviderProfileEntity>> =
        db.aiProviderDao.getAllProfiles().stateIn(scope, SharingStarted.Eagerly, emptyList())
    val lorebooks: StateFlow<List<LorebookEntity>> =
        db.lorebookDao.getAllLorebooks().stateIn(scope, SharingStarted.Eagerly, emptyList())
    val lorebookEntries: StateFlow<List<LorebookEntryEntity>> =
        db.lorebookDao.getAllEntries().stateIn(scope, SharingStarted.Eagerly, emptyList())
    val lorebookLinks: StateFlow<List<LorebookLinkEntity>> =
        db.lorebookDao.getAllLinks().stateIn(scope, SharingStarted.Eagerly, emptyList())
    val personas: StateFlow<List<UserPersonaEntity>> =
        db.userPersonaDao.getAllPersonas().stateIn(scope, SharingStarted.Eagerly, emptyList())
    val stories: StateFlow<List<StoryEntity>> =
        db.storyDao.getAllStories().stateIn(scope, SharingStarted.Eagerly, emptyList())
    val debugSessions: StateFlow<List<GeminiDebugSession>> = GeminiDebugLogger.sessions
    val appLogs: StateFlow<List<AppLogEntry>> = AppLogCollector.entries

    private val _selectedCharacterId = MutableStateFlow<Long?>(null)
    val selectedCharacterId: StateFlow<Long?> = _selectedCharacterId.asStateFlow()

    private val _activeChatId = MutableStateFlow<Long?>(null)
    val activeChatId: StateFlow<Long?> = _activeChatId.asStateFlow()

    val activeMessages: StateFlow<List<MessageEntity>> = _activeChatId
        .flatMapLatest { chatId ->
            if (chatId == null) flowOf(emptyList()) else db.messageDao.getMessagesForChat(chatId)
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val activeSummaries: StateFlow<List<SummaryEntity>> = _activeChatId
        .flatMapLatest { chatId ->
            if (chatId == null) flowOf(emptyList()) else db.summaryDao.getSummariesForChat(chatId)
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val activeRelationship: StateFlow<RelationshipTableEntity?> = _activeChatId
        .flatMapLatest { chatId ->
            if (chatId == null) flowOf(null) else db.relationshipDao.getLatestRelationshipTableFlow(chatId)
        }
        .stateIn(scope, SharingStarted.Eagerly, null)

    private val _generation = MutableStateFlow(GenerationState())
    val generation: StateFlow<GenerationState> = _generation.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    private val _storeItems = MutableStateFlow<List<BoxStoreItem>>(emptyList())
    val storeItems: StateFlow<List<BoxStoreItem>> = _storeItems.asStateFlow()
    private val _storeLoading = MutableStateFlow(false)
    val storeLoading: StateFlow<Boolean> = _storeLoading.asStateFlow()
    private val _storeError = MutableStateFlow<String?>(null)
    val storeError: StateFlow<String?> = _storeError.asStateFlow()

    private var generationJob: Job? = null

    fun showToast(message: String) {
        _toast.value = message
    }

    fun clearToast() {
        _toast.value = null
    }

    fun dataDirPath(): String = appDataDirPath()

    fun updateSettings(transform: (DesktopUserSettings) -> DesktopUserSettings) {
        prefs.update(transform)
    }

    // --- Characters & Chats ---

    suspend fun openCharacterChat(characterId: Long): Long {
        _selectedCharacterId.value = characterId
        val existing = allChats.value.firstOrNull { it.characterId == characterId && !it.isArchived }
        val chatId = if (existing != null) {
            existing.id
        } else {
            createNewChat(characterId)
        }
        _activeChatId.value = chatId
        db.characterDao.updateLastInteractedAt(characterId, System.currentTimeMillis())
        return chatId
    }

    suspend fun createNewChat(characterId: Long, customTitle: String? = null): Long {
        val character = db.characterDao.getCharacterById(characterId)
            ?: return -1L
        val now = System.currentTimeMillis()
        val count = allChats.value.count { it.characterId == characterId }
        val title = customTitle?.takeIf { it.isNotBlank() }
            ?: if (count == 0) "${character.uiName}" else "${character.uiName} #${count + 1}"
        val s = prefs.current
        val activePersona = personas.value.firstOrNull { it.isSelected } ?: personas.value.firstOrNull()
        val chatId = db.chatDao.insertChat(
            ChatEntity(
                characterId = characterId,
                title = title,
                relationshipType = character.startingRelationship,
                customRelationship = character.customRelationship,
                providerProfileId = null,
                personaId = activePersona?.id,
                roleplayMode = s.defaultRoleplayMode,
                responseLength = s.defaultResponseLength,
                atmosphere = s.defaultAtmosphere,
                createdAt = now,
                updatedAt = now
            )
        )
        val greeting = character.getDisplayGreeting(s.language).trim()
        if (greeting.isNotBlank()) {
            val formatted = RoleplayPromptBuilder.formatText(
                greeting,
                character.uiName,
                activePersona?.name?.ifBlank { "Игрок" } ?: "Игрок"
            )
            db.messageDao.insertMessage(
                MessageEntity(
                    chatId = chatId,
                    sender = "character",
                    content = formatted,
                    timestamp = now
                )
            )
        }
        _selectedCharacterId.value = characterId
        _activeChatId.value = chatId
        return chatId
    }

    fun selectChat(chatId: Long) {
        val chat = allChats.value.find { it.id == chatId }
        if (chat != null) {
            _selectedCharacterId.value = chat.characterId
            _activeChatId.value = chatId
        }
    }

    fun updateChat(chat: ChatEntity) {
        scope.launch {
            db.chatDao.updateChat(chat.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun updateChatDraft(chatId: Long, draft: String) {
        scope.launch { db.chatDao.updateChatDraft(chatId, draft) }
    }

    fun deleteChat(chatId: Long) {
        scope.launch {
            db.chatDao.deleteChatById(chatId)
            if (_activeChatId.value == chatId) {
                val charId = _selectedCharacterId.value
                val next = allChats.value.firstOrNull { it.id != chatId && (charId == null || it.characterId == charId) }
                _activeChatId.value = next?.id
            }
        }
    }

    fun clearChat(chatId: Long) {
        scope.launch {
            val chat = db.chatDao.getChatById(chatId) ?: return@launch
            val character = db.characterDao.getCharacterById(chat.characterId)
            db.messageDao.deleteMessagesForChat(chatId)
            db.summaryDao.deleteSummariesForChat(chatId)
            db.relationshipDao.deleteRelationshipTablesForChat(chatId)
            if (character != null) {
                val persona = resolvePersonaForChat(chat)
                val greeting = character.getDisplayGreeting(prefs.current.language).trim()
                if (greeting.isNotBlank()) {
                    db.messageDao.insertMessage(
                        MessageEntity(
                            chatId = chatId,
                            sender = "character",
                            content = RoleplayPromptBuilder.formatText(greeting, character.uiName, persona?.name ?: "Игрок"),
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
            }
            showToast(if (prefs.current.language == "en") "Chat cleared" else "Чат очищен")
        }
    }

    fun branchChatFromMessage(chatId: Long, upToMessageId: Long) {
        scope.launch {
            val chat = db.chatDao.getChatById(chatId) ?: return@launch
            val msgs = db.messageDao.getMessagesListForChat(chatId)
            val idx = msgs.indexOfFirst { it.id == upToMessageId }
            if (idx == -1) return@launch
            val now = System.currentTimeMillis()
            val newChatId = db.chatDao.insertChat(
                chat.copy(id = 0, title = "${chat.title} (branch)", createdAt = now, updatedAt = now)
            )
            val copies = msgs.take(idx + 1).mapIndexed { i, m ->
                m.copy(id = 0, chatId = newChatId, timestamp = now + i)
            }
            db.messageDao.insertMessages(copies)
            _activeChatId.value = newChatId
            showToast(if (prefs.current.language == "en") "Branched chat created" else "Создана ветка чата")
        }
    }

    fun saveCharacter(character: CharacterEntity, onSaved: ((Long) -> Unit)? = null) {
        scope.launch {
            val id = if (character.id > 0) {
                db.characterDao.updateCharacter(character)
                character.id
            } else {
                db.characterDao.insertCharacter(character.copy(createdAt = System.currentTimeMillis()))
            }
            onSaved?.invoke(id)
        }
    }

    fun deleteCharacter(id: Long) {
        scope.launch {
            db.characterDao.deleteCharacterById(id)
            if (_selectedCharacterId.value == id) {
                _selectedCharacterId.value = null
                _activeChatId.value = null
            }
        }
    }

    fun toggleCharacterPin(character: CharacterEntity) {
        scope.launch { db.characterDao.setCharacterPinned(character.id, !character.isPinned) }
    }

    fun toggleCharacterArchive(character: CharacterEntity) {
        scope.launch { db.characterDao.setCharacterArchived(character.id, !character.isArchived) }
    }

    fun duplicateCharacter(character: CharacterEntity) {
        scope.launch {
            db.characterDao.insertCharacter(
                character.copy(id = 0, name = "${character.name} (Copy)", isPinned = false, createdAt = System.currentTimeMillis())
            )
        }
    }

    fun importCharacterFile(file: File, onDone: ((Result<CharacterEntity>) -> Unit)? = null) {
        scope.launch {
            val res = withContext(Dispatchers.IO) { DesktopCharacterSerializer.importFromFile(file) }
            res.onSuccess { char ->
                val id = db.characterDao.insertCharacter(char.copy(createdAt = System.currentTimeMillis()))
                showToast(
                    if (prefs.current.language == "en") "Imported: ${char.name}" else "Импортирован: ${char.name}"
                )
                _selectedCharacterId.value = id
            }.onFailure { err ->
                showToast("Import error: ${err.message}")
            }
            onDone?.invoke(res)
        }
    }

    fun exportCharacterToFile(character: CharacterEntity, targetFile: File) {
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val json = DesktopCharacterSerializer.exportToJson(character)
                    targetFile.parentFile?.mkdirs()
                    targetFile.writeText(json, Charsets.UTF_8)
                }
            }
            res.onSuccess {
                showToast(if (prefs.current.language == "en") "Exported to ${targetFile.name}" else "Экспортировано в ${targetFile.name}")
            }.onFailure {
                showToast("Export error: ${it.message}")
            }
        }
    }

    // --- AI Generation ---

    private suspend fun resolveProviderForChat(chat: ChatEntity): AiProviderProfileEntity? {
        chat.providerProfileId?.let { pid ->
            db.aiProviderDao.getProfileById(pid)?.let { return it }
        }
        return db.aiProviderDao.getDefaultTextProfile()
    }

    private suspend fun resolvePersonaForChat(chat: ChatEntity): UserPersonaEntity? {
        chat.personaId?.let { pid ->
            db.userPersonaDao.getPersonaById(pid)?.let { return it }
        }
        return db.userPersonaDao.getActivePersona() ?: db.getAllPersonasSnapshot().firstOrNull()
    }

    private suspend fun buildLorebooksForChat(characterId: Long, chatId: Long): List<Pair<LorebookEntity, List<LorebookEntryEntity>>> {
        val allBooks = db.lorebookDao.getAllLorebooksList()
        val charLinks = db.lorebookDao.getLinksForCharacterList(characterId).map { it.lorebookId }.toSet()
        val chatLinks = db.lorebookDao.getLinksForChatList(chatId).map { it.lorebookId }.toSet()
        val activeBooks = allBooks.filter { it.isEnabled && (it.isGlobal || it.id in charLinks || it.id in chatLinks) }
        return activeBooks.map { book ->
            book to db.lorebookDao.getEntriesForLorebookList(book.id)
        }
    }

    fun buildSettingsSummaryForAssistant(): String {
        val provs = providers.value
        val defProv = provs.firstOrNull { it.isDefaultText } ?: provs.firstOrNull()
        val s = prefs.current
        return buildString {
            appendLine("Platform: Untitled AI Desktop KMP (${com.example.platform.platformName()})")
            appendLine("Language: ${s.language}, Theme: ${s.themeMode}, Streaming: ${s.enableStreaming}")
            appendLine("Characters: ${characters.value.size}, Chats: ${allChats.value.size}, Lorebooks: ${lorebooks.value.size}")
            appendLine("Providers: ${provs.size}, Default: ${defProv?.name ?: "none"} (${defProv?.providerType ?: "-"} / ${defProv?.model ?: "-"})")
            appendLine("API key configured: ${!defProv?.apiKey.isNullOrBlank()}")
        }
    }

    fun sendMessage(chatId: Long, userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _generation.value.isGenerating) return

        generationJob = scope.launch {
            val chat = db.chatDao.getChatById(chatId) ?: return@launch
            val character = db.characterDao.getCharacterById(chat.characterId) ?: return@launch
            val provider = resolveProviderForChat(chat)
            if (provider == null) {
                showToast(if (prefs.current.language == "en") "No AI provider configured" else "Не настроен ИИ-провайдер")
                return@launch
            }
            val now = System.currentTimeMillis()
            db.messageDao.insertMessage(
                MessageEntity(chatId = chatId, sender = "user", content = trimmed, timestamp = now)
            )
            db.chatDao.updateChatDraft(chatId, "")
            db.chatDao.updateChat(chat.copy(updatedAt = now))
            db.characterDao.updateLastInteractedAt(character.id, now)

            generateAssistantReply(chat, character, provider, existingMessageToAppendVariant = null)
        }
    }

    fun regenerateMessage(message: MessageEntity) {
        if (_generation.value.isGenerating) return
        generationJob = scope.launch {
            val chat = db.chatDao.getChatById(message.chatId) ?: return@launch
            val character = db.characterDao.getCharacterById(chat.characterId) ?: return@launch
            val provider = resolveProviderForChat(chat) ?: run {
                showToast(if (prefs.current.language == "en") "No AI provider configured" else "Не настроен ИИ-провайдер")
                return@launch
            }
            generateAssistantReply(chat, character, provider, existingMessageToAppendVariant = message)
        }
    }

    fun editMessageContent(message: MessageEntity, newContent: String) {
        scope.launch {
            val updated = if (!message.variantsJson.isNullOrBlank()) {
                val arr = runCatching { JSONArray(message.variantsJson) }.getOrElse { JSONArray() }
                if (message.currentVariantIndex in 0 until arr.length()) {
                    arr.put(message.currentVariantIndex, newContent)
                }
                message.copy(content = newContent, variantsJson = arr.toString())
            } else {
                message.copy(content = newContent)
            }
            db.messageDao.updateMessage(updated)
        }
    }

    fun editAndRegenerateUserMessage(message: MessageEntity, newContent: String) {
        if (_generation.value.isGenerating) return
        generationJob = scope.launch {
            db.messageDao.deleteMessagesAfter(message.chatId, message.timestamp)
            db.messageDao.updateMessage(message.copy(content = newContent.trim()))
            val chat = db.chatDao.getChatById(message.chatId) ?: return@launch
            val character = db.characterDao.getCharacterById(chat.characterId) ?: return@launch
            val provider = resolveProviderForChat(chat) ?: return@launch
            generateAssistantReply(chat, character, provider, existingMessageToAppendVariant = null)
        }
    }

    fun switchMessageVariant(message: MessageEntity, delta: Int) {
        val variants = parseVariants(message)
        if (variants.size <= 1) return
        val nextIdx = (message.currentVariantIndex + delta).coerceIn(0, variants.lastIndex)
        if (nextIdx == message.currentVariantIndex) return
        scope.launch {
            db.messageDao.updateMessage(
                message.copy(content = variants[nextIdx], currentVariantIndex = nextIdx)
            )
        }
    }

    fun deleteMessage(messageId: Long) {
        scope.launch { db.messageDao.deleteMessageById(messageId) }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        generationJob = null
        _generation.value = GenerationState()
    }

    private suspend fun generateAssistantReply(
        chat: ChatEntity,
        character: CharacterEntity,
        provider: AiProviderProfileEntity,
        existingMessageToAppendVariant: MessageEntity?
    ) {
        val s = prefs.current
        _generation.value = GenerationState(
            activeChatId = chat.id,
            isGenerating = true,
            streamingText = "",
            statusText = if (s.language == "en") "Thinking..." else "Думает..."
        )
        try {
            val allMsgs = db.messageDao.getMessagesListForChat(chat.id)
            val contextMsgs = if (existingMessageToAppendVariant != null) {
                allMsgs.filter { it.timestamp < existingMessageToAppendVariant.timestamp }
            } else {
                allMsgs
            }
            val persona = resolvePersonaForChat(chat)
            val latestSummary = db.summaryDao.getLatestSummary(chat.id)
            val latestRel = db.relationshipDao.getLatestRelationshipTable(chat.id)
            val lorebooksWithEntries = buildLorebooksForChat(character.id, chat.id)
            val userLastMsg = contextMsgs.lastOrNull { it.sender == "user" }?.content.orEmpty()

            val systemPrompt = RoleplayPromptBuilder.buildSystemPrompt(
                character = character,
                chat = chat,
                latestSummary = latestSummary,
                latestRelationship = latestRel,
                userPersona = persona,
                settingsSummary = if (character.isAssistant) buildSettingsSummaryForAssistant() else "",
                customTemplate = s.globalSystemPrompt,
                userSettings = UserSettings(appLanguage = s.language),
                maxTokens = provider.maxTokens,
                lang = s.language,
                userLastMessage = userLastMsg,
                lorebooksWithEntries = lorebooksWithEntries,
                recentMessagesForLorebook = contextMsgs.takeLast(12).map { it.content }
            )

            val result = AiProviderEngine.generateChatCompletion(
                profile = provider,
                systemPrompt = systemPrompt,
                recentMessages = contextMsgs.takeLast(40),
                openRouterFallbackModels = s.openRouterFallbackModels,
                geminiSafetyThreshold = s.geminiSafetyThreshold,
                onTokenStream = if (s.enableStreaming) {
                    { token ->
                        _generation.update { st ->
                            st.copy(streamingText = st.streamingText + token, statusText = "")
                        }
                    }
                } else {
                    null
                }
            )

            result.onSuccess { rawReply ->
                val cleaned = if (s.enableResponseCutoffSanitizer) {
                    ResponseCutoffSanitizer.sanitizeAndComplete(rawReply)
                } else {
                    rawReply
                }
                val finalReply = cleaned.trim().ifBlank { rawReply.trim() }
                if (existingMessageToAppendVariant != null) {
                    val prev = parseVariants(existingMessageToAppendVariant).toMutableList()
                    prev.add(finalReply)
                    val arr = JSONArray()
                    prev.forEach { arr.put(it) }
                    db.messageDao.updateMessage(
                        existingMessageToAppendVariant.copy(
                            content = finalReply,
                            variantsJson = arr.toString(),
                            currentVariantIndex = prev.lastIndex
                        )
                    )
                } else {
                    db.messageDao.insertMessage(
                        MessageEntity(
                            chatId = chat.id,
                            sender = "character",
                            content = finalReply,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
                db.chatDao.updateChat(chat.copy(updatedAt = System.currentTimeMillis()))

                if (s.enableAutoSummary && existingMessageToAppendVariant == null) {
                    scope.launch(Dispatchers.IO) {
                        MemoryEngine.checkAndGenerateMemory(
                            chat = chat,
                            character = character,
                            providerProfile = provider,
                            messageDao = db.messageDao,
                            summaryDao = db.summaryDao,
                            relationshipDao = db.relationshipDao,
                            isRegeneration = false
                        )
                    }
                }
            }.onFailure { err ->
                AppLogCollector.logError("ChatGen", "Generation failed: ${err.message}", err)
                showToast(
                    (if (s.language == "en") "AI error: " else "Ошибка ИИ: ") + (err.message ?: err.javaClass.simpleName)
                )
            }
        } catch (ce: CancellationException) {
            val partial = _generation.value.streamingText.trim()
            if (partial.isNotBlank() && existingMessageToAppendVariant == null) {
                db.messageDao.insertMessage(
                    MessageEntity(
                        chatId = chat.id,
                        sender = "character",
                        content = partial,
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
            throw ce
        } finally {
            _generation.value = GenerationState()
        }
    }

    fun triggerManualSummary(chatId: Long) {
        scope.launch {
            val chat = db.chatDao.getChatById(chatId) ?: return@launch
            val character = db.characterDao.getCharacterById(chat.characterId) ?: return@launch
            val provider = resolveProviderForChat(chat) ?: run {
                showToast(if (prefs.current.language == "en") "No provider configured" else "Нет провайдера")
                return@launch
            }
            showToast(if (prefs.current.language == "en") "Updating memory..." else "Обновляю память...")
            val ok = withContext(Dispatchers.IO) {
                MemoryEngine.checkAndGenerateMemory(
                    chat = chat.copy(summaryFrequency = 1),
                    character = character,
                    providerProfile = provider,
                    messageDao = db.messageDao,
                    summaryDao = db.summaryDao,
                    relationshipDao = db.relationshipDao,
                    isRegeneration = false
                )
            }
            showToast(
                if (ok) {
                    if (prefs.current.language == "en") "Memory updated!" else "Память обновлена!"
                } else {
                    if (prefs.current.language == "en") "Could not update memory" else "Не удалось обновить память"
                }
            )
        }
    }

    // --- AI Creator Assistant ---

    suspend fun generateCharacterDraft(
        prompt: String,
        currentCharacter: CharacterEntity?
    ): Result<GeneratedBotDraft> = withContext(Dispatchers.IO) {
        val provider = db.aiProviderDao.getDefaultTextProfile()
            ?: return@withContext Result.failure(IllegalStateException("No default AI provider configured"))
        val systemPrompt = if (currentCharacter != null && currentCharacter.id > 0) {
            AiCreatorAssistantHelper.buildAssistBotInEditorSystemPrompt()
        } else {
            AiCreatorAssistantHelper.buildCreateBotSystemPrompt()
        }
        val userContent = if (currentCharacter != null && currentCharacter.id > 0) {
            val cards = try {
                val arr = JSONArray(currentCharacter.knowledgeCards)
                (0 until arr.length()).mapNotNull {
                    val o = arr.optJSONObject(it) ?: return@mapNotNull null
                    o.optString("title", "") to o.optString("content", "")
                }
            } catch (_: Exception) { emptyList() }
            AiCreatorAssistantHelper.buildAssistBotInEditorUserPrompt(
                name = currentCharacter.name,
                ageText = currentCharacter.age.toString(),
                shortDescription = currentCharacter.shortDescription,
                personality = currentCharacter.personality,
                appearance = currentCharacter.appearance,
                habits = currentCharacter.habits,
                likes = currentCharacter.likes,
                dislikes = currentCharacter.dislikes,
                greetingMessage = currentCharacter.greetingMessage,
                tagsText = currentCharacter.tags,
                knowledgeCards = cards,
                userRequest = prompt
            )
        } else {
            prompt
        }
        val userMsg = MessageEntity(chatId = 0, sender = "user", content = userContent)
        val res = AiProviderEngine.generateChatCompletion(
            profile = provider,
            systemPrompt = systemPrompt,
            recentMessages = listOf(userMsg)
        )
        return@withContext res.fold(
            onSuccess = { text -> AiCreatorAssistantHelper.parseBotDraft(text) },
            onFailure = { Result.failure(it) }
        )
    }

    // --- Providers ---

    fun saveProvider(profile: AiProviderProfileEntity, onSaved: ((Long) -> Unit)? = null) {
        scope.launch {
            val id = if (profile.id > 0) {
                db.aiProviderDao.updateProfile(profile)
                profile.id
            } else {
                db.aiProviderDao.insertProfile(profile)
            }
            if (profile.isDefaultText) db.aiProviderDao.setDefaultTextProfile(id)
            if (profile.isDefaultImage) db.aiProviderDao.setDefaultImageProfile(id)
            onSaved?.invoke(id)
        }
    }

    fun deleteProvider(profile: AiProviderProfileEntity) {
        scope.launch { db.aiProviderDao.deleteProfile(profile) }
    }

    fun setDefaultTextProvider(id: Long) {
        scope.launch { db.aiProviderDao.setDefaultTextProfile(id) }
    }

    suspend fun testProvider(profile: AiProviderProfileEntity): Result<String> {
        val start = System.currentTimeMillis()
        val msg = MessageEntity(
            chatId = 0,
            sender = "user",
            content = profile.testPrompt.ifBlank { "Привет! Ответь одним коротким предложением, что связь работает." }
        )
        val res = AiProviderEngine.generateChatCompletion(
            profile = profile,
            systemPrompt = profile.testSystemPrompt.ifBlank { "You are a helpful assistant." },
            recentMessages = listOf(msg),
            overrideMaxTokens = profile.testMaxTokens.coerceIn(16, 1024)
        )
        val elapsed = System.currentTimeMillis() - start
        return res.map { "[${elapsed} ms] ${it.trim()}" }
    }

    suspend fun fetchModelsForProvider(profile: AiProviderProfileEntity): Result<List<String>> {
        return AiProviderEngine.fetchRemoteModels(
            providerType = profile.providerType,
            baseUrl = profile.baseUrl,
            apiKey = profile.apiKey
        )
    }

    // --- Lorebooks ---

    fun saveLorebook(lorebook: LorebookEntity, onSaved: ((Long) -> Unit)? = null) {
        scope.launch {
            val now = System.currentTimeMillis()
            val id = if (lorebook.id > 0) {
                db.lorebookDao.updateLorebook(lorebook.copy(updatedAt = now))
                lorebook.id
            } else {
                db.lorebookDao.insertLorebook(lorebook.copy(createdAt = now, updatedAt = now))
            }
            onSaved?.invoke(id)
        }
    }

    fun deleteLorebook(id: Long) {
        scope.launch { db.lorebookDao.deleteLorebookById(id) }
    }

    fun saveLorebookEntry(entry: LorebookEntryEntity) {
        scope.launch {
            if (entry.id > 0) db.lorebookDao.updateEntry(entry)
            else db.lorebookDao.insertEntry(entry)
        }
    }

    fun deleteLorebookEntry(entry: LorebookEntryEntity) {
        scope.launch { db.lorebookDao.deleteEntry(entry) }
    }

    fun toggleLorebookCharacterLink(lorebookId: Long, characterId: Long, linked: Boolean) {
        scope.launch {
            if (linked) db.lorebookDao.unlinkFromCharacter(lorebookId, characterId)
            else db.lorebookDao.insertLink(LorebookLinkEntity(lorebookId = lorebookId, characterId = characterId))
        }
    }

    fun importLorebookFile(file: File) {
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching { LorebookSerializer.parseBytes(file.readBytes(), file.nameWithoutExtension).getOrThrow() }
            }
            res.onSuccess { parsed ->
                val lbId = db.lorebookDao.insertLorebook(parsed.lorebook)
                db.lorebookDao.insertEntries(parsed.entries.map { it.copy(id = 0, lorebookId = lbId) })
                showToast(
                    if (prefs.current.language == "en") "Imported lorebook: ${parsed.lorebook.name} (${parsed.entries.size})"
                    else "Импортирован лорбук: ${parsed.lorebook.name} (${parsed.entries.size})"
                )
            }.onFailure { err ->
                showToast("Lorebook import error: ${err.message}")
            }
        }
    }

    // --- Personas ---

    fun savePersona(persona: UserPersonaEntity) {
        scope.launch {
            if (persona.id > 0) db.userPersonaDao.updatePersona(persona)
            else db.userPersonaDao.insertPersona(persona.copy(createdAt = System.currentTimeMillis()))
        }
    }

    fun selectPersona(personaId: Long) {
        scope.launch {
            db.userPersonaDao.clearSelection()
            db.userPersonaDao.selectPersona(personaId)
            prefs.update { it.copy(activePersonaId = personaId) }
        }
    }

    fun deletePersona(persona: UserPersonaEntity) {
        scope.launch { db.userPersonaDao.deletePersona(persona) }
    }

    // --- Stories ---

    fun saveStory(story: StoryEntity) {
        scope.launch {
            val now = System.currentTimeMillis()
            if (story.id > 0) db.storyDao.updateStory(story.copy(updatedAt = now))
            else db.storyDao.insertStory(story.copy(createdAt = now, updatedAt = now))
        }
    }

    fun deleteStory(story: StoryEntity) {
        scope.launch { db.storyDao.deleteStory(story) }
    }

    // --- Box Store ---

    fun loadBoxStore(url: String = prefs.current.boxStoreRepoUrl) {
        scope.launch {
            _storeLoading.value = true
            _storeError.value = null
            val res = boxStoreClient.fetchCatalog(url)
            res.onSuccess { _storeItems.value = it }
                .onFailure { _storeError.value = it.message ?: "Failed to load catalog" }
            _storeLoading.value = false
        }
    }

    fun downloadStoreCharacter(item: BoxStoreItem) {
        scope.launch {
            showToast(if (prefs.current.language == "en") "Downloading ${item.name}..." else "Скачиваю ${item.name}...")
            val res = boxStoreClient.downloadCharacter(item)
            res.onSuccess { char ->
                val id = db.characterDao.insertCharacter(char.copy(createdAt = System.currentTimeMillis()))
                _selectedCharacterId.value = id
                showToast(if (prefs.current.language == "en") "Added ${char.name}!" else "Добавлен персонаж ${char.name}!")
            }.onFailure { err ->
                showToast("Download error: ${err.message}")
            }
        }
    }

    // --- Remote System Prompt ---

    fun fetchRemoteSystemPrompt() {
        scope.launch {
            val res = SystemPromptManager.fetchRemoteSystemPrompt()
            res.onSuccess { remote ->
                prefs.update { it.copy(globalSystemPrompt = remote.prompt) }
                showToast(
                    if (prefs.current.language == "en") "Updated system prompt (v${remote.version})"
                    else "Системный промпт обновлён (v${remote.version})"
                )
            }.onFailure {
                showToast("Failed to fetch remote prompt: ${it.message}")
            }
        }
    }

    fun clearLogs() {
        AppLogCollector.clear()
        GeminiDebugLogger.clearHistory()
    }

    companion object {
        fun parseVariants(message: MessageEntity): List<String> {
            val raw = message.variantsJson
            if (raw.isNullOrBlank()) return listOf(message.content)
            return try {
                val arr = JSONArray(raw)
                val out = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    out.add(arr.optString(i, ""))
                }
                if (out.isEmpty()) listOf(message.content) else out
            } catch (_: Exception) {
                listOf(message.content)
            }
        }
    }
}
