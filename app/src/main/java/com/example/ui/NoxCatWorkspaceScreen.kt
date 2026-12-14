package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ChatMessageEntity
import com.example.ui.components.BottomComposerDock
import com.example.ui.components.ChatMessageBubble
import com.example.ui.components.EmptyChatHero
import com.example.ui.components.FloatingGlassTopBar
import com.example.ui.components.FrostedGlassBackdrop
import com.example.ui.components.GlassSurface
import com.example.ui.sheets.ChatControlsSheet
import com.example.ui.sheets.JsonBackupSheet
import com.example.ui.sheets.LeftGlassDrawer
import com.example.ui.sheets.ProviderManagerSheet
import com.example.ui.sheets.SkillsManagerSheet
import com.example.ui.theme.LocalNoxGlass
import kotlinx.coroutines.launch

@Composable
fun NoxCatWorkspaceScreen(viewModel: NoxCatViewModel) {
    val glass = LocalNoxGlass.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val threads by viewModel.threads.collectAsStateWithLifecycle()
    val activeThread by viewModel.activeThread.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val activeProvider by viewModel.activeProvider.collectAsStateWithLifecycle()
    val skills by viewModel.skills.collectAsStateWithLifecycle()
    val generationSettings by viewModel.generationSettings.collectAsStateWithLifecycle()

    val composerText by viewModel.composerText.collectAsStateWithLifecycle()
    val pendingAttachments by viewModel.pendingAttachments.collectAsStateWithLifecycle()
    val streamingState by viewModel.streamingState.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFolderFilter by viewModel.selectedFolderFilter.collectAsStateWithLifecycle()
    val matchingMessageThreadIds by viewModel.matchingMessageThreadIds.collectAsStateWithLifecycle()
    val modelFetchResults by viewModel.modelFetchResults.collectAsStateWithLifecycle()
    val fetchingModelsProviderId by viewModel.fetchingModelsProviderId.collectAsStateWithLifecycle()
    val isFetchingSkill by viewModel.isFetchingSkill.collectAsStateWithLifecycle()
    val skillFeedback by viewModel.skillFeedback.collectAsStateWithLifecycle()

    var showProvidersSheet by remember { mutableStateOf(false) }
    var showSkillsSheet by remember { mutableStateOf(false) }
    var showControlsSheet by remember { mutableStateOf(false) }
    var showBackupSheet by remember { mutableStateOf(false) }

    // Zero-permission Photo Picker for images
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.addImageAttachment(uri)
    }

    // Zero-permission SAF picker for text/markdown/code attachments
    val textFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.addTextAttachment(uri)
    }

    // Zero-permission SAF picker for importing .md/.txt skills
    val skillFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importSkillFileFromUri(uri)
    }

    // Zero-permission SAF export & import for JSON Backup
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackupToUri(uri)
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackupFromUri(uri)
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val activeSkills = remember(skills) { skills.filter { it.isActive } }
    val listState = rememberLazyListState()
    val isStreamingActiveThread = streamingState.isGenerating && streamingState.threadId == activeThread?.id

    LaunchedEffect(messages.size, isStreamingActiveThread) {
        val totalItems = messages.size + if (isStreamingActiveThread) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    LaunchedEffect(isStreamingActiveThread, streamingState.content.length / 120) {
        if (isStreamingActiveThread) {
            val totalItems = messages.size + 1
            if (totalItems > 0) {
                listState.scrollToItem(totalItems - 1)
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            LeftGlassDrawer(
                threads = threads,
                activeThreadId = activeThread?.id,
                searchQuery = searchQuery,
                selectedFolderFilter = selectedFolderFilter,
                matchingMessageThreadIds = matchingMessageThreadIds,
                activeSkillCount = activeSkills.size,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onFolderFilterChange = viewModel::setFolderFilter,
                onNewChat = {
                    viewModel.createNewThread(
                        if (selectedFolderFilter == "All") "General" else selectedFolderFilter
                    )
                    scope.launch { drawerState.close() }
                },
                onSelectThread = { id ->
                    viewModel.selectThread(id)
                    scope.launch { drawerState.close() }
                },
                onRenameThread = viewModel::renameThread,
                onUpdateThreadFolder = viewModel::updateThreadFolder,
                onDeleteThread = viewModel::deleteThread,
                onOpenSkills = {
                    scope.launch { drawerState.close() }
                    showSkillsSheet = true
                },
                onOpenProviders = {
                    scope.launch { drawerState.close() }
                    showProvidersSheet = true
                },
                onOpenControls = {
                    scope.launch { drawerState.close() }
                    showControlsSheet = true
                },
                onOpenBackup = {
                    scope.launch { drawerState.close() }
                    showBackupSheet = true
                }
            )
        }
    ) {
        FrostedGlassBackdrop {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                FloatingGlassTopBar(
                    activeProvider = activeProvider,
                    activeSkillCount = activeSkills.size,
                    hasCustomSystemPrompt = activeThread?.customSystemPrompt?.isNotBlank() == true,
                    isDarkMode = isDarkMode,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onOpenProviders = { showProvidersSheet = true },
                    onOpenSkills = { showSkillsSheet = true },
                    onOpenChatControls = { showControlsSheet = true },
                    onToggleTheme = viewModel::toggleDarkMode
                )

                // Error & Status Feedback Banners
                AnimatedVisibility(
                    visible = errorBanner != null || statusBanner != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    val isError = errorBanner != null
                    val bannerMsg = errorBanner ?: statusBanner.orEmpty()
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(16.dp),
                        borderOverride = if (isError) glass.statusError else glass.accentEmerald
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = bannerMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isError) glass.statusError else glass.accentEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (isError) viewModel.clearError() else viewModel.clearStatus()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Dismiss message",
                                    tint = glass.textSecondary
                                )
                            }
                        }
                    }
                }

                // Active Chat Canvas or Empty Hero
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (messages.isEmpty() && !isStreamingActiveThread) {
                        EmptyChatHero(
                            activeProvider = activeProvider,
                            activeSkills = activeSkills,
                            onSendPrompt = viewModel::sendQuickPrompt,
                            modifier = Modifier.widthIn(max = 720.dp)
                        )
                    } else {
                        val lastAssistantIdx = messages.indexOfLast { it.role == "assistant" }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(messages, key = { _, m -> m.id }) { index, message ->
                                ChatMessageBubble(
                                    message = message,
                                    isLastAssistantMessage = index == lastAssistantIdx && !isStreamingActiveThread,
                                    isStreaming = false,
                                    onRegenerate = viewModel::regenerateLastReply
                                )
                            }

                            if (isStreamingActiveThread) {
                                item(key = "streaming_bubble") {
                                    ChatMessageBubble(
                                        message = ChatMessageEntity(
                                            id = "streaming",
                                            threadId = activeThread?.id.orEmpty(),
                                            role = "assistant",
                                            content = streamingState.content,
                                            reasoningContent = streamingState.reasoning,
                                            modelLabel = streamingState.modelLabel
                                        ),
                                        isLastAssistantMessage = false,
                                        isStreaming = true,
                                        onRegenerate = {}
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Composer Dock with Active Skill Pills
                BottomComposerDock(
                    text = composerText,
                    onTextChange = viewModel::updateComposerText,
                    skills = skills,
                    pendingAttachments = pendingAttachments,
                    isGenerating = streamingState.isGenerating,
                    onToggleSkill = viewModel::toggleSkill,
                    onOpenSkillsModal = { showSkillsSheet = true },
                    onPickImage = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onPickTextFile = {
                        textFilePickerLauncher.launch(
                            arrayOf("text/*", "application/json", "application/xml")
                        )
                    },
                    onRemoveAttachment = viewModel::removePendingAttachment,
                    onSend = viewModel::sendMessage,
                    onStop = viewModel::stopGenerating
                )
            }
        }
    }

    if (showProvidersSheet) {
        ProviderManagerSheet(
            providers = providers,
            activeProviderId = activeProvider?.id.orEmpty(),
            modelFetchResults = modelFetchResults,
            fetchingModelsProviderId = fetchingModelsProviderId,
            onDismiss = { showProvidersSheet = false },
            onSelectProvider = viewModel::selectProvider,
            onSelectModel = viewModel::selectModelForProvider,
            onSaveProvider = { viewModel.saveProvider(it, makeActive = true) },
            onAddPreset = viewModel::addPresetProvider,
            onDeleteProvider = viewModel::deleteProvider,
            onFetchModels = viewModel::fetchModelsForProvider
        )
    }

    if (showSkillsSheet) {
        SkillsManagerSheet(
            skills = skills,
            isFetching = isFetchingSkill,
            feedbackMessage = skillFeedback,
            onDismiss = {
                viewModel.clearSkillFeedback()
                showSkillsSheet = false
            },
            onFetchFromUrl = viewModel::fetchSkillFromUrl,
            onImportLocalFile = {
                skillFilePickerLauncher.launch(arrayOf("text/*", "application/octet-stream"))
            },
            onSaveManualSkill = viewModel::saveManualSkill,
            onToggleSkill = viewModel::toggleSkill,
            onDeleteSkill = viewModel::deleteSkill
        )
    }

    if (showControlsSheet) {
        ChatControlsSheet(
            thread = activeThread,
            messages = messages,
            activeSkills = activeSkills,
            activeProvider = activeProvider,
            settings = generationSettings,
            onDismiss = { showControlsSheet = false },
            onSaveThreadPrompt = viewModel::updateThreadSystemPrompt,
            onSaveContextTrim = viewModel::updateThreadContextSettings,
            onSaveGenerationSettings = viewModel::updateGenerationSettings
        )
    }

    if (showBackupSheet) {
        JsonBackupSheet(
            onDismiss = { showBackupSheet = false },
            onExportToFile = {
                exportJsonLauncher.launch("noxcat-backup-${System.currentTimeMillis()}.json")
            },
            onImportFromFile = {
                importJsonLauncher.launch(arrayOf("application/json", "text/plain"))
            },
            onGenerateJsonString = viewModel::generateExportJsonString,
            onImportJsonString = viewModel::importBackupJsonString
        )
    }
}
