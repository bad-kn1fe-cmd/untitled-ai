package com.example.desktop.data

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.example.data.local.dao.*
import com.example.data.local.entity.*
import kotlinx.coroutines.Dispatchers
import java.io.File

@Database(
    entities = [
        CharacterEntity::class,
        ChatEntity::class,
        MessageEntity::class,
        SummaryEntity::class,
        RelationshipTableEntity::class,
        AiProviderProfileEntity::class,
        UserPersonaEntity::class,
        StoryEntity::class,
        ComicEntity::class,
        LoreChunkEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DesktopDatabase : RoomDatabase() {
    abstract fun characterDao(): CharacterDao
    abstract fun chatDao(): ChatDao
    abstract fun messageDao(): MessageDao
    abstract fun summaryDao(): SummaryDao
    abstract fun relationshipDao(): RelationshipDao
    abstract fun aiProviderDao(): AiProviderDao
    abstract fun userPersonaDao(): UserPersonaDao
    abstract fun storyDao(): StoryDao
    abstract fun comicDao(): ComicDao
    abstract fun loreChunkDao(): LoreChunkDao

    companion object {
        fun create(dbFile: File = DesktopPaths.databaseFile): DesktopDatabase {
            dbFile.parentFile?.mkdirs()
            return Room.databaseBuilder<DesktopDatabase>(
                name = dbFile.absolutePath
            )
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }

        suspend fun seedInitialDataIfEmpty(db: DesktopDatabase) {
            if (db.characterDao().getCharacterCount() == 0) {
                val assistant = CharacterEntity(
                    name = "Untitled Ассистент",
                    avatarUri = "",
                    shortDescription = "Официальный ИИ-помощник движка Untitled. Подскажет настройки, исправит ошибки, поможет с промптами.",
                    personality = "Компетентный, дружелюбный, практичный технический консультант и помощник по движку Untitled.",
                    appearance = "Фирменный стиль Untitled на глубоком темном фоне.",
                    habits = "Дает четкие понятные советы, помогает составить промпты и решить ошибки API",
                    likes = "Чистый код, гибкие настройки моделей, свобода творчества",
                    dislikes = "Искусственная цензура, скрытые лимиты, сбои серверов",
                    greetingMessage = "Привет! Я твой ассистент по движку Untitled Desktop (Linux / Windows).\n\nЯ помогу настроить любые ИИ-провайдеры (OpenRouter, Groq, Gemini, Anthropic, DeepSeek, Ollama), подобрать оптимальные параметры моделей, составить карточку персонажа или персоны пользователя, а также подскажу решение любых ошибок.\n\nЗадавай любые вопросы по приложению или настройкам!",
                    age = 99,
                    knowledgeCards = "[{\"title\":\"Концепция Untitled\",\"content\":\"Локальный ролплей-движок без скрытых подписок, работающий на прямых API-ключах с полной приватностью данных на устройстве.\"}]",
                    tags = "[\"Ассистент\", \"Помощь\", \"Untitled\"]",
                    voiceStyle = "natural",
                    isAdult = true
                )
                val assistantId = db.characterDao().insertCharacter(assistant)
                val chatId = db.chatDao().insertChat(
                    ChatEntity(
                        characterId = assistantId,
                        title = "Помощь и консультации",
                        relationshipType = "friends",
                        formalityDistance = "informal",
                        isNsfwEnabled = true,
                        isTextingMode = true,
                        summaryFrequency = 20
                    )
                )
                db.messageDao().insertMessage(
                    MessageEntity(
                        chatId = chatId,
                        sender = "character",
                        content = assistant.greetingMessage,
                        isTextingMode = true,
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
        }
    }
}
