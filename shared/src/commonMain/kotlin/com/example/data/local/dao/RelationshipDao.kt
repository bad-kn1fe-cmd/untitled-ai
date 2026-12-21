package com.example.data.local.dao

import com.example.data.local.entity.RelationshipTableEntity
import kotlinx.coroutines.flow.Flow

interface RelationshipDao {
        fun getAllRelationshipTablesFlow(): Flow<List<RelationshipTableEntity>>

        fun getRelationshipTablesForChat(chatId: Long): Flow<List<RelationshipTableEntity>>

        suspend fun getLatestRelationshipTable(chatId: Long): RelationshipTableEntity?

        fun getLatestRelationshipTableFlow(chatId: Long): Flow<RelationshipTableEntity?>

        suspend fun getRelationshipTablesUpToTimestamp(chatId: Long, maxTimestamp: Long): List<RelationshipTableEntity>

        suspend fun insertRelationshipTable(table: RelationshipTableEntity): Long

        suspend fun deleteRelationshipTablesForChat(chatId: Long)
}
