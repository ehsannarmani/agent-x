package io.github.ehsannarmani.agentx.core.agent.context

import io.github.ehsannarmani.agentx.domain.provider.repository.ModelRepository
import io.github.ehsannarmani.agentx.domain.provider.repository.ProviderRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

data class ModelCapabilities(
    val modelId: String,
    val contextWindow: Int,
    val maxOutputTokens: Int = 4096,
    val supportsTools: Boolean = true,
    val supportsStreaming: Boolean = true,
    val isVerified: Boolean = false
)

interface ModelCapabilityRegistry {
    fun resolveCapabilities(modelId: String): ModelCapabilities
    fun setCustomContextWindow(modelId: String, contextWindow: Int)
    fun getCustomContextWindow(modelId: String): Int?
    fun detectDefaultContextWindow(modelId: String): Int
}

fun formatContextWindow(tokens: Int): String {
    return when {
        tokens >= 1_000_000 -> {
            val millions = tokens / 1_000_000.0
            if (millions == millions.toLong().toDouble()) "${millions.toLong()}M" else "%.1fM".format(millions)
        }
        tokens >= 1_000 -> {
            val thousands = tokens / 1_000.0
            if (thousands == thousands.toLong().toDouble()) "${thousands.toLong()}K" else "%.1fK".format(thousands)
        }
        else -> "$tokens"
    }
}

fun parseContextWindow(input: String): Int? {
    val clean = input.trim().lowercase().replace(",", "").replace("_", "")
    if (clean.isBlank()) return null
    return when {
        clean.endsWith("m") -> {
            val num = clean.removeSuffix("m").toDoubleOrNull() ?: return null
            (num * 1_000_000).toInt()
        }
        clean.endsWith("k") -> {
            val num = clean.removeSuffix("k").toDoubleOrNull() ?: return null
            (num * 1_000).toInt()
        }
        else -> clean.toIntOrNull()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultModelCapabilityRegistry(
    private val modelRepository: ModelRepository? = null,
    private val providerRepository: ProviderRepository? = null,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
) : ModelCapabilityRegistry {

    private val customOverrides = ConcurrentHashMap<String, Int>()

    init {
        if (modelRepository != null && providerRepository != null) {
            scope.launch {
                providerRepository.getActiveProviderConfig()
                    .filterNotNull()
                    .flatMapLatest { config -> modelRepository.getConfiguredModels(config.id) }
                    .collectLatest { models ->
                        for (model in models) {
                            if (model.contextWindow != null && model.contextWindow > 0) {
                                customOverrides[model.id] = model.contextWindow
                            }
                        }
                    }
            }
        }
    }

    override fun resolveCapabilities(modelId: String): ModelCapabilities {
        val override = customOverrides[modelId]
        if (override != null) {
            return ModelCapabilities(
                modelId = modelId,
                contextWindow = override,
                isVerified = true
            )
        }

        val detectedWindow = detectDefaultContextWindow(modelId)

        return ModelCapabilities(
            modelId = modelId,
            contextWindow = detectedWindow,
            maxOutputTokens = 4096,
            supportsTools = true,
            supportsStreaming = true,
            isVerified = false
        )
    }

    override fun setCustomContextWindow(modelId: String, contextWindow: Int) {
        if (contextWindow > 0) {
            customOverrides[modelId] = contextWindow
        } else {
            customOverrides.remove(modelId)
        }
    }

    override fun getCustomContextWindow(modelId: String): Int? {
        return customOverrides[modelId]
    }

    override fun detectDefaultContextWindow(modelId: String): Int {
        val lower = modelId.lowercase()
        return when {
            // Gemini: All modern Gemini models (1.5, 2.0, 3.x, flash, pro, exp) have at least 1M tokens
            lower.contains("gemini") -> 1_000_000
            // Claude: Claude 3, 3.5, 3.7 have 200k
            lower.contains("claude") -> 200_000
            // OpenAI o1 / o3
            lower.contains("o1") || lower.contains("o3") -> 200_000
            // OpenAI GPT-4o / GPT-4.5 / GPT-4-turbo
            lower.contains("gpt-4o") || lower.contains("gpt-4.5") || lower.contains("gpt-4.1") || lower.contains("gpt-4-turbo") || lower.contains("chatgpt-4o") -> 128_000
            lower.contains("gpt-4") -> 32_768
            lower.contains("gpt-3.5") -> 16_384
            // DeepSeek
            lower.contains("deepseek") -> 64_000
            // Qwen
            lower.contains("qwen") -> 128_000
            // Llama
            lower.contains("llama-3.1") || lower.contains("llama-3.2") || lower.contains("llama-3.3") || lower.contains("llama-4") -> 128_000
            lower.contains("llama-3") -> 8_192
            lower.contains("llama-2") -> 4_096
            // Mistral / Codestral
            lower.contains("codestral") -> 256_000
            lower.contains("mistral") || lower.contains("mixtral") || lower.contains("pixtral") -> 128_000
            // Grok
            lower.contains("grok") -> 128_000
            // Phi
            lower.contains("phi") -> 128_000
            // Cohere Command R
            lower.contains("command-r") -> 128_000
            else -> 32_768 // Conservative default for unknown models
        }
    }
}
