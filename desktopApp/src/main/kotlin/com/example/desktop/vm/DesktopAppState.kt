package com.example.desktop.vm

import com.example.ai.debug.GeminiDebugLogger
import com.example.ai.engine.AiProviderEngine
import com.example.ai.engine.MemoryEngine
import com.example.ai.engine.ResponseCutoffSanitizer
import com.example.ai.engine.RoleplayPromptBuilder
import com.example.ai.rag.ContextInjector
import com.example.ai.rag.HybridRetriever
import com.example.ai.rag.RagManager
import com.example.ai.rag.RemoteEmbeddingProvider
import com.example.data.local.entity.*
import com.example.desktop.data.DesktopCharacterCodec
import com.example.desktop.data.DesktopDatabase
import com.example.desktop.data.DesktopPaths
import com.example.desktop.data.DesktopPreferences
import com.example.desktop.data.DesktopSettings
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class DesktopSection {
    CHATS,
    PERSONAS,
    PROVIDERS,
    VAULT,
    DEBUG,
    SETTINGS
}

class DesktopAppState(
    val db: DesktopDatabase,
    val prefs: DesktopPreferences,
    private val scope: CoroutineScope
) {
    val settings: StateFlow<DesktopSettings> = prefs.settings

    val characters: StateFlow<List<CharacterEntity>> = db.characterDao().getAllCharacters()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val chats: StateFlow<List<ChatEntity>> = db.chatDao().getAllChats()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val personas: StateFlow<List<UserPersonaEntity>> = db.userPersonaDao().getAllPersonas()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val activePersona: StateFlow<UserPersonaEntity?> = db.userPersonaDao().getActivePersonaFlow()
        .stateIn(scope, SharingStarted.Eagerly, null)

    val providers: StateFlow<List<AiProviderProfileEntity>> = db.aiProviderDao().getAllProfiles()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val defaultTextProvider: StateFlow<AiProviderProfileEntity?> = db.aiProviderDao().getDefaultTextProfileFlow()
        .stateIn(scope, SharingStarted.Eagerly, null)

    val debugSessions = GeminiDebugLogger.sessions

    private val _selectedSection = MutableStateFlow(DesktopSection.CHATS)
    val selectedSection: StateFlow<DesktopSection> = _selectedSection.asStateFlow()

    private val _selectedChatId = MutableStateFlow<Long?>(null)
    val selectedChatId: StateFlow<Long?> = _selectedChatId.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _streamingText = MutableStateFlow("")
    val streamingText: StateFlow<String> = _streamingText.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _ragStatus = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val ragStatus: StateFlow<Map<Long, Int>> = _ragStatus.asStateFlow()

    private var activeGenerationJob: Job? = null

    val activeChat: StateFlow<ChatEntity?> = _selectedChatId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else db.chatDao().getChatFlow(id)
        }
        .stateIn(scope, SharingStarted.Eagerly, null)

    val activeCharacter: StateFlow<CharacterEntity?> = activeChat
        .flatMapLatest { chat ->
            if (chat == null) flowOf(null) else db.characterDao().getCharacterFlow(chat.characterId)
        }
        .stateIn(scope, SharingStarted.Eagerly, null)

    val activeMessages: StateFlow<List<MessageEntity>> = _selectedChatId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else db.messageDao().getMessagesForChat(id)
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val activeSummaries: StateFlow<List<SummaryEntity>> = _selectedChatId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else db.summaryDao().getSummariesForChat(id)
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val activeRelationships: StateFlow<List<RelationshipTableEntity>> = _selectedChatId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else db.relationshipDao().getRelationshipTablesForChat(id)
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    init {
        scope.launch(Dispatchers.IO) {
            DesktopDatabase.seedInitialDataIfEmpty(db)
            val firstChat = db.chatDao().getAllChats().firstOrNull()?.firstOrNull()
            if (_selectedChatId.value == null && firstChat != null) {
                _selectedChatId.value = firstChat.id
            }
            refreshRagCounts()
        }
    }

    fun selectSection(section: DesktopSection) {
        _selectedSection.value = section
    }

    fun selectChat(chatId: Long) {
        _selectedChatId.value = chatId
        _selectedSection.value = DesktopSection.CHATS
        _errorBanner.value = null
    }

    fun clearStatus() {
        _statusBanner.value = null
    }

    fun clearError() {
        _errorBanner.value = null
    }

    fun showStatus(message: String) {
        _statusBanner.value = message
        scope.launch {
            delay(4000)
            if (_statusBanner.value == message) _statusBanner.value = null
        }
    }

    fun showError(message: String) {
        _errorBanner.value = message
    }

    fun updateSettings(transform: (DesktopSettings) -> DesktopSettings) {
        prefs.update(transform)
    }

    // --- Characters & Chats ---

    fun saveCharacter(character: CharacterEntity, createChatIfNew: Boolean = true) {
        scope.launch(Dispatchers.IO) {
            try {
                val sanitized = character.copy(isAdult = true)
                val id = if (sanitized.id == 0L) {
                    db.characterDao().insertCharacter(sanitized)
                } else {
                    db.characterDao().updateCharacter(sanitized)
                    sanitized.id
                }
                indexCharacterLore(sanitized.copy(id = id))
                if (sanitized.id == 0L && createChatIfNew) {
                    val chatId = createChatInternal(id, "Новый чат")
                    _selectedChatId.value = chatId
                    _selectedSection.value = DesktopSection.CHATS
                }
                showStatus("Персонаж «${sanitized.name}» сохранён")
            } catch (e: Exception) {
                showError("Не удалось сохранить персонажа: ${e.message}")
            }
        }
    }

    fun deleteCharacter(character: CharacterEntity) {
        scope.launch(Dispatchers.IO) {
            db.characterDao().deleteCharacter(character)
            db.loreChunkDao().deleteChunksForCharacter(character.id)
            refreshRagCounts()
            val remaining = db.chatDao().getAllChats().firstOrNull().orEmpty()
            if (_selectedChatId.value != null && remaining.none { it.id == _selectedChatId.value }) {
                _selectedChatId.value = remaining.firstOrNull()?.id
            }
            showStatus("Персонаж «${character.name}» удалён")
        }
    }

    fun toggleCharacterPinned(character: CharacterEntity) {
        scope.launch(Dispatchers.IO) {
            db.characterDao().setCharacterPinned(character.id, !character.isPinned)
        }
    }

    fun toggleCharacterArchived(character: CharacterEntity) {
        scope.launch(Dispatchers.IO) {
            db.characterDao().setCharacterArchived(character.id, !character.isArchived)
        }
    }

    fun createNewChat(characterId: Long, title: String? = null) {
        scope.launch(Dispatchers.IO) {
            val character = db.characterDao().getCharacterById(characterId) ?: return@launch
            val existingCount = db.chatDao().getChatsForCharacter(characterId).firstOrNull()?.size ?: 0
            val chatTitle = title?.takeIf { it.isNotBlank() } ?: "Чат #${existingCount + 1} (${character.name})"
            val chatId = createChatInternal(characterId, chatTitle)
            _selectedChatId.value = chatId
            _selectedSection.value = DesktopSection.CHATS
            showStatus("Создан новый чат с ${character.name}")
        }
    }

    private suspend fun createChatInternal(characterId: Long, title: String): Long {
        val character = db.characterDao().getCharacterById(characterId)
        val s = prefs.current
        val activePersona = db.userPersonaDao().getActivePersona()
        val chat = ChatEntity(
            characterId = characterId,
            title = title,
            relationshipType = character?.startingRelationship ?: "strangers",
            customRelationship = character?.customRelationship ?: "",
            isNsfwEnabled = s.globalDefaultNsfw,
            roleplayMode = s.defaultRoleplayMode,
            responseLength = s.defaultResponseLength,
            atmosphere = s.defaultAtmosphere,
            personaId = activePersona?.id,
            providerProfileId = db.aiProviderDao().getDefaultTextProfile()?.id
        )
        val chatId = db.chatDao().insertChat(chat)
        if (character != null && character.greetingMessage.isNotBlank()) {
            val userName = activePersona?.name?.ifBlank { "Пользователь" } ?: "Пользователь"
            val formattedGreeting = RoleplayPromptBuilder.formatText(
                character.greetingMessage,
                character.name,
                userName
            )
            db.messageDao().insertMessage(
                MessageEntity(
                    chatId = chatId,
                    sender = "character",
                    content = formattedGreeting,
                    imageUrl = character.greetingBannerUri.ifBlank { null },
                    timestamp = System.currentTimeMillis()
                )
            )
        }
        val initialBoardJson = character?.getParsedRelationshipBoard()?.toJson() ?: ""
        db.relationshipDao().insertRelationshipTable(
            RelationshipTableEntity(
                chatId = chatId,
                status = character?.getEffectiveInitialRelTitle() ?: "Знакомые",
                trustScore = character?.getEffectiveInitialRelPercent() ?: 0,
                mood = "Любопытство",
                boardJson = initialBoardJson
            )
        )
        return chatId
    }

    fun updateChat(chat: ChatEntity) {
        scope.launch(Dispatchers.IO) {
            db.chatDao().updateChat(chat.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteChat(chatId: Long) {
        scope.launch(Dispatchers.IO) {
            db.chatDao().deleteChatById(chatId)
            if (_selectedChatId.value == chatId) {
                _selectedChatId.value = db.chatDao().getAllChats().firstOrNull()?.firstOrNull()?.id
            }
            showStatus("Чат удалён")
        }
    }

    fun exportCharacterToFile(character: CharacterEntity, file: File) {
        scope.launch(Dispatchers.IO) {
            try {
                file.writeText(DesktopCharacterCodec.exportToJson(character), Charsets.UTF_8)
                showStatus("Экспортировано: ${file.name}")
            } catch (e: Exception) {
                showError("Ошибка экспорта: ${e.message}")
            }
        }
    }

    fun importCharacterFromFile(file: File) {
        scope.launch(Dispatchers.IO) {
            try {
                val json = file.readText(Charsets.UTF_8)
                val res = DesktopCharacterCodec.importFromJson(json)
                res.onSuccess { char ->
                    val id = db.characterDao().insertCharacter(char)
                    indexCharacterLore(char.copy(id = id))
                    val chatId = createChatInternal(id, "Новый чат")
                    _selectedChatId.value = chatId
                    _selectedSection.value = DesktopSection.CHATS
                    showStatus("Импортирован персонаж «${char.name}»")
                }.onFailure { err ->
                    showError("Ошибка импорта карточки: ${err.message}")
                }
            } catch (e: Exception) {
                showError("Не удалось прочитать файл: ${e.message}")
            }
        }
    }

    // --- Personas ---

    fun savePersona(persona: UserPersonaEntity) {
        scope.launch(Dispatchers.IO) {
            val id = if (persona.id == 0L) {
                db.userPersonaDao().insertPersona(persona)
            } else {
                db.userPersonaDao().updatePersona(persona)
                persona.id
            }
            if (persona.isSelected || db.userPersonaDao().getPersonaCount() == 1) {
                db.userPersonaDao().clearSelection()
                db.userPersonaDao().selectPersona(id)
            }
            showStatus("Персона «${persona.name}» сохранена")
        }
    }

    fun selectPersona(personaId: Long) {
        scope.launch(Dispatchers.IO) {
            db.userPersonaDao().clearSelection()
            db.userPersonaDao().selectPersona(personaId)
        }
    }

    fun deletePersona(persona: UserPersonaEntity) {
        scope.launch(Dispatchers.IO) {
            db.userPersonaDao().deletePersona(persona)
            val remaining = db.userPersonaDao().getAllPersonasList()
            if (remaining.isNotEmpty() && remaining.none { it.isSelected }) {
                db.userPersonaDao().selectPersona(remaining.first().id)
            }
            showStatus("Персона «${persona.name}» удалена")
        }
    }

    // --- AI Providers ---

    fun saveProvider(profile: AiProviderProfileEntity) {
        scope.launch(Dispatchers.IO) {
            val id = if (profile.id == 0L) {
                db.aiProviderDao().insertProfile(profile)
            } else {
                db.aiProviderDao().updateProfile(profile)
                profile.id
            }
            if (profile.isDefaultText || db.aiProviderDao().getProfileCount() == 1) {
                db.aiProviderDao().setDefaultTextProfile(id)
            }
            if (profile.isDefaultImage) {
                db.aiProviderDao().setDefaultImageProfile(id)
            }
            showStatus("Провайдер «${profile.name}» сохранён")
        }
    }

    fun deleteProvider(profile: AiProviderProfileEntity) {
        scope.launch(Dispatchers.IO) {
            db.aiProviderDao().deleteProfile(profile)
            showStatus("Провайдер «${profile.name}» удалён")
        }
    }

    fun setDefaultTextProvider(id: Long) {
        scope.launch(Dispatchers.IO) {
            db.aiProviderDao().setDefaultTextProfile(id)
            showStatus("Провайдер по умолчанию обновлён")
        }
    }

    suspend fun testProviderConnection(profile: AiProviderProfileEntity): Result<String> {
        return AiProviderEngine.testConnection(profile)
    }

    suspend fun fetchModelsForProvider(providerType: String, baseUrl: String, apiKey: String): Result<List<String>> {
        return AiProviderEngine.fetchRemoteModels(providerType, baseUrl, apiKey)
    }

    // --- Messages & Generation ---

    fun sendMessage(text: String) {
        val trimmed = text.trim()
        val chatId = _selectedChatId.value ?: return
        if (trimmed.isEmpty() || _isGenerating.value) return

        scope.launch(Dispatchers.IO) {
            val userMsg = MessageEntity(
                chatId = chatId,
                sender = "user",
                content = trimmed,
                timestamp = System.currentTimeMillis()
            )
            db.messageDao().insertMessage(userMsg)
            val chat = db.chatDao().getChatById(chatId)
            if (chat != null) {
                db.chatDao().updateChat(chat.copy(updatedAt = System.currentTimeMillis(), draftText = ""))
                db.characterDao().updateLastInteractedAt(chat.characterId, System.currentTimeMillis())
            }
            triggerGeneration(chatId, regenerate = false)
        }
    }

    fun regenerateLastReply() {
        val chatId = _selectedChatId.value ?: return
        if (_isGenerating.value) return
        scope.launch(Dispatchers.IO) {
            triggerGeneration(chatId, regenerate = true)
        }
    }

    fun stopGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _isGenerating.value = false
        _streamingText.value = ""
    }

    fun editMessage(message: MessageEntity, newContent: String) {
        scope.launch(Dispatchers.IO) {
            db.messageDao().updateMessage(message.copy(content = newContent))
        }
    }

    fun deleteMessage(message: MessageEntity) {
        scope.launch(Dispatchers.IO) {
            db.messageDao().deleteMessage(message)
        }
    }

    fun setReaction(message: MessageEntity, reaction: String?) {
        scope.launch(Dispatchers.IO) {
            val next = if (message.reaction == reaction) null else reaction
            db.messageDao().updateReaction(message.id, next)
        }
    }

    fun switchVariant(message: MessageEntity, delta: Int) {
        val variants = parseVariants(message)
        if (variants.size <= 1) return
        val nextIndex = (message.currentVariantIndex + delta).coerceIn(0, variants.lastIndex)
        if (nextIndex == message.currentVariantIndex) return
        scope.launch(Dispatchers.IO) {
            db.messageDao().updateMessage(
                message.copy(content = variants[nextIndex], currentVariantIndex = nextIndex)
            )
        }
    }

    private fun parseVariants(message: MessageEntity): List<String> {
        val raw = message.variantsJson ?: return listOf(message.content)
        return try {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).map { arr.getString(it) }
            if (list.isEmpty()) listOf(message.content) else list
        } catch (_: Exception) {
            listOf(message.content)
        }
    }

    private suspend fun resolveProviderForChat(chat: ChatEntity): AiProviderProfileEntity? {
        val byId = chat.providerProfileId?.let { db.aiProviderDao().getProfileById(it) }
        return byId ?: db.aiProviderDao().getDefaultTextProfile()
            ?: db.aiProviderDao().getAllProfilesList().firstOrNull()
    }

    private fun triggerGeneration(chatId: Long, regenerate: Boolean) {
        activeGenerationJob?.cancel()
        activeGenerationJob = scope.launch(Dispatchers.IO) {
            try {
                _errorBanner.value = null
                _isGenerating.value = true
                _streamingText.value = ""

                val chat = db.chatDao().getChatById(chatId)
                    ?: throw IllegalStateException("Чат не найден")
                val character = db.characterDao().getCharacterById(chat.characterId)
                    ?: throw IllegalStateException("Персонаж не найден")
                val profile = resolveProviderForChat(chat)
                    ?: throw IllegalStateException("Не настроен ни один AI-провайдер. Перейдите в раздел «Провайдеры» и добавьте API-ключ.")

                val s = prefs.current
                val persona = chat.personaId?.let { db.userPersonaDao().getPersonaById(it) }
                    ?: db.userPersonaDao().getActivePersona()
                val allMessages = db.messageDao().getMessagesListForChat(chatId)
                val targetMessageToUpdate = if (regenerate) allMessages.lastOrNull { it.sender == "character" } else null
                val historyMessages = if (regenerate && targetMessageToUpdate != null) {
                    allMessages.dropLastWhile { it.id == targetMessageToUpdate.id }
                } else {
                    allMessages
                }

                val recentForPrompt = historyMessages.takeLast(s.contextWindowSize)
                val latestSummary = db.summaryDao().getLatestSummary(chatId)
                val latestRel = db.relationshipDao().getLatestRelationshipTable(chatId)

                // RAG context retrieval
                val lastUserText = historyMessages.lastOrNull { it.sender == "user" }?.content.orEmpty()
                val indexedChunks = try {
                    val loreText = RagManager.extractStandardLoreText(character)
                    if (loreText.isNotBlank()) {
                        val embProvider = RemoteEmbeddingProvider(
                            apiKey = profile.apiKey,
                            baseUrl = profile.baseUrl,
                            providerType = profile.providerType
                        )
                        RagManager.getIndexedChunks(character.id, loreText, embProvider, db.loreChunkDao())
                    } else {
                        emptyList()
                    }
                } catch (_: Exception) {
                    emptyList()
                }
                val queryEmbedding = try {
                    if (indexedChunks.isNotEmpty() && lastUserText.isNotBlank()) {
                        RemoteEmbeddingProvider(
                            apiKey = profile.apiKey,
                            baseUrl = profile.baseUrl,
                            providerType = profile.providerType
                        ).getEmbedding(lastUserText)
                    } else null
                } catch (_: Exception) {
                    null
                }

                val baseSystemPrompt = RoleplayPromptBuilder.buildSystemPrompt(
                    character = character,
                    chat = chat,
                    latestSummary = latestSummary,
                    latestRelationship = latestRel,
                    userPersona = persona,
                    customTemplate = s.customSystemPrompt,
                    maxTokens = s.defaultMaxTokens,
                    lang = s.appLanguage,
                    userLastMessage = lastUserText,
                    queryEmbedding = queryEmbedding,
                    indexedChunks = indexedChunks.ifEmpty { null }
                )

                val result = AiProviderEngine.generateChatCompletion(
                    profile = profile,
                    systemPrompt = baseSystemPrompt,
                    recentMessages = recentForPrompt,
                    openRouterFallbackModels = s.openRouterFallbackModels,
                    geminiSafetyThreshold = s.geminiSafetyThreshold,
                    onTokenStream = if (s.streamingEnabled) { partial ->
                        _streamingText.value = partial
                    } else null,
                    overrideMaxTokens = s.defaultMaxTokens
                )

                result.onSuccess { rawReply ->
                    val cleaned = ResponseCutoffSanitizer.sanitizeAndComplete(rawReply).ifBlank { rawReply }
                    if (regenerate && targetMessageToUpdate != null) {
                        val existingVariants = parseVariants(targetMessageToUpdate).toMutableList()
                        existingVariants.add(cleaned)
                        val arr = JSONArray()
                        existingVariants.forEach { arr.put(it) }
                        db.messageDao().updateMessage(
                            targetMessageToUpdate.copy(
                                content = cleaned,
                                variantsJson = arr.toString(),
                                currentVariantIndex = existingVariants.lastIndex
                            )
                        )
                    } else {
                        db.messageDao().insertMessage(
                            MessageEntity(
                                chatId = chatId,
                                sender = "character",
                                content = cleaned,
                                isTextingMode = chat.isTextingMode,
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    }
                    db.chatDao().updateChat(chat.copy(updatedAt = System.currentTimeMillis()))

                    // Auto summary / memory update
                    runCatching {
                        MemoryEngine.checkAndGenerateMemory(
                            chat = chat,
                            character = character,
                            providerProfile = profile,
                            messageDao = db.messageDao(),
                            summaryDao = db.summaryDao(),
                            relationshipDao = db.relationshipDao(),
                            isRegeneration = regenerate
                        )
                    }
                }.onFailure { err ->
                    showError(err.message ?: "Ошибка генерации ответа")
                }
            } catch (_: CancellationException) {
                // User cancelled generation
            } catch (e: Exception) {
                showError(e.message ?: "Неизвестная ошибка")
            } finally {
                _isGenerating.value = false
                _streamingText.value = ""
            }
        }
    }

    fun triggerManualMemoryUpdate() {
        val chatId = _selectedChatId.value ?: return
        scope.launch(Dispatchers.IO) {
            val chat = db.chatDao().getChatById(chatId) ?: return@launch
            val character = db.characterDao().getCharacterById(chat.characterId) ?: return@launch
            val profile = resolveProviderForChat(chat) ?: run {
                showError("Нет активного провайдера для обновления памяти")
                return@launch
            }
            val persona = chat.personaId?.let { db.userPersonaDao().getPersonaById(it) }
                ?: db.userPersonaDao().getActivePersona()
            showStatus("Обновление хроник и отношений...")
            val ok = runCatching {
                val allMessages = db.messageDao().getMessagesListForChat(chatId)
                val recentMessages = allMessages.takeLast((chat.summaryFrequency * 2).coerceAtLeast(12))
                val msgTextBuilder = StringBuilder()
                for (m in recentMessages) {
                    val author = if (m.sender == "user") (persona?.name?.ifBlank { "Пользователь" } ?: "Пользователь") else character.name
                    msgTextBuilder.append("$author: ${m.content}\n")
                }
                val latestSummary = db.summaryDao().getLatestSummary(chatId)
                val latestRel = db.relationshipDao().getLatestRelationshipTable(chatId)
                val currentBoard = com.example.util.RelationshipBoardHelper.parseBoard(
                    json = latestRel?.boardJson?.takeIf { it.isNotBlank() } ?: character.relationshipBoardJson,
                    mainCharName = character.name,
                    playerName = persona?.name?.ifBlank { "Игрок" } ?: "Игрок",
                    startingRelationship = chat.relationshipType.ifBlank { character.startingRelationship },
                    customRelationship = chat.customRelationship.ifBlank { character.customRelationship },
                    initialTitle = character.initialRelationshipTitle,
                    initialPercent = if (character.initialRelationshipPercent != -1) character.initialRelationshipPercent else -999
                )
                val prompt = RoleplayPromptBuilder.buildSummaryPrompt(
                    characterName = character.name,
                    initialPlot = character.greetingMessage,
                    previousSummary = latestSummary?.summaryText,
                    messagesText = msgTextBuilder.toString(),
                    currentBoard = currentBoard
                )
                val dummyMsg = MessageEntity(chatId = chatId, sender = "user", content = prompt)
                val response = AiProviderEngine.generateChatCompletion(
                    profile = profile,
                    systemPrompt = "Ты модуль аналитики и памяти ролплея. Отвечай СТРОГО в формате JSON.",
                    recentMessages = listOf(dummyMsg)
                ).getOrThrow()
                val firstBrace = response.indexOf('{')
                val lastBrace = response.lastIndexOf('}')
                if (firstBrace != -1 && lastBrace > firstBrace) {
                    val obj = JSONObject(response.substring(firstBrace, lastBrace + 1))
                    val summaryStr = obj.optString("summary", "")
                    if (summaryStr.isNotBlank()) {
                        db.summaryDao().insertSummary(
                            SummaryEntity(
                                chatId = chatId,
                                messageRange = "manual_${allMessages.size}",
                                summaryText = summaryStr,
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    }
                    val relObj = obj.optJSONObject("relationship")
                    if (relObj != null) {
                        val rawStatus = relObj.optString("status", "Знакомые")
                        val rawTrust = relObj.optInt("trustScore", 0).coerceIn(-100, 100)
                        val mood = relObj.optString("mood", "Спокойное")
                        val keyEventsArr = relObj.optJSONArray("keyEvents") ?: JSONArray()
                        val openPlotsArr = relObj.optJSONArray("openPlotThreads") ?: JSONArray()
                        val updatedBoard = com.example.util.RelationshipBoardHelper.applyAiUpdatesToBoard(
                            currentBoard = currentBoard,
                            aiEdgesArray = relObj.optJSONArray("boardEdges"),
                            fallbackMainToPlayerStatus = rawStatus,
                            fallbackMainToPlayerScore = rawTrust,
                            fallbackDescription = if (keyEventsArr.length() > 0) keyEventsArr.optString(0, "") else ""
                        )
                        db.relationshipDao().insertRelationshipTable(
                            RelationshipTableEntity(
                                chatId = chatId,
                                status = rawStatus.ifBlank { updatedBoard.calculateOverallTitle("Знакомые") },
                                trustScore = if (updatedBoard.edges.isNotEmpty()) updatedBoard.calculateAverageScore() else rawTrust,
                                mood = mood,
                                keyEvents = keyEventsArr.toString(),
                                openPlotThreads = openPlotsArr.toString(),
                                boardJson = updatedBoard.toJson(),
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    }
                }
            }
            ok.onSuccess { showStatus("Хроники и таблица отношений обновлены") }
                .onFailure { showError("Ошибка обновления памяти: ${it.message}") }
        }
    }

    // --- RAG Indexing ---

    fun indexCharacterLore(character: CharacterEntity) {
        scope.launch(Dispatchers.IO) {
            try {
                val profile = db.aiProviderDao().getDefaultTextProfile()
                val provider = RemoteEmbeddingProvider(
                    apiKey = profile?.apiKey.orEmpty(),
                    baseUrl = profile?.baseUrl.orEmpty(),
                    providerType = profile?.providerType
                )
                val text = RagManager.extractStandardLoreText(character)
                if (text.isNotBlank()) {
                    RagManager.reindexCharacter(character.id, text, provider, db.loreChunkDao())
                }
                refreshRagCounts()
            } catch (_: Exception) {}
        }
    }

    fun reindexAllCharacters() {
        scope.launch(Dispatchers.IO) {
            showStatus("Переиндексация базы знаний RAG...")
            characters.value.forEach { indexCharacterLore(it) }
            refreshRagCounts()
            showStatus("Индексация RAG завершена")
        }
    }

    private suspend fun refreshRagCounts() {
        val map = mutableMapOf<Long, Int>()
        val allChars = db.characterDao().getAllCharactersList()
        for (c in allChars) {
            map[c.id] = db.loreChunkDao().getChunksForCharacter(c.id).size
        }
        _ragStatus.value = map
    }

    fun openDataDirectory() {
        runCatching {
            val dir = DesktopPaths.dataDir
            if (java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().open(dir)
            }
        }.onFailure {
            showError("Не удалось открыть папку: ${DesktopPaths.dataDir.absolutePath}")
        }
    }

    fun clearDebugLogs() {
        GeminiDebugLogger.clearHistory()
    }
}
