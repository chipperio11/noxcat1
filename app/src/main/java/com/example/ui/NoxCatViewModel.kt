package com.example.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ContextAndThinkingUtils
import com.example.ai.GeminiAiClient
import com.example.ai.ModelFetchResult
import com.example.ai.OpenAiCompatClient
import com.example.ai.SkillFetcher
import com.example.data.local.AiSkillEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatThreadEntity
import com.example.data.local.NoxCatDatabase
import com.example.data.local.ProviderProfileEntity
import com.example.data.local.UserPreferencesStore
import com.example.data.model.ContextTrimMode
import com.example.data.model.GenerationSettings
import com.example.data.model.PendingAttachment
import com.example.data.model.ProviderKind
import com.example.data.model.ProviderPresetTemplate
import com.example.data.model.StarterPresets
import com.example.data.repository.NoxCatRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.util.UUID

private const val TAG = "NoxCatViewModel"

data class StreamingState(
    val isGenerating: Boolean = false,
    val threadId: String? = null,
    val content: String = "",
    val reasoning: String = "",
    val modelLabel: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
class NoxCatViewModel(application: Application) : AndroidViewModel(application) {

    private val database = NoxCatDatabase.getInstance(application)
    private val prefsStore = UserPreferencesStore(application)
    private val repository = NoxCatRepository(
        chatDao = database.chatDao(),
        providerDao = database.providerDao(),
        skillDao = database.skillDao(),
        prefs = prefsStore
    )

    private val geminiClient = GeminiAiClient()
    private val openAiClient = OpenAiCompatClient()
    private val skillFetcher = SkillFetcher()

    val isDarkMode: StateFlow<Boolean> = repository.isDarkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val threads: StateFlow<List<ChatThreadEntity>> = repository.threads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeThreadId: StateFlow<String?> = repository.activeThreadId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeThread: StateFlow<ChatThreadEntity?> = combine(threads, activeThreadId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val messages: StateFlow<List<ChatMessageEntity>> = activeThread
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { threadId ->
            if (threadId == null) flowOf(emptyList())
            else repository.observeMessages(threadId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val providers: StateFlow<List<ProviderProfileEntity>> = repository.providers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProviderId: StateFlow<String> = repository.activeProviderId
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            StarterPresets.GEMINI_DEFAULT_ID
        )

    val activeProvider: StateFlow<ProviderProfileEntity?> =
        combine(providers, activeProviderId) { list, id ->
            list.firstOrNull { it.id == id } ?: list.firstOrNull()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val skills: StateFlow<List<AiSkillEntity>> = repository.skills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val generationSettings: StateFlow<GenerationSettings> = repository.generationSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GenerationSettings())

    private val _composerText = MutableStateFlow("")
    val composerText: StateFlow<String> = _composerText.asStateFlow()

    private val _pendingAttachments = MutableStateFlow<List<PendingAttachment>>(emptyList())
    val pendingAttachments: StateFlow<List<PendingAttachment>> = _pendingAttachments.asStateFlow()

    private val _streamingState = MutableStateFlow(StreamingState())
    val streamingState: StateFlow<StreamingState> = _streamingState.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFolderFilter = MutableStateFlow("All")
    val selectedFolderFilter: StateFlow<String> = _selectedFolderFilter.asStateFlow()

    private val _matchingMessageThreadIds = MutableStateFlow<Set<String>>(emptySet())
    val matchingMessageThreadIds: StateFlow<Set<String>> = _matchingMessageThreadIds.asStateFlow()

    private val _modelFetchResults = MutableStateFlow<Map<String, ModelFetchResult>>(emptyMap())
    val modelFetchResults: StateFlow<Map<String, ModelFetchResult>> = _modelFetchResults.asStateFlow()

    private val _fetchingModelsProviderId = MutableStateFlow<String?>(null)
    val fetchingModelsProviderId: StateFlow<String?> = _fetchingModelsProviderId.asStateFlow()

    private val _isFetchingSkill = MutableStateFlow(false)
    val isFetchingSkill: StateFlow<Boolean> = _isFetchingSkill.asStateFlow()

    private val _skillFeedback = MutableStateFlow<String?>(null)
    val skillFeedback: StateFlow<String?> = _skillFeedback.asStateFlow()

    private var activeGenerationJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun clearError() {
        _errorBanner.value = null
    }

    fun clearStatus() {
        _statusBanner.value = null
    }

    fun clearSkillFeedback() {
        _skillFeedback.value = null
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            repository.setDarkMode(!isDarkMode.value)
        }
    }

    fun updateComposerText(text: String) {
        _composerText.value = text
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            _matchingMessageThreadIds.value = repository.searchThreadIdsMatching(query)
        }
    }

    fun setFolderFilter(folder: String) {
        _selectedFolderFilter.value = folder
    }

    fun createNewThread(folderTag: String = "General") {
        viewModelScope.launch {
            if (_streamingState.value.isGenerating) {
                stopGenerating()
            }
            repository.createNewThread(folderTag)
        }
    }

    fun selectThread(threadId: String) {
        viewModelScope.launch {
            repository.selectThread(threadId)
        }
    }

    fun renameThread(thread: ChatThreadEntity, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.updateThread(thread.copy(title = clean))
        }
    }

    fun updateThreadFolder(thread: ChatThreadEntity, folderTag: String) {
        viewModelScope.launch {
            repository.updateThread(thread.copy(folderTag = folderTag.trim().ifBlank { "General" }))
        }
    }

    fun updateThreadSystemPrompt(thread: ChatThreadEntity, prompt: String) {
        viewModelScope.launch {
            repository.updateThread(thread.copy(customSystemPrompt = prompt))
        }
    }

    fun updateThreadContextSettings(
        thread: ChatThreadEntity,
        mode: ContextTrimMode,
        tokenBudget: Int
    ) {
        viewModelScope.launch {
            repository.updateThread(
                thread.copy(
                    contextTrimMode = mode.name,
                    tokenBudget = tokenBudget.coerceIn(1000, 64000)
                )
            )
        }
    }

    fun deleteThread(threadId: String) {
        viewModelScope.launch {
            if (_streamingState.value.threadId == threadId && _streamingState.value.isGenerating) {
                stopGenerating()
            }
            repository.deleteThread(threadId)
        }
    }

    fun toggleSkill(skillId: String, active: Boolean) {
        viewModelScope.launch {
            repository.toggleSkill(skillId, active)
        }
    }

    fun fetchSkillFromUrl(url: String) {
        if (url.isBlank()) {
            _skillFeedback.value = "Paste a GitHub or raw Markdown URL first."
            return
        }
        viewModelScope.launch {
            _isFetchingSkill.value = true
            _skillFeedback.value = null
            skillFetcher.fetchFromUrl(url).onSuccess { parsed ->
                val entity = AiSkillEntity(
                    id = UUID.randomUUID().toString(),
                    title = parsed.title,
                    description = parsed.description,
                    instructions = parsed.instructions,
                    sourceUrl = parsed.normalizedSourceUrl,
                    isActive = true
                )
                repository.upsertSkill(entity)
                _skillFeedback.value = "Fetched & activated \"${parsed.title}\""
            }.onFailure { err ->
                _skillFeedback.value = "Fetch failed: ${err.localizedMessage ?: "Unknown error"}"
            }
            _isFetchingSkill.value = false
        }
    }

    fun saveManualSkill(title: String, description: String, instructions: String, sourceUrl: String = "") {
        val rawBody = instructions.trim()
        if (rawBody.isBlank()) {
            _skillFeedback.value = "Skill instructions cannot be empty."
            return
        }
        viewModelScope.launch {
            val parsed = if (title.isBlank() && rawBody.startsWith("---")) {
                skillFetcher.parseSkillMarkdown(rawBody, sourceUrl)
            } else {
                null
            }
            val finalTitle = title.trim().ifBlank { parsed?.title ?: "Custom Skill" }
            val finalDesc = description.trim().ifBlank { parsed?.description ?: "Custom AI skill." }
            val finalBody = parsed?.instructions ?: rawBody
            repository.upsertSkill(
                AiSkillEntity(
                    id = UUID.randomUUID().toString(),
                    title = finalTitle.take(48),
                    description = finalDesc.take(160),
                    instructions = finalBody,
                    sourceUrl = sourceUrl.ifBlank { "manual://local" },
                    isActive = true
                )
            )
            _skillFeedback.value = "Saved & activated \"$finalTitle\""
        }
    }

    fun importSkillFileFromUri(uri: Uri) {
        viewModelScope.launch {
            _isFetchingSkill.value = true
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = getApplication<Application>().contentResolver
                    val name = queryFileName(uri) ?: "skill.md"
                    val content = resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Could not read selected file.")
                    skillFetcher.parseSkillMarkdown(content, "file://$name")
                }
            }
            result.onSuccess { parsed ->
                repository.upsertSkill(
                    AiSkillEntity(
                        id = UUID.randomUUID().toString(),
                        title = parsed.title,
                        description = parsed.description,
                        instructions = parsed.instructions,
                        sourceUrl = parsed.normalizedSourceUrl,
                        isActive = true
                    )
                )
                _skillFeedback.value = "Imported & activated \"${parsed.title}\""
            }.onFailure { err ->
                _skillFeedback.value = "Import failed: ${err.localizedMessage ?: "Unknown error"}"
            }
            _isFetchingSkill.value = false
        }
    }

    fun deleteSkill(skillId: String) {
        viewModelScope.launch {
            repository.deleteSkill(skillId)
        }
    }

    fun selectProvider(providerId: String) {
        viewModelScope.launch {
            repository.setActiveProvider(providerId)
        }
    }

    fun selectModelForProvider(providerId: String, modelId: String) {
        val clean = modelId.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val target = providers.value.firstOrNull { it.id == providerId } ?: return@launch
            val existingCached = parseJsonStringList(target.cachedModelsJson)
            val updatedCached = (listOf(clean) + existingCached).distinct()
            repository.upsertProvider(
                target.copy(
                    selectedModelId = clean,
                    cachedModelsJson = JSONArray(updatedCached).toString()
                )
            )
            repository.setActiveProvider(providerId)
        }
    }

    fun saveProvider(provider: ProviderProfileEntity, makeActive: Boolean = true) {
        val normalized = if (provider.kind == ProviderKind.OPENAI_COMPAT.name) {
            provider.copy(baseUrl = openAiClient.normalizeBaseUrl(provider.baseUrl))
        } else {
            provider
        }
        viewModelScope.launch {
            repository.upsertProvider(normalized)
            if (makeActive) {
                repository.setActiveProvider(normalized.id)
            }
            _statusBanner.value = "Saved provider \"${normalized.name}\""
        }
    }

    fun addPresetProvider(preset: ProviderPresetTemplate): ProviderProfileEntity {
        val newEntity = ProviderProfileEntity(
            id = UUID.randomUUID().toString(),
            name = preset.name,
            kind = preset.kind.name,
            baseUrl = openAiClient.normalizeBaseUrl(preset.baseUrl),
            authType = preset.authType.name,
            apiKey = "",
            extraHeadersJson = preset.extraHeadersJson,
            selectedModelId = preset.defaultModel,
            cachedModelsJson = JSONArray(listOf(preset.defaultModel)).toString(),
            isBuiltIn = false
        )
        viewModelScope.launch {
            repository.upsertProvider(newEntity)
            repository.setActiveProvider(newEntity.id)
        }
        return newEntity
    }

    fun deleteProvider(providerId: String) {
        viewModelScope.launch {
            repository.deleteProvider(providerId)
        }
    }

    fun fetchModelsForProvider(provider: ProviderProfileEntity) {
        if (provider.kind == ProviderKind.GEMINI_SDK.name) {
            _modelFetchResults.value = _modelFetchResults.value + (
                provider.id to ModelFetchResult(
                    isSuccess = true,
                    statusCode = 200,
                    statusBadge = "200 SDK Ready",
                    models = StarterPresets.geminiBuiltInModels
                )
            )
            return
        }
        val normalized = provider.copy(baseUrl = openAiClient.normalizeBaseUrl(provider.baseUrl))
        viewModelScope.launch {
            _fetchingModelsProviderId.value = normalized.id
            val result = openAiClient.fetchModels(normalized)
            _modelFetchResults.value = _modelFetchResults.value + (normalized.id to result)
            if (result.isSuccess && result.models.isNotEmpty()) {
                val chosen = normalized.selectedModelId.takeIf { it.isNotBlank() && it in result.models }
                    ?: result.models.first()
                repository.upsertProvider(
                    normalized.copy(
                        selectedModelId = chosen,
                        cachedModelsJson = JSONArray(result.models).toString()
                    )
                )
            }
            _fetchingModelsProviderId.value = null
        }
    }

    fun updateGenerationSettings(settings: GenerationSettings) {
        viewModelScope.launch {
            repository.updateGenerationSettings(settings)
        }
    }

    fun addImageAttachment(uri: Uri) {
        viewModelScope.launch {
            val attachment = withContext(Dispatchers.IO) {
                runCatching {
                    val app = getApplication<Application>()
                    val dir = File(app.filesDir, "attachments").apply { mkdirs() }
                    val name = queryFileName(uri) ?: "image_${System.currentTimeMillis()}.jpg"
                    val outFile = File(dir, "${UUID.randomUUID()}_$name")
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        outFile.outputStream().use { output -> input.copyTo(output) }
                    } ?: error("Failed to read selected image.")
                    PendingAttachment.ImageAttachment(
                        displayName = name,
                        localPath = outFile.absolutePath
                    )
                }.getOrNull()
            }
            if (attachment != null) {
                _pendingAttachments.value = _pendingAttachments.value + attachment
            } else {
                _errorBanner.value = "Could not load selected image."
            }
        }
    }

    fun addTextAttachment(uri: Uri) {
        viewModelScope.launch {
            val attachment = withContext(Dispatchers.IO) {
                runCatching {
                    val app = getApplication<Application>()
                    val name = queryFileName(uri) ?: "document.txt"
                    val text = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                        it.readText()
                    } ?: error("Failed to read file.")
                    val clipped = if (text.length > 80_000) {
                        text.take(80_000) + "\n\n[Truncated at 80,000 chars]"
                    } else {
                        text
                    }
                    PendingAttachment.TextFileAttachment(
                        displayName = name,
                        content = clipped
                    )
                }.getOrNull()
            }
            if (attachment != null) {
                _pendingAttachments.value = _pendingAttachments.value + attachment
            } else {
                _errorBanner.value = "Could not read selected text file."
            }
        }
    }

    fun removePendingAttachment(id: String) {
        _pendingAttachments.value = _pendingAttachments.value.filterNot { it.id == id }
    }

    fun sendQuickPrompt(prompt: String) {
        _composerText.value = prompt
        sendMessage()
    }

    fun sendMessage() {
        val text = _composerText.value.trim()
        val attachments = _pendingAttachments.value
        if (text.isEmpty() && attachments.isEmpty()) return
        if (_streamingState.value.isGenerating) return

        val thread = activeThread.value ?: return
        val provider = activeProvider.value ?: return

        _composerText.value = ""
        _pendingAttachments.value = emptyList()
        _errorBanner.value = null

        val imagePaths = attachments.filterIsInstance<PendingAttachment.ImageAttachment>()
            .map { it.localPath }
        val textFiles = attachments.filterIsInstance<PendingAttachment.TextFileAttachment>()
        val summaryParts = mutableListOf<String>()
        if (imagePaths.isNotEmpty()) summaryParts.add("${imagePaths.size} image(s)")
        if (textFiles.isNotEmpty()) summaryParts.add(textFiles.joinToString(", ") { it.displayName })

        val attachedTextContext = if (textFiles.isEmpty()) {
            ""
        } else {
            textFiles.joinToString("\n\n") { file ->
                "--- Attached File: ${file.displayName} ---\n${file.content}"
            }
        }

        val userMsg = ChatMessageEntity(
            id = UUID.randomUUID().toString(),
            threadId = thread.id,
            role = "user",
            content = text.ifBlank { "Please analyze the attached content." },
            attachmentSummary = summaryParts.joinToString(" • "),
            attachmentImagePathsJson = JSONArray(imagePaths).toString(),
            attachmentTextContext = attachedTextContext,
            timestamp = System.currentTimeMillis()
        )

        viewModelScope.launch {
            val existingMessages = repository.getMessagesOnce(thread.id)
            if (existingMessages.isEmpty() && (thread.title == "New Session" || thread.title.isBlank())) {
                val autoTitle = userMsg.content.lineSequence().firstOrNull()?.take(36)?.trim()
                    .orEmpty().ifBlank { "Chat Session" }
                repository.updateThread(thread.copy(title = autoTitle))
            }
            repository.upsertMessage(userMsg)
            launchAssistantGeneration(
                thread = thread,
                priorHistory = existingMessages,
                currentUserMsg = userMsg,
                imagePaths = imagePaths,
                provider = provider
            )
        }
    }

    fun regenerateLastReply() {
        if (_streamingState.value.isGenerating) return
        val thread = activeThread.value ?: return
        val provider = activeProvider.value ?: return
        val currentMsgs = messages.value
        if (currentMsgs.isEmpty()) return

        viewModelScope.launch {
            val last = currentMsgs.last()
            val targetUserMsg: ChatMessageEntity
            val historyBeforeUser: List<ChatMessageEntity>

            if (last.role == "assistant") {
                repository.deleteMessage(last.id)
                val remaining = currentMsgs.dropLast(1)
                val userIdx = remaining.indexOfLast { it.role == "user" }
                if (userIdx == -1) return@launch
                targetUserMsg = remaining[userIdx]
                historyBeforeUser = remaining.take(userIdx)
            } else {
                val userIdx = currentMsgs.indexOfLast { it.role == "user" }
                if (userIdx == -1) return@launch
                targetUserMsg = currentMsgs[userIdx]
                historyBeforeUser = currentMsgs.take(userIdx)
            }

            val imagePaths = parseJsonStringList(targetUserMsg.attachmentImagePathsJson)
            launchAssistantGeneration(
                thread = thread,
                priorHistory = historyBeforeUser,
                currentUserMsg = targetUserMsg,
                imagePaths = imagePaths,
                provider = provider
            )
        }
    }

    private fun launchAssistantGeneration(
        thread: ChatThreadEntity,
        priorHistory: List<ChatMessageEntity>,
        currentUserMsg: ChatMessageEntity,
        imagePaths: List<String>,
        provider: ProviderProfileEntity
    ) {
        activeGenerationJob?.cancel()

        val settings = generationSettings.value
        val activeSkills = skills.value.filter { it.isActive }
        val composedSystemPrompt = ContextAndThinkingUtils.buildComposedSystemPrompt(
            chatSystemPrompt = thread.customSystemPrompt,
            globalSystemPrompt = settings.globalSystemPrompt,
            activeSkills = activeSkills
        )
        val trimMode = runCatching { ContextTrimMode.valueOf(thread.contextTrimMode) }
            .getOrDefault(ContextTrimMode.ALL)
        val trimmedHistory = ContextAndThinkingUtils.trimHistory(
            messages = priorHistory,
            mode = trimMode,
            tokenBudget = thread.tokenBudget,
            systemPrompt = composedSystemPrompt
        )

        val initialModel = provider.selectedModelId.ifBlank {
            if (provider.kind == ProviderKind.GEMINI_SDK.name) "gemini-4-hydrogen" else "gpt-4o-mini"
        }

        _streamingState.value = StreamingState(
            isGenerating = true,
            threadId = thread.id,
            content = "",
            reasoning = "",
            modelLabel = initialModel
        )

        activeGenerationJob = viewModelScope.launch {
            var latestContent = ""
            var latestReasoning = ""
            var usedModel = initialModel
            try {
                val flow = if (provider.kind == ProviderKind.GEMINI_SDK.name) {
                    geminiClient.streamChat(
                        modelId = initialModel,
                        systemPrompt = composedSystemPrompt,
                        trimmedHistory = trimmedHistory,
                        currentUserMessage = currentUserMsg,
                        currentImagePaths = imagePaths,
                        settings = settings
                    )
                } else {
                    openAiClient.streamChatCompletion(
                        provider = provider,
                        modelId = initialModel,
                        systemPrompt = composedSystemPrompt,
                        trimmedHistory = trimmedHistory,
                        currentUserMessage = currentUserMsg,
                        currentImagePaths = imagePaths,
                        settings = settings
                    )
                }

                flow.collect { delta ->
                    latestContent = delta.contentText
                    latestReasoning = delta.reasoningText
                    usedModel = delta.usedModel
                    _streamingState.value = StreamingState(
                        isGenerating = true,
                        threadId = thread.id,
                        content = latestContent,
                        reasoning = latestReasoning,
                        modelLabel = usedModel
                    )
                }

                if (latestContent.isNotBlank() || latestReasoning.isNotBlank()) {
                    repository.upsertMessage(
                        ChatMessageEntity(
                            id = UUID.randomUUID().toString(),
                            threadId = thread.id,
                            role = "assistant",
                            content = latestContent.ifBlank { "(Reasoning completed without final text)" },
                            reasoningContent = latestReasoning,
                            modelLabel = usedModel,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                } else {
                    _errorBanner.value = "Model returned an empty response."
                }
            } catch (e: CancellationException) {
                if (latestContent.isNotBlank() || latestReasoning.isNotBlank()) {
                    repository.upsertMessage(
                        ChatMessageEntity(
                            id = UUID.randomUUID().toString(),
                            threadId = thread.id,
                            role = "assistant",
                            content = latestContent.ifBlank { "(Stopped during reasoning)" },
                            reasoningContent = latestReasoning,
                            modelLabel = "$usedModel • stopped",
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _errorBanner.value = e.localizedMessage ?: "Generation failed. Check provider configuration."
                if (latestContent.isNotBlank() || latestReasoning.isNotBlank()) {
                    repository.upsertMessage(
                        ChatMessageEntity(
                            id = UUID.randomUUID().toString(),
                            threadId = thread.id,
                            role = "assistant",
                            content = latestContent,
                            reasoningContent = latestReasoning,
                            modelLabel = "$usedModel • partial",
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
            } finally {
                _streamingState.value = StreamingState()
                activeGenerationJob = null
            }
        }
    }

    fun stopGenerating() {
        activeGenerationJob?.cancel()
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportBackupJson()
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.bufferedWriter()
                        ?.use { it.write(json) }
                        ?: error("Could not write backup file.")
                }
            }
            result.onSuccess {
                _statusBanner.value = "Exported full NoxCat JSON backup."
            }.onFailure { err ->
                _errorBanner.value = "Backup export failed: ${err.localizedMessage}"
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)
                        ?.bufferedReader()?.use { it.readText() }
                        ?: error("Could not read backup file.")
                }
            }
            raw.onSuccess { json ->
                repository.importBackupJson(json)
                    .onSuccess { summary -> _statusBanner.value = summary }
                    .onFailure { err -> _errorBanner.value = "Invalid backup JSON: ${err.localizedMessage}" }
            }.onFailure { err ->
                _errorBanner.value = "Import failed: ${err.localizedMessage}"
            }
        }
    }

    suspend fun generateExportJsonString(): String = repository.exportBackupJson()

    fun importBackupJsonString(rawJson: String) {
        viewModelScope.launch {
            repository.importBackupJson(rawJson)
                .onSuccess { summary -> _statusBanner.value = summary }
                .onFailure { err -> _errorBanner.value = "Invalid JSON: ${err.localizedMessage}" }
        }
    }

    private fun queryFileName(uri: Uri): String? {
        val resolver = getApplication<Application>().contentResolver
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment
    }

    companion object {
        fun parseJsonStringList(rawJson: String): List<String> {
            if (rawJson.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(rawJson)
                (0 until arr.length()).mapNotNull { i -> arr.optString(i).takeIf { it.isNotBlank() } }
            }.getOrDefault(emptyList())
        }
    }
}
