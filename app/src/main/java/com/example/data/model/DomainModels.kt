package com.example.data.model

import java.util.UUID

enum class ProviderKind {
    GEMINI_SDK,
    OPENAI_COMPAT
}

enum class AuthType(val displayName: String) {
    BEARER("Bearer Token"),
    X_API_KEY("Custom Header (x-api-key)"),
    NONE("No Auth (Local / Keyless)")
}

enum class ContextTrimMode(val label: String) {
    ALL("All Messages"),
    LAST_6("Last 6"),
    LAST_12("Last 12"),
    LAST_20("Last 20"),
    TOKEN_BUDGET("Token Budget")
}

data class GenerationSettings(
    val globalSystemPrompt: String = "You are NoxCat, a sharp, concise, and deeply helpful AI assistant.",
    val temperature: Float = 0.7f,
    val topP: Float = 0.95f,
    val maxOutputTokens: Int = 2048,
    val geminiSafetyUnrestricted: Boolean = false
)

sealed interface PendingAttachment {
    val id: String
    val displayName: String

    data class ImageAttachment(
        override val id: String = UUID.randomUUID().toString(),
        override val displayName: String,
        val localPath: String
    ) : PendingAttachment

    data class TextFileAttachment(
        override val id: String = UUID.randomUUID().toString(),
        override val displayName: String,
        val content: String
    ) : PendingAttachment
}

data class ProviderPresetTemplate(
    val name: String,
    val kind: ProviderKind,
    val baseUrl: String,
    val authType: AuthType,
    val defaultModel: String,
    val extraHeadersJson: String = "{}"
)

object StarterPresets {
    const val GEMINI_DEFAULT_ID = "builtin-gemini-default"

    val geminiBuiltInModels = listOf(
        "gemini-4-hydrogen",
        "gemini-3.5-flash-lite",
        "gemini-3.8-flash",
        "gemini-4-argon"
    )

    val providerTemplates = listOf(
        ProviderPresetTemplate(
            name = "OpenRouter",
            kind = ProviderKind.OPENAI_COMPAT,
            baseUrl = "https://openrouter.ai/api/v1",
            authType = AuthType.BEARER,
            defaultModel = "deepseek/deepseek-r1:free",
            extraHeadersJson = """{"HTTP-Referer":"https://noxcat.app","X-Title":"NoxCat Android"}"""
        ),
        ProviderPresetTemplate(
            name = "Groq",
            kind = ProviderKind.OPENAI_COMPAT,
            baseUrl = "https://api.groq.com/openai/v1",
            authType = AuthType.BEARER,
            defaultModel = "llama-3.3-70b-versatile"
        ),
        ProviderPresetTemplate(
            name = "DeepSeek",
            kind = ProviderKind.OPENAI_COMPAT,
            baseUrl = "https://api.deepseek.com/v1",
            authType = AuthType.BEARER,
            defaultModel = "deepseek-reasoner"
        ),
        ProviderPresetTemplate(
            name = "Pollinations / Open Relay",
            kind = ProviderKind.OPENAI_COMPAT,
            baseUrl = "https://text.pollinations.ai/openai",
            authType = AuthType.NONE,
            defaultModel = "openai"
        ),
        ProviderPresetTemplate(
            name = "Local / Ollama",
            kind = ProviderKind.OPENAI_COMPAT,
            baseUrl = "http://10.0.2.2:11434/v1",
            authType = AuthType.NONE,
            defaultModel = "qwen2.5-coder:7b"
        )
    )

    val folderTags = listOf("General", "Code", "Research", "Creative")
}
