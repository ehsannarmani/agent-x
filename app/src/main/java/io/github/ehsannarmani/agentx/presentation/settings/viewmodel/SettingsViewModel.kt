package io.github.ehsannarmani.agentx.presentation.settings.viewmodel

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ehsannarmani.agentx.core.agent.context.DefaultModelCapabilityRegistry
import io.github.ehsannarmani.agentx.core.agent.context.ModelCapabilityRegistry
import io.github.ehsannarmani.agentx.core.linux.manager.LinuxRuntimeManager
import io.github.ehsannarmani.agentx.core.linux.manager.RuntimeState
import io.github.ehsannarmani.agentx.core.notification.AgentNotificationManager
import io.github.ehsannarmani.agentx.core.utils.UrlUtils
import io.github.ehsannarmani.agentx.core.workspace.StoragePermissionManager
import io.github.ehsannarmani.agentx.domain.provider.model.ConnectionValidationResult
import io.github.ehsannarmani.agentx.domain.provider.model.ModelInfo
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderType
import io.github.ehsannarmani.agentx.domain.provider.repository.ModelRepository
import io.github.ehsannarmani.agentx.domain.provider.repository.OnboardingRepository
import io.github.ehsannarmani.agentx.domain.provider.repository.ProviderRepository
import io.github.ehsannarmani.agentx.domain.provider.usecase.DiscoverModelsUseCase
import io.github.ehsannarmani.agentx.domain.provider.usecase.ValidateConnectionUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModel(
    private val providerRepository: ProviderRepository,
    private val modelRepository: ModelRepository,
    private val onboardingRepository: OnboardingRepository,
    private val linuxRuntimeManager: LinuxRuntimeManager,
    private val storagePermissionManager: StoragePermissionManager,
    private val validateConnectionUseCase: ValidateConnectionUseCase,
    private val discoverModelsUseCase: DiscoverModelsUseCase,
    private val notificationManager: AgentNotificationManager? = null,
    private val modelCapabilityRegistry: ModelCapabilityRegistry = DefaultModelCapabilityRegistry()
) : ViewModel() {

    val activeProviderConfig: StateFlow<ProviderConfig?> = providerRepository.getActiveProviderConfig()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val configuredModels: StateFlow<List<ModelInfo>> = providerRepository.getActiveProviderConfig()
        .flatMapLatest { config ->
            if (config != null) {
                modelRepository.getConfiguredModels(config.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val linuxRuntimeState: StateFlow<RuntimeState> = linuxRuntimeManager.runtimeState

    private val _hasStoragePermission = MutableStateFlow(storagePermissionManager.hasAllFilesAccess())
    val hasStoragePermission: StateFlow<Boolean> = _hasStoragePermission.asStateFlow()

    private val _hasNotificationPermission = MutableStateFlow(notificationManager?.hasNotificationPermission() ?: false)
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

    private val _activeApiKey = MutableStateFlow("")
    val activeApiKey: StateFlow<String> = _activeApiKey.asStateFlow()

    init {
        viewModelScope.launch {
            activeProviderConfig.collectLatest { config ->
                if (config != null) {
                    val key = providerRepository.getApiKey(config.id) ?: ""
                    _activeApiKey.value = key
                }
            }
        }
    }

    fun refreshPermission() {
        _hasStoragePermission.value = storagePermissionManager.hasAllFilesAccess()
        _hasNotificationPermission.value = notificationManager?.hasNotificationPermission() ?: false
    }

    fun updateNotificationPermission(isGranted: Boolean) {
        _hasNotificationPermission.value = isGranted
    }

    fun getStoragePermissionIntent() = storagePermissionManager.createAllFilesAccessIntent()

    fun getNotificationSettingsIntent(): Intent? = notificationManager?.createNotificationSettingsIntent()

    fun reinstallLinuxRuntime() {
        viewModelScope.launch {
            linuxRuntimeManager.startInstallation(forceReinstall = true)
        }
    }

    fun updateProviderConnection(
        baseUrl: String,
        apiKey: String,
        onResult: (success: Boolean, errorMessage: String?) -> Unit
    ) {
        val trimmedUrl = baseUrl.trim()
        val trimmedKey = apiKey.trim()

        if (!UrlUtils.isValidHttpUrl(trimmedUrl)) {
            onResult(false, "Invalid URL format. Must start with http:// or https://")
            return
        }

        viewModelScope.launch {
            try {
                val current = activeProviderConfig.value
                val providerId = current?.id ?: "custom_openai_default"
                val updatedConfig = (current ?: ProviderConfig(
                    id = providerId,
                    name = "Custom OpenAI-Compatible",
                    type = ProviderType.CUSTOM_OPENAI,
                    baseUrl = trimmedUrl
                )).copy(baseUrl = trimmedUrl, apiKey = trimmedKey)

                providerRepository.saveProviderConfig(updatedConfig)
                providerRepository.saveApiKey(providerId, trimmedKey)
                _activeApiKey.value = trimmedKey
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, e.message ?: "Failed to save configuration")
            }
        }
    }

    suspend fun testConnection(baseUrl: String, apiKey: String): ConnectionValidationResult {
        val current = activeProviderConfig.value
        val config = (current ?: ProviderConfig(
            id = "test_connection",
            name = "Test",
            type = ProviderType.CUSTOM_OPENAI,
            baseUrl = baseUrl.trim()
        )).copy(baseUrl = baseUrl.trim(), apiKey = apiKey.trim())
        return validateConnectionUseCase(config)
    }

    suspend fun discoverModels(baseUrl: String, apiKey: String): List<ModelInfo> {
        val current = activeProviderConfig.value
        val config = (current ?: ProviderConfig(
            id = "discover_models",
            name = "Discover",
            type = ProviderType.CUSTOM_OPENAI,
            baseUrl = baseUrl.trim()
        )).copy(baseUrl = baseUrl.trim(), apiKey = apiKey.trim())
        return runCatching { discoverModelsUseCase(config) }.getOrDefault(emptyList())
    }

    fun detectDefaultContextWindow(modelId: String): Int {
        return modelCapabilityRegistry.detectDefaultContextWindow(modelId)
    }

    fun getModelContextWindow(model: ModelInfo): Int {
        return model.contextWindow ?: modelCapabilityRegistry.resolveCapabilities(model.id).contextWindow
    }

    fun addCustomModel(
        modelId: String,
        customContextWindow: Int? = null,
        onComplete: (Boolean) -> Unit
    ) {
        val trimmed = modelId.trim()
        if (trimmed.isBlank()) {
            onComplete(false)
            return
        }
        val providerId = activeProviderConfig.value?.id ?: return
        val currentList = configuredModels.value

        val effectiveContextWindow = customContextWindow
            ?: modelCapabilityRegistry.detectDefaultContextWindow(trimmed)

        val newModel = ModelInfo(
            id = trimmed,
            displayName = trimmed,
            providerId = providerId,
            contextWindow = effectiveContextWindow
        )
        val updated = currentList.filterNot { it.id.equals(trimmed, ignoreCase = true) } + newModel
        viewModelScope.launch {
            modelRepository.saveConfiguredModels(providerId, updated)
            modelCapabilityRegistry.setCustomContextWindow(trimmed, effectiveContextWindow)
            onComplete(true)
        }
    }

    fun updateModelContextWindow(modelId: String, contextWindow: Int) {
        val providerId = activeProviderConfig.value?.id ?: return
        val currentList = configuredModels.value
        val updated = currentList.map { model ->
            if (model.id.equals(modelId, ignoreCase = true)) {
                model.copy(contextWindow = contextWindow)
            } else {
                model
            }
        }
        viewModelScope.launch {
            modelRepository.saveConfiguredModels(providerId, updated)
            modelCapabilityRegistry.setCustomContextWindow(modelId, contextWindow)
        }
    }

    fun removeModel(modelId: String) {
        val providerId = activeProviderConfig.value?.id ?: return
        val updated = configuredModels.value.filter { it.id != modelId }
        viewModelScope.launch {
            modelRepository.saveConfiguredModels(providerId, updated)
        }
    }

    fun saveConfiguredModels(models: List<ModelInfo>, onComplete: () -> Unit) {
        val providerId = activeProviderConfig.value?.id ?: return
        viewModelScope.launch {
            modelRepository.saveConfiguredModels(providerId, models)
            onComplete()
        }
    }

    fun resetOnboarding(onComplete: () -> Unit) {
        viewModelScope.launch {
            onboardingRepository.setOnboardingCompleted(false)
            onComplete()
        }
    }
}
