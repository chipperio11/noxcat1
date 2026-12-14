package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_threads ORDER BY updatedAt DESC")
    fun observeThreads(): Flow<List<ChatThreadEntity>>

    @Query("SELECT * FROM chat_threads ORDER BY updatedAt DESC")
    suspend fun getAllThreadsOnce(): List<ChatThreadEntity>

    @Query("SELECT * FROM chat_threads WHERE id = :id LIMIT 1")
    suspend fun getThreadById(id: String): ChatThreadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertThread(thread: ChatThreadEntity)

    @Query("DELETE FROM chat_threads WHERE id = :id")
    suspend fun deleteThreadById(id: String)

    @Query("DELETE FROM chat_threads")
    suspend fun deleteAllThreads()

    @Query("SELECT * FROM chat_messages WHERE threadId = :threadId ORDER BY timestamp ASC")
    fun observeMessagesForThread(threadId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE threadId = :threadId ORDER BY timestamp ASC")
    suspend fun getMessagesForThreadOnce(threadId: String): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    suspend fun getAllMessagesOnce(): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteMessageById(id: String)

    @Query("SELECT DISTINCT threadId FROM chat_messages WHERE LOWER(content) LIKE '%' || LOWER(:query) || '%'")
    suspend fun searchThreadIdsByMessageContent(query: String): List<String>
}

@Dao
interface ProviderDao {
    @Query("SELECT * FROM provider_profiles ORDER BY isBuiltIn DESC, createdAt ASC")
    fun observeProviders(): Flow<List<ProviderProfileEntity>>

    @Query("SELECT * FROM provider_profiles ORDER BY isBuiltIn DESC, createdAt ASC")
    suspend fun getAllProvidersOnce(): List<ProviderProfileEntity>

    @Query("SELECT * FROM provider_profiles WHERE id = :id LIMIT 1")
    suspend fun getProviderById(id: String): ProviderProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProvider(provider: ProviderProfileEntity)

    @Update
    suspend fun updateProvider(provider: ProviderProfileEntity)

    @Query("DELETE FROM provider_profiles WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteProviderById(id: String)

    @Query("DELETE FROM provider_profiles WHERE isBuiltIn = 0")
    suspend fun deleteCustomProviders()
}

@Dao
interface SkillDao {
    @Query("SELECT * FROM ai_skills ORDER BY isActive DESC, createdAt ASC")
    fun observeSkills(): Flow<List<AiSkillEntity>>

    @Query("SELECT * FROM ai_skills ORDER BY isActive DESC, createdAt ASC")
    suspend fun getAllSkillsOnce(): List<AiSkillEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkill(skill: AiSkillEntity)

    @Query("UPDATE ai_skills SET isActive = :isActive WHERE id = :id")
    suspend fun setSkillActive(id: String, isActive: Boolean)

    @Query("DELETE FROM ai_skills WHERE id = :id")
    suspend fun deleteSkillById(id: String)

    @Query("DELETE FROM ai_skills")
    suspend fun deleteAllSkills()
}
