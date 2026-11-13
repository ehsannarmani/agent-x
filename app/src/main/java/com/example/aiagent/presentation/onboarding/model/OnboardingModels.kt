package com.example.aiagent.presentation.onboarding.model

import com.example.aiagent.domain.provider.model.ConnectionValidationResult
import com.example.aiagent.domain.provider.model.ModelInfo

enum class OnboardingStep(val stepIndex: Int, val totalSteps: Int = 4, val title: String) {
    WELCOME(1, 4, "Welcome"),
    PROVIDER_CONFIG(2, 4, "Provider Settings"),
    MODEL_DISCOVERY(3, 4, "Model Discovery"),
    COMPLETION(4, 4, "Ready")
}

data class OnboardingUiState(
    val currentStep: OnboardingStep = OnboardingStep.WELCOME,
    val providerName: String = "Custom OpenAI",
    val baseUrl: String = "https://api.openai.com/v1",
    val apiKey: String = "",
    val isApiKeyVisible: Boolean = false,

    // Validation & Discovery
    val isValidatingOrDiscovering: Boolean = false,
    val validationResult: ConnectionValidationResult? = null,
    val validationError: String? = null,
    val discoveredModels: List<ModelInfo> = emptyList(),
    val selectedModelIds: Set<String> = emptySet(),
    val modelSearchQuery: String = "",

    // Form errors
    val nameError: String? = null,
    val baseUrlError: String? = null,
    val apiKeyError: String? = null,

    // Completion
    val isSaving: Boolean = false
) {
    val isConfigValid: Boolean
        get() = providerName.isNotBlank() && baseUrl.isNotBlank() && apiKey.isNotBlank() && baseUrlError == null

    val filteredModels: List<ModelInfo>
        get() = if (modelSearchQuery.isBlank()) {
            discoveredModels
        } else {
            discoveredModels.filter {
                it.id.contains(modelSearchQuery, ignoreCase = true) ||
                    (it.owner?.contains(modelSearchQuery, ignoreCase = true) == true)
            }
        }
}

sealed interface OnboardingIntent {
    data object NextStep : OnboardingIntent
    data object PreviousStep : OnboardingIntent
    data class UpdateProviderName(val name: String) : OnboardingIntent
    data class UpdateBaseUrl(val url: String) : OnboardingIntent
    data class UpdateApiKey(val key: String) : OnboardingIntent
    data object ToggleApiKeyVisibility : OnboardingIntent
    data object ValidateAndDiscoverModels : OnboardingIntent
    data class ToggleModelSelection(val modelId: String) : OnboardingIntent
    data object SelectAllModels : OnboardingIntent
    data object DeselectAllModels : OnboardingIntent
    data class UpdateModelSearch(val query: String) : OnboardingIntent
    data object CompleteOnboarding : OnboardingIntent
}

sealed interface OnboardingEffect {
    data object NavigateToMain : OnboardingEffect
    data class ShowToast(val message: String) : OnboardingEffect
}
