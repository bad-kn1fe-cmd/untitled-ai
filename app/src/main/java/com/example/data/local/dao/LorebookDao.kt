package com.example.data.local.dao

import androidx.room.*
import com.example.data.local.entity.LorebookEntity
import com.example.data.local.entity.LorebookEntryEntity
import com.example.data.local.entity.LorebookLinkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LorebookDao {

    @Query("SELECT * FROM lorebooks ORDER BY updatedAt DESC")
    fun getAllLorebooks(): Flow<List<LorebookEntity>>

    @Query("SELECT * FROM lorebooks ORDER BY updatedAt DESC")
    suspend fun getAllLorebooksList(): List<LorebookEntity>

    @Query("SELECT * FROM lorebooks WHERE id = :id")
    suspend fun getLorebookById(id: Long): LorebookEntity?

    @Query("SELECT * FROM lorebooks WHERE id = :id")
    fun observeLorebookById(id: Long): Flow<LorebookEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLorebook(lorebook: LorebookEntity): Long

    @Update
    suspend fun updateLorebook(lorebook: LorebookEntity)

    @Delete
    suspend fun deleteLorebook(lorebook: LorebookEntity)

    @Query("DELETE FROM lorebooks WHERE id = :id")
    suspend fun deleteLorebookById(id: Long)

    // --- Entries ---

    @Query("SELECT * FROM lorebook_entries ORDER BY insertionOrder ASC, id ASC")
    fun getAllEntries(): Flow<List<LorebookEntryEntity>>

    @Query("SELECT * FROM lorebook_entries WHERE lorebookId = :lorebookId ORDER BY insertionOrder ASC, id ASC")
    fun getEntriesForLorebook(lorebookId: Long): Flow<List<LorebookEntryEntity>>

    @Query("SELECT * FROM lorebook_entries WHERE lorebookId = :lorebookId ORDER BY insertionOrder ASC, id ASC")
    suspend fun getEntriesForLorebookList(lorebookId: Long): List<LorebookEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: LorebookEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<LorebookEntryEntity>)

    @Update
    suspend fun updateEntry(entry: LorebookEntryEntity)

    @Delete
    suspend fun deleteEntry(entry: LorebookEntryEntity)

    @Query("DELETE FROM lorebook_entries WHERE lorebookId = :lorebookId")
    suspend fun deleteEntriesForLorebook(lorebookId: Long)

    // --- Links ---

    @Query("SELECT * FROM lorebook_links")
    fun getAllLinks(): Flow<List<LorebookLinkEntity>>

    @Query("SELECT * FROM lorebook_links WHERE characterId = :characterId")
    fun getLinksForCharacter(characterId: Long): Flow<List<LorebookLinkEntity>>

    @Query("SELECT * FROM lorebook_links WHERE characterId = :characterId")
    suspend fun getLinksForCharacterList(characterId: Long): List<LorebookLinkEntity>

    @Query("SELECT * FROM lorebook_links WHERE chatId = :chatId")
    fun getLinksForChat(chatId: Long): Flow<List<LorebookLinkEntity>>

    @Query("SELECT * FROM lorebook_links WHERE chatId = :chatId")
    suspend fun getLinksForChatList(chatId: Long): List<LorebookLinkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLink(link: LorebookLinkEntity): Long

    @Query("DELETE FROM lorebook_links WHERE lorebookId = :lorebookId AND characterId = :characterId")
    suspend fun unlinkFromCharacter(lorebookId: Long, characterId: Long)

    @Query("DELETE FROM lorebook_links WHERE lorebookId = :lorebookId AND chatId = :chatId")
    suspend fun unlinkFromChat(lorebookId: Long, chatId: Long)

    @Query("DELETE FROM lorebook_links WHERE characterId = :characterId")
    suspend fun clearLinksForCharacter(characterId: Long)

    @Query("DELETE FROM lorebook_links WHERE chatId = :chatId")
    suspend fun clearLinksForChat(chatId: Long)
}
