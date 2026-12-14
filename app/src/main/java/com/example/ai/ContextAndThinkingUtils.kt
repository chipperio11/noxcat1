package com.example.ai

import com.example.data.local.AiSkillEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.model.ContextTrimMode

object ContextAndThinkingUtils {

    fun estimateTokens(text: String): Int {
        if (text.isBlank()) return 0
        return (text.length + 3) / 4
    }

    fun buildComposedSystemPrompt(
        chatSystemPrompt: String,
        globalSystemPrompt: String,
        activeSkills: List<AiSkillEntity>
    ): String {
        val base = chatSystemPrompt.trim().ifBlank { globalSystemPrompt.trim() }
        if (activeSkills.isEmpty()) return base

        val sb = StringBuilder()
        if (base.isNotBlank()) {
            sb.append(base).append("\n\n")
        }
        sb.append("### Active AI Skills\n")
        activeSkills.forEach { skill ->
            sb.append("## Skill: ").append(skill.title.trim()).append("\n")
            if (skill.description.isNotBlank()) {
                sb.append(skill.description.trim()).append("\n")
            }
            sb.append(skill.instructions.trim()).append("\n\n")
        }
        return sb.toString().trim()
    }

    /**
     * Trims conversation history according to the selected ContextTrimMode while always
     * keeping the most recent messages intact. For TOKEN_BUDGET, keeps the earliest message
     * only if room remains or trims older turns from the front/middle so recent context survives.
     */
    fun trimHistory(
        messages: List<ChatMessageEntity>,
        mode: ContextTrimMode,
        tokenBudget: Int,
        systemPrompt: String
    ): List<ChatMessageEntity> {
        if (messages.isEmpty()) return emptyList()
        return when (mode) {
            ContextTrimMode.ALL -> messages
            ContextTrimMode.LAST_6 -> messages.takeLast(6)
            ContextTrimMode.LAST_12 -> messages.takeLast(12)
            ContextTrimMode.LAST_20 -> messages.takeLast(20)
            ContextTrimMode.TOKEN_BUDGET -> {
                val systemTokens = estimateTokens(systemPrompt)
                val availableBudget = (tokenBudget - systemTokens).coerceAtLeast(400)
                val selectedReversed = mutableListOf<ChatMessageEntity>()
                var usedTokens = 0
                for (msg in messages.asReversed()) {
                    val msgTokens = estimateTokens(msg.content) +
                        estimateTokens(msg.attachmentTextContext) + 16
                    if (selectedReversed.isEmpty() || usedTokens + msgTokens <= availableBudget) {
                        selectedReversed.add(msg)
                        usedTokens += msgTokens
                    } else {
                        break
                    }
                }
                selectedReversed.asReversed()
            }
        }
    }

    data class ParsedThinkContent(
        val visibleText: String,
        val thinkingText: String,
        val isInsideThinkBlock: Boolean
    )

    /**
     * Separates `<think>...</think>` tags from normal assistant reply text,
     * handling unclosed streaming `<think>` blocks gracefully.
     */
    fun extractThinkBlocks(rawContent: String): ParsedThinkContent {
        if (!rawContent.contains("<think>")) {
            return ParsedThinkContent(
                visibleText = rawContent,
                thinkingText = "",
                isInsideThinkBlock = false
            )
        }

        val visible = StringBuilder()
        val thinking = StringBuilder()
        var index = 0
        var insideThink = false

        while (index < rawContent.length) {
            if (!insideThink) {
                val startTag = rawContent.indexOf("<think>", index)
                if (startTag == -1) {
                    visible.append(rawContent.substring(index))
                    break
                } else {
                    visible.append(rawContent.substring(index, startTag))
                    index = startTag + "<think>".length
                    insideThink = true
                }
            } else {
                val endTag = rawContent.indexOf("</think>", index)
                if (endTag == -1) {
                    thinking.append(rawContent.substring(index))
                    break
                } else {
                    if (thinking.isNotEmpty()) thinking.append("\n")
                    thinking.append(rawContent.substring(index, endTag))
                    index = endTag + "</think>".length
                    insideThink = false
                }
            }
        }

        return ParsedThinkContent(
            visibleText = visible.toString().trimStart('\n'),
            thinkingText = thinking.toString().trim(),
            isInsideThinkBlock = insideThink
        )
    }
}
