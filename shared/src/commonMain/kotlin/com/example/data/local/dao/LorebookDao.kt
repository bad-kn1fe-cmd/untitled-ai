package com.example.data.local.dao

import com.example.data.local.entity.LorebookEntity
import com.example.data.local.entity.LorebookEntryEntity
import com.example.data.local.entity.LorebookLinkEntity
import kotlinx.coroutines.flow.Flow

interface LorebookDao {

        fun getAllLorebooks(): Flow<List<LorebookEntity>>

        suspend fun getAllLorebooksList(): List<LorebookEntity>

        suspend fun getLorebookById(id: Long): LorebookEntity?

        fun observeLorebookById(id: Long): Flow<LorebookEntity?>

        suspend fun insertLorebook(lorebook: LorebookEntity): Long

        suspend fun updateLorebook(lorebook: LorebookEntity)

        suspend fun deleteLorebook(lorebook: LorebookEntity)

        suspend fun deleteLorebookById(id: Long)

    // --- Entries ---

        fun getAllEntries(): Flow<List<LorebookEntryEntity>>

        fun getEntriesForLorebook(lorebookId: Long): Flow<List<LorebookEntryEntity>>

        suspend fun getEntriesForLorebookList(lorebookId: Long): List<LorebookEntryEntity>

        suspend fun insertEntry(entry: LorebookEntryEntity): Long

        suspend fun insertEntries(entries: List<LorebookEntryEntity>)

        suspend fun updateEntry(entry: LorebookEntryEntity)

        suspend fun deleteEntry(entry: LorebookEntryEntity)

        suspend fun deleteEntriesForLorebook(lorebookId: Long)

    // --- Links ---

        fun getAllLinks(): Flow<List<LorebookLinkEntity>>

        fun getLinksForCharacter(characterId: Long): Flow<List<LorebookLinkEntity>>

        suspend fun getLinksForCharacterList(characterId: Long): List<LorebookLinkEntity>

        fun getLinksForChat(chatId: Long): Flow<List<LorebookLinkEntity>>

        suspend fun getLinksForChatList(chatId: Long): List<LorebookLinkEntity>

        suspend fun insertLink(link: LorebookLinkEntity): Long

        suspend fun unlinkFromCharacter(lorebookId: Long, characterId: Long)

        suspend fun unlinkFromChat(lorebookId: Long, chatId: Long)

        suspend fun clearLinksForCharacter(characterId: Long)

        suspend fun clearLinksForChat(chatId: Long)
}
