package com.example.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChatThreadEntity
import com.example.data.model.StarterPresets
import com.example.ui.components.BlackCatEmblem
import com.example.ui.components.GlassClickablePill
import com.example.ui.components.GlassSurface
import com.example.ui.theme.LocalNoxGlass

@Composable
fun LeftGlassDrawer(
    threads: List<ChatThreadEntity>,
    activeThreadId: String?,
    searchQuery: String,
    selectedFolderFilter: String,
    matchingMessageThreadIds: Set<String>,
    activeSkillCount: Int,
    onSearchQueryChange: (String) -> Unit,
    onFolderFilterChange: (String) -> Unit,
    onNewChat: () -> Unit,
    onSelectThread: (String) -> Unit,
    onRenameThread: (ChatThreadEntity, String) -> Unit,
    onUpdateThreadFolder: (ChatThreadEntity, String) -> Unit,
    onDeleteThread: (String) -> Unit,
    onOpenSkills: () -> Unit,
    onOpenProviders: () -> Unit,
    onOpenControls: () -> Unit,
    onOpenBackup: () -> Unit
) {
    val glass = LocalNoxGlass.current
    var renamingThread by remember { mutableStateOf<ChatThreadEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var taggingThread by remember { mutableStateOf<ChatThreadEntity?>(null) }

    val availableFolders = remember(threads) {
        val dynamic = threads.map { it.folderTag.ifBlank { "General" } }
        listOf("All") + (StarterPresets.folderTags + dynamic).distinct()
    }

    val filteredThreads = remember(threads, searchQuery, selectedFolderFilter, matchingMessageThreadIds) {
        threads.filter { t ->
            val matchesFolder = selectedFolderFilter == "All" ||
                t.folderTag.equals(selectedFolderFilter, ignoreCase = true)
            val q = searchQuery.trim()
            val matchesSearch = q.isBlank() ||
                t.title.contains(q, ignoreCase = true) ||
                t.folderTag.contains(q, ignoreCase = true) ||
                t.id in matchingMessageThreadIds
            matchesFolder && matchesSearch
        }
    }

    ModalDrawerSheet(
        drawerContainerColor = glass.glassSurfaceStrong,
        drawerContentColor = glass.textPrimary,
        modifier = Modifier.width(316.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Drawer Header + New Chat
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BlackCatEmblem(size = 30.dp, isDarkSurface = glass.isDark, animateEyes = false)
                    Column {
                        Text(
                            text = "NoxCat",
                            style = MaterialTheme.typography.titleLarge,
                            color = glass.textPrimary
                        )
                        Text(
                            text = "${threads.size} local threads",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textSecondary
                        )
                    }
                }

                GlassClickablePill(
                    onClick = onNewChat,
                    modifier = Modifier.testTag("drawer_new_chat_button"),
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = glass.accentAmber,
                    borderColor = Color.Transparent,
                    minTouchSize = 40.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = Color(0xFF0A0B0F),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "New",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF0A0B0F)
                        )
                    }
                }
            }

            // Instant Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search chats & messages...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_search_input")
            )

            // Folder / Tag Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableFolders.forEach { folder ->
                    val selected = folder == selectedFolderFilter
                    GlassClickablePill(
                        onClick = { onFolderFilterChange(folder) },
                        shape = RoundedCornerShape(14.dp),
                        backgroundColor = if (selected) {
                            glass.accentAmber.copy(alpha = 0.22f)
                        } else {
                            glass.glassPill
                        },
                        borderColor = if (selected) glass.accentAmber else glass.hairlineBorder,
                        minTouchSize = 34.dp
                    ) {
                        Text(
                            text = folder,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) glass.accentAmber else glass.textSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Thread List
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredThreads, key = { it.id }) { thread ->
                    val isSelected = thread.id == activeThreadId
                    var menuExpanded by remember { mutableStateOf(false) }

                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectThread(thread.id) }
                            .testTag("thread_item_${thread.id}"),
                        shape = RoundedCornerShape(16.dp),
                        tintOverride = if (isSelected) {
                            glass.accentAmber.copy(alpha = 0.16f)
                        } else {
                            glass.glassPill.copy(alpha = 0.5f)
                        },
                        borderOverride = if (isSelected) glass.accentAmber.copy(alpha = 0.6f) else glass.hairlineBorder
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = thread.title.ifBlank { "Untitled Chat" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = thread.folderTag.ifBlank { "General" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) glass.accentAmber else glass.textSecondary
                                    )
                                    if (thread.customSystemPrompt.isNotBlank()) {
                                        Text(
                                            text = "• custom prompt",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.accentEmerald
                                        )
                                    }
                                }
                            }
                            Box {
                                IconButton(
                                    onClick = { menuExpanded = true },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MoreVert,
                                        contentDescription = "Thread actions",
                                        tint = glass.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Rename") },
                                        leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                                        onClick = {
                                            menuExpanded = false
                                            renameText = thread.title
                                            renamingThread = thread
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Move Folder / Tag") },
                                        leadingIcon = { Icon(Icons.Outlined.Folder, null) },
                                        onClick = {
                                            menuExpanded = false
                                            taggingThread = thread
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete") },
                                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null) },
                                        onClick = {
                                            menuExpanded = false
                                            onDeleteThread(thread.id)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Tools Footer
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DrawerToolTile(
                        title = "AI Skills ($activeSkillCount)",
                        icon = Icons.Outlined.Bolt,
                        accent = glass.accentEmerald,
                        onClick = onOpenSkills,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drawer_skills_button")
                    )
                    DrawerToolTile(
                        title = "API Providers",
                        icon = Icons.Outlined.Hub,
                        accent = glass.accentAmber,
                        onClick = onOpenProviders,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drawer_providers_button")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DrawerToolTile(
                        title = "Prompt & Context",
                        icon = Icons.Outlined.Tune,
                        accent = glass.textPrimary,
                        onClick = onOpenControls,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drawer_controls_button")
                    )
                    DrawerToolTile(
                        title = "JSON Backup",
                        icon = Icons.Outlined.CloudDownload,
                        accent = glass.textPrimary,
                        onClick = onOpenBackup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drawer_backup_button")
                    )
                }
            }
        }
    }

    renamingThread?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingThread = null },
            title = { Text("Rename Chat") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Thread Title") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameThread(target, renameText)
                        renamingThread = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingThread = null }) { Text("Cancel") }
            }
        )
    }

    taggingThread?.let { target ->
        var customTag by remember(target.id) { mutableStateOf(target.folderTag) }
        AlertDialog(
            onDismissRequest = { taggingThread = null },
            title = { Text("Assign Folder / Tag") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StarterPresets.folderTags.forEach { preset ->
                            GlassClickablePill(
                                onClick = { customTag = preset },
                                minTouchSize = 36.dp
                            ) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = customTag,
                        onValueChange = { customTag = it },
                        singleLine = true,
                        label = { Text("Folder Tag") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateThreadFolder(target, customTag)
                        taggingThread = null
                    }
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { taggingThread = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DrawerToolTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalNoxGlass.current
    GlassClickablePill(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        backgroundColor = glass.glassPill
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = glass.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
