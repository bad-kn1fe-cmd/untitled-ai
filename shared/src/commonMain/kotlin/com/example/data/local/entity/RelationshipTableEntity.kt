package com.example.data.local.entity


data class RelationshipTableEntity(
     val id: Long = 0,
    val chatId: Long,
    val status: String = "Незнакомцы",
    val trustScore: Int = 10, // 0 - 100
    val mood: String = "Нейтральное",
    val keyEvents: String = "[]", // JSON array of strings
    val openPlotThreads: String = "[]", // JSON array of strings
    val boardJson: String = "", // JSON snapshot of the multi-character Relationship Board
    val timestamp: Long = System.currentTimeMillis()
)
