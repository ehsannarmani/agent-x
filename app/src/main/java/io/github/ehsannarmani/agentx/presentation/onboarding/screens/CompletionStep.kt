package io.github.ehsannarmani.agentx.presentation.onboarding.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.PrimaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.InlineCode
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppCard
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppDivider
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.SectionHeader
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.presentation.onboarding.components.OnboardingBackgroundPattern
import io.github.ehsannarmani.agentx.presentation.onboarding.components.OnboardingPatternStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompletionStep(
    providerName: String,
    baseUrl: String,
    selectedModelIds: Set<String>,
    isSaving: Boolean,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var containerPositionInRoot by remember { mutableStateOf(Offset.Zero) }
    var badgeCenter by remember { mutableStateOf<Offset?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.colors.background)
            .onGloballyPositioned { coords ->
                containerPositionInRoot = coords.positionInRoot()
            }
    ) {
        OnboardingBackgroundPattern(
            style = OnboardingPatternStyle.COMPLETION,
            focalCenter = badgeCenter,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = AppTheme.spacing.screenHorizontal, vertical = AppTheme.spacing.md)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.lg)
            ) {
                // Header Success Badge
                Row(
                    modifier = Modifier.padding(top = AppTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .onGloballyPositioned { coords ->
                                val topLeft = coords.positionInRoot() - containerPositionInRoot
                                badgeCenter = Offset(
                                    x = topLeft.x + coords.size.width * 0.5f,
                                    y = topLeft.y + coords.size.height * 0.5f
                                )
                            },
                        shape = CircleShape,
                        color = AppTheme.colors.success.copy(alpha = 0.16f),
                        border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.success.copy(alpha = 0.4f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = AppTheme.colors.success
                            )
                        }
                    }

                    Column {
                        Text(
                            text = stringResource(R.string.onboarding_setup_complete_title),
                            style = AppTheme.typography.titleLarge,
                            color = AppTheme.colors.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.onboarding_setup_complete_desc),
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )
                    }
                }

                // Summary Card
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                        SectionHeader(
                            title = stringResource(R.string.onboarding_config_summary),
                            subtitle = stringResource(R.string.onboarding_hardware_encrypted)
                        )

                        AppDivider()

                        // Provider Name Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_provider_label),
                                style = AppTheme.typography.bodyMedium,
                                color = AppTheme.colors.textSecondary
                            )
                            StatusBadge(text = providerName, type = StatusType.Accent)
                        }

                        // Base URL Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_base_endpoint_label),
                                style = AppTheme.typography.bodyMedium,
                                color = AppTheme.colors.textSecondary
                            )
                            Text(
                                text = baseUrl,
                                style = AppTheme.typography.filePath,
                                color = AppTheme.colors.textPrimary
                            )
                        }

                        // Configured Models Count Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.settings_manage_models),
                                style = AppTheme.typography.bodyMedium,
                                color = AppTheme.colors.textSecondary
                            )
                            StatusBadge(
                                text = stringResource(R.string.onboarding_models_active, selectedModelIds.size),
                                type = StatusType.Success
                            )
                        }

                        AppDivider()

                        // Models list
                        Text(
                            text = stringResource(R.string.onboarding_selected_inference_models),
                            style = AppTheme.typography.overline,
                            color = AppTheme.colors.textTertiary
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
                            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
                        ) {
                            selectedModelIds.forEach { modelId ->
                                InlineCode(code = modelId)
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = AppTheme.spacing.md)
            ) {
                PrimaryButton(
                    text = stringResource(R.string.onboarding_enter_workspace),
                    onClick = onComplete,
                    isLoading = isSaving,
                    fullWidth = true,
                    leadingIcon = AppIcons.CheckCircle,
                    trailingIcon = AppIcons.ArrowRight
                )
            }
        }
    }
}

@ThemePreviews
@Composable
fun CompletionStepPreview() {
    AppTheme {
        Surface(color = AppTheme.colors.background) {
            CompletionStep(
                providerName = "OpenRouter Custom",
                baseUrl = "https://openrouter.ai/api/v1",
                selectedModelIds = setOf("gpt-4o", "claude-3-5-sonnet", "llama-3.3-70b-instruct"),
                isSaving = false,
                onComplete = {}
            )
        }
    }
}
