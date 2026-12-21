package com.example.data.datastore

/**
 * Minimal multiplatform UserSettings contract consumed by RoleplayPromptBuilder.
 */
data class UserSettings(
    val appLanguage: String = "ru",
    val ragEnabled: Boolean = false,
    val ragTopK: Int = 5
)
