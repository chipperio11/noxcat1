package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.AuthType
import com.example.data.model.ContextTrimMode
import com.example.data.model.ProviderKind

@Entity(tableName = "chat_threads")
data class ChatThreadEntity(
    @PrimaryKey val id: String,
    val title: String,
    val folderTag: String = "General",
    val customSystemPrompt: String = "",
    val contextTrimMode: String = ContextTrimMode.ALL.name,
    val tokenBudget: Int = 8000,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatThreadEntity::class,
            parentColumns = ["id"],
            childColumns = ["threadId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("threadId")]
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val threadId: String,
    val role: String, // "user" or "assistant"
    val content: String,
    val reasoningContent: String = "",
    val attachmentSummary: String = "",
    val attachmentImagePathsJson: String = "[]",
    val attachmentTextContext: String = "",
    val modelLabel: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "provider_profiles")
data class ProviderProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: String = ProviderKind.OPENAI_COMPAT.name,
    val baseUrl: String = "",
    val authType: String = AuthType.BEARER.name,
    val apiKey: String = "",
    val extraHeadersJson: String = "{}",
    val selectedModelId: String = "",
    val cachedModelsJson: String = "[]",
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_skills")
data class AiSkillEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val instructions: String,
    val sourceUrl: String = "",
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
