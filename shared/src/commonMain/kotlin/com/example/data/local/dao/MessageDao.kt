package com.example.data.local.dao

import com.example.data.local.entity.MessageEntity
import kotlinx.coroutines.flow.Flow

interface MessageDao {
        fun getMessagesForChat(chatId: Long): Flow<List<MessageEntity>>

        suspend fun getMessagesListForChat(chatId: Long): List<MessageEntity>

        suspend fun getRecentMessages(chatId: Long, limit: Int): List<MessageEntity>

        suspend fun getMessageById(id: Long): MessageEntity?

        suspend fun getMessageCountForChat(chatId: Long): Int

        suspend fun insertMessage(message: MessageEntity): Long

        suspend fun insertMessages(messages: List<MessageEntity>)

        suspend fun updateMessage(message: MessageEntity)

        suspend fun deleteMessage(message: MessageEntity)

        suspend fun deleteMessageById(id: Long)

        suspend fun deleteMessagesAfter(chatId: Long, timestamp: Long)

        suspend fun deleteMessagesForChat(chatId: Long)

        suspend fun updateReaction(id: Long, reaction: String?)

        fun getAllGeneratedImages(): Flow<List<MessageEntity>>

        suspend fun getAllGeneratedImagesList(): List<MessageEntity>

        suspend fun getAllMessageStats(): List<MessageStatRow>
}

data class MessageStatRow(
    val chatId: Long,
    val sender: String,
    val contentLength: Int,
    val timestamp: Long,
    val hasImage: Boolean,
    val audioDurationSec: Int,
    val reaction: String?
)
