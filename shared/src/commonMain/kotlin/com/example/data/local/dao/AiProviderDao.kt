package com.example.data.local.dao

import com.example.data.local.entity.AiProviderProfileEntity
import kotlinx.coroutines.flow.Flow

interface AiProviderDao {
        fun getAllProfiles(): Flow<List<AiProviderProfileEntity>>

        suspend fun getAllProfilesList(): List<AiProviderProfileEntity>

        suspend fun getProfileById(id: Long): AiProviderProfileEntity?

        suspend fun getDefaultTextProfile(): AiProviderProfileEntity?

        fun getDefaultTextProfileFlow(): Flow<AiProviderProfileEntity?>

        suspend fun getDefaultImageProfile(): AiProviderProfileEntity?

        fun getDefaultImageProfileFlow(): Flow<AiProviderProfileEntity?>

        suspend fun insertProfile(profile: AiProviderProfileEntity): Long

        suspend fun insertProfiles(profiles: List<AiProviderProfileEntity>)

        suspend fun updateProfile(profile: AiProviderProfileEntity)

        suspend fun deleteProfile(profile: AiProviderProfileEntity)

        suspend fun clearDefaultText()

        suspend fun clearDefaultImage()

        suspend fun setDefaultTextProfile(id: Long) {
        clearDefaultText()
        setProfileDefaultText(id)
    }

        suspend fun setDefaultImageProfile(id: Long) {
        clearDefaultImage()
        setProfileDefaultImage(id)
    }

        suspend fun setProfileDefaultText(id: Long)

        suspend fun setProfileDefaultImage(id: Long)

        suspend fun getProfileCount(): Int
}
