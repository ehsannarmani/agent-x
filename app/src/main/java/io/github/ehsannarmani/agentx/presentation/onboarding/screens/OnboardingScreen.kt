package io.github.ehsannarmani.agentx.presentation.onboarding.screens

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
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.OutlinedButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.PrimaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.SecondaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.InlineCode
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppToolbar
import io.github.ehsannarmani.agentx.core.designsystem.components.status.LoadingIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.status.ProgressIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppCard
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.SectionHeader
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.core.linux.manager.RuntimeState
import io.github.ehsannarmani.agentx.presentation.onboarding.model.OnboardingIntent
import io.github.ehsannarmani.agentx.presentation.terminal.components.BootstrapProgressContent
import io.github.ehsannarmani.agentx.presentation.onboarding.model.OnboardingStep
import io.github.ehsannarmani.agentx.presentation.onboarding.model.OnboardingUiState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon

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
                    isValidating = state.isValidatingOrDiscovering || state.isInstallingRuntime,
                    isLinuxReady = state.isLinuxReady,
                    canProceed = when (state.currentStep) {
                        OnboardingStep.WELCOME -> true
                        OnboardingStep.PROVIDER_CONFIG -> state.isConfigValid
                        OnboardingStep.MODEL_DISCOVERY -> state.selectedModelIds.isNotEmpty() && !state.isValidatingOrDiscovering
                        OnboardingStep.LINUX_SETUP -> !state.isInstallingRuntime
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
                            totalModelsCount = state.discoveredModels.size,
                            selectedModelIds = state.selectedModelIds,
                            searchQuery = state.modelSearchQuery,
                            onSearchQueryChange = { onIntent(OnboardingIntent.UpdateModelSearch(it)) },
                            onToggleModel = { onIntent(OnboardingIntent.ToggleModelSelection(it)) },
                            onSelectAll = { onIntent(OnboardingIntent.SelectAllModels) },
                            onDeselectAll = { onIntent(OnboardingIntent.DeselectAllModels) },
                            onRetry = { onIntent(OnboardingIntent.ValidateAndDiscoverModels) }
                        )
                    }

                    OnboardingStep.LINUX_SETUP -> {
                        LinuxSetupStep(
                            state = state,
                            onIntent = onIntent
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
private fun LinuxSetupStep(
    state: OnboardingUiState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(AppTheme.spacing.xl)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.lg)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)) {
            Text(
                text = "Linux Environment",
                style = AppTheme.typography.headlineMedium,
                color = AppTheme.colors.textPrimary
            )
            Text(
                text = "Configure the local Debian GNU/Linux userspace. The AI agent executes shell tools, compilers, and development scripts inside this environment.",
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colors.textSecondary
            )
        }

        // Storage Access Card (only shown when permission is required)
        if (!state.hasStoragePermission) {
            AppCard(
                borderColor = AppTheme.colors.warning,
                backgroundColor = AppTheme.colors.warning.copy(alpha = 0.05f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
                        ) {
                            Icon(
                                imageVector = AppIcons.Folder,
                                contentDescription = null,
                                tint = AppTheme.colors.warning
                            )
                            Text(
                                text = "Storage Access",
                                style = AppTheme.typography.titleMedium,
                                color = AppTheme.colors.textPrimary
                            )
                        }
                        StatusBadge(
                            text = "Action Required",
                            type = StatusType.Warning
                        )
                    }

                    Text(
                        text = "All Files Access is required to bind project directories into PRoot without copying files.",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary
                    )

                    PrimaryButton(
                        text = "Authorize Storage Access",
                        onClick = { onIntent(OnboardingIntent.RequestStoragePermission) },
                        leadingIcon = AppIcons.Check,
                        fullWidth = true
                    )
                }
            }
        }

        // Linux Userspace Installation Card
        AppCard(
            borderColor = when (state.linuxRuntimeState) {
                is RuntimeState.Ready -> AppTheme.colors.primary
                is RuntimeState.Bootstrapping -> AppTheme.colors.accentCyan
                else -> AppTheme.colors.borderSubtle
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
                    ) {
                        Icon(
                            imageVector = AppIcons.Terminal,
                            contentDescription = null,
                            tint = AppTheme.colors.primary
                        )
                        Text(
                            text = "Debian 12 Userspace",
                            style = AppTheme.typography.titleMedium,
                            color = AppTheme.colors.textPrimary
                        )
                    }

                    val (badgeText, badgeType) = when (val rState = state.linuxRuntimeState) {
                        is RuntimeState.Ready -> "Ready" to StatusType.Success
                        is RuntimeState.Bootstrapping -> "Installing" to StatusType.Accent
                        is RuntimeState.Error -> "Error" to StatusType.Error
                        else -> "Not Installed" to StatusType.Neutral
                    }
                    StatusBadge(text = badgeText, type = badgeType)
                }

                when (val rState = state.linuxRuntimeState) {
                    is RuntimeState.Ready -> {
                        Text(
                            text = "Debian Linux (Bookworm) userspace is installed and verified. PRoot binaries and standard utilities are operational.",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Distribution:", style = AppTheme.typography.caption, color = AppTheme.colors.textTertiary)
                            InlineCode(code = rState.profile.distribution.name)
                        }
                    }

                    is RuntimeState.Bootstrapping -> {
                        BootstrapProgressContent(
                            state = rState.state,
                            onCancel = { onIntent(OnboardingIntent.CancelLinuxInstallation) }
                        )
                    }

                    is RuntimeState.Error -> {
                        Text(
                            text = "Installation failed: ${rState.message}",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.error
                        )
                        PrimaryButton(
                            text = "Retry Installation",
                            onClick = { onIntent(OnboardingIntent.StartLinuxInstallation(force = true)) },
                            leadingIcon = AppIcons.Refresh,
                            fullWidth = true
                        )
                    }

                    else -> {
                        Text(
                            text = "Download the self-contained Debian GNU/Linux userspace (~80MB). Includes package manager (apt) and bash shell.",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )
                        PrimaryButton(
                            text = "Download & Setup Linux Userspace",
                            onClick = { onIntent(OnboardingIntent.StartLinuxInstallation(force = false)) },
                            leadingIcon = AppIcons.Terminal,
                            fullWidth = true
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
    modifier: Modifier = Modifier,
    isLinuxReady: Boolean = false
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
                OnboardingStep.LINUX_SETUP -> if (isLinuxReady) "Continue" else "Skip / Continue"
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
