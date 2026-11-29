package io.github.ehsannarmani.agentx.core.utils

import java.net.URI

/**
 * Utilities for URL validation and normalization.
 */
object UrlUtils {

    /**
     * Validates if the given string is a valid HTTP or HTTPS URL.
     */
    fun isValidHttpUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true) && !trimmed.startsWith("https://", ignoreCase = true)) {
            return false
        }
        return runCatching {
            val javaUrl = URI(trimmed).toURL()
            javaUrl.host.isNotBlank()
        }.getOrDefault(false)
    }

    /**
     * Normalizes a base URL by removing redundant trailing slashes and ensuring no duplicate /models suffix.
     * Example: "https://api.openai.com/v1/" -> "https://api.openai.com/v1"
     * Example: "https://api.openai.com/v1/models" -> "https://api.openai.com/v1"
     */
    fun normalizeBaseUrl(rawUrl: String): String {
        var trimmed = rawUrl.trim()
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.dropLast(1)
        }
        if (trimmed.endsWith("/models", ignoreCase = true)) {
            trimmed = trimmed.substring(0, trimmed.length - "/models".length)
        }
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.dropLast(1)
        }
        return trimmed
    }

    /**
     * Constructs the standard models endpoint URL from a normalized base URL.
     * Example: "https://api.openai.com/v1" -> "https://api.openai.com/v1/models"
     */
    fun buildModelsEndpoint(normalizedBaseUrl: String): String {
        val base = normalizeBaseUrl(normalizedBaseUrl)
        return "$base/models"
    }

    /**
     * Constructs the standard chat completions endpoint URL from a normalized base URL.
     * Example: "https://api.openai.com/v1" -> "https://api.openai.com/v1/chat/completions"
     */
    fun buildChatCompletionsEndpoint(normalizedBaseUrl: String): String {
        val base = normalizeBaseUrl(normalizedBaseUrl)
        return "$base/chat/completions"
    }
}
