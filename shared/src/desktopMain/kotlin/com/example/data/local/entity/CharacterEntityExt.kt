package com.example.data.local.entity

import com.example.util.RelationshipBoardHelper
import com.example.util.RelationshipBoardState

fun CharacterEntity.getParsedRelationshipBoard(playerName: String = "Игрок"): RelationshipBoardState {
    return RelationshipBoardHelper.parseBoard(
        json = relationshipBoardJson,
        mainCharName = uiName,
        playerName = playerName,
        startingRelationship = startingRelationship,
        customRelationship = customRelationship,
        initialTitle = initialRelationshipTitle,
        initialPercent = if (initialRelationshipPercent != -1) initialRelationshipPercent else -999
    )
}

fun CharacterEntity.getEffectiveInitialRelTitle(isEn: Boolean = false): String {
    if (relationshipBoardJson.isNotBlank()) {
        val board = getParsedRelationshipBoard()
        if (board.edges.isNotEmpty()) {
            return board.calculateOverallTitle(initialRelationshipTitle.trim())
        }
    }
    if (initialRelationshipTitle.isNotBlank()) return initialRelationshipTitle.trim()
    if (customRelationship.isNotBlank()) return customRelationship.trim()
    return when (startingRelationship) {
        "romantic" -> if (isEn) "Romantic Attraction" else "Любовь"
        "close_friends" -> if (isEn) "Close Friendship" else "Друзья"
        "friends" -> if (isEn) "Friendly Bond" else "Друзья"
        "acquaintances" -> if (isEn) "Acquaintances" else "Симпатия"
        "enemies" -> if (isEn) "Enemies" else "Враги"
        else -> if (isEn) "First Impression" else "Знакомые"
    }
}

fun CharacterEntity.getEffectiveInitialRelPercent(): Int {
    if (relationshipBoardJson.isNotBlank()) {
        val board = getParsedRelationshipBoard()
        if (board.edges.isNotEmpty()) {
            return board.calculateAverageScore()
        }
    }
    if (initialRelationshipPercent != -1 && initialRelationshipPercent in -100..100) return initialRelationshipPercent
    return when (startingRelationship) {
        "romantic" -> 90
        "close_friends" -> 60
        "friends" -> 60
        "acquaintances" -> 40
        "enemies" -> -80
        else -> 0
    }
}
