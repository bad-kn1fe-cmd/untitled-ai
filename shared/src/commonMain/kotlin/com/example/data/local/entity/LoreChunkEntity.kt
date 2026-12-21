package com.example.data.local.entity


data class LoreChunkEntity(
    val id: String,
    val characterId: Long,
    val text: String,
    val keywordsJson: String,
    val embeddingJson: String?
)
