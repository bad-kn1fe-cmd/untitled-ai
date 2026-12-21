package com.example.data.local.dao

import com.example.data.local.entity.LoreChunkEntity

interface LoreChunkDao {
        suspend fun getChunksForCharacter(characterId: Long): List<LoreChunkEntity>

        suspend fun insertChunks(chunks: List<LoreChunkEntity>)

        suspend fun deleteChunksForCharacter(characterId: Long)
}
