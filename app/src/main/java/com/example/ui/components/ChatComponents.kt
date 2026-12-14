package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.AiSkillEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ProviderProfileEntity
import com.example.data.model.PendingAttachment
import com.example.ui.NoxCatViewModel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNoxGlass
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun FloatingGlassTopBar(
    activeProvider: ProviderProfileEntity?,
    activeSkillCount: Int,
    hasCustomSystemPrompt: Boolean,
    isDarkMode: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenProviders: () -> Unit,
    onOpenSkills: () -> Unit,
    onOpenChatControls: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalNoxGlass.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .align(Alignment.Center),
            shape = RoundedCornerShape(24.dp),
            strong = true
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.testTag("drawer_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Menu,
                        contentDescription = "Open chat drawer",
                        tint = glass.textPrimary
                    )
                }

                BlackCatEmblem(
                    size = 30.dp,
                    isDarkSurface = glass.isDark,
                    animateEyes = true
                )

                // Active Provider + Model Selector Pill
                GlassClickablePill(
                    onClick = onOpenProviders,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("provider_selector_pill"),
                    shape = RoundedCornerShape(18.dp),
                    minTouchSize = 40.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeProvider?.name ?: "Gemini Default",
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeProvider?.selectedModelId?.ifBlank { "Select model" }
                                    ?: "gemini-4-hydrogen",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.accentAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Switch provider or model",
                            tint = glass.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Active Skill Count Badge
                GlassClickablePill(
                    onClick = onOpenSkills,
                    modifier = Modifier.testTag("skills_badge_button"),
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = if (activeSkillCount > 0) {
                        glass.accentEmerald.copy(alpha = 0.16f)
                    } else {
                        glass.glassPill
                    },
                    borderColor = if (activeSkillCount > 0) {
                        glass.accentEmerald.copy(alpha = 0.45f)
                    } else {
                        glass.hairlineBorder
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bolt,
                            contentDescription = "AI Skills",
                            tint = if (activeSkillCount > 0) glass.accentEmerald else glass.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = activeSkillCount.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (activeSkillCount > 0) glass.accentEmerald else glass.textPrimary
                        )
                    }
                }

                // Per-Chat System Prompt & Controls Button
                IconButton(
                    onClick = onOpenChatControls,
                    modifier = Modifier.testTag("chat_controls_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "System prompt and context controls",
                        tint = if (hasCustomSystemPrompt) glass.accentAmber else glass.textPrimary
                    )
                }

                // One-Tap Light/Dark Mode Toggle
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (isDarkMode) "Switch to Light Mode" else "Switch to Dark Mode",
                        tint = glass.accentAmber
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyChatHero(
    activeProvider: ProviderProfileEntity?,
    activeSkills: List<AiSkillEntity>,
    onSendPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalNoxGlass.current
    val starterPrompts = remember {
        listOf(
            "Explain Kotlin Coroutines Flow cancellation vs SupervisorJob with a concise example.",
            "Compare local Ollama quantization trade-offs (Q4_K_M vs Q8_0) for mobile dev.",
            "Draft a crisp product launch checklist with engineering & security gates.",
            "Think step-by-step: design a zero-allocation ring buffer in Kotlin."
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        BlackCatEmblem(
            size = 86.dp,
            isDarkSurface = glass.isDark,
            animateEyes = true
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "NoxCat Ready",
                style = MaterialTheme.typography.headlineSmall,
                color = glass.textPrimary
            )
            Text(
                text = "${activeProvider?.name ?: "Gemini Default"} • ${activeProvider?.selectedModelId ?: "gemini-4-hydrogen"}",
                style = MaterialTheme.typography.labelSmall,
                color = glass.accentAmber
            )
            if (activeSkills.isNotEmpty()) {
                Text(
                    text = "Active Skills: ${activeSkills.joinToString(", ") { it.title }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.accentEmerald
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            starterPrompts.forEachIndexed { idx, prompt ->
                GlassClickablePill(
                    onClick = { onSendPrompt(prompt) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("starter_prompt_$idx"),
                    shape = RoundedCornerShape(18.dp),
                    backgroundColor = glass.glassSurface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = glass.accentAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChatMessageBubble(
    message: ChatMessageEntity,
    isLastAssistantMessage: Boolean,
    isStreaming: Boolean,
    onRegenerate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalNoxGlass.current
    val isUser = message.role == "user"
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    val imagePaths = remember(message.attachmentImagePathsJson) {
        NoxCatViewModel.parseJsonStringList(message.attachmentImagePathsJson)
    }

    if (isUser) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.End
        ) {
            GlassSurface(
                modifier = Modifier.widthIn(max = 330.dp),
                shape = RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp),
                tintOverride = glass.userBubbleBg,
                borderOverride = glass.userBubbleBorder
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (imagePaths.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            imagePaths.forEach { path ->
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = "Attached image",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.dp, glass.hairlineBorder, RoundedCornerShape(14.dp))
                                )
                            }
                        }
                    }
                    if (message.attachmentSummary.isNotBlank()) {
                        Text(
                            text = message.attachmentSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.accentAmber
                        )
                    }
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = glass.textPrimary
                    )
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                shape = RoundedCornerShape(22.dp, 22.dp, 22.dp, 6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .animateContentSize(animationSpec = tween(220)),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BlackCatEmblem(
                                size = 18.dp,
                                isDarkSurface = glass.isDark,
                                animateEyes = isStreaming
                            )
                            Text(
                                text = message.modelLabel.ifBlank { "Assistant" },
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.accentEmerald
                            )
                        }

                        if (!isStreaming) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(message.content))
                                        copied = true
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                        contentDescription = "Copy reply",
                                        tint = if (copied) glass.accentEmerald else glass.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                if (isLastAssistantMessage) {
                                    IconButton(
                                        onClick = onRegenerate,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Refresh,
                                            contentDescription = "Regenerate reply",
                                            tint = glass.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (message.reasoningContent.isNotBlank()) {
                        ThinkingProcessAccordion(
                            reasoning = message.reasoningContent,
                            isStreaming = isStreaming && message.content.isBlank()
                        )
                    }

                    if (message.content.isNotBlank()) {
                        FormattedMarkdownText(
                            markdown = message.content,
                            textColor = glass.textPrimary
                        )
                    } else if (isStreaming) {
                        Text(
                            text = if (message.reasoningContent.isNotBlank()) {
                                "Synthesizing response..."
                            } else {
                                "Thinking..."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ThinkingProcessAccordion(
    reasoning: String,
    isStreaming: Boolean
) {
    val glass = LocalNoxGlass.current
    var expanded by remember { mutableStateOf(isStreaming) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(glass.glassPill.copy(alpha = 0.55f))
            .border(1.dp, glass.hairlineBorder, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Psychology,
                    contentDescription = null,
                    tint = glass.accentAmber,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isStreaming) "Thinking Process • live" else "Thinking Process",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.accentAmber
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Collapse thinking" else "Expand thinking",
                tint = glass.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Text(
                text = reasoning,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                ),
                color = glass.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
            )
        }
    }
}

@Composable
fun BottomComposerDock(
    text: String,
    onTextChange: (String) -> Unit,
    skills: List<AiSkillEntity>,
    pendingAttachments: List<PendingAttachment>,
    isGenerating: Boolean,
    onToggleSkill: (String, Boolean) -> Unit,
    onOpenSkillsModal: () -> Unit,
    onPickImage: () -> Unit,
    onPickTextFile: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalNoxGlass.current
    var showAttachMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Horizontal Scrollable Interactive AI Skill Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            skills.forEach { skill ->
                GlassClickablePill(
                    onClick = { onToggleSkill(skill.id, !skill.isActive) },
                    modifier = Modifier.testTag("skill_chip_${skill.id}"),
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = if (skill.isActive) {
                        glass.accentEmerald.copy(alpha = 0.22f)
                    } else {
                        glass.glassSurface
                    },
                    borderColor = if (skill.isActive) {
                        glass.accentEmerald.copy(alpha = 0.65f)
                    } else {
                        glass.hairlineBorder
                    },
                    minTouchSize = 36.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (skill.isActive) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = glass.accentEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = skill.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (skill.isActive) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (skill.isActive) glass.accentEmerald else glass.textPrimary
                        )
                    }
                }
            }

            GlassClickablePill(
                onClick = onOpenSkillsModal,
                modifier = Modifier.testTag("fetch_skill_quick_chip"),
                shape = RoundedCornerShape(16.dp),
                backgroundColor = glass.glassSurface,
                minTouchSize = 36.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = glass.accentAmber,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Skill",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.accentAmber
                    )
                }
            }
        }

        // Pending Attachments Preview Strip
        AnimatedVisibility(visible = pendingAttachments.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pendingAttachments.forEach { att ->
                    GlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        strong = true
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            when (att) {
                                is PendingAttachment.ImageAttachment -> {
                                    AsyncImage(
                                        model = File(att.localPath),
                                        contentDescription = att.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                is PendingAttachment.TextFileAttachment -> {
                                    Icon(
                                        imageVector = Icons.Outlined.Description,
                                        contentDescription = null,
                                        tint = glass.accentAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = att.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 120.dp)
                            )
                            IconButton(
                                onClick = { onRemoveAttachment(att.id) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Remove attachment",
                                    tint = glass.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Frosted Glass Input Bar
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            shape = RoundedCornerShape(24.dp),
            strong = true
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box {
                    IconButton(
                        onClick = { showAttachMenu = true },
                        modifier = Modifier.testTag("attach_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AttachFile,
                            contentDescription = "Attach image or file",
                            tint = glass.textSecondary
                        )
                    }
                    DropdownMenu(
                        expanded = showAttachMenu,
                        onDismissRequest = { showAttachMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Attach Image") },
                            leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
                            onClick = {
                                showAttachMenu = false
                                onPickImage()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Attach Text / Markdown / Code") },
                            leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                            onClick = {
                                showAttachMenu = false
                                onPickTextFile()
                            }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp, max = 140.dp)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (text.isEmpty()) {
                        Text(
                            text = "Ask NoxCat anything...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = glass.textSecondary
                        )
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = onTextChange,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = glass.textPrimary),
                        cursorBrush = SolidColor(glass.accentAmber),
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_composer_input")
                    )
                }

                val canSend = text.isNotBlank() || pendingAttachments.isNotEmpty()
                GlassClickablePill(
                    onClick = {
                        if (isGenerating) onStop()
                        else if (canSend) onSend()
                    },
                    modifier = Modifier
                        .size(46.dp)
                        .testTag(if (isGenerating) "stop_generating_button" else "send_message_button"),
                    shape = CircleShape,
                    backgroundColor = when {
                        isGenerating -> glass.statusError
                        canSend -> glass.accentAmber
                        else -> glass.glassPill
                    },
                    borderColor = Color.Transparent
                ) {
                    Icon(
                        imageVector = if (isGenerating) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                        contentDescription = if (isGenerating) "Stop generating" else "Send message",
                        tint = if (isGenerating || canSend) Color(0xFF0A0B0F) else glass.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
