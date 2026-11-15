package io.github.ehsannarmani.agentx.core.utils

object TitleUtils {
    /**
     * Cleans and validates raw LLM output for conversation titles.
     * Handles reasoning model output (<think>...</think>), removes quotes, markdown formatting,
     * common prefixes (Title:, عنوان:, etc.), and rejects generic/empty responses.
     */
    fun cleanGeneratedTitle(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        var text = raw.trim()

        // Strip reasoning tags (<think>...</think>) if present
        if (text.contains("</think>", ignoreCase = true)) {
            text = text.substringAfter("</think>").trim()
        } else if (text.startsWith("<think>", ignoreCase = true)) {
            // Unclosed think tag or response truncated inside thinking
            return null
        }

        if (text.isBlank()) return null

        // Take only the first non-blank line
        val firstLine = text.lines()
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() } ?: return null

        var cleaned = firstLine
            .trim('"', '\'', '`', '*', '_', '#', '«', '»', '“', '”')
            .trim()

        val prefixesToRemove = listOf(
            "Title:", "title:", "TITLE:",
            "Topic:", "topic:", "TOPIC:",
            "Subject:", "subject:", "SUBJECT:",
            "Conversation:", "conversation:",
            "New Conversation:", "new conversation:",
            "New Chat:", "new chat:",
            "عنوان:", "موضوع:", "گفتگو:"
        )
        for (prefix in prefixesToRemove) {
            if (cleaned.startsWith(prefix, ignoreCase = true)) {
                cleaned = cleaned.substring(prefix.length).trim()
            }
        }

        cleaned = cleaned
            .trim('"', '\'', '`', '*', '_', '#', '«', '»', '“', '”')
            .trimEnd('.', ':', '!', '؟', '?')
            .trim()

        if (cleaned.isBlank()) return null

        // Reject generic single words or placeholder titles
        val genericTitles = setOf(
            "new", "new!", "new conversation", "new chat",
            "chat", "conversation", "untitled", "session",
            "گفتگو", "گفتگوی جدید", "چت جدید", "چت"
        )
        if (cleaned.lowercase() in genericTitles) {
            return null
        }

        return cleaned.take(60)
    }
}
