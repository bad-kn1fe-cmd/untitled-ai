package com.example

import com.example.ai.engine.ResponseCutoffSanitizer
import com.example.ai.engine.RoleplayPromptBuilder
import com.example.data.local.DesktopDatabase
import com.example.data.local.entity.CharacterEntity
import com.example.data.local.entity.ChatEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.repository.DesktopBackupManager
import com.example.data.repository.DesktopCharacterSerializer
import com.example.data.settings.DesktopPreferencesRepository
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopSmokeTest {

    @Test
    fun testDatabaseSeedsAndPersistsCustomSystemPrompt() = runBlocking {
        val tmpDir = createTempDirectory("untitled-kmp-test").toFile()
        try {
            val dbFile = File(tmpDir, "test.db")
            val db = DesktopDatabase(dbFile)
            val chars = db.characterDao.getAllCharactersList()
            assertTrue(chars.isNotEmpty(), "Default assistant character should be seeded")
            val providers = db.aiProviderDao.getAllProfilesList()
            assertTrue(providers.isNotEmpty(), "Default provider profiles should be seeded")

            val charId = db.characterDao.insertCharacter(
                CharacterEntity(
                    name = "TestHero",
                    avatarUri = "",
                    personality = "Brave explorer",
                    useCustomSystemPrompt = true,
                    customSystemPrompt = "You are {{char}} talking to {{user}}."
                )
            )
            val loaded = db.characterDao.getCharacterById(charId)!!
            assertTrue(loaded.useCustomSystemPrompt)
            assertEquals("You are {{char}} talking to {{user}}.", loaded.customSystemPrompt)

            val chatId = db.chatDao.insertChat(ChatEntity(characterId = charId, title = "Adventure"))
            db.messageDao.insertMessage(MessageEntity(chatId = chatId, sender = "user", content = "Hello!"))
            val msgs = db.messageDao.getMessagesListForChat(chatId)
            assertEquals(1, msgs.size)

            val prompt = RoleplayPromptBuilder.buildSystemPrompt(
                character = loaded,
                chat = db.chatDao.getChatById(chatId)!!,
                latestSummary = null,
                latestRelationship = null,
                userLastMessage = "Hello!"
            )
            assertTrue(prompt.contains("TestHero"))

            val roundTripJson = DesktopCharacterSerializer.exportToJson(loaded)
            val imported = DesktopCharacterSerializer.importFromJson(roundTripJson).getOrThrow()
            assertEquals("TestHero", imported.name)
            assertTrue(imported.useCustomSystemPrompt)
            assertEquals("You are {{char}} talking to {{user}}.", imported.customSystemPrompt)

            val prefs = DesktopPreferencesRepository(tmpDir)
            val backupZip = File(tmpDir, "backup.zip")
            val backupMgr = DesktopBackupManager(db, prefs)
            val exportRes = backupMgr.exportBackupJson(backupZip).getOrThrow()
            assertTrue(exportRes.characters >= 2)
            assertTrue(backupZip.exists() && backupZip.length() > 0)

            db.close()
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun testResponseCutoffSanitizer() {
        val raw = "Привет! Я рад тебя видеть, и"
        val cleaned = ResponseCutoffSanitizer.sanitizeAndComplete(raw)
        assertTrue(cleaned.endsWith(".") || cleaned.endsWith("!"))
    }
}
