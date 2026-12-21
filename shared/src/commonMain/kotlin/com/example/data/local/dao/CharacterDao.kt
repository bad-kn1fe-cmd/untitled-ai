package com.example.data.local.dao

import com.example.data.local.entity.CharacterEntity
import kotlinx.coroutines.flow.Flow

interface CharacterDao {
        fun getAllCharacters(): Flow<List<CharacterEntity>>

        suspend fun getCharacterById(id: Long): CharacterEntity?

        fun getCharacterFlow(id: Long): Flow<CharacterEntity?>

        suspend fun insertCharacter(character: CharacterEntity): Long

        suspend fun updateCharacter(character: CharacterEntity)

        suspend fun deleteCharacter(character: CharacterEntity)

        suspend fun deleteCharacterById(id: Long)

        suspend fun getAllCharactersList(): List<CharacterEntity>

        suspend fun deleteAliceAndMark()

        suspend fun getCharactersByName(name: String): List<CharacterEntity>

        suspend fun getCharacterCount(): Int

        suspend fun setCharacterPinned(id: Long, isPinned: Boolean)

        suspend fun setCharacterArchived(id: Long, isArchived: Boolean)

        suspend fun setCharacterHidden(id: Long, isHidden: Boolean)

        suspend fun updateLastInteractedAt(id: Long, timestamp: Long)
}
