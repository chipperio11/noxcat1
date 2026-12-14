package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ProviderProfileEntity
import com.example.data.model.AuthType
import com.example.data.model.GenerationSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.max

data class ModelFetchResult(
    val isSuccess: Boolean,
    val statusCode: Int?,
    val statusBadge: String,
    val models: List<String>,
    val errorDetail: String? = null
)

class OpenAiCompatClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun normalizeBaseUrl(rawUrl: String): String {
        return rawUrl.trim().trimEnd('/')
    }

    private fun applyAuthAndHeaders(
        builder: Request.Builder,
        provider: ProviderProfileEntity
    ) {
        val authType = runCatching { AuthType.valueOf(provider.authType) }.getOrDefault(AuthType.BEARER)
        val key = provider.apiKey.trim()
        when (authType) {
            AuthType.BEARER -> {
                if (key.isNotEmpty()) {
                    builder.header("Authorization", "Bearer $key")
                }
            }
            AuthType.X_API_KEY -> {
                if (key.isNotEmpty()) {
                    builder.header("x-api-key", key)
                }
            }
            AuthType.NONE -> Unit
        }

        if (provider.extraHeadersJson.isNotBlank()) {
            runCatching {
                val obj = JSONObject(provider.extraHeadersJson)
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val headerName = keys.next().trim()
                    val headerVal = obj.optString(headerName, "").trim()
                    if (headerName.isNotEmpty() && headerVal.isNotEmpty()) {
                        builder.header(headerName, headerVal)
                    }
                }
            }
        }
    }

    suspend fun fetchModels(provider: ProviderProfileEntity): ModelFetchResult = withContext(Dispatchers.IO) {
        val baseUrl = normalizeBaseUrl(provider.baseUrl)
        if (baseUrl.isBlank()) {
            return@withContext ModelFetchResult(
                isSuccess = false,
                statusCode = null,
                statusBadge = "Missing URL",
                models = emptyList(),
                errorDetail = "Enter a valid Base URL first."
            )
        }

        val url = "$baseUrl/models"
        val reqBuilder = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
        applyAuthAndHeaders(reqBuilder, provider)

        try {
            client.newCall(reqBuilder.build()).execute().use { response ->
                val code = response.code
                val msg = response.message.ifBlank { if (response.isSuccessful) "OK" else "Error" }
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val snippet = parseApiErrorMessage(bodyStr).ifBlank { msg }
                    return@withContext ModelFetchResult(
                        isSuccess = false,
                        statusCode = code,
                        statusBadge = "$code $msg",
                        models = emptyList(),
                        errorDetail = snippet
                    )
                }

                val parsedModels = parseModelsJson(bodyStr)
                ModelFetchResult(
                    isSuccess = true,
                    statusCode = code,
                    statusBadge = "$code $msg",
                    models = parsedModels,
                    errorDetail = if (parsedModels.isEmpty()) "Endpoint returned 200 OK with 0 models." else null
                )
            }
        } catch (e: Exception) {
            ModelFetchResult(
                isSuccess = false,
                statusCode = null,
                statusBadge = "Network Error",
                models = emptyList(),
                errorDetail = e.localizedMessage ?: "Connection failed."
            )
        }
    }

    private fun parseModelsJson(raw: String): List<String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val ids = linkedSetOf<String>()
        runCatching {
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    val item = arr.opt(i)
                    when (item) {
                        is String -> if (item.isNotBlank()) ids.add(item)
                        is JSONObject -> {
                            val id = item.optString("id").ifBlank { item.optString("name") }
                            if (id.isNotBlank()) ids.add(id)
                        }
                    }
                }
            } else {
                val root = JSONObject(trimmed)
                val dataArr = root.optJSONArray("data") ?: root.optJSONArray("models")
                if (dataArr != null) {
                    for (i in 0 until dataArr.length()) {
                        val item = dataArr.opt(i)
                        when (item) {
                            is String -> if (item.isNotBlank()) ids.add(item)
                            is JSONObject -> {
                                val id = item.optString("id").ifBlank { item.optString("name") }
                                if (id.isNotBlank()) ids.add(id)
                            }
                        }
                    }
                }
            }
        }
        return ids.toList()
    }

    private fun parseApiErrorMessage(bodyStr: String): String {
        if (bodyStr.isBlank()) return ""
        return runCatching {
            val obj = JSONObject(bodyStr)
            val errObj = obj.optJSONObject("error")
            errObj?.optString("message")?.takeIf { it.isNotBlank() }
                ?: obj.optString("message").takeIf { it.isNotBlank() }
                ?: bodyStr.take(180)
        }.getOrElse { bodyStr.take(180) }
    }

    private fun encodeImageAsDataUri(path: String): String? {
        return try {
            val file = File(path)
            if (!file.exists()) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val largest = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (largest / sampleSize > 1280) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = BitmapFactory.decodeFile(path, opts) ?: return null
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$b64"
        } catch (_: Exception) {
            null
        }
    }

    fun streamChatCompletion(
        provider: ProviderProfileEntity,
        modelId: String,
        systemPrompt: String,
        trimmedHistory: List<ChatMessageEntity>,
        currentUserMessage: ChatMessageEntity,
        currentImagePaths: List<String>,
        settings: GenerationSettings
    ): Flow<StreamDelta> = callbackFlow {
        var activeCall: Call? = null
        val baseUrl = normalizeBaseUrl(provider.baseUrl)
        val effectiveModel = modelId.trim().ifBlank { provider.selectedModelId.trim() }

        if (baseUrl.isBlank()) {
            close(IllegalStateException("Provider Base URL is empty."))
        } else if (effectiveModel.isBlank()) {
            close(IllegalStateException("No Model ID selected for ${provider.name}."))
        } else {

        val messagesJson = JSONArray()
        if (systemPrompt.isNotBlank()) {
            messagesJson.put(
                JSONObject().apply {
                    put("role", "system")
                    put("content", systemPrompt)
                }
            )
        }

        trimmedHistory.forEach { msg ->
            val body = buildString {
                if (msg.attachmentTextContext.isNotBlank()) {
                    append(msg.attachmentTextContext.trim()).append("\n\n")
                }
                append(msg.content)
            }
            messagesJson.put(
                JSONObject().apply {
                    put("role", if (msg.role == "user") "user" else "assistant")
                    put("content", body)
                }
            )
        }

        val currentText = buildString {
            if (currentUserMessage.attachmentTextContext.isNotBlank()) {
                append(currentUserMessage.attachmentTextContext.trim()).append("\n\n")
            }
            append(currentUserMessage.content)
        }

        val imageDataUris = currentImagePaths.mapNotNull { encodeImageAsDataUri(it) }
        if (imageDataUris.isEmpty()) {
            messagesJson.put(
                JSONObject().apply {
                    put("role", "user")
                    put("content", currentText)
                }
            )
        } else {
            val contentArray = JSONArray()
            contentArray.put(
                JSONObject().apply {
                    put("type", "text")
                    put("text", currentText)
                }
            )
            imageDataUris.forEach { uri ->
                contentArray.put(
                    JSONObject().apply {
                        put("type", "image_url")
                        put("image_url", JSONObject().put("url", uri))
                    }
                )
            }
            messagesJson.put(
                JSONObject().apply {
                    put("role", "user")
                    put("content", contentArray)
                }
            )
        }

        val payload = JSONObject().apply {
            put("model", effectiveModel)
            put("stream", true)
            put("messages", messagesJson)
            put("temperature", settings.temperature.toDouble())
            put("top_p", settings.topP.toDouble())
            put("max_tokens", settings.maxOutputTokens)
        }

        val reqBuilder = Request.Builder()
            .url("$baseUrl/chat/completions")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Content-Type", "application/json")
            .header("Accept", "text/event-stream")
        applyAuthAndHeaders(reqBuilder, provider)

        val call: Call = client.newCall(reqBuilder.build())
        activeCall = call
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!call.isCanceled()) {
                    close(e)
                } else {
                    close()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { res ->
                    if (!res.isSuccessful) {
                        val errBody = res.body?.string().orEmpty()
                        val detail = parseApiErrorMessage(errBody)
                        close(
                            IOException(
                                "HTTP ${res.code} ${res.message}: ${detail.ifBlank { "Request failed" }}"
                            )
                        )
                        return
                    }

                    val source = res.body?.source()
                    if (source == null) {
                        close(IOException("Empty response body from server."))
                        return
                    }

                    val rawContentBuffer = StringBuilder()
                    val explicitReasoningBuffer = StringBuilder()

                    try {
                        while (!source.exhausted()) {
                            if (call.isCanceled()) break
                            val line = source.readUtf8Line() ?: break
                            val trimmed = line.trim()
                            if (trimmed.isEmpty() || trimmed.startsWith(":")) continue
                            if (!trimmed.startsWith("data:")) continue

                            val dataStr = trimmed.removePrefix("data:").trim()
                            if (dataStr == "[DONE]") break

                            val chunkObj = runCatching { JSONObject(dataStr) }.getOrNull() ?: continue
                            val choices = chunkObj.optJSONArray("choices") ?: continue
                            if (choices.length() == 0) continue

                            val firstChoice = choices.optJSONObject(0) ?: continue
                            val delta = firstChoice.optJSONObject("delta")
                                ?: firstChoice.optJSONObject("message")
                                ?: continue

                            val reasoningDelta = when {
                                !delta.isNull("reasoning_content") -> delta.optString("reasoning_content", "")
                                !delta.isNull("reasoning") -> delta.optString("reasoning", "")
                                else -> ""
                            }
                            if (reasoningDelta.isNotEmpty()) {
                                explicitReasoningBuffer.append(reasoningDelta)
                            }

                            val contentDelta = if (!delta.isNull("content")) {
                                delta.optString("content", "")
                            } else {
                                ""
                            }
                            if (contentDelta.isNotEmpty()) {
                                rawContentBuffer.append(contentDelta)
                            }

                            if (reasoningDelta.isNotEmpty() || contentDelta.isNotEmpty()) {
                                val parsedThink = ContextAndThinkingUtils.extractThinkBlocks(
                                    rawContentBuffer.toString()
                                )
                                val combinedReasoning = buildString {
                                    if (explicitReasoningBuffer.isNotEmpty()) {
                                        append(explicitReasoningBuffer.toString().trim())
                                    }
                                    if (parsedThink.thinkingText.isNotEmpty()) {
                                        if (isNotEmpty()) append("\n\n")
                                        append(parsedThink.thinkingText)
                                    }
                                }
                                trySend(
                                    StreamDelta(
                                        contentText = parsedThink.visibleText,
                                        reasoningText = combinedReasoning,
                                        usedModel = effectiveModel
                                    )
                                )
                            }
                        }
                        close()
                    } catch (e: Exception) {
                        if (call.isCanceled()) close() else close(e)
                    }
                }
            }
        })
        }

        awaitClose {
            activeCall?.cancel()
        }
    }.flowOn(Dispatchers.IO)
}
