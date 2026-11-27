package io.github.ehsannarmani.agentx.presentation.onboarding.viewmodel

import androidx.lifecycle.viewModelScope
import io.github.ehsannarmani.agentx.core.linux.manager.LinuxRuntimeManager
import io.github.ehsannarmani.agentx.core.linux.manager.RuntimeState
import io.github.ehsannarmani.agentx.core.notification.AgentNotificationManager
import io.github.ehsannarmani.agentx.core.utils.UrlUtils
import io.github.ehsannarmani.agentx.core.workspace.StoragePermissionManager
import io.github.ehsannarmani.agentx.domain.provider.model.ConnectionValidationResult
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderType
import io.github.ehsannarmani.agentx.domain.provider.usecase.DiscoverModelsUseCase
import io.github.ehsannarmani.agentx.domain.provider.usecase.SaveProviderSetupUseCase
import io.github.ehsannarmani.agentx.domain.provider.usecase.ValidateConnectionUseCase
import io.github.ehsannarmani.agentx.presentation.common.BaseViewModel
import io.github.ehsannarmani.agentx.presentation.onboarding.model.OnboardingEffect
import io.github.ehsannarmani.agentx.presentation.onboarding.model.OnboardingIntent
import io.github.ehsannarmani.agentx.presentation.onboarding.model.OnboardingStep
import io.github.ehsannarmani.agentx.presentation.onboarding.model.OnboardingUiState
import kotlinx.coroutines.launch
import java.util.UUID

class OnboardingViewModel(
    private val validateConnectionUseCase: ValidateConnectionUseCase,
    private val discoverModelsUseCase: DiscoverModelsUseCase,
    private val saveProviderSetupUseCase: SaveProviderSetupUseCase,
    private val linuxRuntimeManager: LinuxRuntimeManager? = null,
    private val storagePermissionManager: StoragePermissionManager? = null,
    private val notificationManager: AgentNotificationManager? = null
) : BaseViewModel<OnboardingUiState, OnboardingIntent, OnboardingEffect>(OnboardingUiState()) {

    init {
        observeLinuxState()
        refreshStoragePermission()
        refreshNotificationPermission()
    }

    private fun observeLinuxState() {
        val rm = linuxRuntimeManager ?: return
        viewModelScope.launch {
            rm.runtimeState.collect { rState ->
                updateState {
                    copy(
                        linuxRuntimeState = rState,
                        isInstallingRuntime = rState is RuntimeState.Bootstrapping
                    )
                }
            }
        }
    }

    fun refreshStoragePermission() {
        val sp = storagePermissionManager ?: return
        updateState {
            copy(hasStoragePermission = sp.hasAllFilesAccess())
        }
    }

    fun refreshNotificationPermission() {
        val nm = notificationManager ?: return
        updateState {
            copy(hasNotificationPermission = nm.hasNotificationPermission())
        }
    }

    override fun handleIntent(intent: OnboardingIntent) {
        when (intent) {
            is OnboardingIntent.NextStep -> handleNextStep()
            is OnboardingIntent.PreviousStep -> handlePreviousStep()
            is OnboardingIntent.UpdateProviderName -> handleUpdateProviderName(intent.name)
            is OnboardingIntent.UpdateBaseUrl -> handleUpdateBaseUrl(intent.url)
            is OnboardingIntent.UpdateApiKey -> handleUpdateApiKey(intent.key)
            is OnboardingIntent.ToggleApiKeyVisibility -> updateState { copy(isApiKeyVisible = !isApiKeyVisible) }
            is OnboardingIntent.ValidateAndDiscoverModels -> executeValidationAndDiscovery()
            is OnboardingIntent.ToggleModelSelection -> handleToggleModelSelection(intent.modelId)
            is OnboardingIntent.SelectAllModels -> handleSelectAllModels()
            is OnboardingIntent.DeselectAllModels -> updateState { copy(selectedModelIds = emptySet()) }
            is OnboardingIntent.UpdateModelSearch -> updateState { copy(modelSearchQuery = intent.query) }
            is OnboardingIntent.StartLinuxInstallation -> {
                viewModelScope.launch {
                    linuxRuntimeManager?.startInstallation(intent.force)
                }
            }
            is OnboardingIntent.CancelLinuxInstallation -> {
                linuxRuntimeManager?.cancelInstallation()
            }
            is OnboardingIntent.RequestStoragePermission -> {
                val intentSettings = storagePermissionManager?.createAllFilesAccessIntent()
                if (intentSettings != null) {
                    sendEffect(OnboardingEffect.NavigateToPermissionSettings(intentSettings))
                }
            }
            is OnboardingIntent.CheckStoragePermission -> refreshStoragePermission()
            is OnboardingIntent.CheckNotificationPermission -> refreshNotificationPermission()
            is OnboardingIntent.NotificationPermissionChanged -> {
                updateState { copy(hasNotificationPermission = intent.granted) }
            }
            is OnboardingIntent.CompleteOnboarding -> handleCompleteOnboarding()
        }
    }

    private fun handleNextStep() {
        when (currentState.currentStep) {
            OnboardingStep.WELCOME -> {
                updateState { copy(currentStep = OnboardingStep.PROVIDER_CONFIG) }
            }

            OnboardingStep.PROVIDER_CONFIG -> {
                if (validateConfigInputs()) {
                    val normalizedUrl = UrlUtils.normalizeBaseUrl(currentState.baseUrl)
                    updateState {
                        copy(
                            baseUrl = normalizedUrl,
                            currentStep = OnboardingStep.MODEL_DISCOVERY
                        )
                    }
                    executeValidationAndDiscovery()
                }
            }

            OnboardingStep.MODEL_DISCOVERY -> {
                if (currentState.selectedModelIds.isNotEmpty()) {
                    refreshStoragePermission()
                    refreshNotificationPermission()
                    linuxRuntimeManager?.refreshState()
                    updateState { copy(currentStep = OnboardingStep.LINUX_SETUP) }
                }
            }

            OnboardingStep.LINUX_SETUP -> {
                updateState { copy(currentStep = OnboardingStep.COMPLETION) }
            }

            OnboardingStep.COMPLETION -> {
                handleCompleteOnboarding()
            }
        }
    }

    private fun handlePreviousStep() {
        val previous = when (currentState.currentStep) {
            OnboardingStep.WELCOME -> return
            OnboardingStep.PROVIDER_CONFIG -> OnboardingStep.WELCOME
            OnboardingStep.MODEL_DISCOVERY -> OnboardingStep.PROVIDER_CONFIG
            OnboardingStep.LINUX_SETUP -> OnboardingStep.MODEL_DISCOVERY
            OnboardingStep.COMPLETION -> OnboardingStep.LINUX_SETUP
        }
        updateState { copy(currentStep = previous) }
    }

    private fun handleUpdateProviderName(name: String) {
        val error = if (name.isBlank()) "Provider name is required" else null
        updateState { copy(providerName = name, nameError = error) }
    }

    private fun handleUpdateBaseUrl(url: String) {
        val error = if (url.isNotBlank() && !UrlUtils.isValidHttpUrl(url)) {
            "URL must start with http:// or https:// and include a valid host"
        } else {
            null
        }
        updateState { copy(baseUrl = url, baseUrlError = error) }
    }

    private fun handleUpdateApiKey(key: String) {
        val error = if (key.isBlank()) "API key is required" else null
        updateState { copy(apiKey = key, apiKeyError = error) }
    }

    private fun validateConfigInputs(): Boolean {
        var hasError = false
        val state = currentState

        val nameErr = if (state.providerName.isBlank()) {
            hasError = true
            "Provider name is required"
        } else null

        val urlErr = if (state.baseUrl.isBlank()) {
            hasError = true
            "Base URL is required"
        } else if (!UrlUtils.isValidHttpUrl(state.baseUrl)) {
            hasError = true
            "URL must start with http:// or https:// and include a valid host"
        } else null

        val keyErr = null

        updateState {
            copy(
                nameError = nameErr,
                baseUrlError = urlErr,
                apiKeyError = keyErr
            )
        }

        return !hasError
    }

    private fun executeValidationAndDiscovery() {
        val config = ProviderConfig(
            id = "custom_openai_${UUID.randomUUID()}",
            name = currentState.providerName.trim(),
            type = ProviderType.CUSTOM_OPENAI,
            baseUrl = UrlUtils.normalizeBaseUrl(currentState.baseUrl),
            apiKey = currentState.apiKey.trim()
        )

        updateState {
            copy(
                isValidatingOrDiscovering = true,
                validationError = null,
                validationResult = null
            )
        }

        viewModelScope.launch {
            when (val validation = validateConnectionUseCase(config)) {
                is ConnectionValidationResult.Success -> {
                    val models = runCatching {
                        discoverModelsUseCase(config)
                    }.getOrDefault(emptyList())

                    val defaultSelection = models.map { it.id }.toSet()

                    updateState {
                        copy(
                            isValidatingOrDiscovering = false,
                            validationResult = validation,
                            discoveredModels = models,
                            selectedModelIds = defaultSelection
                        )
                    }
                }

                is ConnectionValidationResult.Failure -> {
                    updateState {
                        copy(
                            isValidatingOrDiscovering = false,
                            validationError = validation.errorMessage,
                            validationResult = validation
                        )
                    }
                }
            }
        }
    }

    private fun handleToggleModelSelection(modelId: String) {
        val currentSelected = currentState.selectedModelIds.toMutableSet()
        if (currentSelected.contains(modelId)) {
            currentSelected.remove(modelId)
        } else {
            currentSelected.add(modelId)
        }
        updateState { copy(selectedModelIds = currentSelected) }
    }

    private fun handleSelectAllModels() {
        val allIds = currentState.discoveredModels.map { it.id }.toSet()
        updateState { copy(selectedModelIds = allIds) }
    }

    private fun handleCompleteOnboarding() {
        if (currentState.isSaving) return

        updateState { copy(isSaving = true) }

        viewModelScope.launch {
            val providerId = "custom_openai"
            val config = ProviderConfig(
                id = providerId,
                name = currentState.providerName.trim(),
                type = ProviderType.CUSTOM_OPENAI,
                baseUrl = UrlUtils.normalizeBaseUrl(currentState.baseUrl),
                apiKey = currentState.apiKey.trim()
            )

            val selectedModels = currentState.discoveredModels
                .filter { currentState.selectedModelIds.contains(it.id) }
                .map { it.copy(providerId = providerId) }

            saveProviderSetupUseCase(config, selectedModels)
            sendEffect(OnboardingEffect.NavigateToMain)
        }
    }
}
