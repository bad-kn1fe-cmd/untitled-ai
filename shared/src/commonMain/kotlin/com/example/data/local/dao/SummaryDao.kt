package com.example.data.local.dao

import com.example.data.local.entity.SummaryEntity
import kotlinx.coroutines.flow.Flow

interface SummaryDao {
        fun getSummariesForChat(chatId: Long): Flow<List<SummaryEntity>>

        suspend fun getLatestSummary(chatId: Long): SummaryEntity?

        suspend fun getSummariesUpToTimestamp(chatId: Long, maxTimestamp: Long): List<SummaryEntity>

        suspend fun insertSummary(summary: SummaryEntity): Long

        suspend fun deleteSummariesForChat(chatId: Long)
}
