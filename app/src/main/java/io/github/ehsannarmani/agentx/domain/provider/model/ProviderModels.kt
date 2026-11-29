package io.github.ehsannarmani.agentx.domain.provider.model

import kotlinx.serialization.Serializable

/**
 * Types of AI providers supported by the architecture.
 */
enum class ProviderType(val displayName: String) {
    CUSTOM_OPENAI("Custom OpenAI-Compatible")
}

/**
 * Capabilities supported by an AI provider.
 */
data class ProviderCapabilities(
    val supportsModelDiscovery: Boolean = true,
    val supportsCustomBaseUrl: Boolean = true,
    val supportsStreaming: Boolean = true
)

/**
 * Configuration model for a provider instance.
 */
@Serializable
data class ProviderConfig(
    val id: String,
    val name: String,
    val type: ProviderType,
    val baseUrl: String,
    val apiKey: String = "" // In memory; persisted securely via Keystore
)

/**
 * Normalized model metadata representation independent of raw provider responses.
 */
@Serializable
data class ModelInfo(
    val id: String,
    val displayName: String = id,
    val description: String? = null,
    val providerId: String,
    val owner: String? = null,
    val contextWindow: Int? = null
)

/**
 * Result of validating provider connectivity.
 */
sealed interface ConnectionValidationResult {
    data class Success(val availableModelsCount: Int, val message: String = "Connection established successfully") : ConnectionValidationResult
    data class Failure(val errorMessage: String) : ConnectionValidationResult
}
