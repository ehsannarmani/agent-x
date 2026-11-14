package io.github.ehsannarmani.agentx.core.agent.context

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
}

class DefaultModelCapabilityRegistry : ModelCapabilityRegistry {

    private val customOverrides = mutableMapOf<String, Int>()

    override fun resolveCapabilities(modelId: String): ModelCapabilities {
        val override = customOverrides[modelId]
        if (override != null) {
            return ModelCapabilities(
                modelId = modelId,
                contextWindow = override,
                isVerified = true
            )
        }

        val lower = modelId.lowercase()
        val detectedWindow = when {
            lower.contains("gpt-4o") || lower.contains("gpt-4-turbo") -> 128_000
            lower.contains("gpt-4") -> 32_768
            lower.contains("gpt-3.5") -> 16_384
            lower.contains("claude-3-5") || lower.contains("claude-3") -> 200_000
            lower.contains("gemini-1.5") || lower.contains("gemini-2") || lower.contains("gemini-exp") -> 1_000_000
            lower.contains("deepseek-v3") || lower.contains("deepseek-chat") -> 64_000
            lower.contains("deepseek-r1") || lower.contains("deepseek-reasoner") -> 64_000
            lower.contains("qwen2.5") || lower.contains("qwen-max") -> 128_000
            lower.contains("llama-3.1") || lower.contains("llama-3.2") || lower.contains("llama-3.3") -> 128_000
            lower.contains("llama-3") -> 8_192
            lower.contains("mistral-large") || lower.contains("mixtral-8x22b") -> 64_000
            lower.contains("phi-4") || lower.contains("phi-3.5") -> 128_000
            else -> 32_768 // Conservative default for unknown models
        }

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
        customOverrides[modelId] = contextWindow
    }
}
