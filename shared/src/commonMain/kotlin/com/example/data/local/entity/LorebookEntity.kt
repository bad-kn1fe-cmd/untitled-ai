package com.example.data.local.entity


data class LorebookEntity(
     val id: Long = 0,
    val name: String,
    val description: String = "",
    val scanDepth: Int = 6,
    val tokenBudget: Int = 1500,
    val recursiveScanning: Boolean = false,
    val caseSensitive: Boolean = false,
    val matchWholeWords: Boolean = false,
    val isGlobal: Boolean = false,
    val isEnabled: Boolean = true,
    val sourceFormat: String = "native", // native, sillytavern, chub, character_card_v2, novelai, agnai, risuai
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class LorebookEntryEntity(
     val id: Long = 0,
    val lorebookId: Long = 0L,
    val uid: Int = 0,
    val name: String = "",
    val keys: String = "", // Comma-separated primary trigger keys
    val secondaryKeys: String = "", // Comma-separated secondary keys
    val content: String = "",
    val isEnabled: Boolean = true,
    val isConstant: Boolean = false,
    val isSelective: Boolean = false,
    val selectiveLogic: Int = 0, // 0 = AND ANY, 1 = NOT ALL, 2 = NOT ANY, 3 = AND ALL
    val insertionOrder: Int = 100,
    val position: String = "before_char", // before_char, after_char, top, bottom
    val depth: Int = 4,
    val probability: Int = 100,
    val useRegex: Boolean = false,
    val caseSensitive: Boolean? = null,
    val matchWholeWords: Boolean? = null
)

data class LorebookLinkEntity(
     val id: Long = 0,
    val lorebookId: Long,
    val characterId: Long? = null,
    val chatId: Long? = null
)
