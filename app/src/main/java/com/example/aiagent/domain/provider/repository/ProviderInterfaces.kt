package com.example.aiagent.domain.provider.repository

import com.example.aiagent.domain.provider.model.ConnectionValidationResult
import com.example.aiagent.domain.provider.model.ModelInfo
import com.example.aiagent.domain.provider.model.ProviderCapabilities
import com.example.aiagent.domain.provider.model.ProviderConfig
import com.example.aiagent.domain.provider.model.ProviderType
import kotlinx.coroutines.flow.Flow

/**
 * Abstraction for an AI Provider instance.
 * Different provider implementations encapsulate their own communication and model discovery.
 */
interface AIProvider {
    val id: String
    val displayName: String
    val type: ProviderType
    val capabilities: ProviderCapabilities

    suspend fun validateConnection(config: ProviderConfig): ConnectionValidationResult
    suspend fun discoverModels(config: ProviderConfig): List<ModelInfo>
}

/**
 * Registry managing available AI provider implementations.
 */
interface ProviderRegistry {
    fun getProvider(type: ProviderType): AIProvider
    fun getAllProviders(): List<AIProvider>
}

/**
 * Repository managing saved provider configurations.
 */
interface ProviderRepository {
    fun getActiveProviderConfig(): Flow<ProviderConfig?>
    suspend fun saveProviderConfig(config: ProviderConfig)
    suspend fun getApiKey(providerId: String): String?
    suspend fun saveApiKey(providerId: String, apiKey: String)
}

/**
 * Repository managing user-configured models.
 */
interface ModelRepository {
    fun getConfiguredModels(providerId: String): Flow<List<ModelInfo>>
    suspend fun saveConfiguredModels(providerId: String, models: List<ModelInfo>)
}

/**
 * Repository managing overall onboarding status.
 */
interface OnboardingRepository {
    fun isOnboardingCompleted(): Flow<Boolean>
    suspend fun setOnboardingCompleted(completed: Boolean)
}
