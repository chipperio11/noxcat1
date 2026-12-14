package com.example.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.SkillFetcher
import com.example.data.local.AiSkillEntity
import com.example.ui.components.GlassSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNoxGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkillsManagerSheet(
    skills: List<AiSkillEntity>,
    isFetching: Boolean,
    feedbackMessage: String?,
    onDismiss: () -> Unit,
    onFetchFromUrl: (String) -> Unit,
    onImportLocalFile: () -> Unit,
    onSaveManualSkill: (title: String, description: String, instructions: String) -> Unit,
    onToggleSkill: (String, Boolean) -> Unit,
    onDeleteSkill: (String) -> Unit
) {
    val glass = LocalNoxGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val skillFetcher = remember { SkillFetcher() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var urlInput by remember { mutableStateOf("") }
    var manualTitle by remember { mutableStateOf("") }
    var manualDesc by remember { mutableStateOf("") }
    var manualBody by remember { mutableStateOf("") }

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
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "AI Skills & Prompt Injector",
                    style = MaterialTheme.typography.titleLarge,
                    color = glass.textPrimary
                )
                Text(
                    text = "Fetch GitHub SKILL.md URLs, upload .md/.txt files, or toggle active skills.",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary
                )
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = glass.accentEmerald
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Fetch URL / File") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Paste Markdown") }
                )
            }

            if (selectedTab == 0) {
                val normalizedPreview = remember(urlInput) { skillFetcher.normalizeSkillUrl(urlInput) }
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("GitHub file URL or Raw Markdown URL") },
                    placeholder = { Text("https://github.com/user/repo/blob/main/SKILL.md") },
                    supportingText = {
                        if (urlInput.isNotBlank() && normalizedPreview != urlInput.trim()) {
                            Text("Auto-raw: $normalizedPreview", maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("skill_url_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onFetchFromUrl(urlInput) },
                        enabled = !isFetching,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = glass.accentEmerald,
                            contentColor = Color(0xFF061610)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fetch_skill_button")
                    ) {
                        if (isFetching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF061610)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Fetching...")
                        } else {
                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Fetch Skill")
                        }
                    }

                    OutlinedButton(
                        onClick = onImportLocalFile,
                        modifier = Modifier.testTag("upload_skill_file_button")
                    ) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(".md/.txt")
                    }
                }
            } else {
                OutlinedTextField(
                    value = manualTitle,
                    onValueChange = { manualTitle = it },
                    label = { Text("Title (optional if YAML frontmatter included)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = manualDesc,
                    onValueChange = { manualDesc = it },
                    label = { Text("Short Description (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = manualBody,
                    onValueChange = { manualBody = it },
                    label = { Text("Markdown / YAML Skill Instructions") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_skill_body_input")
                )
                Button(
                    onClick = {
                        onSaveManualSkill(manualTitle, manualDesc, manualBody)
                        manualTitle = ""
                        manualDesc = ""
                        manualBody = ""
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = glass.accentAmber,
                        contentColor = Color(0xFF0A0B0F)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_manual_skill_button")
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save & Activate Skill")
                }
            }

            if (!feedbackMessage.isNullOrBlank()) {
                Text(
                    text = feedbackMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (feedbackMessage.startsWith("Fetch failed") || feedbackMessage.startsWith("Import failed")) {
                        glass.statusError
                    } else {
                        glass.accentEmerald
                    }
                )
            }

            HorizontalDivider(color = glass.hairlineBorder)

            Text(
                text = "Saved Skills (${skills.count { it.isActive }} active)",
                style = MaterialTheme.typography.titleMedium,
                color = glass.textPrimary
            )

            skills.forEach { skill ->
                var expanded by remember(skill.id) { mutableStateOf(false) }
                GlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    borderOverride = if (skill.isActive) glass.accentEmerald.copy(alpha = 0.55f) else glass.hairlineBorder
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { expanded = !expanded }
                            ) {
                                Text(
                                    text = skill.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (skill.isActive) glass.accentEmerald else glass.textPrimary
                                )
                                Text(
                                    text = skill.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { expanded = !expanded },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = "Preview skill instructions",
                                        tint = glass.textSecondary
                                    )
                                }
                                Switch(
                                    checked = skill.isActive,
                                    onCheckedChange = { onToggleSkill(skill.id, it) }
                                )
                                IconButton(
                                    onClick = { onDeleteSkill(skill.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete skill",
                                        tint = glass.statusError,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = expanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (skill.sourceUrl.isNotBlank()) {
                                    Text(
                                        text = skill.sourceUrl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.accentAmber
                                    )
                                }
                                Text(
                                    text = skill.instructions,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = glass.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
