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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.ModelFetchResult
import com.example.data.local.ProviderProfileEntity
import com.example.data.model.AuthType
import com.example.data.model.ProviderKind
import com.example.data.model.ProviderPresetTemplate
import com.example.data.model.StarterPresets
import com.example.ui.NoxCatViewModel
import com.example.ui.components.GlassClickablePill
import com.example.ui.components.GlassSurface
import com.example.ui.theme.LocalNoxGlass
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderManagerSheet(
    providers: List<ProviderProfileEntity>,
    activeProviderId: String,
    modelFetchResults: Map<String, ModelFetchResult>,
    fetchingModelsProviderId: String?,
    onDismiss: () -> Unit,
    onSelectProvider: (String) -> Unit,
    onSelectModel: (String, String) -> Unit,
    onSaveProvider: (ProviderProfileEntity) -> Unit,
    onAddPreset: (ProviderPresetTemplate) -> ProviderProfileEntity,
    onDeleteProvider: (String) -> Unit,
    onFetchModels: (ProviderProfileEntity) -> Unit
) {
    val glass = LocalNoxGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editingProviderId by remember { mutableStateOf(activeProviderId) }

    val selectedProvider = providers.firstOrNull { it.id == editingProviderId }
        ?: providers.firstOrNull { it.id == activeProviderId }
        ?: providers.firstOrNull()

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "API Providers & Models",
                        style = MaterialTheme.typography.titleLarge,
                        color = glass.textPrimary
                    )
                    Text(
                        text = "Built-in Gemini SDK or any OpenAI-compatible endpoint",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
                    )
                }
            }

            // Saved Provider Profiles Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                providers.forEach { provider ->
                    val isEditing = provider.id == selectedProvider?.id
                    val isActive = provider.id == activeProviderId
                    GlassClickablePill(
                        onClick = {
                            editingProviderId = provider.id
                            onSelectProvider(provider.id)
                        },
                        modifier = Modifier.testTag("provider_profile_${provider.id}"),
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = when {
                            isActive -> glass.accentAmber.copy(alpha = 0.22f)
                            isEditing -> glass.glassPill
                            else -> glass.glassSurface
                        },
                        borderColor = if (isActive) glass.accentAmber else glass.hairlineBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Active provider",
                                    tint = glass.accentAmber,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = provider.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isActive) glass.accentAmber else glass.textPrimary
                            )
                        }
                    }
                }
            }

            // Quick Add Presets Row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Add Provider Preset",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.textSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StarterPresets.providerTemplates.forEach { preset ->
                        GlassClickablePill(
                            onClick = {
                                val created = onAddPreset(preset)
                                editingProviderId = created.id
                            },
                            shape = RoundedCornerShape(14.dp),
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
                                    tint = glass.accentEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.textPrimary
                                )
                            }
                        }
                    }
                    GlassClickablePill(
                        onClick = {
                            val custom = ProviderProfileEntity(
                                id = UUID.randomUUID().toString(),
                                name = "Custom Endpoint",
                                kind = ProviderKind.OPENAI_COMPAT.name,
                                baseUrl = "https://api.openai.com/v1",
                                authType = AuthType.BEARER.name,
                                selectedModelId = "gpt-4o-mini"
                            )
                            onSaveProvider(custom)
                            editingProviderId = custom.id
                        },
                        shape = RoundedCornerShape(14.dp),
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
                                text = "Custom",
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.accentAmber
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = glass.hairlineBorder)

            // Selected Provider Editor
            if (selectedProvider != null) {
                ProviderEditorCard(
                    provider = selectedProvider,
                    fetchResult = modelFetchResults[selectedProvider.id],
                    isFetchingModels = fetchingModelsProviderId == selectedProvider.id,
                    onSelectModel = { modelId -> onSelectModel(selectedProvider.id, modelId) },
                    onSave = onSaveProvider,
                    onDelete = {
                        onDeleteProvider(selectedProvider.id)
                        editingProviderId = StarterPresets.GEMINI_DEFAULT_ID
                    },
                    onFetchModels = onFetchModels
                )
            }
        }
    }
}

@Composable
private fun ProviderEditorCard(
    provider: ProviderProfileEntity,
    fetchResult: ModelFetchResult?,
    isFetchingModels: Boolean,
    onSelectModel: (String) -> Unit,
    onSave: (ProviderProfileEntity) -> Unit,
    onDelete: () -> Unit,
    onFetchModels: (ProviderProfileEntity) -> Unit
) {
    val glass = LocalNoxGlass.current
    val isBuiltInGemini = provider.kind == ProviderKind.GEMINI_SDK.name

    var name by remember(provider.id) { mutableStateOf(provider.name) }
    var baseUrl by remember(provider.id) { mutableStateOf(provider.baseUrl) }
    var authType by remember(provider.id) {
        mutableStateOf(
            runCatching { AuthType.valueOf(provider.authType) }.getOrDefault(AuthType.BEARER)
        )
    }
    var apiKey by remember(provider.id) { mutableStateOf(provider.apiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var extraHeadersJson by remember(provider.id) { mutableStateOf(provider.extraHeadersJson) }
    var manualModelId by remember(provider.id, provider.selectedModelId) {
        mutableStateOf(provider.selectedModelId)
    }
    var modelSearch by remember(provider.id) { mutableStateOf("") }

    LaunchedEffect(provider.selectedModelId) {
        if (provider.selectedModelId.isNotBlank()) {
            manualModelId = provider.selectedModelId
        }
    }

    val cachedModels = remember(provider.cachedModelsJson, fetchResult) {
        val fetched = fetchResult?.models.orEmpty()
        val cached = NoxCatViewModel.parseJsonStringList(provider.cachedModelsJson)
        val builtIn = if (isBuiltInGemini) StarterPresets.geminiBuiltInModels else emptyList()
        (fetched + cached + builtIn).distinct()
    }

    val filteredModels = remember(cachedModels, modelSearch) {
        if (modelSearch.isBlank()) cachedModels
        else cachedModels.filter { it.contains(modelSearch.trim(), ignoreCase = true) }
    }

    fun buildEditedEntity(): ProviderProfileEntity = provider.copy(
        name = name.trim().ifBlank { provider.name },
        baseUrl = baseUrl.trim().trimEnd('/'),
        authType = authType.name,
        apiKey = apiKey.trim(),
        extraHeadersJson = extraHeadersJson.trim().ifBlank { "{}" },
        selectedModelId = manualModelId.trim().ifBlank { provider.selectedModelId }
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (isBuiltInGemini) {
            GlassSurface(shape = RoundedCornerShape(18.dp)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Built-in Google Gemini SDK",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.accentAmber
                    )
                    Text(
                        text = "Secured natively via Firebase AI Logic & App Check. No API key required.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Provider Profile Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            val normalizedPreview = baseUrl.trim().trimEnd('/')
            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Base URL (e.g. https://api.groq.com/openai/v1)") },
                supportingText = {
                    if (normalizedPreview.isNotBlank()) {
                        Text("Normalized: $normalizedPreview/chat/completions")
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("provider_base_url_input")
            )

            // Auth Type Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Authentication Type",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.textSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AuthType.entries.forEach { option ->
                        val selected = option == authType
                        GlassClickablePill(
                            onClick = { authType = option },
                            modifier = Modifier.testTag("auth_type_${option.name}"),
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = if (selected) {
                                glass.accentEmerald.copy(alpha = 0.2f)
                            } else {
                                glass.glassPill
                            },
                            borderColor = if (selected) glass.accentEmerald else glass.hairlineBorder,
                            minTouchSize = 38.dp
                        ) {
                            Text(
                                text = option.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) glass.accentEmerald else glass.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            if (authType != AuthType.NONE) {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = {
                        Text(
                            if (authType == AuthType.BEARER) "API Key (Bearer Token)"
                            else "API Key (x-api-key)"
                        )
                    },
                    singleLine = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "Toggle key visibility"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("provider_api_key_input")
                )
            }

            OutlinedTextField(
                value = extraHeadersJson,
                onValueChange = { extraHeadersJson = it },
                label = { Text("Extra Headers JSON (e.g. HTTP-Referer, X-Title)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Fetch Models + Live HTTP Status Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val edited = buildEditedEntity()
                    onSave(edited)
                    onFetchModels(edited)
                },
                enabled = !isFetchingModels,
                colors = ButtonDefaults.buttonColors(
                    containerColor = glass.accentEmerald,
                    contentColor = Color(0xFF061610)
                ),
                modifier = Modifier.testTag("fetch_models_button")
            ) {
                if (isFetchingModels) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF061610)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Fetching...")
                } else {
                    Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Fetch Models")
                }
            }

            fetchResult?.let { res ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (res.isSuccess) glass.accentEmerald.copy(alpha = 0.18f)
                            else glass.statusError.copy(alpha = 0.18f)
                        )
                        .border(
                            1.dp,
                            if (res.isSuccess) glass.accentEmerald else glass.statusError,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = res.statusBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (res.isSuccess) glass.accentEmerald else glass.statusError
                    )
                }
            }
        }

        if (fetchResult?.errorDetail != null) {
            Text(
                text = fetchResult.errorDetail,
                style = MaterialTheme.typography.bodySmall,
                color = if (fetchResult.isSuccess) glass.textSecondary else glass.statusError
            )
        }

        // Manual Model ID Input Fallback
        OutlinedTextField(
            value = manualModelId,
            onValueChange = { manualModelId = it },
            label = { Text("Active Model ID (or pick below)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("provider_model_id_input")
        )

        // Searchable Model List
        if (cachedModels.isNotEmpty()) {
            OutlinedTextField(
                value = modelSearch,
                onValueChange = { modelSearch = it },
                label = { Text("Filter ${cachedModels.size} models") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            GlassSurface(shape = RoundedCornerShape(16.dp)) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 190.dp)
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredModels, key = { it }) { modelId ->
                        val isSelected = modelId == manualModelId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) glass.accentAmber.copy(alpha = 0.2f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    manualModelId = modelId
                                    onSelectModel(modelId)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = modelId,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) glass.accentAmber else glass.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = glass.accentAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onSave(buildEditedEntity()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = glass.accentAmber,
                    contentColor = Color(0xFF0A0B0F)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_provider_button")
            ) {
                Text("Save & Activate")
            }
            if (!provider.isBuiltIn) {
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_provider_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete provider",
                        tint = glass.statusError
                    )
                }
            }
        }
    }
}
