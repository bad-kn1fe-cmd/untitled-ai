package com.example.data.local.dao

import com.example.data.local.entity.ChatEntity
import kotlinx.coroutines.flow.Flow

interface ChatDao {
        fun getAllChats(): Flow<List<ChatEntity>>

        fun getChatsForCharacter(characterId: Long): Flow<List<ChatEntity>>

        suspend fun getChatById(id: Long): ChatEntity?

        fun getChatFlow(id: Long): Flow<ChatEntity?>

        suspend fun insertChat(chat: ChatEntity): Long

        suspend fun updateChat(chat: ChatEntity)

        suspend fun deleteChat(chat: ChatEntity)

        suspend fun deleteChatById(id: Long)

        suspend fun setTextingMode(chatId: Long, isTexting: Boolean, timestamp: Long = System.currentTimeMillis())

        suspend fun setNsfwEnabled(chatId: Long, nsfw: Boolean, timestamp: Long = System.currentTimeMillis())

        suspend fun setChatPinned(chatId: Long, isPinned: Boolean, timestamp: Long = System.currentTimeMillis())

        suspend fun setChatArchived(chatId: Long, isArchived: Boolean, timestamp: Long = System.currentTimeMillis())

        suspend fun updateChatTitle(chatId: Long, title: String, timestamp: Long = System.currentTimeMillis())

        suspend fun updateChatDraft(chatId: Long, draft: String)

        suspend fun updateChatNotes(chatId: Long, notes: String, timestamp: Long = System.currentTimeMillis())

        suspend fun setChatPersona(chatId: Long, personaId: Long?, timestamp: Long = System.currentTimeMillis())
}
