package com.example.ai.rag

interface EmbeddingProvider {
    suspend fun getEmbedding(text: String): FloatArray?
}
