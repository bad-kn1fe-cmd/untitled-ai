package com.example.data.local.entity


data class SummaryEntity(
     val id: Long = 0,
    val chatId: Long,
    val messageRange: String = "",
    val summaryText: String,
    val timestamp: Long = System.currentTimeMillis()
)
