package com.example.data.local.dao

import com.example.data.local.entity.UserPersonaEntity
import kotlinx.coroutines.flow.Flow

interface UserPersonaDao {
        fun getAllPersonas(): Flow<List<UserPersonaEntity>>

        suspend fun getAllPersonasList(): List<UserPersonaEntity>

        suspend fun getPersonaById(id: Long): UserPersonaEntity?

        fun getActivePersonaFlow(): Flow<UserPersonaEntity?>

        suspend fun getActivePersona(): UserPersonaEntity?

        suspend fun insertPersona(persona: UserPersonaEntity): Long

        suspend fun updatePersona(persona: UserPersonaEntity)

        suspend fun deletePersona(persona: UserPersonaEntity)

        suspend fun clearSelection()

        suspend fun selectPersona(id: Long)

        suspend fun getPersonaCount(): Int
}
