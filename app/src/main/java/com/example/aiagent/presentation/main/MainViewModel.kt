package com.example.aiagent.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aiagent.domain.provider.model.ModelInfo
import com.example.aiagent.domain.provider.model.ProviderConfig
import com.example.aiagent.domain.provider.repository.ModelRepository
import com.example.aiagent.domain.provider.repository.OnboardingRepository
import com.example.aiagent.domain.provider.repository.ProviderRepository
import com.example.aiagent.domain.provider.usecase.GetOnboardingStatusUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    getOnboardingStatusUseCase: GetOnboardingStatusUseCase,
    private val providerRepository: ProviderRepository,
    private val modelRepository: ModelRepository,
    private val onboardingRepository: OnboardingRepository
) : ViewModel() {

    val isOnboardingCompleted: StateFlow<Boolean?> = getOnboardingStatusUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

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

    fun resetOnboarding() {
        viewModelScope.launch {
            onboardingRepository.setOnboardingCompleted(false)
        }
    }
}
