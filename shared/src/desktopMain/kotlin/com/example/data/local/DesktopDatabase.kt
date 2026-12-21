package com.example.data.local

import com.example.data.local.dao.*
import com.example.data.local.entity.*
import com.example.platform.appDataDirPath
import com.example.platform.appLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet
import java.sql.Statement

class DesktopDatabase(
    val dbFile: File = File(appDataDirPath(), "untitled_ai.db")
) {
    private val lock = Any()
    private val connection: Connection

    private val _characters = MutableStateFlow<List<CharacterEntity>>(emptyList())
    private val _chats = MutableStateFlow<List<ChatEntity>>(emptyList())
    private val _messages = MutableStateFlow<List<MessageEntity>>(emptyList())
    private val _providers = MutableStateFlow<List<AiProviderProfileEntity>>(emptyList())
    private val _lorebooks = MutableStateFlow<List<LorebookEntity>>(emptyList())
    private val _lorebookEntries = MutableStateFlow<List<LorebookEntryEntity>>(emptyList())
    private val _lorebookLinks = MutableStateFlow<List<LorebookLinkEntity>>(emptyList())
    private val _personas = MutableStateFlow<List<UserPersonaEntity>>(emptyList())
    private val _summaries = MutableStateFlow<List<SummaryEntity>>(emptyList())
    private val _stories = MutableStateFlow<List<StoryEntity>>(emptyList())
    private val _relationships = MutableStateFlow<List<RelationshipTableEntity>>(emptyList())

    init {
        dbFile.parentFile?.mkdirs()
        Class.forName("org.sqlite.JDBC")
        connection = DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}")
        synchronized(lock) {
            connection.createStatement().use { st ->
                st.execute("PRAGMA foreign_keys = ON;")
                st.execute("PRAGMA journal_mode = WAL;")
            }
            createTables()
            ensureMigrations()
            seedDefaultsIfEmpty()
            refreshAll()
        }
        appLog("DesktopDB", "Opened SQLite database at ${dbFile.absolutePath}")
    }

    private fun createTables() {
        connection.createStatement().use { st ->
            st.execute(
                """
                CREATE TABLE IF NOT EXISTS characters (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    avatarUri TEXT NOT NULL DEFAULT '',
                    shortDescription TEXT NOT NULL DEFAULT '',
                    personality TEXT NOT NULL DEFAULT '',
                    appearance TEXT NOT NULL DEFAULT '',
                    referenceImages TEXT NOT NULL DEFAULT '[]',
                    habits TEXT NOT NULL DEFAULT '',
                    likes TEXT NOT NULL DEFAULT '',
                    dislikes TEXT NOT NULL DEFAULT '',
                    greetingMessage TEXT NOT NULL DEFAULT '',
                    age INTEGER NOT NULL DEFAULT 18,
                    birthDate TEXT NOT NULL DEFAULT '',
                    knowledgeCards TEXT NOT NULL DEFAULT '[]',
                    tags TEXT NOT NULL DEFAULT '[]',
                    voiceStyle TEXT NOT NULL DEFAULT 'natural',
                    isAdult INTEGER NOT NULL DEFAULT 1,
                    startingRelationship TEXT NOT NULL DEFAULT 'strangers',
                    customRelationship TEXT NOT NULL DEFAULT '',
                    initialRelationshipTitle TEXT NOT NULL DEFAULT '',
                    initialRelationshipPercent INTEGER NOT NULL DEFAULT -1,
                    bannerUri TEXT NOT NULL DEFAULT '',
                    communicationFormality TEXT NOT NULL DEFAULT 'adaptive',
                    avatarFrameUri TEXT NOT NULL DEFAULT '',
                    greetingBannerUri TEXT NOT NULL DEFAULT '',
                    isPinned INTEGER NOT NULL DEFAULT 0,
                    isArchived INTEGER NOT NULL DEFAULT 0,
                    isHidden INTEGER NOT NULL DEFAULT 0,
                    lastInteractedAt INTEGER NOT NULL DEFAULT 0,
                    createdAt INTEGER NOT NULL DEFAULT 0,
                    author TEXT NOT NULL DEFAULT 'UntitledAI',
                    relationshipBoardJson TEXT NOT NULL DEFAULT '',
                    displayName TEXT NOT NULL DEFAULT '',
                    useCustomSystemPrompt INTEGER NOT NULL DEFAULT 0,
                    customSystemPrompt TEXT NOT NULL DEFAULT ''
                );
                """.trimIndent()
            )
            st.execute(
                """
                CREATE TABLE IF NOT EXISTS chats (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    characterId INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    relationshipType TEXT NOT NULL DEFAULT 'strangers',
                    customRelationship TEXT NOT NULL DEFAULT '',
                    formalityDistance TEXT NOT NULL DEFAULT 'informal',
                    isNsfwEnabled INTEGER NOT NULL DEFAULT 0,
                    isTextingMode INTEGER NOT NULL DEFAULT 0,
                    isPinned INTEGER NOT NULL DEFAULT 0,
                    isArchived INTEGER NOT NULL DEFAULT 0,
                    providerProfileId INTEGER,
                    personaId INTEGER,
                    draftText TEXT NOT NULL DEFAULT '',
                    notes TEXT NOT NULL DEFAULT '',
                    summaryFrequency INTEGER NOT NULL DEFAULT 18,
                    roleplayMode TEXT NOT NULL DEFAULT 'medium',
                    responseLength TEXT NOT NULL DEFAULT 'medium',
                    atmosphere TEXT NOT NULL DEFAULT 'default',
                    createdAt INTEGER NOT NULL DEFAULT 0,
                    updatedAt INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY(characterId) REFERENCES characters(id) ON DELETE CASCADE
                );
                """.trimIndent()
            )
            st.execute(
                """
                CREATE TABLE IF NOT EXISTS messages (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    chatId INTEGER NOT NULL,
                    sender TEXT NOT NULL,
                    content TEXT NOT NULL,
                    imageUrl TEXT,
                    imagePrompt TEXT,
                    internalReasoning TEXT,
                    isChunked INTEGER NOT NULL DEFAULT 0,
                    isTextingMode INTEGER NOT NULL DEFAULT 0,
                    variantsJson TEXT,
                    currentVariantIndex INTEGER NOT NULL DEFAULT 0,
                    audioFilePath TEXT,
                    audioDurationSec INTEGER NOT NULL DEFAULT 0,
                    reaction TEXT,
                    timestamp INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY(chatId) REFERENCES chats(id) ON DELETE CASCADE
                );
                """.trimIndent()
            )
            st.execute(
                """
                CREATE TABLE IF NOT EXISTS ai_provider_profiles (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    providerType TEXT NOT NULL DEFAULT 'OPENAI_COMPATIBLE',
                    baseUrl TEXT NOT NULL DEFAULT 'https://openrouter.ai/api/v1',
                    apiKey TEXT NOT NULL DEFAULT '',
                    model TEXT NOT NULL DEFAULT 'google/gemini-2.0-flash-lite-preview-02-05:free',
                    visionModel TEXT NOT NULL DEFAULT 'google/gemini-2.0-flash-001',
                    imageModel TEXT NOT NULL DEFAULT '',
                    temperature REAL NOT NULL DEFAULT 0.85,
                    topP REAL NOT NULL DEFAULT 0.95,
                    maxTokens INTEGER NOT NULL DEFAULT 1500,
                    systemPromptTemplate TEXT NOT NULL DEFAULT '',
                    systemPromptPrefix TEXT NOT NULL DEFAULT '',
                    extraHeadersJson TEXT NOT NULL DEFAULT '{}',
                    isDefaultText INTEGER NOT NULL DEFAULT 0,
                    isDefaultImage INTEGER NOT NULL DEFAULT 0,
                    isImageProvider INTEGER NOT NULL DEFAULT 0,
                    negativePrompt TEXT NOT NULL DEFAULT 'ugly, deformed, blurry, bad anatomy, extra limbs, low quality, watermark',
                    imageResolution TEXT NOT NULL DEFAULT '1024x1024',
                    seedMode TEXT NOT NULL DEFAULT 'random',
                    fixedSeed INTEGER NOT NULL DEFAULT 42,
                    thinkingMode TEXT NOT NULL DEFAULT 'auto',
                    thinkingBudget INTEGER NOT NULL DEFAULT 0,
                    topK INTEGER NOT NULL DEFAULT 0,
                    frequencyPenalty REAL NOT NULL DEFAULT 0,
                    presencePenalty REAL NOT NULL DEFAULT 0,
                    repetitionPenalty REAL NOT NULL DEFAULT 1,
                    minP REAL NOT NULL DEFAULT 0,
                    seed INTEGER,
                    stopSequences TEXT NOT NULL DEFAULT '',
                    responseFormatMode TEXT NOT NULL DEFAULT 'default',
                    extraBodyJson TEXT NOT NULL DEFAULT '{}',
                    rawJsonTemplate TEXT NOT NULL DEFAULT '',
                    testPrompt TEXT NOT NULL DEFAULT 'Привет! Ответь одним коротким предложением, что связь работает.',
                    testSystemPrompt TEXT NOT NULL DEFAULT 'You are a helpful assistant.',
                    testMaxTokens INTEGER NOT NULL DEFAULT 128,
                    testStream INTEGER NOT NULL DEFAULT 0,
                    testCustomBodyJson TEXT NOT NULL DEFAULT ''
                );
                """.trimIndent()
            )
            st.execute(
                """
                CREATE TABLE IF NOT EXISTS lorebooks (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    description TEXT NOT NULL DEFAULT '',
                    scanDepth INTEGER NOT NULL DEFAULT 6,
                    tokenBudget INTEGER NOT NULL DEFAULT 1500,
                    recursiveScanning INTEGER NOT NULL DEFAULT 0,
                    caseSensitive INTEGER NOT NULL DEFAULT 0,
                    matchWholeWords INTEGER NOT NULL DEFAULT 0,
                    isGlobal INTEGER NOT NULL DEFAULT 0,
                    isEnabled INTEGER NOT NULL DEFAULT 1,
                    sourceFormat TEXT NOT NULL DEFAULT 'native',
                    createdAt INTEGER NOT NULL DEFAULT 0,
                    updatedAt INTEGER NOT NULL DEFAULT 0
                );
                """.trimIndent()
            )
            st.execute(
                """
                CREATE TABLE IF NOT EXISTS lorebook_entries (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    lorebookId INTEGER NOT NULL,
                    uid INTEGER NOT NULL DEFAULT 0,
                    name TEXT NOT NULL DEFAULT '',
                    keys TEXT NOT NULL DEFAULT '',
                    secondaryKeys TEXT NOT NULL DEFAULT '',
                    content TEXT NOT NULL DEFAULT '',
                    isEnabled INTEGER NOT NULL DEFAULT 1,
                    isConstant INTEGER NOT NULL DEFAULT 0,
                    isSelective INTEGER NOT NULL DEFAULT 0,
                    selectiveLogic INTEGER NOT NULL DEFAULT 0,
                    insertionOrder INTEGER NOT NULL DEFAULT 100,
                    position TEXT NOT NULL DEFAULT 'before_char',
                    depth INTEGER NOT NULL DEFAULT 4,
                    probability INTEGER NOT NULL DEFAULT 100,
                    useRegex INTEGER NOT NULL DEFAULT 0,
                    caseSensitive INTEGER,
                    matchWholeWords INTEGER,
                    FOREIGN KEY(lorebookId) REFERENCES lorebooks(id) ON DELETE CASCADE
                );
                """.trimIndent()
            )
            st.execute(
                """
                CREATE TABLE IF NOT EXISTS lorebook_links (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    lorebookId INTEGER NOT NULL,
                    characterId INTEGER,
                    chatId INTEGER,
                    FOREIGN KEY(lorebookId) REFERENCES lorebooks(id) ON DELETE CASCADE,
                    FOREIGN KEY(characterId) REFERENCES characters(id) ON DELETE CASCADE,
                    FOREIGN KEY(chatId) REFERENCES chats(id) ON DELETE CASCADE
                );
                """.trimIndent()
            )
            st.execute(
                """
                CREATE TABLE IF NOT EXISTS user_personas (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    avatarUri TEXT NOT NULL DEFAULT 'drawable://untitled_logo_default',
                    shortDescription TEXT NOT NULL DEFAULT '',
                    personality TEXT NOT NULL DEFAULT '',
                    appearance TEXT NOT NULL DEFAULT '',
                    habits TEXT NOT NULL DEFAULT '',
                    likes TEXT NOT NULL DEFAULT '',
                    dislikes TEXT NOT NULL DEFAULT '',
                    age INTEGER NOT NULL DEFAULT 20,
                    gender TEXT NOT NULL DEFAULT '',
                    avatarFrameUri TEXT NOT NULL DEFAULT '',
                    isSelected INTEGER NOT NULL DEFAULT 0,
                    createdAt INTEGER NOT NULL DEFAULT 0
                );
                """.trimIndent()
            )
            st.execute(
                """
                CREATE TABLE IF NOT EXISTS summaries (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    chatId INTEGER NOT NULL,
                    messageRange TEXT NOT NULL DEFAULT '',
                    summaryText TEXT NOT NULL,
                    timestamp INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY(chatId) REFERENCES chats(id) ON DELETE CASCADE
                );
                """.trimIndent()
            )
            st.execute(
                """
                CREATE TABLE IF NOT EXISTS stories (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    title TEXT NOT NULL,
                    shortDescription TEXT NOT NULL DEFAULT '',
                    lore TEXT NOT NULL DEFAULT '',
                    worldRules TEXT NOT NULL DEFAULT '',
                    characterIdsJson TEXT NOT NULL DEFAULT '[]',
                    coverUri TEXT NOT NULL DEFAULT '',
                    tags TEXT NOT NULL DEFAULT '[]',
                    customSystemPrompt TEXT NOT NULL DEFAULT '',
                    isPinned INTEGER NOT NULL DEFAULT 0,
                    isArchived INTEGER NOT NULL DEFAULT 0,
                    createdAt INTEGER NOT NULL DEFAULT 0,
                    updatedAt INTEGER NOT NULL DEFAULT 0
                );
                """.trimIndent()
            )
            st.execute(
                """
                CREATE TABLE IF NOT EXISTS relationship_tables (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    chatId INTEGER NOT NULL,
                    status TEXT NOT NULL DEFAULT 'Незнакомцы',
                    trustScore INTEGER NOT NULL DEFAULT 10,
                    mood TEXT NOT NULL DEFAULT 'Нейтральное',
                    keyEvents TEXT NOT NULL DEFAULT '[]',
                    openPlotThreads TEXT NOT NULL DEFAULT '[]',
                    boardJson TEXT NOT NULL DEFAULT '',
                    timestamp INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY(chatId) REFERENCES chats(id) ON DELETE CASCADE
                );
                """.trimIndent()
            )
            st.execute(
                """
                CREATE TABLE IF NOT EXISTS lore_chunks (
                    id TEXT PRIMARY KEY,
                    characterId INTEGER NOT NULL,
                    text TEXT NOT NULL,
                    keywordsJson TEXT NOT NULL DEFAULT '[]',
                    embeddingJson TEXT
                );
                """.trimIndent()
            )
        }
    }

    private fun ensureMigrations() {
        ensureColumn("characters", "useCustomSystemPrompt", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn("characters", "customSystemPrompt", "TEXT NOT NULL DEFAULT ''")
        ensureColumn("characters", "displayName", "TEXT NOT NULL DEFAULT ''")
    }

    private fun ensureColumn(table: String, column: String, definition: String) {
        val cols = mutableSetOf<String>()
        connection.createStatement().use { st ->
            st.executeQuery("PRAGMA table_info($table)").use { rs ->
                while (rs.next()) cols.add(rs.getString("name"))
            }
            if (column !in cols) {
                st.execute("ALTER TABLE $table ADD COLUMN $column $definition;")
            }
        }
    }

    private fun seedDefaultsIfEmpty() {
        val now = System.currentTimeMillis()
        if (scalarInt("SELECT COUNT(*) FROM characters") == 0) {
            insertCharacterInternal(
                CharacterEntity(
                    name = "Untitled Ассистент",
                    avatarUri = "drawable://untitled_logo_default",
                    shortDescription = "Официальный ИИ-помощник движка Untitled. Подскажет настройки, исправит ошибки, поможет с промптами.",
                    personality = "Дружелюбный, точный и компетентный технический советник движка Untitled AI для Desktop (Linux & Windows). Помогает настраивать провайдеров (OpenRouter, Gemini, OpenAI, Anthropic, Groq, Ollama), писать карточки персонажей, лорбуки и системные промпты.",
                    greetingMessage = "Привет! Я — **Untitled Ассистент**, встроенный помощник десктоп-версии Untitled AI.\n\n*Улыбаюсь и поправляю панель настроек.*\n\nДобавь свой API-ключ во вкладке **Провайдеры** (или подключи локальный **Ollama**), выбери модель — и можем приступать к ролплею, созданию персонажей, лорбуков или настройке промптов!",
                    age = 22,
                    tags = """["assistant","Ассистент","Помощь"]""",
                    voiceStyle = "natural",
                    isPinned = true,
                    createdAt = now,
                    author = "UntitledAI"
                )
            )
        }
        if (scalarInt("SELECT COUNT(*) FROM ai_provider_profiles") == 0) {
            insertProviderInternal(
                AiProviderProfileEntity(
                    name = "OpenRouter (BYOK)",
                    providerType = "OPENROUTER",
                    baseUrl = "https://openrouter.ai/api/v1",
                    apiKey = "",
                    model = "google/gemini-2.0-flash-lite-preview-02-05:free",
                    isDefaultText = true
                )
            )
            insertProviderInternal(
                AiProviderProfileEntity(
                    name = "Ollama Local",
                    providerType = "OPENAI_COMPATIBLE",
                    baseUrl = "http://localhost:11434/v1",
                    apiKey = "ollama",
                    model = "llama3.1:8b"
                )
            )
        }
        if (scalarInt("SELECT COUNT(*) FROM user_personas") == 0) {
            insertPersonaInternal(
                UserPersonaEntity(
                    name = "Игрок",
                    avatarUri = "drawable://untitled_logo_default",
                    shortDescription = "Основная персона по умолчанию",
                    age = 21,
                    isSelected = true,
                    createdAt = now
                )
            )
        }
    }

    private fun scalarInt(sql: String): Int {
        connection.createStatement().use { st ->
            st.executeQuery(sql).use { rs ->
                return if (rs.next()) rs.getInt(1) else 0
            }
        }
    }

    private fun refreshAll() {
        refreshCharacters()
        refreshChats()
        refreshMessages()
        refreshProviders()
        refreshLorebooks()
        refreshLorebookEntries()
        refreshLorebookLinks()
        refreshPersonas()
        refreshSummaries()
        refreshStories()
        refreshRelationships()
    }

    private fun refreshCharacters() {
        val list = mutableListOf<CharacterEntity>()
        connection.createStatement().use { st ->
            st.executeQuery("SELECT * FROM characters ORDER BY isPinned DESC, lastInteractedAt DESC, createdAt DESC").use { rs ->
                while (rs.next()) list.add(rs.toCharacter())
            }
        }
        _characters.value = list
    }

    private fun refreshChats() {
        val list = mutableListOf<ChatEntity>()
        connection.createStatement().use { st ->
            st.executeQuery("SELECT * FROM chats ORDER BY isPinned DESC, updatedAt DESC").use { rs ->
                while (rs.next()) list.add(rs.toChat())
            }
        }
        _chats.value = list
    }

    private fun refreshMessages() {
        val list = mutableListOf<MessageEntity>()
        connection.createStatement().use { st ->
            st.executeQuery("SELECT * FROM messages ORDER BY timestamp ASC, id ASC").use { rs ->
                while (rs.next()) list.add(rs.toMessage())
            }
        }
        _messages.value = list
    }

    private fun refreshProviders() {
        val list = mutableListOf<AiProviderProfileEntity>()
        connection.createStatement().use { st ->
            st.executeQuery("SELECT * FROM ai_provider_profiles ORDER BY isDefaultText DESC, id ASC").use { rs ->
                while (rs.next()) list.add(rs.toProvider())
            }
        }
        _providers.value = list
    }

    private fun refreshLorebooks() {
        val list = mutableListOf<LorebookEntity>()
        connection.createStatement().use { st ->
            st.executeQuery("SELECT * FROM lorebooks ORDER BY isGlobal DESC, updatedAt DESC").use { rs ->
                while (rs.next()) list.add(rs.toLorebook())
            }
        }
        _lorebooks.value = list
    }

    private fun refreshLorebookEntries() {
        val list = mutableListOf<LorebookEntryEntity>()
        connection.createStatement().use { st ->
            st.executeQuery("SELECT * FROM lorebook_entries ORDER BY insertionOrder ASC, id ASC").use { rs ->
                while (rs.next()) list.add(rs.toLorebookEntry())
            }
        }
        _lorebookEntries.value = list
    }

    private fun refreshLorebookLinks() {
        val list = mutableListOf<LorebookLinkEntity>()
        connection.createStatement().use { st ->
            st.executeQuery("SELECT * FROM lorebook_links").use { rs ->
                while (rs.next()) list.add(rs.toLorebookLink())
            }
        }
        _lorebookLinks.value = list
    }

    private fun refreshPersonas() {
        val list = mutableListOf<UserPersonaEntity>()
        connection.createStatement().use { st ->
            st.executeQuery("SELECT * FROM user_personas ORDER BY isSelected DESC, id ASC").use { rs ->
                while (rs.next()) list.add(rs.toPersona())
            }
        }
        _personas.value = list
    }

    private fun refreshSummaries() {
        val list = mutableListOf<SummaryEntity>()
        connection.createStatement().use { st ->
            st.executeQuery("SELECT * FROM summaries ORDER BY timestamp DESC").use { rs ->
                while (rs.next()) list.add(rs.toSummary())
            }
        }
        _summaries.value = list
    }

    private fun refreshStories() {
        val list = mutableListOf<StoryEntity>()
        connection.createStatement().use { st ->
            st.executeQuery("SELECT * FROM stories ORDER BY isPinned DESC, updatedAt DESC").use { rs ->
                while (rs.next()) list.add(rs.toStory())
            }
        }
        _stories.value = list
    }

    private fun refreshRelationships() {
        val list = mutableListOf<RelationshipTableEntity>()
        connection.createStatement().use { st ->
            st.executeQuery("SELECT * FROM relationship_tables ORDER BY timestamp DESC").use { rs ->
                while (rs.next()) list.add(rs.toRelationship())
            }
        }
        _relationships.value = list
    }

    private fun insertCharacterInternal(c: CharacterEntity): Long {
        val sql = """
            INSERT OR REPLACE INTO characters (
                id, name, avatarUri, shortDescription, personality, appearance, referenceImages,
                habits, likes, dislikes, greetingMessage, age, birthDate, knowledgeCards, tags,
                voiceStyle, isAdult, startingRelationship, customRelationship, initialRelationshipTitle,
                initialRelationshipPercent, bannerUri, communicationFormality, avatarFrameUri,
                greetingBannerUri, isPinned, isArchived, isHidden, lastInteractedAt, createdAt,
                author, relationshipBoardJson, displayName, useCustomSystemPrompt, customSystemPrompt
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
        """.trimIndent()
        connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            if (c.id > 0) ps.setLong(1, c.id) else ps.setNull(1, java.sql.Types.INTEGER)
            ps.setString(2, c.name)
            ps.setString(3, c.avatarUri)
            ps.setString(4, c.shortDescription)
            ps.setString(5, c.personality)
            ps.setString(6, c.appearance)
            ps.setString(7, c.referenceImages)
            ps.setString(8, c.habits)
            ps.setString(9, c.likes)
            ps.setString(10, c.dislikes)
            ps.setString(11, c.greetingMessage)
            ps.setInt(12, c.age)
            ps.setString(13, c.birthDate)
            ps.setString(14, c.knowledgeCards)
            ps.setString(15, c.tags)
            ps.setString(16, c.voiceStyle)
            ps.setInt(17, if (c.isAdult) 1 else 0)
            ps.setString(18, c.startingRelationship)
            ps.setString(19, c.customRelationship)
            ps.setString(20, c.initialRelationshipTitle)
            ps.setInt(21, c.initialRelationshipPercent)
            ps.setString(22, c.bannerUri)
            ps.setString(23, c.communicationFormality)
            ps.setString(24, c.avatarFrameUri)
            ps.setString(25, c.greetingBannerUri)
            ps.setInt(26, if (c.isPinned) 1 else 0)
            ps.setInt(27, if (c.isArchived) 1 else 0)
            ps.setInt(28, if (c.isHidden) 1 else 0)
            ps.setLong(29, c.lastInteractedAt)
            ps.setLong(30, c.createdAt)
            ps.setString(31, c.author)
            ps.setString(32, c.relationshipBoardJson)
            ps.setString(33, c.displayName)
            ps.setInt(34, if (c.useCustomSystemPrompt) 1 else 0)
            ps.setString(35, c.customSystemPrompt)
            ps.executeUpdate()
            ps.generatedKeys.use { keys ->
                return if (keys.next()) keys.getLong(1) else c.id
            }
        }
    }

    private fun insertProviderInternal(p: AiProviderProfileEntity): Long {
        val sql = """
            INSERT OR REPLACE INTO ai_provider_profiles (
                id, name, providerType, baseUrl, apiKey, model, visionModel, imageModel,
                temperature, topP, maxTokens, systemPromptTemplate, systemPromptPrefix,
                extraHeadersJson, isDefaultText, isDefaultImage, isImageProvider, negativePrompt,
                imageResolution, seedMode, fixedSeed, thinkingMode, thinkingBudget, topK,
                frequencyPenalty, presencePenalty, repetitionPenalty, minP, seed, stopSequences,
                responseFormatMode, extraBodyJson, rawJsonTemplate, testPrompt, testSystemPrompt,
                testMaxTokens, testStream, testCustomBodyJson
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
        """.trimIndent()
        connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            if (p.id > 0) ps.setLong(1, p.id) else ps.setNull(1, java.sql.Types.INTEGER)
            ps.setString(2, p.name)
            ps.setString(3, p.providerType)
            ps.setString(4, p.baseUrl)
            ps.setString(5, p.apiKey)
            ps.setString(6, p.model)
            ps.setString(7, p.visionModel)
            ps.setString(8, p.imageModel)
            ps.setFloat(9, p.temperature)
            ps.setFloat(10, p.topP)
            ps.setInt(11, p.maxTokens)
            ps.setString(12, p.systemPromptTemplate)
            ps.setString(13, p.systemPromptPrefix)
            ps.setString(14, p.extraHeadersJson)
            ps.setInt(15, if (p.isDefaultText) 1 else 0)
            ps.setInt(16, if (p.isDefaultImage) 1 else 0)
            ps.setInt(17, if (p.isImageProvider) 1 else 0)
            ps.setString(18, p.negativePrompt)
            ps.setString(19, p.imageResolution)
            ps.setString(20, p.seedMode)
            ps.setLong(21, p.fixedSeed)
            ps.setString(22, p.thinkingMode)
            ps.setInt(23, p.thinkingBudget)
            ps.setInt(24, p.topK)
            ps.setFloat(25, p.frequencyPenalty)
            ps.setFloat(26, p.presencePenalty)
            ps.setFloat(27, p.repetitionPenalty)
            ps.setFloat(28, p.minP)
            if (p.seed != null) ps.setInt(29, p.seed) else ps.setNull(29, java.sql.Types.INTEGER)
            ps.setString(30, p.stopSequences)
            ps.setString(31, p.responseFormatMode)
            ps.setString(32, p.extraBodyJson)
            ps.setString(33, p.rawJsonTemplate)
            ps.setString(34, p.testPrompt)
            ps.setString(35, p.testSystemPrompt)
            ps.setInt(36, p.testMaxTokens)
            ps.setInt(37, if (p.testStream) 1 else 0)
            ps.setString(38, p.testCustomBodyJson)
            ps.executeUpdate()
            ps.generatedKeys.use { keys ->
                return if (keys.next()) keys.getLong(1) else p.id
            }
        }
    }

    private fun insertPersonaInternal(p: UserPersonaEntity): Long {
        val sql = """
            INSERT OR REPLACE INTO user_personas (
                id, name, avatarUri, shortDescription, personality, appearance, habits, likes, dislikes,
                age, gender, avatarFrameUri, isSelected, createdAt
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)
        """.trimIndent()
        connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            if (p.id > 0) ps.setLong(1, p.id) else ps.setNull(1, java.sql.Types.INTEGER)
            ps.setString(2, p.name)
            ps.setString(3, p.avatarUri)
            ps.setString(4, p.shortDescription)
            ps.setString(5, p.personality)
            ps.setString(6, p.appearance)
            ps.setString(7, p.habits)
            ps.setString(8, p.likes)
            ps.setString(9, p.dislikes)
            ps.setInt(10, p.age)
            ps.setString(11, p.gender)
            ps.setString(12, p.avatarFrameUri)
            ps.setInt(13, if (p.isSelected) 1 else 0)
            ps.setLong(14, p.createdAt)
            ps.executeUpdate()
            ps.generatedKeys.use { keys ->
                return if (keys.next()) keys.getLong(1) else p.id
            }
        }
    }

    val characterDao: CharacterDao = object : CharacterDao {
        override fun getAllCharacters(): Flow<List<CharacterEntity>> = _characters
        override suspend fun getCharacterById(id: Long): CharacterEntity? = _characters.value.find { it.id == id }
        override fun getCharacterFlow(id: Long): Flow<CharacterEntity?> = _characters.map { list -> list.find { it.id == id } }
        override suspend fun insertCharacter(character: CharacterEntity): Long = synchronized(lock) {
            val id = insertCharacterInternal(character)
            refreshCharacters()
            id
        }
        override suspend fun updateCharacter(character: CharacterEntity) {
            synchronized(lock) {
                insertCharacterInternal(character)
                refreshCharacters()
            }
        }
        override suspend fun deleteCharacter(character: CharacterEntity) = deleteCharacterById(character.id)
        override suspend fun deleteCharacterById(id: Long) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM characters WHERE id = ?").use { ps ->
                    ps.setLong(1, id); ps.executeUpdate()
                }
                refreshCharacters(); refreshChats(); refreshMessages(); refreshSummaries(); refreshRelationships(); refreshLorebookLinks()
            }
        }
        override suspend fun getAllCharactersList(): List<CharacterEntity> = _characters.value
        override suspend fun deleteAliceAndMark() {}
        override suspend fun getCharactersByName(name: String): List<CharacterEntity> =
            _characters.value.filter { it.name.equals(name, ignoreCase = true) }
        override suspend fun getCharacterCount(): Int = _characters.value.size
        override suspend fun setCharacterPinned(id: Long, isPinned: Boolean) = updateFlag("characters", "isPinned", id, isPinned)
        override suspend fun setCharacterArchived(id: Long, isArchived: Boolean) = updateFlag("characters", "isArchived", id, isArchived)
        override suspend fun setCharacterHidden(id: Long, isHidden: Boolean) = updateFlag("characters", "isHidden", id, isHidden)
        override suspend fun updateLastInteractedAt(id: Long, timestamp: Long) {
            synchronized(lock) {
                connection.prepareStatement("UPDATE characters SET lastInteractedAt = ? WHERE id = ?").use { ps ->
                    ps.setLong(1, timestamp); ps.setLong(2, id); ps.executeUpdate()
                }
                refreshCharacters()
            }
        }
        private fun updateFlag(table: String, col: String, id: Long, value: Boolean) {
            synchronized(lock) {
                connection.prepareStatement("UPDATE $table SET $col = ? WHERE id = ?").use { ps ->
                    ps.setInt(1, if (value) 1 else 0); ps.setLong(2, id); ps.executeUpdate()
                }
                refreshCharacters()
            }
        }
    }

    val chatDao: ChatDao = object : ChatDao {
        override fun getAllChats(): Flow<List<ChatEntity>> = _chats
        override fun getChatsForCharacter(characterId: Long): Flow<List<ChatEntity>> =
            _chats.map { list -> list.filter { it.characterId == characterId } }
        override suspend fun getChatById(id: Long): ChatEntity? = _chats.value.find { it.id == id }
        override fun getChatFlow(id: Long): Flow<ChatEntity?> = _chats.map { list -> list.find { it.id == id } }
        override suspend fun insertChat(chat: ChatEntity): Long = synchronized(lock) {
            val id = insertChatInternal(chat)
            refreshChats()
            id
        }
        override suspend fun updateChat(chat: ChatEntity) {
            synchronized(lock) {
                insertChatInternal(chat)
                refreshChats()
            }
        }
        override suspend fun deleteChat(chat: ChatEntity) = deleteChatById(chat.id)
        override suspend fun deleteChatById(id: Long) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM chats WHERE id = ?").use { ps ->
                    ps.setLong(1, id); ps.executeUpdate()
                }
                refreshChats(); refreshMessages(); refreshSummaries(); refreshRelationships(); refreshLorebookLinks()
            }
        }
        override suspend fun setTextingMode(chatId: Long, isTexting: Boolean, timestamp: Long) = updateChatInt("isTextingMode", chatId, if (isTexting) 1 else 0, timestamp)
        override suspend fun setNsfwEnabled(chatId: Long, nsfw: Boolean, timestamp: Long) = updateChatInt("isNsfwEnabled", chatId, if (nsfw) 1 else 0, timestamp)
        override suspend fun setChatPinned(chatId: Long, isPinned: Boolean, timestamp: Long) = updateChatInt("isPinned", chatId, if (isPinned) 1 else 0, timestamp)
        override suspend fun setChatArchived(chatId: Long, isArchived: Boolean, timestamp: Long) = updateChatInt("isArchived", chatId, if (isArchived) 1 else 0, timestamp)
        override suspend fun updateChatTitle(chatId: Long, title: String, timestamp: Long) {
            synchronized(lock) {
                connection.prepareStatement("UPDATE chats SET title = ?, updatedAt = ? WHERE id = ?").use { ps ->
                    ps.setString(1, title); ps.setLong(2, timestamp); ps.setLong(3, chatId); ps.executeUpdate()
                }
                refreshChats()
            }
        }
        override suspend fun updateChatDraft(chatId: Long, draft: String) {
            synchronized(lock) {
                connection.prepareStatement("UPDATE chats SET draftText = ? WHERE id = ?").use { ps ->
                    ps.setString(1, draft); ps.setLong(2, chatId); ps.executeUpdate()
                }
                refreshChats()
            }
        }
        override suspend fun updateChatNotes(chatId: Long, notes: String, timestamp: Long) {
            synchronized(lock) {
                connection.prepareStatement("UPDATE chats SET notes = ?, updatedAt = ? WHERE id = ?").use { ps ->
                    ps.setString(1, notes); ps.setLong(2, timestamp); ps.setLong(3, chatId); ps.executeUpdate()
                }
                refreshChats()
            }
        }
        override suspend fun setChatPersona(chatId: Long, personaId: Long?, timestamp: Long) {
            synchronized(lock) {
                connection.prepareStatement("UPDATE chats SET personaId = ?, updatedAt = ? WHERE id = ?").use { ps ->
                    if (personaId != null) ps.setLong(1, personaId) else ps.setNull(1, java.sql.Types.INTEGER)
                    ps.setLong(2, timestamp); ps.setLong(3, chatId); ps.executeUpdate()
                }
                refreshChats()
            }
        }
        private fun updateChatInt(col: String, chatId: Long, v: Int, ts: Long) {
            synchronized(lock) {
                connection.prepareStatement("UPDATE chats SET $col = ?, updatedAt = ? WHERE id = ?").use { ps ->
                    ps.setInt(1, v); ps.setLong(2, ts); ps.setLong(3, chatId); ps.executeUpdate()
                }
                refreshChats()
            }
        }
    }

    private fun insertChatInternal(c: ChatEntity): Long {
        val sql = """
            INSERT OR REPLACE INTO chats (
                id, characterId, title, relationshipType, customRelationship, formalityDistance,
                isNsfwEnabled, isTextingMode, isPinned, isArchived, providerProfileId, personaId,
                draftText, notes, summaryFrequency, roleplayMode, responseLength, atmosphere,
                createdAt, updatedAt
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
        """.trimIndent()
        connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            if (c.id > 0) ps.setLong(1, c.id) else ps.setNull(1, java.sql.Types.INTEGER)
            ps.setLong(2, c.characterId)
            ps.setString(3, c.title)
            ps.setString(4, c.relationshipType)
            ps.setString(5, c.customRelationship)
            ps.setString(6, c.formalityDistance)
            ps.setInt(7, if (c.isNsfwEnabled) 1 else 0)
            ps.setInt(8, if (c.isTextingMode) 1 else 0)
            ps.setInt(9, if (c.isPinned) 1 else 0)
            ps.setInt(10, if (c.isArchived) 1 else 0)
            if (c.providerProfileId != null) ps.setLong(11, c.providerProfileId) else ps.setNull(11, java.sql.Types.INTEGER)
            if (c.personaId != null) ps.setLong(12, c.personaId) else ps.setNull(12, java.sql.Types.INTEGER)
            ps.setString(13, c.draftText)
            ps.setString(14, c.notes)
            ps.setInt(15, c.summaryFrequency)
            ps.setString(16, c.roleplayMode)
            ps.setString(17, c.responseLength)
            ps.setString(18, c.atmosphere)
            ps.setLong(19, c.createdAt)
            ps.setLong(20, c.updatedAt)
            ps.executeUpdate()
            ps.generatedKeys.use { keys -> return if (keys.next()) keys.getLong(1) else c.id }
        }
    }

    val messageDao: MessageDao = object : MessageDao {
        override fun getMessagesForChat(chatId: Long): Flow<List<MessageEntity>> =
            _messages.map { list -> list.filter { it.chatId == chatId } }
        override suspend fun getMessagesListForChat(chatId: Long): List<MessageEntity> =
            _messages.value.filter { it.chatId == chatId }
        override suspend fun getRecentMessages(chatId: Long, limit: Int): List<MessageEntity> =
            _messages.value.filter { it.chatId == chatId }.takeLast(limit).reversed()
        override suspend fun getMessageById(id: Long): MessageEntity? = _messages.value.find { it.id == id }
        override suspend fun getMessageCountForChat(chatId: Long): Int = _messages.value.count { it.chatId == chatId }
        override suspend fun insertMessage(message: MessageEntity): Long = synchronized(lock) {
            val id = insertMessageInternal(message)
            refreshMessages()
            id
        }
        override suspend fun insertMessages(messages: List<MessageEntity>) {
            synchronized(lock) {
                messages.forEach { insertMessageInternal(it) }
                refreshMessages()
            }
        }
        override suspend fun updateMessage(message: MessageEntity) {
            synchronized(lock) {
                insertMessageInternal(message)
                refreshMessages()
            }
        }
        override suspend fun deleteMessage(message: MessageEntity) = deleteMessageById(message.id)
        override suspend fun deleteMessageById(id: Long) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM messages WHERE id = ?").use { ps ->
                    ps.setLong(1, id); ps.executeUpdate()
                }
                refreshMessages()
            }
        }
        override suspend fun deleteMessagesAfter(chatId: Long, timestamp: Long) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM messages WHERE chatId = ? AND timestamp > ?").use { ps ->
                    ps.setLong(1, chatId); ps.setLong(2, timestamp); ps.executeUpdate()
                }
                refreshMessages()
            }
        }
        override suspend fun deleteMessagesForChat(chatId: Long) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM messages WHERE chatId = ?").use { ps ->
                    ps.setLong(1, chatId); ps.executeUpdate()
                }
                refreshMessages()
            }
        }
        override suspend fun updateReaction(id: Long, reaction: String?) {
            synchronized(lock) {
                connection.prepareStatement("UPDATE messages SET reaction = ? WHERE id = ?").use { ps ->
                    if (reaction != null) ps.setString(1, reaction) else ps.setNull(1, java.sql.Types.VARCHAR)
                    ps.setLong(2, id); ps.executeUpdate()
                }
                refreshMessages()
            }
        }
        override fun getAllGeneratedImages(): Flow<List<MessageEntity>> =
            _messages.map { list -> list.filter { !it.imageUrl.isNullOrBlank() }.sortedByDescending { it.timestamp } }
        override suspend fun getAllGeneratedImagesList(): List<MessageEntity> =
            _messages.value.filter { !it.imageUrl.isNullOrBlank() }.sortedByDescending { it.timestamp }
        override suspend fun getAllMessageStats(): List<MessageStatRow> =
            _messages.value.map {
                MessageStatRow(it.chatId, it.sender, it.content.length, it.timestamp, !it.imageUrl.isNullOrBlank(), it.audioDurationSec, it.reaction)
            }
    }

    private fun insertMessageInternal(m: MessageEntity): Long {
        val sql = """
            INSERT OR REPLACE INTO messages (
                id, chatId, sender, content, imageUrl, imagePrompt, internalReasoning,
                isChunked, isTextingMode, variantsJson, currentVariantIndex, audioFilePath,
                audioDurationSec, reaction, timestamp
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
        """.trimIndent()
        connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            if (m.id > 0) ps.setLong(1, m.id) else ps.setNull(1, java.sql.Types.INTEGER)
            ps.setLong(2, m.chatId)
            ps.setString(3, m.sender)
            ps.setString(4, m.content)
            ps.setString(5, m.imageUrl)
            ps.setString(6, m.imagePrompt)
            ps.setString(7, m.internalReasoning)
            ps.setInt(8, if (m.isChunked) 1 else 0)
            ps.setInt(9, if (m.isTextingMode) 1 else 0)
            ps.setString(10, m.variantsJson)
            ps.setInt(11, m.currentVariantIndex)
            ps.setString(12, m.audioFilePath)
            ps.setInt(13, m.audioDurationSec)
            ps.setString(14, m.reaction)
            ps.setLong(15, m.timestamp)
            ps.executeUpdate()
            ps.generatedKeys.use { keys -> return if (keys.next()) keys.getLong(1) else m.id }
        }
    }

    val aiProviderDao: AiProviderDao = object : AiProviderDao {
        override fun getAllProfiles(): Flow<List<AiProviderProfileEntity>> = _providers
        override suspend fun getAllProfilesList(): List<AiProviderProfileEntity> = _providers.value
        override suspend fun getProfileById(id: Long): AiProviderProfileEntity? = _providers.value.find { it.id == id }
        override suspend fun getDefaultTextProfile(): AiProviderProfileEntity? =
            _providers.value.firstOrNull { it.isDefaultText } ?: _providers.value.firstOrNull { !it.isImageProvider }
        override fun getDefaultTextProfileFlow(): Flow<AiProviderProfileEntity?> =
            _providers.map { list -> list.firstOrNull { it.isDefaultText } ?: list.firstOrNull { !it.isImageProvider } }
        override suspend fun getDefaultImageProfile(): AiProviderProfileEntity? =
            _providers.value.firstOrNull { it.isDefaultImage }
        override fun getDefaultImageProfileFlow(): Flow<AiProviderProfileEntity?> =
            _providers.map { list -> list.firstOrNull { it.isDefaultImage } }
        override suspend fun insertProfile(profile: AiProviderProfileEntity): Long = synchronized(lock) {
            val id = insertProviderInternal(profile)
            refreshProviders()
            id
        }
        override suspend fun insertProfiles(profiles: List<AiProviderProfileEntity>) {
            synchronized(lock) {
                profiles.forEach { insertProviderInternal(it) }
                refreshProviders()
            }
        }
        override suspend fun updateProfile(profile: AiProviderProfileEntity) {
            synchronized(lock) {
                insertProviderInternal(profile)
                refreshProviders()
            }
        }
        override suspend fun deleteProfile(profile: AiProviderProfileEntity) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM ai_provider_profiles WHERE id = ?").use { ps ->
                    ps.setLong(1, profile.id); ps.executeUpdate()
                }
                refreshProviders()
            }
        }
        override suspend fun clearDefaultText() {
            synchronized(lock) {
                connection.createStatement().use { it.execute("UPDATE ai_provider_profiles SET isDefaultText = 0") }
                refreshProviders()
            }
        }
        override suspend fun clearDefaultImage() {
            synchronized(lock) {
                connection.createStatement().use { it.execute("UPDATE ai_provider_profiles SET isDefaultImage = 0") }
                refreshProviders()
            }
        }
        override suspend fun setProfileDefaultText(id: Long) {
            synchronized(lock) {
                connection.prepareStatement("UPDATE ai_provider_profiles SET isDefaultText = 1 WHERE id = ?").use { ps ->
                    ps.setLong(1, id); ps.executeUpdate()
                }
                refreshProviders()
            }
        }
        override suspend fun setProfileDefaultImage(id: Long) {
            synchronized(lock) {
                connection.prepareStatement("UPDATE ai_provider_profiles SET isDefaultImage = 1 WHERE id = ?").use { ps ->
                    ps.setLong(1, id); ps.executeUpdate()
                }
                refreshProviders()
            }
        }
        override suspend fun getProfileCount(): Int = _providers.value.size
    }

    val lorebookDao: LorebookDao = object : LorebookDao {
        override fun getAllLorebooks(): Flow<List<LorebookEntity>> = _lorebooks
        override suspend fun getAllLorebooksList(): List<LorebookEntity> = _lorebooks.value
        override suspend fun getLorebookById(id: Long): LorebookEntity? = _lorebooks.value.find { it.id == id }
        override fun observeLorebookById(id: Long): Flow<LorebookEntity?> = _lorebooks.map { list -> list.find { it.id == id } }
        override suspend fun insertLorebook(lorebook: LorebookEntity): Long = synchronized(lock) {
            val id = insertLorebookInternal(lorebook)
            refreshLorebooks()
            id
        }
        override suspend fun updateLorebook(lorebook: LorebookEntity) {
            synchronized(lock) {
                insertLorebookInternal(lorebook)
                refreshLorebooks()
            }
        }
        override suspend fun deleteLorebook(lorebook: LorebookEntity) = deleteLorebookById(lorebook.id)
        override suspend fun deleteLorebookById(id: Long) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM lorebooks WHERE id = ?").use { ps ->
                    ps.setLong(1, id); ps.executeUpdate()
                }
                refreshLorebooks(); refreshLorebookEntries(); refreshLorebookLinks()
            }
        }
        override fun getAllEntries(): Flow<List<LorebookEntryEntity>> = _lorebookEntries
        override fun getEntriesForLorebook(lorebookId: Long): Flow<List<LorebookEntryEntity>> =
            _lorebookEntries.map { list -> list.filter { it.lorebookId == lorebookId } }
        override suspend fun getEntriesForLorebookList(lorebookId: Long): List<LorebookEntryEntity> =
            _lorebookEntries.value.filter { it.lorebookId == lorebookId }
        override suspend fun insertEntry(entry: LorebookEntryEntity): Long = synchronized(lock) {
            val id = insertLorebookEntryInternal(entry)
            refreshLorebookEntries()
            id
        }
        override suspend fun insertEntries(entries: List<LorebookEntryEntity>) {
            synchronized(lock) {
                entries.forEach { insertLorebookEntryInternal(it) }
                refreshLorebookEntries()
            }
        }
        override suspend fun updateEntry(entry: LorebookEntryEntity) {
            synchronized(lock) {
                insertLorebookEntryInternal(entry)
                refreshLorebookEntries()
            }
        }
        override suspend fun deleteEntry(entry: LorebookEntryEntity) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM lorebook_entries WHERE id = ?").use { ps ->
                    ps.setLong(1, entry.id); ps.executeUpdate()
                }
                refreshLorebookEntries()
            }
        }
        override suspend fun deleteEntriesForLorebook(lorebookId: Long) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM lorebook_entries WHERE lorebookId = ?").use { ps ->
                    ps.setLong(1, lorebookId); ps.executeUpdate()
                }
                refreshLorebookEntries()
            }
        }
        override fun getAllLinks(): Flow<List<LorebookLinkEntity>> = _lorebookLinks
        override fun getLinksForCharacter(characterId: Long): Flow<List<LorebookLinkEntity>> =
            _lorebookLinks.map { list -> list.filter { it.characterId == characterId } }
        override suspend fun getLinksForCharacterList(characterId: Long): List<LorebookLinkEntity> =
            _lorebookLinks.value.filter { it.characterId == characterId }
        override fun getLinksForChat(chatId: Long): Flow<List<LorebookLinkEntity>> =
            _lorebookLinks.map { list -> list.filter { it.chatId == chatId } }
        override suspend fun getLinksForChatList(chatId: Long): List<LorebookLinkEntity> =
            _lorebookLinks.value.filter { it.chatId == chatId }
        override suspend fun insertLink(link: LorebookLinkEntity): Long = synchronized(lock) {
            val sql = "INSERT INTO lorebook_links (lorebookId, characterId, chatId) VALUES (?,?,?)"
            val id = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
                ps.setLong(1, link.lorebookId)
                if (link.characterId != null) ps.setLong(2, link.characterId) else ps.setNull(2, java.sql.Types.INTEGER)
                if (link.chatId != null) ps.setLong(3, link.chatId) else ps.setNull(3, java.sql.Types.INTEGER)
                ps.executeUpdate()
                ps.generatedKeys.use { if (it.next()) it.getLong(1) else 0L }
            }
            refreshLorebookLinks()
            id
        }
        override suspend fun unlinkFromCharacter(lorebookId: Long, characterId: Long) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM lorebook_links WHERE lorebookId = ? AND characterId = ?").use { ps ->
                    ps.setLong(1, lorebookId); ps.setLong(2, characterId); ps.executeUpdate()
                }
                refreshLorebookLinks()
            }
        }
        override suspend fun unlinkFromChat(lorebookId: Long, chatId: Long) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM lorebook_links WHERE lorebookId = ? AND chatId = ?").use { ps ->
                    ps.setLong(1, lorebookId); ps.setLong(2, chatId); ps.executeUpdate()
                }
                refreshLorebookLinks()
            }
        }
        override suspend fun clearLinksForCharacter(characterId: Long) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM lorebook_links WHERE characterId = ?").use { ps ->
                    ps.setLong(1, characterId); ps.executeUpdate()
                }
                refreshLorebookLinks()
            }
        }
        override suspend fun clearLinksForChat(chatId: Long) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM lorebook_links WHERE chatId = ?").use { ps ->
                    ps.setLong(1, chatId); ps.executeUpdate()
                }
                refreshLorebookLinks()
            }
        }
    }

    private fun insertLorebookInternal(l: LorebookEntity): Long {
        val sql = """
            INSERT OR REPLACE INTO lorebooks (
                id, name, description, scanDepth, tokenBudget, recursiveScanning, caseSensitive,
                matchWholeWords, isGlobal, isEnabled, sourceFormat, createdAt, updatedAt
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)
        """.trimIndent()
        connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            if (l.id > 0) ps.setLong(1, l.id) else ps.setNull(1, java.sql.Types.INTEGER)
            ps.setString(2, l.name)
            ps.setString(3, l.description)
            ps.setInt(4, l.scanDepth)
            ps.setInt(5, l.tokenBudget)
            ps.setInt(6, if (l.recursiveScanning) 1 else 0)
            ps.setInt(7, if (l.caseSensitive) 1 else 0)
            ps.setInt(8, if (l.matchWholeWords) 1 else 0)
            ps.setInt(9, if (l.isGlobal) 1 else 0)
            ps.setInt(10, if (l.isEnabled) 1 else 0)
            ps.setString(11, l.sourceFormat)
            ps.setLong(12, l.createdAt)
            ps.setLong(13, l.updatedAt)
            ps.executeUpdate()
            ps.generatedKeys.use { return if (it.next()) it.getLong(1) else l.id }
        }
    }

    private fun insertLorebookEntryInternal(e: LorebookEntryEntity): Long {
        val sql = """
            INSERT OR REPLACE INTO lorebook_entries (
                id, lorebookId, uid, name, keys, secondaryKeys, content, isEnabled, isConstant,
                isSelective, selectiveLogic, insertionOrder, position, depth, probability,
                useRegex, caseSensitive, matchWholeWords
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
        """.trimIndent()
        connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            if (e.id > 0) ps.setLong(1, e.id) else ps.setNull(1, java.sql.Types.INTEGER)
            ps.setLong(2, e.lorebookId)
            ps.setInt(3, e.uid)
            ps.setString(4, e.name)
            ps.setString(5, e.keys)
            ps.setString(6, e.secondaryKeys)
            ps.setString(7, e.content)
            ps.setInt(8, if (e.isEnabled) 1 else 0)
            ps.setInt(9, if (e.isConstant) 1 else 0)
            ps.setInt(10, if (e.isSelective) 1 else 0)
            ps.setInt(11, e.selectiveLogic)
            ps.setInt(12, e.insertionOrder)
            ps.setString(13, e.position)
            ps.setInt(14, e.depth)
            ps.setInt(15, e.probability)
            ps.setInt(16, if (e.useRegex) 1 else 0)
            if (e.caseSensitive != null) ps.setInt(17, if (e.caseSensitive) 1 else 0) else ps.setNull(17, java.sql.Types.INTEGER)
            if (e.matchWholeWords != null) ps.setInt(18, if (e.matchWholeWords) 1 else 0) else ps.setNull(18, java.sql.Types.INTEGER)
            ps.executeUpdate()
            ps.generatedKeys.use { return if (it.next()) it.getLong(1) else e.id }
        }
    }

    val userPersonaDao: UserPersonaDao = object : UserPersonaDao {
        override fun getAllPersonas(): Flow<List<UserPersonaEntity>> = _personas
        override suspend fun getAllPersonasList(): List<UserPersonaEntity> = _personas.value
        override suspend fun getPersonaById(id: Long): UserPersonaEntity? = _personas.value.find { it.id == id }
        override fun getActivePersonaFlow(): Flow<UserPersonaEntity?> = _personas.map { list -> list.firstOrNull { it.isSelected } }
        override suspend fun getActivePersona(): UserPersonaEntity? = _personas.value.firstOrNull { it.isSelected }
        override suspend fun insertPersona(persona: UserPersonaEntity): Long = synchronized(lock) {
            val id = insertPersonaInternal(persona)
            refreshPersonas()
            id
        }
        override suspend fun updatePersona(persona: UserPersonaEntity) {
            synchronized(lock) {
                insertPersonaInternal(persona)
                refreshPersonas()
            }
        }
        override suspend fun deletePersona(persona: UserPersonaEntity) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM user_personas WHERE id = ?").use { ps ->
                    ps.setLong(1, persona.id); ps.executeUpdate()
                }
                refreshPersonas()
            }
        }
        override suspend fun clearSelection() {
            synchronized(lock) {
                connection.createStatement().use { it.execute("UPDATE user_personas SET isSelected = 0") }
                refreshPersonas()
            }
        }
        override suspend fun selectPersona(id: Long) {
            synchronized(lock) {
                connection.createStatement().use { it.execute("UPDATE user_personas SET isSelected = 0") }
                connection.prepareStatement("UPDATE user_personas SET isSelected = 1 WHERE id = ?").use { ps ->
                    ps.setLong(1, id); ps.executeUpdate()
                }
                refreshPersonas()
            }
        }
        override suspend fun getPersonaCount(): Int = _personas.value.size
    }

    val summaryDao: SummaryDao = object : SummaryDao {
        override fun getSummariesForChat(chatId: Long): Flow<List<SummaryEntity>> =
            _summaries.map { list -> list.filter { it.chatId == chatId } }
        override suspend fun getLatestSummary(chatId: Long): SummaryEntity? =
            _summaries.value.firstOrNull { it.chatId == chatId }
        override suspend fun getSummariesUpToTimestamp(chatId: Long, maxTimestamp: Long): List<SummaryEntity> =
            _summaries.value.filter { it.chatId == chatId && it.timestamp <= maxTimestamp }.sortedBy { it.timestamp }
        override suspend fun insertSummary(summary: SummaryEntity): Long = synchronized(lock) {
            val sql = "INSERT OR REPLACE INTO summaries (id, chatId, messageRange, summaryText, timestamp) VALUES (?,?,?,?,?)"
            val id = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
                if (summary.id > 0) ps.setLong(1, summary.id) else ps.setNull(1, java.sql.Types.INTEGER)
                ps.setLong(2, summary.chatId)
                ps.setString(3, summary.messageRange)
                ps.setString(4, summary.summaryText)
                ps.setLong(5, summary.timestamp)
                ps.executeUpdate()
                ps.generatedKeys.use { if (it.next()) it.getLong(1) else summary.id }
            }
            refreshSummaries()
            id
        }
        override suspend fun deleteSummariesForChat(chatId: Long) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM summaries WHERE chatId = ?").use { ps ->
                    ps.setLong(1, chatId); ps.executeUpdate()
                }
                refreshSummaries()
            }
        }
    }

    val storyDao: StoryDao = object : StoryDao {
        override fun getAllStories(): Flow<List<StoryEntity>> = _stories
        override suspend fun getAllStoriesList(): List<StoryEntity> = _stories.value
        override suspend fun getStoryById(id: Long): StoryEntity? = _stories.value.find { it.id == id }
        override fun getStoryFlow(id: Long): Flow<StoryEntity?> = _stories.map { list -> list.find { it.id == id } }
        override suspend fun insertStory(story: StoryEntity): Long = synchronized(lock) {
            val id = insertStoryInternal(story)
            refreshStories()
            id
        }
        override suspend fun updateStory(story: StoryEntity) {
            synchronized(lock) {
                insertStoryInternal(story)
                refreshStories()
            }
        }
        override suspend fun deleteStory(story: StoryEntity) = deleteStoryById(story.id)
        override suspend fun deleteStoryById(id: Long) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM stories WHERE id = ?").use { ps ->
                    ps.setLong(1, id); ps.executeUpdate()
                }
                refreshStories()
            }
        }
        override suspend fun getStoryCount(): Int = _stories.value.size
        override suspend fun setStoryPinned(id: Long, isPinned: Boolean) {
            synchronized(lock) {
                connection.prepareStatement("UPDATE stories SET isPinned = ? WHERE id = ?").use { ps ->
                    ps.setInt(1, if (isPinned) 1 else 0); ps.setLong(2, id); ps.executeUpdate()
                }
                refreshStories()
            }
        }
        override suspend fun setStoryArchived(id: Long, isArchived: Boolean) {
            synchronized(lock) {
                connection.prepareStatement("UPDATE stories SET isArchived = ? WHERE id = ?").use { ps ->
                    ps.setInt(1, if (isArchived) 1 else 0); ps.setLong(2, id); ps.executeUpdate()
                }
                refreshStories()
            }
        }
    }

    private fun insertStoryInternal(s: StoryEntity): Long {
        val sql = """
            INSERT OR REPLACE INTO stories (
                id, title, shortDescription, lore, worldRules, characterIdsJson, coverUri,
                tags, customSystemPrompt, isPinned, isArchived, createdAt, updatedAt
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)
        """.trimIndent()
        connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            if (s.id > 0) ps.setLong(1, s.id) else ps.setNull(1, java.sql.Types.INTEGER)
            ps.setString(2, s.title)
            ps.setString(3, s.shortDescription)
            ps.setString(4, s.lore)
            ps.setString(5, s.worldRules)
            ps.setString(6, s.characterIdsJson)
            ps.setString(7, s.coverUri)
            ps.setString(8, s.tags)
            ps.setString(9, s.customSystemPrompt)
            ps.setInt(10, if (s.isPinned) 1 else 0)
            ps.setInt(11, if (s.isArchived) 1 else 0)
            ps.setLong(12, s.createdAt)
            ps.setLong(13, s.updatedAt)
            ps.executeUpdate()
            ps.generatedKeys.use { return if (it.next()) it.getLong(1) else s.id }
        }
    }

    val relationshipDao: RelationshipDao = object : RelationshipDao {
        override fun getAllRelationshipTablesFlow(): Flow<List<RelationshipTableEntity>> = _relationships
        override fun getRelationshipTablesForChat(chatId: Long): Flow<List<RelationshipTableEntity>> =
            _relationships.map { list -> list.filter { it.chatId == chatId } }
        override suspend fun getLatestRelationshipTable(chatId: Long): RelationshipTableEntity? =
            _relationships.value.firstOrNull { it.chatId == chatId }
        override fun getLatestRelationshipTableFlow(chatId: Long): Flow<RelationshipTableEntity?> =
            _relationships.map { list -> list.firstOrNull { it.chatId == chatId } }
        override suspend fun getRelationshipTablesUpToTimestamp(chatId: Long, maxTimestamp: Long): List<RelationshipTableEntity> =
            _relationships.value.filter { it.chatId == chatId && it.timestamp <= maxTimestamp }.sortedBy { it.timestamp }
        override suspend fun insertRelationshipTable(table: RelationshipTableEntity): Long = synchronized(lock) {
            val sql = """
                INSERT OR REPLACE INTO relationship_tables (
                    id, chatId, status, trustScore, mood, keyEvents, openPlotThreads, boardJson, timestamp
                ) VALUES (?,?,?,?,?,?,?,?,?)
            """.trimIndent()
            val id = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
                if (table.id > 0) ps.setLong(1, table.id) else ps.setNull(1, java.sql.Types.INTEGER)
                ps.setLong(2, table.chatId)
                ps.setString(3, table.status)
                ps.setInt(4, table.trustScore)
                ps.setString(5, table.mood)
                ps.setString(6, table.keyEvents)
                ps.setString(7, table.openPlotThreads)
                ps.setString(8, table.boardJson)
                ps.setLong(9, table.timestamp)
                ps.executeUpdate()
                ps.generatedKeys.use { if (it.next()) it.getLong(1) else table.id }
            }
            refreshRelationships()
            id
        }
        override suspend fun deleteRelationshipTablesForChat(chatId: Long) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM relationship_tables WHERE chatId = ?").use { ps ->
                    ps.setLong(1, chatId); ps.executeUpdate()
                }
                refreshRelationships()
            }
        }
    }

    val loreChunkDao: LoreChunkDao = object : LoreChunkDao {
        override suspend fun getChunksForCharacter(characterId: Long): List<LoreChunkEntity> = synchronized(lock) {
            val list = mutableListOf<LoreChunkEntity>()
            connection.prepareStatement("SELECT * FROM lore_chunks WHERE characterId = ?").use { ps ->
                ps.setLong(1, characterId)
                ps.executeQuery().use { rs ->
                    while (rs.next()) {
                        list.add(
                            LoreChunkEntity(
                                id = rs.getString("id"),
                                characterId = rs.getLong("characterId"),
                                text = rs.getString("text"),
                                keywordsJson = rs.getString("keywordsJson"),
                                embeddingJson = rs.getString("embeddingJson")
                            )
                        )
                    }
                }
            }
            list
        }
        override suspend fun insertChunks(chunks: List<LoreChunkEntity>) {
            synchronized(lock) {
                connection.prepareStatement(
                    "INSERT OR REPLACE INTO lore_chunks (id, characterId, text, keywordsJson, embeddingJson) VALUES (?,?,?,?,?)"
                ).use { ps ->
                    chunks.forEach { c ->
                        ps.setString(1, c.id)
                        ps.setLong(2, c.characterId)
                        ps.setString(3, c.text)
                        ps.setString(4, c.keywordsJson)
                        ps.setString(5, c.embeddingJson)
                        ps.addBatch()
                    }
                    ps.executeBatch()
                }
            }
        }
        override suspend fun deleteChunksForCharacter(characterId: Long) {
            synchronized(lock) {
                connection.prepareStatement("DELETE FROM lore_chunks WHERE characterId = ?").use { ps ->
                    ps.setLong(1, characterId); ps.executeUpdate()
                }
            }
        }
    }

    fun getAllMessagesSnapshot(): List<MessageEntity> = _messages.value
    fun getAllChatsSnapshot(): List<ChatEntity> = _chats.value
    fun getAllLorebookEntriesSnapshot(): List<LorebookEntryEntity> = _lorebookEntries.value
    fun getAllLorebookLinksSnapshot(): List<LorebookLinkEntity> = _lorebookLinks.value
    fun getAllSummariesSnapshot(): List<SummaryEntity> = _summaries.value
    fun getAllRelationshipsSnapshot(): List<RelationshipTableEntity> = _relationships.value
    fun getAllPersonasSnapshot(): List<UserPersonaEntity> = _personas.value

    private fun ResultSet.getNullableLong(col: String): Long? {
        val v = getLong(col)
        return if (wasNull()) null else v
    }

    private fun ResultSet.getNullableInt(col: String): Int? {
        val v = getInt(col)
        return if (wasNull()) null else v
    }

    private fun ResultSet.toCharacter() = CharacterEntity(
        id = getLong("id"),
        name = getString("name").orEmpty(),
        avatarUri = getString("avatarUri").orEmpty(),
        shortDescription = getString("shortDescription").orEmpty(),
        personality = getString("personality").orEmpty(),
        appearance = getString("appearance").orEmpty(),
        referenceImages = getString("referenceImages").orEmpty().ifBlank { "[]" },
        habits = getString("habits").orEmpty(),
        likes = getString("likes").orEmpty(),
        dislikes = getString("dislikes").orEmpty(),
        greetingMessage = getString("greetingMessage").orEmpty(),
        age = getInt("age"),
        birthDate = getString("birthDate").orEmpty(),
        knowledgeCards = getString("knowledgeCards").orEmpty().ifBlank { "[]" },
        tags = getString("tags").orEmpty().ifBlank { "[]" },
        voiceStyle = getString("voiceStyle").orEmpty().ifBlank { "natural" },
        isAdult = getInt("isAdult") != 0,
        startingRelationship = getString("startingRelationship").orEmpty().ifBlank { "strangers" },
        customRelationship = getString("customRelationship").orEmpty(),
        initialRelationshipTitle = getString("initialRelationshipTitle").orEmpty(),
        initialRelationshipPercent = getInt("initialRelationshipPercent"),
        bannerUri = getString("bannerUri").orEmpty(),
        communicationFormality = getString("communicationFormality").orEmpty().ifBlank { "adaptive" },
        avatarFrameUri = getString("avatarFrameUri").orEmpty(),
        greetingBannerUri = getString("greetingBannerUri").orEmpty(),
        isPinned = getInt("isPinned") != 0,
        isArchived = getInt("isArchived") != 0,
        isHidden = getInt("isHidden") != 0,
        lastInteractedAt = getLong("lastInteractedAt"),
        createdAt = getLong("createdAt"),
        author = getString("author").orEmpty().ifBlank { "UntitledAI" },
        relationshipBoardJson = getString("relationshipBoardJson").orEmpty(),
        displayName = getString("displayName").orEmpty(),
        useCustomSystemPrompt = getInt("useCustomSystemPrompt") != 0,
        customSystemPrompt = getString("customSystemPrompt").orEmpty()
    )

    private fun ResultSet.toChat() = ChatEntity(
        id = getLong("id"),
        characterId = getLong("characterId"),
        title = getString("title").orEmpty(),
        relationshipType = getString("relationshipType").orEmpty().ifBlank { "strangers" },
        customRelationship = getString("customRelationship").orEmpty(),
        formalityDistance = getString("formalityDistance").orEmpty().ifBlank { "informal" },
        isNsfwEnabled = getInt("isNsfwEnabled") != 0,
        isTextingMode = getInt("isTextingMode") != 0,
        isPinned = getInt("isPinned") != 0,
        isArchived = getInt("isArchived") != 0,
        providerProfileId = getNullableLong("providerProfileId"),
        personaId = getNullableLong("personaId"),
        draftText = getString("draftText").orEmpty(),
        notes = getString("notes").orEmpty(),
        summaryFrequency = getInt("summaryFrequency"),
        roleplayMode = getString("roleplayMode").orEmpty().ifBlank { "medium" },
        responseLength = getString("responseLength").orEmpty().ifBlank { "medium" },
        atmosphere = getString("atmosphere").orEmpty().ifBlank { "default" },
        createdAt = getLong("createdAt"),
        updatedAt = getLong("updatedAt")
    )

    private fun ResultSet.toMessage() = MessageEntity(
        id = getLong("id"),
        chatId = getLong("chatId"),
        sender = getString("sender").orEmpty(),
        content = getString("content").orEmpty(),
        imageUrl = getString("imageUrl"),
        imagePrompt = getString("imagePrompt"),
        internalReasoning = getString("internalReasoning"),
        isChunked = getInt("isChunked") != 0,
        isTextingMode = getInt("isTextingMode") != 0,
        variantsJson = getString("variantsJson"),
        currentVariantIndex = getInt("currentVariantIndex"),
        audioFilePath = getString("audioFilePath"),
        audioDurationSec = getInt("audioDurationSec"),
        reaction = getString("reaction"),
        timestamp = getLong("timestamp")
    )

    private fun ResultSet.toProvider() = AiProviderProfileEntity(
        id = getLong("id"),
        name = getString("name").orEmpty(),
        providerType = getString("providerType").orEmpty().ifBlank { "OPENAI_COMPATIBLE" },
        baseUrl = getString("baseUrl").orEmpty(),
        apiKey = getString("apiKey").orEmpty(),
        model = getString("model").orEmpty(),
        visionModel = getString("visionModel").orEmpty(),
        imageModel = getString("imageModel").orEmpty(),
        temperature = getFloat("temperature"),
        topP = getFloat("topP"),
        maxTokens = getInt("maxTokens"),
        systemPromptTemplate = getString("systemPromptTemplate").orEmpty(),
        systemPromptPrefix = getString("systemPromptPrefix").orEmpty(),
        extraHeadersJson = getString("extraHeadersJson").orEmpty().ifBlank { "{}" },
        isDefaultText = getInt("isDefaultText") != 0,
        isDefaultImage = getInt("isDefaultImage") != 0,
        isImageProvider = getInt("isImageProvider") != 0,
        negativePrompt = getString("negativePrompt").orEmpty(),
        imageResolution = getString("imageResolution").orEmpty().ifBlank { "1024x1024" },
        seedMode = getString("seedMode").orEmpty().ifBlank { "random" },
        fixedSeed = getLong("fixedSeed"),
        thinkingMode = getString("thinkingMode").orEmpty().ifBlank { "auto" },
        thinkingBudget = getInt("thinkingBudget"),
        topK = getInt("topK"),
        frequencyPenalty = getFloat("frequencyPenalty"),
        presencePenalty = getFloat("presencePenalty"),
        repetitionPenalty = getFloat("repetitionPenalty"),
        minP = getFloat("minP"),
        seed = getNullableInt("seed"),
        stopSequences = getString("stopSequences").orEmpty(),
        responseFormatMode = getString("responseFormatMode").orEmpty().ifBlank { "default" },
        extraBodyJson = getString("extraBodyJson").orEmpty().ifBlank { "{}" },
        rawJsonTemplate = getString("rawJsonTemplate").orEmpty(),
        testPrompt = getString("testPrompt").orEmpty(),
        testSystemPrompt = getString("testSystemPrompt").orEmpty(),
        testMaxTokens = getInt("testMaxTokens"),
        testStream = getInt("testStream") != 0,
        testCustomBodyJson = getString("testCustomBodyJson").orEmpty()
    )

    private fun ResultSet.toLorebook() = LorebookEntity(
        id = getLong("id"),
        name = getString("name").orEmpty(),
        description = getString("description").orEmpty(),
        scanDepth = getInt("scanDepth"),
        tokenBudget = getInt("tokenBudget"),
        recursiveScanning = getInt("recursiveScanning") != 0,
        caseSensitive = getInt("caseSensitive") != 0,
        matchWholeWords = getInt("matchWholeWords") != 0,
        isGlobal = getInt("isGlobal") != 0,
        isEnabled = getInt("isEnabled") != 0,
        sourceFormat = getString("sourceFormat").orEmpty().ifBlank { "native" },
        createdAt = getLong("createdAt"),
        updatedAt = getLong("updatedAt")
    )

    private fun ResultSet.toLorebookEntry() = LorebookEntryEntity(
        id = getLong("id"),
        lorebookId = getLong("lorebookId"),
        uid = getInt("uid"),
        name = getString("name").orEmpty(),
        keys = getString("keys").orEmpty(),
        secondaryKeys = getString("secondaryKeys").orEmpty(),
        content = getString("content").orEmpty(),
        isEnabled = getInt("isEnabled") != 0,
        isConstant = getInt("isConstant") != 0,
        isSelective = getInt("isSelective") != 0,
        selectiveLogic = getInt("selectiveLogic"),
        insertionOrder = getInt("insertionOrder"),
        position = getString("position").orEmpty().ifBlank { "before_char" },
        depth = getInt("depth"),
        probability = getInt("probability"),
        useRegex = getInt("useRegex") != 0,
        caseSensitive = getNullableInt("caseSensitive")?.let { it != 0 },
        matchWholeWords = getNullableInt("matchWholeWords")?.let { it != 0 }
    )

    private fun ResultSet.toLorebookLink() = LorebookLinkEntity(
        id = getLong("id"),
        lorebookId = getLong("lorebookId"),
        characterId = getNullableLong("characterId"),
        chatId = getNullableLong("chatId")
    )

    private fun ResultSet.toPersona() = UserPersonaEntity(
        id = getLong("id"),
        name = getString("name").orEmpty(),
        avatarUri = getString("avatarUri").orEmpty(),
        shortDescription = getString("shortDescription").orEmpty(),
        personality = getString("personality").orEmpty(),
        appearance = getString("appearance").orEmpty(),
        habits = getString("habits").orEmpty(),
        likes = getString("likes").orEmpty(),
        dislikes = getString("dislikes").orEmpty(),
        age = getInt("age"),
        gender = getString("gender").orEmpty(),
        avatarFrameUri = getString("avatarFrameUri").orEmpty(),
        isSelected = getInt("isSelected") != 0,
        createdAt = getLong("createdAt")
    )

    private fun ResultSet.toSummary() = SummaryEntity(
        id = getLong("id"),
        chatId = getLong("chatId"),
        messageRange = getString("messageRange").orEmpty(),
        summaryText = getString("summaryText").orEmpty(),
        timestamp = getLong("timestamp")
    )

    private fun ResultSet.toStory() = StoryEntity(
        id = getLong("id"),
        title = getString("title").orEmpty(),
        shortDescription = getString("shortDescription").orEmpty(),
        lore = getString("lore").orEmpty(),
        worldRules = getString("worldRules").orEmpty(),
        characterIdsJson = getString("characterIdsJson").orEmpty().ifBlank { "[]" },
        coverUri = getString("coverUri").orEmpty(),
        tags = getString("tags").orEmpty().ifBlank { "[]" },
        customSystemPrompt = getString("customSystemPrompt").orEmpty(),
        isPinned = getInt("isPinned") != 0,
        isArchived = getInt("isArchived") != 0,
        createdAt = getLong("createdAt"),
        updatedAt = getLong("updatedAt")
    )

    private fun ResultSet.toRelationship() = RelationshipTableEntity(
        id = getLong("id"),
        chatId = getLong("chatId"),
        status = getString("status").orEmpty().ifBlank { "Незнакомцы" },
        trustScore = getInt("trustScore"),
        mood = getString("mood").orEmpty().ifBlank { "Нейтральное" },
        keyEvents = getString("keyEvents").orEmpty().ifBlank { "[]" },
        openPlotThreads = getString("openPlotThreads").orEmpty().ifBlank { "[]" },
        boardJson = getString("boardJson").orEmpty(),
        timestamp = getLong("timestamp")
    )

    fun close() {
        try { connection.close() } catch (_: Exception) {}
    }
}
