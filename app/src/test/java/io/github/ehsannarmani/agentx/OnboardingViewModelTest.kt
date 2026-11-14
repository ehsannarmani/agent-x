package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.domain.provider.model.ConnectionValidationResult
import io.github.ehsannarmani.agentx.domain.provider.model.ModelInfo
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderCapabilities
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderType
import io.github.ehsannarmani.agentx.domain.provider.repository.AIProvider
import io.github.ehsannarmani.agentx.domain.provider.repository.ModelRepository
import io.github.ehsannarmani.agentx.domain.provider.repository.OnboardingRepository
import io.github.ehsannarmani.agentx.domain.provider.repository.ProviderRegistry
import io.github.ehsannarmani.agentx.domain.provider.repository.ProviderRepository
import io.github.ehsannarmani.agentx.domain.provider.usecase.DiscoverModelsUseCase
import io.github.ehsannarmani.agentx.domain.provider.usecase.SaveProviderSetupUseCase
import io.github.ehsannarmani.agentx.domain.provider.usecase.ValidateConnectionUseCase
import io.github.ehsannarmani.agentx.presentation.onboarding.model.OnboardingEffect
import io.github.ehsannarmani.agentx.presentation.onboarding.model.OnboardingIntent
import io.github.ehsannarmani.agentx.presentation.onboarding.model.OnboardingStep
import io.github.ehsannarmani.agentx.presentation.onboarding.viewmodel.OnboardingViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val provider = mockk<AIProvider>()
    private val providerRegistry = mockk<ProviderRegistry>()
    private val providerRepository = mockk<ProviderRepository>(relaxed = true)
    private val modelRepository = mockk<ModelRepository>(relaxed = true)
    private val onboardingRepository = mockk<OnboardingRepository>(relaxed = true)

    private lateinit var viewModel: OnboardingViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        coEvery { providerRegistry.getProvider(ProviderType.CUSTOM_OPENAI) } returns provider
        coEvery { provider.type } returns ProviderType.CUSTOM_OPENAI
        coEvery { provider.capabilities } returns ProviderCapabilities()

        viewModel = OnboardingViewModel(
            validateConnectionUseCase = ValidateConnectionUseCase(providerRegistry),
            discoverModelsUseCase = DiscoverModelsUseCase(providerRegistry),
            saveProviderSetupUseCase = SaveProviderSetupUseCase(
                providerRepository = providerRepository,
                modelRepository = modelRepository,
                onboardingRepository = onboardingRepository
            )
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun nextStep_transitionsFromWelcomeToProviderConfig() {
        assertEquals(OnboardingStep.WELCOME, viewModel.uiState.value.currentStep)

        viewModel.handleIntent(OnboardingIntent.NextStep)

        assertEquals(OnboardingStep.PROVIDER_CONFIG, viewModel.uiState.value.currentStep)
    }

    @Test
    fun nextStep_validatesInputsOnProviderConfig() = runTest {
        viewModel.handleIntent(OnboardingIntent.NextStep) // To PROVIDER_CONFIG

        // Clear provider name
        viewModel.handleIntent(OnboardingIntent.UpdateProviderName(""))
        viewModel.handleIntent(OnboardingIntent.NextStep)

        // Should stay on PROVIDER_CONFIG due to validation error
        assertEquals(OnboardingStep.PROVIDER_CONFIG, viewModel.uiState.value.currentStep)
        assertNotNull(viewModel.uiState.value.nameError)
    }

    @Test
    fun modelSelection_togglesAndSelectsCorrectly() = runTest {
        val testModels = listOf(
            ModelInfo(id = "model-1", providerId = "p1"),
            ModelInfo(id = "model-2", providerId = "p1")
        )

        coEvery { provider.validateConnection(any()) } returns ConnectionValidationResult.Success(2)
        coEvery { provider.discoverModels(any()) } returns testModels

        viewModel.handleIntent(OnboardingIntent.NextStep) // To PROVIDER_CONFIG
        viewModel.handleIntent(OnboardingIntent.UpdateApiKey("sk-test-valid"))
        viewModel.handleIntent(OnboardingIntent.NextStep) // Triggers validation & discovery to MODEL_DISCOVERY

        advanceUntilIdle()

        assertEquals(OnboardingStep.MODEL_DISCOVERY, viewModel.uiState.value.currentStep)
        assertEquals(2, viewModel.uiState.value.discoveredModels.size)
        assertTrue(viewModel.uiState.value.selectedModelIds.contains("model-1"))

        // Toggle model-1 off
        viewModel.handleIntent(OnboardingIntent.ToggleModelSelection("model-1"))
        assertFalse(viewModel.uiState.value.selectedModelIds.contains("model-1"))

        // Deselect all
        viewModel.handleIntent(OnboardingIntent.DeselectAllModels)
        assertTrue(viewModel.uiState.value.selectedModelIds.isEmpty())

        // Select all
        viewModel.handleIntent(OnboardingIntent.SelectAllModels)
        assertEquals(2, viewModel.uiState.value.selectedModelIds.size)
    }

    @Test
    fun completeOnboarding_persistsAndNavigates() = runTest {
        viewModel.handleIntent(OnboardingIntent.UpdateApiKey("sk-secret"))
        viewModel.handleIntent(OnboardingIntent.CompleteOnboarding)

        advanceUntilIdle()

        coVerify { providerRepository.saveProviderConfig(any()) }
        coVerify { providerRepository.saveApiKey(any(), "sk-secret") }
        coVerify { onboardingRepository.setOnboardingCompleted(true) }
    }
}
