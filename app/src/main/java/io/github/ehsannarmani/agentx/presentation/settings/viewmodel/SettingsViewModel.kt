package io.github.ehsannarmani.agentx.presentation.settings.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ehsannarmani.agentx.core.linux.manager.LinuxRuntimeManager
import io.github.ehsannarmani.agentx.core.linux.manager.RuntimeState
import io.github.ehsannarmani.agentx.core.workspace.StoragePermissionManager
import io.github.ehsannarmani.agentx.domain.provider.model.ModelInfo
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import io.github.ehsannarmani.agentx.domain.provider.repository.ModelRepository
import io.github.ehsannarmani.agentx.domain.provider.repository.OnboardingRepository
import io.github.ehsannarmani.agentx.domain.provider.repository.ProviderRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private val storagePermissionManager: StoragePermissionManager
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

    fun refreshPermission() {
        _hasStoragePermission.value = storagePermissionManager.hasAllFilesAccess()
    }

    fun getStoragePermissionIntent() = storagePermissionManager.createAllFilesAccessIntent()

    fun reinstallLinuxRuntime() {
        viewModelScope.launch {
            linuxRuntimeManager.startInstallation(forceReinstall = true)
        }
    }

    fun resetOnboarding(onComplete: () -> Unit) {
        viewModelScope.launch {
            onboardingRepository.setOnboardingCompleted(false)
            onComplete()
        }
    }
}
