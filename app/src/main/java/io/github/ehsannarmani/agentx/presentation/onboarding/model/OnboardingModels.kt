package io.github.ehsannarmani.agentx.presentation.onboarding.model

import android.content.Intent
import io.github.ehsannarmani.agentx.core.linux.manager.RuntimeState
import io.github.ehsannarmani.agentx.domain.provider.model.ConnectionValidationResult
import io.github.ehsannarmani.agentx.domain.provider.model.ModelInfo

enum class OnboardingStep(val stepIndex: Int, val totalSteps: Int = 5, val title: String) {
    WELCOME(1, 5, "Welcome"),
    PROVIDER_CONFIG(2, 5, "Provider Settings"),
    MODEL_DISCOVERY(3, 5, "Model Discovery"),
    LINUX_SETUP(4, 5, "Linux Environment"),
    COMPLETION(5, 5, "Ready")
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

    // Linux Runtime & Permissions
    val linuxRuntimeState: RuntimeState = RuntimeState.Uninitialized,
    val hasStoragePermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val isInstallingRuntime: Boolean = false,

    // Form errors
    val nameError: String? = null,
    val baseUrlError: String? = null,
    val apiKeyError: String? = null,

    // Completion
    val isSaving: Boolean = false
) {
    val isConfigValid: Boolean
        get() = providerName.isNotBlank() && baseUrl.isNotBlank() && baseUrlError == null

    val isLinuxReady: Boolean
        get() = linuxRuntimeState is RuntimeState.Ready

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
    data class StartLinuxInstallation(val force: Boolean = false) : OnboardingIntent
    data object CancelLinuxInstallation : OnboardingIntent
    data object RequestStoragePermission : OnboardingIntent
    data object CheckStoragePermission : OnboardingIntent
    data object CheckNotificationPermission : OnboardingIntent
    data class NotificationPermissionChanged(val granted: Boolean) : OnboardingIntent
    data object CompleteOnboarding : OnboardingIntent
}

sealed interface OnboardingEffect {
    data object NavigateToMain : OnboardingEffect
    data class NavigateToPermissionSettings(val intent: Intent) : OnboardingEffect
    data class ShowToast(val message: String) : OnboardingEffect
}
