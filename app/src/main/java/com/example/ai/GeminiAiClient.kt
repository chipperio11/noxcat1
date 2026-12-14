package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.example.data.model.GenerationSettings
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.HarmBlockThreshold
import com.google.firebase.ai.type.HarmCategory
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.SafetySetting
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withTimeout
import java.io.File
import kotlin.math.max

private const val TAG = "GeminiAiClient"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class StreamDelta(
    val contentText: String,
    val reasoningText: String,
    val usedModel: String
)

class GeminiAiClient {

    private fun thinkingLevelForModel(modelName: String): ThinkingLevel {
        return when {
            modelName.contains("flash-lite", ignoreCase = true) -> ThinkingLevel.MINIMAL
            else -> ThinkingLevel.LOW
        }
    }

    private fun buildModel(
        modelName: String,
        systemPrompt: String,
        settings: GenerationSettings
    ): GenerativeModel {
        val level = thinkingLevelForModel(modelName)
        val safetyList = if (settings.geminiSafetyUnrestricted) {
            listOf(
                SafetySetting(HarmCategory.HARASSMENT, HarmBlockThreshold.NONE),
                SafetySetting(HarmCategory.HATE_SPEECH, HarmBlockThreshold.NONE),
                SafetySetting(HarmCategory.SEXUALLY_EXPLICIT, HarmBlockThreshold.NONE),
                SafetySetting(HarmCategory.DANGEROUS_CONTENT, HarmBlockThreshold.NONE)
            )
        } else {
            null
        }

        val sysInstruction = if (systemPrompt.isNotBlank()) {
            content { text(systemPrompt) }
        } else {
            null
        }

        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = settings.temperature
                topP = settings.topP
                maxOutputTokens = settings.maxOutputTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            safetySettings = safetyList,
            systemInstruction = sysInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun decodeDownsampledBitmap(path: String, maxDimension: Int = 1536): Bitmap? {
        return try {
            val file = File(path)
            if (!file.exists()) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val largest = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (largest / sampleSize > maxDimension) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(path, opts)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to decode bitmap $path", e)
            null
        }
    }

    private fun buildUserPromptContent(
        userMessage: ChatMessageEntity,
        imagePaths: List<String>
    ): Content {
        return content("user") {
            imagePaths.forEach { path ->
                decodeDownsampledBitmap(path)?.let { bmp ->
                    image(bmp)
                }
            }
            val combinedText = buildString {
                if (userMessage.attachmentTextContext.isNotBlank()) {
                    append(userMessage.attachmentTextContext.trim())
                    append("\n\n")
                }
                append(userMessage.content)
            }
            text(combinedText)
        }
    }

    private fun buildHistoryContents(
        trimmedHistory: List<ChatMessageEntity>
    ): List<Content> {
        return trimmedHistory.map { msg ->
            val role = if (msg.role == "user") "user" else "model"
            val textBody = buildString {
                if (msg.attachmentTextContext.isNotBlank()) {
                    append(msg.attachmentTextContext.trim()).append("\n\n")
                }
                append(msg.content)
            }
            content(role) {
                text(textBody)
            }
        }
    }

    fun streamChat(
        modelId: String,
        systemPrompt: String,
        trimmedHistory: List<ChatMessageEntity>,
        currentUserMessage: ChatMessageEntity,
        currentImagePaths: List<String>,
        settings: GenerationSettings
    ): Flow<StreamDelta> = flow {
        val primaryName = modelId.ifBlank { "gemini-4-hydrogen" }
        val fallbackName = "gemini-3.5-flash-lite"
        val historyContents = buildHistoryContents(trimmedHistory)
        val promptContent = buildUserPromptContent(currentUserMessage, currentImagePaths)

        suspend fun executeAttempt(targetModelName: String, timeoutMs: Long) {
            withTimeout(timeoutMs) {
                val model = buildModel(targetModelName, systemPrompt, settings)
                val chat = model.startChat(history = historyContents)
                val rawBuffer = StringBuilder()
                chat.sendMessageStream(promptContent).collect { chunk ->
                    currentCoroutineContext().ensureActive()
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        rawBuffer.append(delta)
                        val parsed = ContextAndThinkingUtils.extractThinkBlocks(rawBuffer.toString())
                        emit(
                            StreamDelta(
                                contentText = parsed.visibleText,
                                reasoningText = parsed.thinkingText,
                                usedModel = targetModelName
                            )
                        )
                    }
                }
            }
        }

        try {
            executeAttempt(primaryName, PRIMARY_TIMEOUT_MS)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (primaryName == fallbackName) throw e
            Log.w(TAG, "Primary Gemini model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
            executeAttempt(fallbackName, FALLBACK_TIMEOUT_MS)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (primaryName == fallbackName || !isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary Gemini model hit transient error; failing over to $fallbackName", e)
            executeAttempt(fallbackName, FALLBACK_TIMEOUT_MS)
        }
    }.flowOn(Dispatchers.IO)
}
