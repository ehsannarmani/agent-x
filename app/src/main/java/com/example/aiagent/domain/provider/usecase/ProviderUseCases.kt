package com.example.aiagent.domain.provider.usecase

import com.example.aiagent.domain.provider.model.ConnectionValidationResult
import com.example.aiagent.domain.provider.model.ModelInfo
import com.example.aiagent.domain.provider.model.ProviderConfig
import com.example.aiagent.domain.provider.repository.ModelRepository
import com.example.aiagent.domain.provider.repository.OnboardingRepository
import com.example.aiagent.domain.provider.repository.ProviderRegistry
import com.example.aiagent.domain.provider.repository.ProviderRepository
import kotlinx.coroutines.flow.Flow

class ValidateConnectionUseCase(
    private val providerRegistry: ProviderRegistry
) {
    suspend operator fun invoke(config: ProviderConfig): ConnectionValidationResult {
        return runCatching {
            val provider = providerRegistry.getProvider(config.type)
            provider.validateConnection(config)
        }.getOrElse { error ->
            ConnectionValidationResult.Failure(error.message ?: "Failed to validate connection")
        }
    }
}

class DiscoverModelsUseCase(
    private val providerRegistry: ProviderRegistry
) {
    suspend operator fun invoke(config: ProviderConfig): List<ModelInfo> {
        val provider = providerRegistry.getProvider(config.type)
        return provider.discoverModels(config)
    }
}

class SaveProviderSetupUseCase(
    private val providerRepository: ProviderRepository,
    private val modelRepository: ModelRepository,
    private val onboardingRepository: OnboardingRepository
) {
    suspend operator fun invoke(config: ProviderConfig, selectedModels: List<ModelInfo>) {
        providerRepository.saveProviderConfig(config)
        providerRepository.saveApiKey(config.id, config.apiKey)
        modelRepository.saveConfiguredModels(config.id, selectedModels)
        onboardingRepository.setOnboardingCompleted(true)
    }
}

class GetOnboardingStatusUseCase(
    private val onboardingRepository: OnboardingRepository
) {
    operator fun invoke(): Flow<Boolean> {
        return onboardingRepository.isOnboardingCompleted()
    }
}
