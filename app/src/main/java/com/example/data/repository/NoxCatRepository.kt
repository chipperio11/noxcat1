package com.example.data.repository

import com.example.data.local.AiSkillEntity
import com.example.data.local.ChatDao
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatThreadEntity
import com.example.data.local.ProviderDao
import com.example.data.local.ProviderProfileEntity
import com.example.data.local.SkillDao
import com.example.data.local.UserPreferencesStore
import com.example.data.model.AuthType
import com.example.data.model.ContextTrimMode
import com.example.data.model.GenerationSettings
import com.example.data.model.ProviderKind
import com.example.data.model.StarterPresets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class NoxCatRepository(
    private val chatDao: ChatDao,
    private val providerDao: ProviderDao,
    private val skillDao: SkillDao,
    private val prefs: UserPreferencesStore
) {
    val threads: Flow<List<ChatThreadEntity>> = chatDao.observeThreads()
    val providers: Flow<List<ProviderProfileEntity>> = providerDao.observeProviders()
    val skills: Flow<List<AiSkillEntity>> = skillDao.observeSkills()
    val isDarkMode: Flow<Boolean> = prefs.isDarkMode
    val activeThreadId: Flow<String?> = prefs.activeThreadId
    val activeProviderId: Flow<String> = prefs.activeProviderId
    val generationSettings: Flow<GenerationSettings> = prefs.generationSettings

    fun observeMessages(threadId: String): Flow<List<ChatMessageEntity>> =
        chatDao.observeMessagesForThread(threadId)

    suspend fun ensureSeeded() {
        val existingProviders = providerDao.getAllProvidersOnce()
        if (existingProviders.none { it.id == StarterPresets.GEMINI_DEFAULT_ID }) {
            providerDao.upsertProvider(
                ProviderProfileEntity(
                    id = StarterPresets.GEMINI_DEFAULT_ID,
                    name = "Gemini Default",
                    kind = ProviderKind.GEMINI_SDK.name,
                    baseUrl = "firebase-ai://gemini",
                    authType = AuthType.NONE.name,
                    apiKey = "",
                    extraHeadersJson = "{}",
                    selectedModelId = "gemini-4-hydrogen",
                    cachedModelsJson = JSONArray(StarterPresets.geminiBuiltInModels).toString(),
                    isBuiltIn = true
                )
            )
        }

        if (!prefs.isSeeded.first()) {
            val starterSkills = listOf(
                AiSkillEntity(
                    id = "skill-code-architect",
                    title = "Code Architect",
                    description = "Clean idiomatic code, edge-case rigor, and zero fluff.",
                    instructions = """
                        When writing or reviewing code:
                        1. Favor clean, idiomatic, production-ready implementations without placeholder stubs.
                        2. Proactively call out edge cases, concurrency hazards, and performance bottlenecks.
                        3. Keep prose ultra-concise and lead with the solution.
                    """.trimIndent(),
                    sourceUrl = "preset://code-architect",
                    isActive = false
                ),
                AiSkillEntity(
                    id = "skill-deep-analyst",
                    title = "Deep Analyst",
                    description = "Structured trade-off matrix, assumptions, and verifiable reasoning.",
                    instructions = """
                        Structure complex answers clearly:
                        - State key assumptions upfront.
                        - Compare trade-offs explicitly (latency, cost, maintainability, risk).
                        - Highlight unknowns rather than guessing.
                    """.trimIndent(),
                    sourceUrl = "preset://deep-analyst",
                    isActive = false
                ),
                AiSkillEntity(
                    id = "skill-socratic-tutor",
                    title = "Feline Tutor",
                    description = "Sharp mental models, step-by-step intuition, and practical examples.",
                    instructions = """
                        Explain concepts with crisp intuition first, then technical precision:
                        - Use a concrete analogy or minimal working example.
                        - Break explanations into short scannable steps.
                        - End with one sharp follow-up check question when helpful.
                    """.trimIndent(),
                    sourceUrl = "preset://feline-tutor",
                    isActive = false
                )
            )
            starterSkills.forEach { skillDao.upsertSkill(it) }

            val existingThreads = chatDao.getAllThreadsOnce()
            if (existingThreads.isEmpty()) {
                val initialThread = ChatThreadEntity(
                    id = UUID.randomUUID().toString(),
                    title = "New Session",
                    folderTag = "General"
                )
                chatDao.upsertThread(initialThread)
                prefs.setActiveThreadId(initialThread.id)
            } else if (prefs.activeThreadId.first() == null) {
                prefs.setActiveThreadId(existingThreads.first().id)
            }
            prefs.markSeeded()
        }
    }

    suspend fun createNewThread(folderTag: String = "General"): ChatThreadEntity {
        val thread = ChatThreadEntity(
            id = UUID.randomUUID().toString(),
            title = "New Session",
            folderTag = folderTag
        )
        chatDao.upsertThread(thread)
        prefs.setActiveThreadId(thread.id)
        return thread
    }

    suspend fun selectThread(threadId: String) {
        prefs.setActiveThreadId(threadId)
    }

    suspend fun updateThread(thread: ChatThreadEntity) {
        chatDao.upsertThread(thread.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteThread(threadId: String) {
        chatDao.deleteThreadById(threadId)
        val remaining = chatDao.getAllThreadsOnce()
        if (remaining.isEmpty()) {
            createNewThread()
        } else {
            val currentActive = prefs.activeThreadId.first()
            if (currentActive == threadId || currentActive == null) {
                prefs.setActiveThreadId(remaining.first().id)
            }
        }
    }

    suspend fun upsertMessage(message: ChatMessageEntity) {
        chatDao.upsertMessage(message)
        chatDao.getThreadById(message.threadId)?.let { thread ->
            chatDao.upsertThread(thread.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteMessage(messageId: String) {
        chatDao.deleteMessageById(messageId)
    }

    suspend fun getMessagesOnce(threadId: String): List<ChatMessageEntity> =
        chatDao.getMessagesForThreadOnce(threadId)

    suspend fun searchThreadIdsMatching(query: String): Set<String> {
        if (query.isBlank()) return emptySet()
        return chatDao.searchThreadIdsByMessageContent(query.trim()).toSet()
    }

    suspend fun setDarkMode(isDark: Boolean) = prefs.setDarkMode(isDark)

    suspend fun setActiveProvider(providerId: String) = prefs.setActiveProviderId(providerId)

    suspend fun upsertProvider(provider: ProviderProfileEntity) = providerDao.upsertProvider(provider)

    suspend fun deleteProvider(providerId: String) {
        providerDao.deleteProviderById(providerId)
        if (prefs.activeProviderId.first() == providerId) {
            prefs.setActiveProviderId(StarterPresets.GEMINI_DEFAULT_ID)
        }
    }

    suspend fun upsertSkill(skill: AiSkillEntity) = skillDao.upsertSkill(skill)

    suspend fun toggleSkill(skillId: String, active: Boolean) = skillDao.setSkillActive(skillId, active)

    suspend fun deleteSkill(skillId: String) = skillDao.deleteSkillById(skillId)

    suspend fun updateGenerationSettings(settings: GenerationSettings) =
        prefs.updateGenerationSettings(settings)

    suspend fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("format", "noxcat-backup-v1")
        root.put("exportedAt", System.currentTimeMillis())

        val settings = prefs.generationSettings.first()
        root.put(
            "generationSettings",
            JSONObject().apply {
                put("globalSystemPrompt", settings.globalSystemPrompt)
                put("temperature", settings.temperature.toDouble())
                put("topP", settings.topP.toDouble())
                put("maxOutputTokens", settings.maxOutputTokens)
                put("geminiSafetyUnrestricted", settings.geminiSafetyUnrestricted)
            }
        )
        root.put("activeProviderId", prefs.activeProviderId.first())

        val providersArr = JSONArray()
        providerDao.getAllProvidersOnce().forEach { p ->
            providersArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("kind", p.kind)
                    put("baseUrl", p.baseUrl)
                    put("authType", p.authType)
                    put("apiKey", p.apiKey)
                    put("extraHeadersJson", p.extraHeadersJson)
                    put("selectedModelId", p.selectedModelId)
                    put("cachedModelsJson", p.cachedModelsJson)
                    put("isBuiltIn", p.isBuiltIn)
                    put("createdAt", p.createdAt)
                }
            )
        }
        root.put("providers", providersArr)

        val skillsArr = JSONArray()
        skillDao.getAllSkillsOnce().forEach { s ->
            skillsArr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("title", s.title)
                    put("description", s.description)
                    put("instructions", s.instructions)
                    put("sourceUrl", s.sourceUrl)
                    put("isActive", s.isActive)
                    put("createdAt", s.createdAt)
                }
            )
        }
        root.put("skills", skillsArr)

        val threadsArr = JSONArray()
        chatDao.getAllThreadsOnce().forEach { t ->
            threadsArr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("folderTag", t.folderTag)
                    put("customSystemPrompt", t.customSystemPrompt)
                    put("contextTrimMode", t.contextTrimMode)
                    put("tokenBudget", t.tokenBudget)
                    put("createdAt", t.createdAt)
                    put("updatedAt", t.updatedAt)
                }
            )
        }
        root.put("threads", threadsArr)

        val messagesArr = JSONArray()
        chatDao.getAllMessagesOnce().forEach { m ->
            messagesArr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("threadId", m.threadId)
                    put("role", m.role)
                    put("content", m.content)
                    put("reasoningContent", m.reasoningContent)
                    put("attachmentSummary", m.attachmentSummary)
                    put("attachmentImagePathsJson", m.attachmentImagePathsJson)
                    put("attachmentTextContext", m.attachmentTextContext)
                    put("modelLabel", m.modelLabel)
                    put("timestamp", m.timestamp)
                }
            )
        }
        root.put("messages", messagesArr)

        return root.toString(2)
    }

    suspend fun importBackupJson(rawJson: String): Result<String> = runCatching {
        val root = JSONObject(rawJson)
        val settingsObj = root.optJSONObject("generationSettings")
        if (settingsObj != null) {
            prefs.updateGenerationSettings(
                GenerationSettings(
                    globalSystemPrompt = settingsObj.optString(
                        "globalSystemPrompt",
                        GenerationSettings().globalSystemPrompt
                    ),
                    temperature = settingsObj.optDouble("temperature", 0.7).toFloat(),
                    topP = settingsObj.optDouble("topP", 0.95).toFloat(),
                    maxOutputTokens = settingsObj.optInt("maxOutputTokens", 2048),
                    geminiSafetyUnrestricted = settingsObj.optBoolean("geminiSafetyUnrestricted", false)
                )
            )
        }

        val providersArr = root.optJSONArray("providers")
        var importedProviders = 0
        if (providersArr != null) {
            providerDao.deleteCustomProviders()
            for (i in 0 until providersArr.length()) {
                val o = providersArr.getJSONObject(i)
                providerDao.upsertProvider(
                    ProviderProfileEntity(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        kind = o.optString("kind", ProviderKind.OPENAI_COMPAT.name),
                        baseUrl = o.optString("baseUrl", ""),
                        authType = o.optString("authType", AuthType.BEARER.name),
                        apiKey = o.optString("apiKey", ""),
                        extraHeadersJson = o.optString("extraHeadersJson", "{}"),
                        selectedModelId = o.optString("selectedModelId", ""),
                        cachedModelsJson = o.optString("cachedModelsJson", "[]"),
                        isBuiltIn = o.optBoolean("isBuiltIn", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                importedProviders++
            }
        }

        val skillsArr = root.optJSONArray("skills")
        var importedSkills = 0
        if (skillsArr != null) {
            skillDao.deleteAllSkills()
            for (i in 0 until skillsArr.length()) {
                val o = skillsArr.getJSONObject(i)
                skillDao.upsertSkill(
                    AiSkillEntity(
                        id = o.getString("id"),
                        title = o.getString("title"),
                        description = o.optString("description", ""),
                        instructions = o.getString("instructions"),
                        sourceUrl = o.optString("sourceUrl", ""),
                        isActive = o.optBoolean("isActive", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                importedSkills++
            }
        }

        val threadsArr = root.optJSONArray("threads")
        var importedThreads = 0
        var firstThreadId: String? = null
        if (threadsArr != null) {
            chatDao.deleteAllThreads()
            for (i in 0 until threadsArr.length()) {
                val o = threadsArr.getJSONObject(i)
                val id = o.getString("id")
                if (firstThreadId == null) firstThreadId = id
                chatDao.upsertThread(
                    ChatThreadEntity(
                        id = id,
                        title = o.optString("title", "Imported Chat"),
                        folderTag = o.optString("folderTag", "General"),
                        customSystemPrompt = o.optString("customSystemPrompt", ""),
                        contextTrimMode = o.optString("contextTrimMode", ContextTrimMode.ALL.name),
                        tokenBudget = o.optInt("tokenBudget", 8000),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
                importedThreads++
            }
        }

        val messagesArr = root.optJSONArray("messages")
        var importedMessages = 0
        if (messagesArr != null) {
            for (i in 0 until messagesArr.length()) {
                val o = messagesArr.getJSONObject(i)
                chatDao.upsertMessage(
                    ChatMessageEntity(
                        id = o.getString("id"),
                        threadId = o.getString("threadId"),
                        role = o.optString("role", "user"),
                        content = o.optString("content", ""),
                        reasoningContent = o.optString("reasoningContent", ""),
                        attachmentSummary = o.optString("attachmentSummary", ""),
                        attachmentImagePathsJson = o.optString("attachmentImagePathsJson", "[]"),
                        attachmentTextContext = o.optString("attachmentTextContext", ""),
                        modelLabel = o.optString("modelLabel", ""),
                        timestamp = o.optLong("timestamp", System.currentTimeMillis())
                    )
                )
                importedMessages++
            }
        }

        val activeProv = root.optString("activeProviderId", StarterPresets.GEMINI_DEFAULT_ID)
        if (providerDao.getProviderById(activeProv) != null) {
            prefs.setActiveProviderId(activeProv)
        }
        if (firstThreadId != null) {
            prefs.setActiveThreadId(firstThreadId)
        } else {
            createNewThread()
        }

        "Restored $importedThreads chats ($importedMessages messages), $importedProviders providers, and $importedSkills skills."
    }
}
