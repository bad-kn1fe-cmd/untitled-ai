package com.example.data.local.entity


data class MessageEntity(
     val id: Long = 0,
    val chatId: Long,
    val sender: String, // "user", "character", "system"
    val content: String,
    val imageUrl: String? = null,
    val imagePrompt: String? = null,
    val internalReasoning: String? = null,
    val isChunked: Boolean = false,
    val isTextingMode: Boolean = false,
    val variantsJson: String? = null, // JSON array of generated reply alternatives: ["alt1", "alt2", ...]
    val currentVariantIndex: Int = 0,
    val audioFilePath: String? = null,
    val audioDurationSec: Int = 0,
    val reaction: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
