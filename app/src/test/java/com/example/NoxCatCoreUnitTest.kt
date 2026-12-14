package com.example

import com.example.ai.ContextAndThinkingUtils
import com.example.ai.OpenAiCompatClient
import com.example.ai.SkillFetcher
import com.example.data.local.AiSkillEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.model.ContextTrimMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoxCatCoreUnitTest {

    @Test
    fun githubBlobUrlConvertsToRaw() {
        val fetcher = SkillFetcher()
        val blobUrl = "https://github.com/octocat/skills/blob/main/kotlin/SKILL.md"
        val expected = "https://raw.githubusercontent.com/octocat/skills/main/kotlin/SKILL.md"
        assertEquals(expected, fetcher.normalizeSkillUrl(blobUrl))
    }

    @Test
    fun parsesYamlFrontmatterAndMarkdownBody() {
        val fetcher = SkillFetcher()
        val raw = """
            ---
            name: "Android Compose Expert"
            description: >
              Builds crisp Material 3 Compose UIs.
            ---
            # Compose Rules
            Use StateFlow and remember.
        """.trimIndent()
        val parsed = fetcher.parseSkillMarkdown(raw, "https://raw.githubusercontent.com/a/b/main/SKILL.md")
        assertEquals("Android Compose Expert", parsed.title)
        assertEquals("Builds crisp Material 3 Compose UIs.", parsed.description)
        assertTrue(parsed.instructions.contains("Use StateFlow and remember."))
    }

    @Test
    fun stacksChatPromptAndActiveSkills() {
        val skills = listOf(
            AiSkillEntity(
                id = "1",
                title = "Concise",
                description = "Keep it brief",
                instructions = "Max 3 sentences.",
                isActive = true
            )
        )
        val composed = ContextAndThinkingUtils.buildComposedSystemPrompt(
            chatSystemPrompt = "Focus on Kotlin.",
            globalSystemPrompt = "Default global.",
            activeSkills = skills
        )
        assertTrue(composed.startsWith("Focus on Kotlin."))
        assertFalse(composed.contains("Default global."))
        assertTrue(composed.contains("Skill: Concise"))
        assertTrue(composed.contains("Max 3 sentences."))
    }

    @Test
    fun trimsHistoryByCountAndTokenBudget() {
        val msgs = (1..10).map { idx ->
            ChatMessageEntity(
                id = "m$idx",
                threadId = "t1",
                role = if (idx % 2 == 1) "user" else "assistant",
                content = "Message number $idx " + "x".repeat(260)
            )
        }
        val last6 = ContextAndThinkingUtils.trimHistory(msgs, ContextTrimMode.LAST_6, 8000, "")
        assertEquals(6, last6.size)
        assertEquals("m5", last6.first().id)

        val tokenTrimmed = ContextAndThinkingUtils.trimHistory(msgs, ContextTrimMode.TOKEN_BUDGET, 520, "Sys")
        assertTrue(tokenTrimmed.size < 10)
        assertEquals("m10", tokenTrimmed.last().id)
    }

    @Test
    fun extractsThinkBlocksBothCompleteAndStreaming() {
        val complete = ContextAndThinkingUtils.extractThinkBlocks("<think>Step 1\nStep 2</think>\nFinal answer.")
        assertEquals("Step 1\nStep 2", complete.thinkingText)
        assertEquals("Final answer.", complete.visibleText)
        assertFalse(complete.isInsideThinkBlock)

        val streaming = ContextAndThinkingUtils.extractThinkBlocks("<think>Still reasoning")
        assertEquals("Still reasoning", streaming.thinkingText)
        assertEquals("", streaming.visibleText)
        assertTrue(streaming.isInsideThinkBlock)
    }

    @Test
    fun normalizesProviderBaseUrl() {
        val client = OpenAiCompatClient()
        assertEquals("https://api.groq.com/openai/v1", client.normalizeBaseUrl("  https://api.groq.com/openai/v1///  "))
    }
}
