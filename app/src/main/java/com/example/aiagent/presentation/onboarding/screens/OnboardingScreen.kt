package com.example.aiagent.presentation.onboarding.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.aiagent.core.designsystem.components.buttons.OutlinedButton
import com.example.aiagent.core.designsystem.components.buttons.PrimaryButton
import com.example.aiagent.core.designsystem.components.navigation.AppToolbar
import com.example.aiagent.core.designsystem.components.status.ProgressIndicator
import com.example.aiagent.core.designsystem.icons.AppIcons
import com.example.aiagent.core.designsystem.preview.ThemePreviews
import com.example.aiagent.core.designsystem.theme.AppTheme
import com.example.aiagent.presentation.onboarding.model.OnboardingIntent
import com.example.aiagent.presentation.onboarding.model.OnboardingStep
import com.example.aiagent.presentation.onboarding.model.OnboardingUiState

@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = AppTheme.colors.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppTheme.colors.background)
                    .statusBarsPadding()
            ) {
                AppToolbar(
                    title = "Setup Wizard",
                    navigationIcon = if (state.currentStep != OnboardingStep.WELCOME) AppIcons.ArrowLeft else null,
                    navigationIconContentDescription = "Back",
                    onNavigationClick = { onIntent(OnboardingIntent.PreviousStep) },
                    actions = {
                        Text(
                            text = "Step ${state.currentStep.stepIndex} of ${state.currentStep.totalSteps}",
                            style = AppTheme.typography.labelMedium,
                            color = AppTheme.colors.textSecondary,
                            modifier = Modifier.padding(end = AppTheme.spacing.md)
                        )
                    },
                    showBottomDivider = false,
                    windowInsets = WindowInsets(0.dp)
                )

                ProgressIndicator(
                    progress = state.currentStep.stepIndex.toFloat() / state.currentStep.totalSteps.toFloat(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        bottomBar = {
            if (state.currentStep != OnboardingStep.WELCOME && state.currentStep != OnboardingStep.COMPLETION) {
                OnboardingBottomNav(
                    step = state.currentStep,
                    isValidating = state.isValidatingOrDiscovering,
                    canProceed = when (state.currentStep) {
                        OnboardingStep.WELCOME -> true
                        OnboardingStep.PROVIDER_CONFIG -> state.isConfigValid
                        OnboardingStep.MODEL_DISCOVERY -> state.selectedModelIds.isNotEmpty() && !state.isValidatingOrDiscovering
                        OnboardingStep.COMPLETION -> true
                    },
                    onBack = { onIntent(OnboardingIntent.PreviousStep) },
                    onContinue = { onIntent(OnboardingIntent.NextStep) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = state.currentStep,
                transitionSpec = {
                    if (targetState.stepIndex > initialState.stepIndex) {
                        (slideInHorizontally(animationSpec = tween(280)) { width -> width } + fadeIn(animationSpec = tween(280)))
                            .togetherWith(slideOutHorizontally(animationSpec = tween(280)) { width -> -width } + fadeOut(animationSpec = tween(280)))
                    } else {
                        (slideInHorizontally(animationSpec = tween(280)) { width -> -width } + fadeIn(animationSpec = tween(280)))
                            .togetherWith(slideOutHorizontally(animationSpec = tween(280)) { width -> width } + fadeOut(animationSpec = tween(280)))
                    }
                },
                label = "onboarding_step_transition"
            ) { step ->
                when (step) {
                    OnboardingStep.WELCOME -> {
                        WelcomeStep(
                            onContinue = { onIntent(OnboardingIntent.NextStep) }
                        )
                    }

                    OnboardingStep.PROVIDER_CONFIG -> {
                        ProviderConfigStep(
                            providerName = state.providerName,
                            onProviderNameChange = { onIntent(OnboardingIntent.UpdateProviderName(it)) },
                            nameError = state.nameError,
                            baseUrl = state.baseUrl,
                            onBaseUrlChange = { onIntent(OnboardingIntent.UpdateBaseUrl(it)) },
                            baseUrlError = state.baseUrlError,
                            apiKey = state.apiKey,
                            onApiKeyChange = { onIntent(OnboardingIntent.UpdateApiKey(it)) },
                            apiKeyError = state.apiKeyError,
                            isApiKeyVisible = state.isApiKeyVisible,
                            onToggleApiKeyVisibility = { onIntent(OnboardingIntent.ToggleApiKeyVisibility) }
                        )
                    }

                    OnboardingStep.MODEL_DISCOVERY -> {
                        ModelDiscoveryStep(
                            isLoading = state.isValidatingOrDiscovering,
                            validationError = state.validationError,
                            validationResult = state.validationResult,
                            models = state.filteredModels,
                            selectedModelIds = state.selectedModelIds,
                            searchQuery = state.modelSearchQuery,
                            onSearchQueryChange = { onIntent(OnboardingIntent.UpdateModelSearch(it)) },
                            onToggleModel = { onIntent(OnboardingIntent.ToggleModelSelection(it)) },
                            onSelectAll = { onIntent(OnboardingIntent.SelectAllModels) },
                            onDeselectAll = { onIntent(OnboardingIntent.DeselectAllModels) },
                            onRetry = { onIntent(OnboardingIntent.ValidateAndDiscoverModels) }
                        )
                    }

                    OnboardingStep.COMPLETION -> {
                        CompletionStep(
                            providerName = state.providerName,
                            baseUrl = state.baseUrl,
                            selectedModelIds = state.selectedModelIds,
                            isSaving = state.isSaving,
                            onComplete = { onIntent(OnboardingIntent.CompleteOnboarding) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingBottomNav(
    step: OnboardingStep,
    isValidating: Boolean,
    canProceed: Boolean,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = AppTheme.colors.background,
        border = BorderStroke(
            AppTheme.dimensions.borderThin,
            AppTheme.colors.borderSubtle
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = AppTheme.spacing.lg, vertical = AppTheme.spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                text = "Back",
                onClick = onBack,
                leadingIcon = AppIcons.ArrowLeft
            )

            Spacer(modifier = Modifier.width(AppTheme.spacing.md))

            val continueText = when (step) {
                OnboardingStep.PROVIDER_CONFIG -> "Connect & Discover"
                OnboardingStep.MODEL_DISCOVERY -> "Continue"
                else -> "Continue"
            }

            PrimaryButton(
                text = continueText,
                onClick = onContinue,
                enabled = canProceed,
                isLoading = isValidating,
                trailingIcon = AppIcons.ArrowRight
            )
        }
    }
}

@ThemePreviews
@Composable
fun OnboardingScreenPreview() {
    AppTheme {
        OnboardingScreen(
            state = OnboardingUiState(
                currentStep = OnboardingStep.PROVIDER_CONFIG,
                providerName = "OpenRouter",
                baseUrl = "https://openrouter.ai/api/v1",
                apiKey = "sk-..."
            ),
            onIntent = {}
        )
    }
}
