package com.example.data.local.dao

import com.example.data.local.entity.StoryEntity
import kotlinx.coroutines.flow.Flow

interface StoryDao {
        fun getAllStories(): Flow<List<StoryEntity>>

        suspend fun getAllStoriesList(): List<StoryEntity>

        suspend fun getStoryById(id: Long): StoryEntity?

        fun getStoryFlow(id: Long): Flow<StoryEntity?>

        suspend fun insertStory(story: StoryEntity): Long

        suspend fun updateStory(story: StoryEntity)

        suspend fun deleteStory(story: StoryEntity)

        suspend fun deleteStoryById(id: Long)

        suspend fun setStoryPinned(id: Long, isPinned: Boolean)

        suspend fun setStoryArchived(id: Long, isArchived: Boolean)

        suspend fun getStoryCount(): Int
}
