package com.example.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ParsedSkill(
    val title: String,
    val description: String,
    val instructions: String,
    val normalizedSourceUrl: String
)

class SkillFetcher {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    fun normalizeSkillUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""

        // Convert https://github.com/<user>/<repo>/blob/<branch>/<path>
        // to https://raw.githubusercontent.com/<user>/<repo>/<branch>/<path>
        val githubBlobRegex = Regex(
            "^https?://(?:www\\.)?github\\.com/([^/]+)/([^/]+)/blob/([^/]+)/(.*)$",
            RegexOption.IGNORE_CASE
        )
        githubBlobRegex.matchEntire(trimmed)?.let { match ->
            val (user, repo, branch, path) = match.destructured
            return "https://raw.githubusercontent.com/$user/$repo/$branch/$path"
        }

        // Also handle https://github.com/<user>/<repo>/raw/<branch>/<path>
        val githubRawRegex = Regex(
            "^https?://(?:www\\.)?github\\.com/([^/]+)/([^/]+)/raw/([^/]+)/(.*)$",
            RegexOption.IGNORE_CASE
        )
        githubRawRegex.matchEntire(trimmed)?.let { match ->
            val (user, repo, branch, path) = match.destructured
            return "https://raw.githubusercontent.com/$user/$repo/$branch/$path"
        }

        return trimmed
    }

    suspend fun fetchFromUrl(rawUrl: String): Result<ParsedSkill> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedUrl = normalizeSkillUrl(rawUrl)
            require(normalizedUrl.startsWith("http://") || normalizedUrl.startsWith("https://")) {
                "URL must start with http:// or https://"
            }
            val request = Request.Builder()
                .url(normalizedUrl)
                .get()
                .header("Accept", "text/plain, text/markdown, */*")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code} ${response.message}")
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    throw IOException("Fetched skill file is empty.")
                }
                parseSkillMarkdown(body, normalizedUrl)
            }
        }
    }

    fun parseSkillMarkdown(rawText: String, sourceUrl: String = ""): ParsedSkill {
        val normalized = rawText.replace("\r\n", "\n").trim()
        var title = ""
        var description = ""
        var body = normalized

        // Parse YAML frontmatter if present
        if (normalized.startsWith("---\n")) {
            val endIdx = normalized.indexOf("\n---", startIndex = 4)
            if (endIdx != -1) {
                val frontmatter = normalized.substring(4, endIdx)
                body = normalized.substring(endIdx + 4).trim()
                val lines = frontmatter.lines()
                var i = 0
                while (i < lines.size) {
                    val line = lines[i]
                    val trimmed = line.trim()
                    when {
                        trimmed.startsWith("name:", ignoreCase = true) ||
                            trimmed.startsWith("title:", ignoreCase = true) -> {
                            title = trimmed.substringAfter(":").trim().trim('"', '\'')
                        }
                        trimmed.startsWith("description:", ignoreCase = true) -> {
                            val inline = trimmed.substringAfter(":").trim()
                            if (inline == ">-" || inline == ">" || inline == "|" || inline == "|-") {
                                val multi = StringBuilder()
                                var j = i + 1
                                while (j < lines.size && (lines[j].startsWith("  ") || lines[j].startsWith("\t"))) {
                                    if (multi.isNotEmpty()) multi.append(" ")
                                    multi.append(lines[j].trim())
                                    j++
                                }
                                description = multi.toString()
                                i = j - 1
                            } else {
                                description = inline.trim('"', '\'')
                            }
                        }
                    }
                    i++
                }
            }
        }

        // Fall back to first Markdown heading for title if YAML name/title was absent
        val bodyLines = body.lines()
        if (title.isBlank()) {
            val heading = bodyLines.firstOrNull { it.trim().startsWith("#") }
            if (heading != null) {
                title = heading.trim().trimStart('#').trim()
            }
        }

        if (title.isBlank()) {
            title = sourceUrl.substringAfterLast('/')
                .substringBeforeLast('.')
                .ifBlank { "Imported Skill" }
                .replace('-', ' ')
                .replace('_', ' ')
                .replaceFirstChar { it.uppercase() }
        }

        if (description.isBlank()) {
            description = bodyLines
                .firstOrNull { line ->
                    val t = line.trim()
                    t.isNotBlank() && !t.startsWith("#") && !t.startsWith("```")
                }
                ?.trim()
                ?.take(120)
                ?: "Custom injected AI skill instructions."
        }

        return ParsedSkill(
            title = title.take(48),
            description = description.take(160),
            instructions = body.ifBlank { normalized },
            normalizedSourceUrl = sourceUrl
        )
    }
}
