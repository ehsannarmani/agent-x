package io.github.ehsannarmani.agentx.presentation.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.OutlinedButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.PrimaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.SecondaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.IndicatorState
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.InlineCode
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.StatusIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppToolbar
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppCard
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.SectionHeader
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.domain.provider.model.ModelInfo
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderType

@Composable
fun MainScreen(
    providerConfig: ProviderConfig?,
    configuredModels: List<ModelInfo>,
    onReconfigureProvider: () -> Unit,
    onOpenDesignCatalog: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenAgent: () -> Unit,
    onOpenWorkspaces: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppTheme.colors.background,
        topBar = {
            AppToolbar(
                title = "AI Developer Agent",
                navigationIcon = AppIcons.Command,
                navigationIconContentDescription = "Agent Engine"
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(AppTheme.spacing.lg)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xl)
        ) {
            // Workspace Active Engine Card
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusIndicator(state = IndicatorState.Ready)
                            Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                            Text(
                                text = "Engine Ready",
                                style = AppTheme.typography.titleMedium,
                                color = AppTheme.colors.textPrimary
                            )
                        }
                        StatusBadge(
                            text = providerConfig?.name ?: "Custom Provider",
                            type = StatusType.Success
                        )
                    }

                    Text(
                        text = "Provider setup and model discovery completed. The AI agent foundation is initialized with your verified endpoint credentials.",
                        style = AppTheme.typography.bodyMedium,
                        color = AppTheme.colors.textSecondary
                    )

                    if (providerConfig != null) {
                        Text(
                            text = "Connected Endpoint: ${providerConfig.baseUrl}",
                            style = AppTheme.typography.filePath,
                            color = AppTheme.colors.textTertiary
                        )
                    }

                    if (configuredModels.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            configuredModels.take(3).forEach { model ->
                                InlineCode(code = model.id)
                            }
                            if (configuredModels.size > 3) {
                                Text(
                                    text = "+${configuredModels.size - 3} more",
                                    style = AppTheme.typography.caption,
                                    color = AppTheme.colors.textTertiary
                                )
                            }
                        }
                    }

                    PrimaryButton(
                        text = "Launch Autonomous AI Agent",
                        onClick = onOpenAgent,
                        fullWidth = true,
                        leadingIcon = AppIcons.Command,
                        trailingIcon = AppIcons.ArrowRight
                    )
                }
            }

            // Project Workspaces & Scoped Storage Card
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusIndicator(state = IndicatorState.Ready)
                            Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                            Text(
                                text = "Project Workspaces",
                                style = AppTheme.typography.titleMedium,
                                color = AppTheme.colors.textPrimary
                            )
                        }
                        StatusBadge(
                            text = "/workspace",
                            type = StatusType.Accent
                        )
                    }

                    Text(
                        text = "Authorized project directories bound directly into Debian PRoot at /workspace. Real shared storage with multi-conversation isolation and zero file copying.",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary
                    )

                    SecondaryButton(
                        text = "Manage Workspaces & Projects",
                        onClick = onOpenWorkspaces,
                        fullWidth = true,
                        leadingIcon = AppIcons.Folder,
                        trailingIcon = AppIcons.ArrowRight
                    )
                }
            }

            // Linux Runtime Infrastructure Card
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusIndicator(state = IndicatorState.Technical)
                            Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                            Text(
                                text = "Linux CLI Environment",
                                style = AppTheme.typography.titleMedium,
                                color = AppTheme.colors.textPrimary
                            )
                        }
                        StatusBadge(
                            text = "PRoot",
                            type = StatusType.Accent
                        )
                    }

                    Text(
                        text = "Self-contained Debian GNU/Linux userspace running directly on Android without root access. Launch interactive Bash sessions with package management.",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary
                    )

                    SecondaryButton(
                        text = "Launch Linux Terminal",
                        onClick = onOpenTerminal,
                        fullWidth = true,
                        leadingIcon = AppIcons.Terminal,
                        trailingIcon = AppIcons.ArrowRight
                    )
                }
            }

            SectionHeader(
                title = "Environment Management",
                subtitle = "Manage active provider connection or inspect design system"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
            ) {
                SecondaryButton(
                    text = "Reconfigure Provider",
                    onClick = onReconfigureProvider,
                    modifier = Modifier.weight(1f),
                    leadingIcon = AppIcons.Settings
                )

                OutlinedButton(
                    text = "Design Catalog",
                    onClick = onOpenDesignCatalog,
                    modifier = Modifier.weight(1f),
                    leadingIcon = AppIcons.Code
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "Placeholder Main Screen — Phase 2 Onboarding & Model Discovery Verified",
                style = AppTheme.typography.technicalMetadata,
                color = AppTheme.colors.textTertiary,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@ThemePreviews
@Composable
fun MainScreenPreview() {
    AppTheme {
        MainScreen(
            providerConfig = ProviderConfig(
                id = "openai",
                name = "OpenRouter",
                type = ProviderType.CUSTOM_OPENAI,
                baseUrl = "https://openrouter.ai/api/v1",
                apiKey = "sk-..."
            ),
            configuredModels = listOf(
                ModelInfo(id = "gpt-4o", providerId = "openai"),
                ModelInfo(id = "claude-3-5-sonnet", providerId = "openai")
            ),
            onReconfigureProvider = {},
            onOpenDesignCatalog = {},
            onOpenTerminal = {},
            onOpenAgent = {},
            onOpenWorkspaces = {}
        )
    }
}
