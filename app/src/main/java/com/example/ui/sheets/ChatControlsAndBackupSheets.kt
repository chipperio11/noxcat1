package com.example.ui.sheets

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.ai.ContextAndThinkingUtils
import com.example.data.local.AiSkillEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatThreadEntity
import com.example.data.local.ProviderProfileEntity
import com.example.data.model.ContextTrimMode
import com.example.data.model.GenerationSettings
import com.example.data.model.ProviderKind
import com.example.ui.components.GlassClickablePill
import com.example.ui.components.GlassSurface
import com.example.ui.theme.LocalNoxGlass
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatControlsSheet(
    thread: ChatThreadEntity?,
    messages: List<ChatMessageEntity>,
    activeSkills: List<AiSkillEntity>,
    activeProvider: ProviderProfileEntity?,
    settings: GenerationSettings,
    onDismiss: () -> Unit,
    onSaveThreadPrompt: (ChatThreadEntity, String) -> Unit,
    onSaveContextTrim: (ChatThreadEntity, ContextTrimMode, Int) -> Unit,
    onSaveGenerationSettings: (GenerationSettings) -> Unit
) {
    val glass = LocalNoxGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var chatPrompt by remember(thread?.id) { mutableStateOf(thread?.customSystemPrompt.orEmpty()) }
    var globalPrompt by remember(settings.globalSystemPrompt) {
        mutableStateOf(settings.globalSystemPrompt)
    }
    var trimMode by remember(thread?.id, thread?.contextTrimMode) {
        mutableStateOf(
            runCatching { ContextTrimMode.valueOf(thread?.contextTrimMode.orEmpty()) }
                .getOrDefault(ContextTrimMode.ALL)
        )
    }
    var tokenBudget by remember(thread?.id, thread?.tokenBudget) {
        mutableIntStateOf(thread?.tokenBudget ?: 8000)
    }
    var temperature by remember(settings.temperature) { mutableFloatStateOf(settings.temperature) }
    var topP by remember(settings.topP) { mutableFloatStateOf(settings.topP) }
    var maxTokens by remember(settings.maxOutputTokens) { mutableIntStateOf(settings.maxOutputTokens) }
    var safetyUnrestricted by remember(settings.geminiSafetyUnrestricted) {
        mutableStateOf(settings.geminiSafetyUnrestricted)
    }

    val composedPreview = remember(chatPrompt, globalPrompt, activeSkills) {
        ContextAndThinkingUtils.buildComposedSystemPrompt(chatPrompt, globalPrompt, activeSkills)
    }
    val trimmedMessages = remember(messages, trimMode, tokenBudget, composedPreview) {
        ContextAndThinkingUtils.trimHistory(messages, trimMode, tokenBudget, composedPreview)
    }
    val estimatedTotalTokens = remember(composedPreview, trimmedMessages) {
        ContextAndThinkingUtils.estimateTokens(composedPreview) +
            trimmedMessages.sumOf { ContextAndThinkingUtils.estimateTokens(it.content) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glass.glassSurfaceStrong,
        contentColor = glass.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "System Prompt & Context Controls",
                style = MaterialTheme.typography.titleLarge,
                color = glass.textPrimary
            )

            // Per-Chat System Prompt Override
            if (thread != null) {
                OutlinedTextField(
                    value = chatPrompt,
                    onValueChange = { chatPrompt = it },
                    label = { Text("Per-Chat System Prompt Override") },
                    placeholder = { Text("Leave blank to inherit Global System Prompt") },
                    supportingText = {
                        Text(
                            if (activeSkills.isEmpty()) "No active AI skills stacked."
                            else "Stacks cleanly with ${activeSkills.size} active AI skill(s)."
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_system_prompt_input")
                )
            }

            // Global Default System Prompt
            OutlinedTextField(
                value = globalPrompt,
                onValueChange = { globalPrompt = it },
                label = { Text("Global Default System Prompt") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_system_prompt_input")
            )

            HorizontalDivider(color = glass.hairlineBorder)

            // Context Window & History Trimming
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Context Window & Trimming",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                    Text(
                        text = "${trimmedMessages.size}/${messages.size} msgs • ~$estimatedTotalTokens tok",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.accentEmerald
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ContextTrimMode.entries.forEach { mode ->
                        val selected = mode == trimMode
                        GlassClickablePill(
                            onClick = { trimMode = mode },
                            modifier = Modifier.testTag("trim_mode_${mode.name}"),
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = if (selected) {
                                glass.accentAmber.copy(alpha = 0.22f)
                            } else {
                                glass.glassPill
                            },
                            borderColor = if (selected) glass.accentAmber else glass.hairlineBorder,
                            minTouchSize = 36.dp
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) glass.accentAmber else glass.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                if (trimMode == ContextTrimMode.TOKEN_BUDGET) {
                    Text(
                        text = "Token Budget Limit: $tokenBudget tokens (System + Skills always preserved)",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
                    )
                    Slider(
                        value = tokenBudget.toFloat(),
                        onValueChange = { tokenBudget = (it / 500f).roundToInt() * 500 },
                        valueRange = 1000f..32000f,
                        colors = SliderDefaults.colors(
                            thumbColor = glass.accentAmber,
                            activeTrackColor = glass.accentAmber
                        )
                    )
                }
            }

            HorizontalDivider(color = glass.hairlineBorder)

            // Sampling Controls
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Sampling Parameters",
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.textPrimary
                )

                Text(
                    text = "Temperature: ${"%.2f".format(temperature)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.textSecondary
                )
                Slider(
                    value = temperature,
                    onValueChange = { temperature = it },
                    valueRange = 0f..2f,
                    colors = SliderDefaults.colors(
                        thumbColor = glass.accentAmber,
                        activeTrackColor = glass.accentAmber
                    )
                )

                Text(
                    text = "Top-P: ${"%.2f".format(topP)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.textSecondary
                )
                Slider(
                    value = topP,
                    onValueChange = { topP = it },
                    valueRange = 0.1f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = glass.accentEmerald,
                        activeTrackColor = glass.accentEmerald
                    )
                )

                Text(
                    text = "Max Output Tokens: $maxTokens",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.textSecondary
                )
                Slider(
                    value = maxTokens.toFloat(),
                    onValueChange = { maxTokens = (it / 128f).roundToInt() * 128 },
                    valueRange = 256f..8192f,
                    colors = SliderDefaults.colors(
                        thumbColor = glass.accentAmber,
                        activeTrackColor = glass.accentAmber
                    )
                )
            }

            // Gemini Safety Threshold Toggle
            if (activeProvider?.kind == ProviderKind.GEMINI_SDK.name) {
                GlassSurface(shape = RoundedCornerShape(18.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = glass.accentAmber
                            )
                            Column {
                                Text(
                                    text = "Gemini Safety Threshold",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = if (safetyUnrestricted) "Off / BLOCK_NONE" else "Default Filtering",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary
                                )
                            }
                        }
                        Switch(
                            checked = safetyUnrestricted,
                            onCheckedChange = { safetyUnrestricted = it },
                            modifier = Modifier.testTag("gemini_safety_toggle")
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (thread != null) {
                        onSaveThreadPrompt(thread, chatPrompt)
                        onSaveContextTrim(thread, trimMode, tokenBudget)
                    }
                    onSaveGenerationSettings(
                        GenerationSettings(
                            globalSystemPrompt = globalPrompt.trim()
                                .ifBlank { GenerationSettings().globalSystemPrompt },
                            temperature = temperature,
                            topP = topP,
                            maxOutputTokens = maxTokens,
                            geminiSafetyUnrestricted = safetyUnrestricted
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = glass.accentAmber,
                    contentColor = Color(0xFF0A0B0F)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_controls_button")
            ) {
                Text("Apply Controls")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JsonBackupSheet(
    onDismiss: () -> Unit,
    onExportToFile: () -> Unit,
    onImportFromFile: () -> Unit,
    onGenerateJsonString: suspend () -> String,
    onImportJsonString: (String) -> Unit
) {
    val glass = LocalNoxGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var pastedJson by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glass.glassSurfaceStrong,
        contentColor = glass.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Full JSON Backup & Portability",
                    style = MaterialTheme.typography.titleLarge,
                    color = glass.textPrimary
                )
                Text(
                    text = "Export or restore all chats, per-chat system prompts, API providers, and AI skills.",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onExportToFile,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = glass.accentAmber,
                        contentColor = Color(0xFF0A0B0F)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_json_file_button")
                ) {
                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export .json")
                }

                OutlinedButton(
                    onClick = onImportFromFile,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("import_json_file_button")
                ) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import .json")
                }
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        val json = onGenerateJsonString()
                        clipboard.setText(AnnotatedString(json))
                        copiedNotice = true
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (copiedNotice) "Copied Backup JSON to Clipboard" else "Copy Full JSON to Clipboard")
            }

            HorizontalDivider(color = glass.hairlineBorder)

            OutlinedTextField(
                value = pastedJson,
                onValueChange = { pastedJson = it },
                label = { Text("Or Paste Backup JSON to Restore") },
                minLines = 4,
                maxLines = 7,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (pastedJson.isNotBlank()) {
                        onImportJsonString(pastedJson)
                        pastedJson = ""
                        onDismiss()
                    }
                },
                enabled = pastedJson.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = glass.accentEmerald,
                    contentColor = Color(0xFF061610)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Restore from Pasted JSON")
            }
        }
    }
}
