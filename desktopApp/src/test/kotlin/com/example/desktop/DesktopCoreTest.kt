package com.example.desktop

import com.example.ai.engine.ResponseCutoffSanitizer
import com.example.ai.engine.RoleplayPromptBuilder
import com.example.ai.rag.ContextInjector
import com.example.ai.rag.HybridRetriever
import com.example.ai.rag.LocalEmbeddingGenerator
import com.example.ai.rag.TextChunker
import com.example.data.local.entity.CharacterEntity
import com.example.data.local.entity.ChatEntity
import com.example.desktop.data.DesktopCharacterCodec
import com.example.desktop.data.DesktopPreferences
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class DesktopCoreTest {

    @Test
    fun cutoffSanitizerBalancesTagsAndTrimsDanglingTail() {
        val input = "**Алиса** *посмотрела на тебя и улыбнулась.* — Привет! Как твои дела? Я сегодня весь день думала о том, что"
        val output = ResponseCutoffSanitizer.sanitizeAndComplete(input)
        assertEquals("**Алиса** *посмотрела на тебя и улыбнулась.* — Привет! Как твои дела?", output)
    }

    @Test
    fun promptBuilderFormatsPlaceholdersAndBuildsPrompt() {
        val char = CharacterEntity(
            name = "Нова",
            avatarUri = "",
            personality = "Умная и ироничная",
            greetingMessage = "Привет, {{user}}! Я {{char}}."
        )
        assertEquals("Привет, Алекс! Я Нова.", RoleplayPromptBuilder.formatText(char.greetingMessage, char.name, "Алекс"))
        val prompt = RoleplayPromptBuilder.buildSystemPrompt(
            character = char,
            chat = ChatEntity(characterId = 1, title = "Тест"),
            latestSummary = null,
            latestRelationship = null
        )
        assertTrue(prompt.contains("Нова"))
    }

    @Test
    fun ragChunkerAndHybridRetrieverFindRelevantLore() {
        val lore = """
            Королевство Астерия расположено высоко в северных горах и славится своими алхимическими лабораториями.
            Маги ордена Серебряного Клинка хранят древний кристалл памяти в подземной цитадели.
        """.trimIndent()
        val chunks = TextChunker.chunkText(lore, "test").map {
            it.copy(embedding = LocalEmbeddingGenerator.generateVector(it.text))
        }
        assertTrue(chunks.isNotEmpty())
        val queryVec = LocalEmbeddingGenerator.generateVector("кристалл памяти в цитадели")
        val injected = ContextInjector.injectRelevantLore(
            userQuery = "кристалл памяти",
            allChunks = chunks,
            queryEmbedding = queryVec,
            retriever = HybridRetriever()
        )
        assertNotNull(injected)
        assertTrue(injected!!.contains("цитадели") || injected.contains("кристалл"))
    }

    @Test
    fun characterCodecRoundTripPreservesFields() {
        val original = CharacterEntity(
            name = "Кира",
            avatarUri = "",
            shortDescription = "Кибер-детектив из Нео-Токио",
            personality = "Сдержанная, наблюдательная",
            greetingMessage = "*поправила плащ* — Добрый вечер, {{user}}.",
            age = 27,
            author = "Tester",
            tags = "[\"cyberpunk\",\"detective\"]",
            knowledgeCards = "[{\"title\":\"Город\",\"content\":\"Нео-Токио 2099\"}]"
        )
        val json = DesktopCharacterCodec.exportToJson(original)
        val decoded = DesktopCharacterCodec.importFromJson(json).getOrThrow()
        assertEquals(original.name, decoded.name)
        assertEquals(original.shortDescription, decoded.shortDescription)
        assertEquals(original.personality, decoded.personality)
        assertEquals(original.greetingMessage, decoded.greetingMessage)
        assertEquals(original.age, decoded.age)
        assertEquals(original.author, decoded.author)
    }

    @Test
    fun desktopPreferencesPersistAcrossReload() {
        val tempFile = File.createTempFile("untitled_prefs_", ".json")
        tempFile.deleteOnExit()
        val prefs = DesktopPreferences(tempFile)
        prefs.update {
            it.copy(
                themeMode = "cyberpunk",
                appLanguage = "en",
                fontSizeSp = 18,
                streamingEnabled = false
            )
        }
        val reloaded = DesktopPreferences(tempFile).current
        assertEquals("cyberpunk", reloaded.themeMode)
        assertEquals("en", reloaded.appLanguage)
        assertEquals(18, reloaded.fontSizeSp)
        assertFalse(reloaded.streamingEnabled)
    }
}
