package io.github.ehsannarmani.agentx.presentation.onboarding.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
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
import io.github.ehsannarmani.agentx.domain.provider.model.ModelInfo
import io.github.ehsannarmani.agentx.presentation.onboarding.components.OnboardingBackgroundPattern
import io.github.ehsannarmani.agentx.presentation.onboarding.components.OnboardingPatternStyle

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
                    title = stringResource(R.string.onboarding_setup_wizard),
                    navigationIcon = if (state.currentStep != OnboardingStep.WELCOME) AppIcons.ArrowLeft else null,
                    navigationIconContentDescription = stringResource(R.string.back),
                    onNavigationClick = { onIntent(OnboardingIntent.PreviousStep) },
                    actions = {
                        Text(
                            text = stringResource(R.string.onboarding_step_progress, state.currentStep.stepIndex, state.currentStep.totalSteps),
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
                Box(Modifier.fillMaxSize()){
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
}

@Composable
private fun LinuxSetupStep(
    state: OnboardingUiState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        onIntent(OnboardingIntent.NotificationPermissionChanged(isGranted))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.colors.background)
    ) {
        OnboardingBackgroundPattern(
            style = OnboardingPatternStyle.SUBTLE_CORNER,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = AppTheme.spacing.screenHorizontal, vertical = AppTheme.spacing.xl)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.lg)
        ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)) {
            Text(
                text = stringResource(R.string.onboarding_linux_setup_title),
                style = AppTheme.typography.headlineMedium,
                color = AppTheme.colors.textPrimary
            )
            Text(
                text = stringResource(R.string.onboarding_linux_setup_desc),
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
                                text = stringResource(R.string.onboarding_storage_access_title),
                                style = AppTheme.typography.titleMedium,
                                color = AppTheme.colors.textPrimary
                            )
                        }
                        StatusBadge(
                            text = stringResource(R.string.onboarding_action_required),
                            type = StatusType.Warning
                        )
                    }

                    Text(
                        text = stringResource(R.string.onboarding_storage_access_needed),
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary
                    )

                    PrimaryButton(
                        text = stringResource(R.string.settings_authorize_storage_button),
                        onClick = { onIntent(OnboardingIntent.RequestStoragePermission) },
                        leadingIcon = AppIcons.Check,
                        fullWidth = true
                    )
                }
            }
        }

        // Background & Notification Permission Card
        if (!state.hasNotificationPermission) {
            AppCard(
                borderColor = AppTheme.colors.primaryLight.copy(alpha = 0.5f),
                backgroundColor = AppTheme.colors.primary.copy(alpha = 0.05f)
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
                                imageVector = AppIcons.Info,
                                contentDescription = null,
                                tint = AppTheme.colors.primaryLight
                            )
                            Text(
                                text = stringResource(R.string.onboarding_notification_access_title),
                                style = AppTheme.typography.titleMedium,
                                color = AppTheme.colors.textPrimary
                            )
                        }
                        StatusBadge(
                            text = stringResource(R.string.onboarding_action_required),
                            type = StatusType.Info
                        )
                    }

                    Text(
                        text = stringResource(R.string.onboarding_notification_access_needed),
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary
                    )

                    PrimaryButton(
                        text = stringResource(R.string.onboarding_authorize_notifications_button),
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                context.startActivity(intent)
                            }
                        },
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
                is RuntimeState.Bootstrapping -> AppTheme.colors.primaryLight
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
                            text = stringResource(R.string.onboarding_debian_userspace),
                            style = AppTheme.typography.titleMedium,
                            color = AppTheme.colors.textPrimary
                        )
                    }

                    val (badgeText, badgeType) = when (val rState = state.linuxRuntimeState) {
                        is RuntimeState.Ready -> stringResource(R.string.ready) to StatusType.Success
                        is RuntimeState.Bootstrapping -> stringResource(R.string.settings_status_installing) to StatusType.Info
                        is RuntimeState.Error -> stringResource(R.string.error) to StatusType.Error
                        else -> stringResource(R.string.settings_status_not_installed) to StatusType.Neutral
                    }
                    StatusBadge(text = badgeText, type = badgeType)
                }

                when (val rState = state.linuxRuntimeState) {
                    is RuntimeState.Ready -> {
                        Text(
                            text = stringResource(R.string.onboarding_debian_ready_desc),
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = stringResource(R.string.onboarding_distribution_label), style = AppTheme.typography.caption, color = AppTheme.colors.textTertiary)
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
                            text = stringResource(R.string.bootstrap_failed, rState.message),
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.error
                        )
                        PrimaryButton(
                            text = stringResource(R.string.retry),
                            onClick = { onIntent(OnboardingIntent.StartLinuxInstallation(force = true)) },
                            leadingIcon = AppIcons.Refresh,
                            fullWidth = true
                        )
                    }

                    else -> {
                        Text(
                            text = stringResource(R.string.onboarding_download_linux_desc),
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )
                        PrimaryButton(
                            text = stringResource(R.string.onboarding_download_linux_btn),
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
                text = stringResource(R.string.back),
                onClick = onBack,
                leadingIcon = AppIcons.ArrowLeft
            )

            Spacer(modifier = Modifier.width(AppTheme.spacing.md))

            val continueText = when (step) {
                OnboardingStep.PROVIDER_CONFIG -> stringResource(R.string.onboarding_connect_and_discover)
                OnboardingStep.MODEL_DISCOVERY -> stringResource(R.string.continue_button)
                OnboardingStep.LINUX_SETUP -> if (isLinuxReady) stringResource(R.string.continue_button) else stringResource(R.string.onboarding_skip_continue)
                else -> stringResource(R.string.continue_button)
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
fun OnboardingScreenWelcomePreview() {
    AppTheme {
        OnboardingScreen(
            state = OnboardingUiState(
                currentStep = OnboardingStep.WELCOME,
            ),
            onIntent = {}
        )
    }
}
@ThemePreviews
@Composable
fun OnboardingScreenProviderConfigPreview() {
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
@ThemePreviews
@Composable
fun OnboardingScreenModelDiscoveryPreview() {
    AppTheme {
        OnboardingScreen(
            state = OnboardingUiState(
                currentStep = OnboardingStep.MODEL_DISCOVERY,
                providerName = "OpenRouter",
                baseUrl = "https://openrouter.ai/api/v1",
                apiKey = "sk-...",
                discoveredModels = listOf(
                    ModelInfo(
                        id = "gemini-3.8-flash",
                        displayName = "Gemini 3.8 Flash",
                        description = "gemini",
                        providerId = "google",
                        owner = "google"
                    )
                )
            ),
            onIntent = {}
        )
    }
}
@ThemePreviews
@Composable
fun OnboardingLinuxSetupPreview() {
    AppTheme {
        OnboardingScreen(
            state = OnboardingUiState(
                currentStep = OnboardingStep.LINUX_SETUP,
                providerName = "OpenRouter",
                baseUrl = "https://openrouter.ai/api/v1",
                apiKey = "sk-...",
            ),
            onIntent = {}
        )
    }
}
@ThemePreviews
@Composable
fun OnboardingScreenComplitionPreview() {
    AppTheme {
        OnboardingScreen(
            state = OnboardingUiState(
                currentStep = OnboardingStep.COMPLETION,
                providerName = "OpenRouter",
                baseUrl = "https://openrouter.ai/api/v1",
                apiKey = "sk-...",
            ),
            onIntent = {}
        )
    }
}
