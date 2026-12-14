package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.GenerationSettings
import com.example.data.model.StarterPresets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "noxcat_prefs")

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val ACTIVE_THREAD_ID = stringPreferencesKey("active_thread_id")
        val ACTIVE_PROVIDER_ID = stringPreferencesKey("active_provider_id")
        val GLOBAL_SYSTEM_PROMPT = stringPreferencesKey("global_system_prompt")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val TOP_P = floatPreferencesKey("top_p")
        val MAX_OUTPUT_TOKENS = intPreferencesKey("max_output_tokens")
        val GEMINI_SAFETY_UNRESTRICTED = booleanPreferencesKey("gemini_safety_unrestricted")
        val SEEDED = booleanPreferencesKey("initial_seeded")
    }

    val isDarkMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.IS_DARK_MODE] ?: true
    }

    val activeThreadId: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_THREAD_ID]
    }

    val activeProviderId: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_PROVIDER_ID] ?: StarterPresets.GEMINI_DEFAULT_ID
    }

    val generationSettings: Flow<GenerationSettings> = context.dataStore.data.map { prefs ->
        GenerationSettings(
            globalSystemPrompt = prefs[Keys.GLOBAL_SYSTEM_PROMPT]
                ?: GenerationSettings().globalSystemPrompt,
            temperature = prefs[Keys.TEMPERATURE] ?: 0.7f,
            topP = prefs[Keys.TOP_P] ?: 0.95f,
            maxOutputTokens = prefs[Keys.MAX_OUTPUT_TOKENS] ?: 2048,
            geminiSafetyUnrestricted = prefs[Keys.GEMINI_SAFETY_UNRESTRICTED] ?: false
        )
    }

    val isSeeded: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.SEEDED] ?: false
    }

    suspend fun setDarkMode(isDark: Boolean) {
        context.dataStore.edit { it[Keys.IS_DARK_MODE] = isDark }
    }

    suspend fun setActiveThreadId(threadId: String?) {
        context.dataStore.edit { prefs ->
            if (threadId == null) prefs.remove(Keys.ACTIVE_THREAD_ID)
            else prefs[Keys.ACTIVE_THREAD_ID] = threadId
        }
    }

    suspend fun setActiveProviderId(providerId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_PROVIDER_ID] = providerId }
    }

    suspend fun updateGenerationSettings(settings: GenerationSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GLOBAL_SYSTEM_PROMPT] = settings.globalSystemPrompt
            prefs[Keys.TEMPERATURE] = settings.temperature
            prefs[Keys.TOP_P] = settings.topP
            prefs[Keys.MAX_OUTPUT_TOKENS] = settings.maxOutputTokens
            prefs[Keys.GEMINI_SAFETY_UNRESTRICTED] = settings.geminiSafetyUnrestricted
        }
    }

    suspend fun markSeeded() {
        context.dataStore.edit { it[Keys.SEEDED] = true }
    }
}
