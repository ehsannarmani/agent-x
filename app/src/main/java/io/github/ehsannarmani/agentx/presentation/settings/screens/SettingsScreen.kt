package io.github.ehsannarmani.agentx.presentation.settings.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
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
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppCard
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.SectionHeader
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.core.linux.manager.RuntimeState
import io.github.ehsannarmani.agentx.presentation.terminal.components.BootstrapProgressContent
import io.github.ehsannarmani.agentx.domain.provider.model.ModelInfo
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderType

@Composable
fun SettingsScreen(
    providerConfig: ProviderConfig?,
    configuredModels: List<ModelInfo>,
    linuxRuntimeState: RuntimeState,
    hasStoragePermission: Boolean,
    onReconfigureProvider: () -> Unit,
    onReinstallRuntime: () -> Unit,
    onOpenStorageSettings: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppTheme.colors.background,
        topBar = {
            AppToolbar(
                title = "Settings",
                navigationIcon = AppIcons.ArrowLeft,
                onNavigationClick = onNavigateBack,
                navigationIconContentDescription = "Back"
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(AppTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.lg)
        ) {
            // 1. AI Provider Configuration Section
            item(key = "section_provider") {
                SectionHeader(
                    title = "AI Provider & Models",
                    subtitle = "Configured inference endpoint and active models"
                )
            }

            item(key = "card_provider") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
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
                                    imageVector = AppIcons.Server,
                                    contentDescription = null,
                                    tint = AppTheme.colors.primary
                                )
                                Text(
                                    text = providerConfig?.name ?: "Custom Provider",
                                    style = AppTheme.typography.titleMedium,
                                    color = AppTheme.colors.textPrimary
                                )
                            }
                            StatusBadge(
                                text = if (providerConfig != null) "Connected" else "Not Configured",
                                type = if (providerConfig != null) StatusType.Success else StatusType.Neutral
                            )
                        }

                        if (providerConfig != null) {
                            Text(
                                text = "Base URL: ${providerConfig.baseUrl}",
                                style = AppTheme.typography.filePath,
                                color = AppTheme.colors.textSecondary
                            )
                        }

                        if (configuredModels.isNotEmpty()) {
                            Text(
                                text = "Configured Models (${configuredModels.size}):",
                                style = AppTheme.typography.caption,
                                color = AppTheme.colors.textTertiary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                configuredModels.take(4).forEach { model ->
                                    InlineCode(code = model.id)
                                }
                                if (configuredModels.size > 4) {
                                    Text(
                                        text = "+${configuredModels.size - 4} more",
                                        style = AppTheme.typography.caption,
                                        color = AppTheme.colors.textTertiary
                                    )
                                }
                            }
                        }

                        SecondaryButton(
                            text = "Reconfigure Provider",
                            onClick = onReconfigureProvider,
                            leadingIcon = AppIcons.Settings,
                            fullWidth = true
                        )
                    }
                }
            }

            // 2. Linux Runtime Userspace Section
            item(key = "section_linux") {
                SectionHeader(
                    title = "Linux Userspace Environment",
                    subtitle = "Debian PRoot container execution runtime"
                )
            }

            item(key = "card_linux") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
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
                                    text = "Debian 12 (Bookworm)",
                                    style = AppTheme.typography.titleMedium,
                                    color = AppTheme.colors.textPrimary
                                )
                            }

                            val (statusText, statusType) = when (linuxRuntimeState) {
                                is RuntimeState.Ready -> "Ready" to StatusType.Success
                                is RuntimeState.Bootstrapping -> "Installing" to StatusType.Accent
                                is RuntimeState.Error -> "Error" to StatusType.Error
                                else -> "Not Installed" to StatusType.Neutral
                            }
                            StatusBadge(text = statusText, type = statusType)
                        }

                        Text(
                            text = "Self-contained PRoot Linux userspace running directly on Android without root access. Used by the agent for file tools, package installations, and bash commands.",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )

                        if (linuxRuntimeState is RuntimeState.Bootstrapping) {
                            BootstrapProgressContent(state = linuxRuntimeState.state)
                        } else {
                            OutlinedButton(
                                text = "Reinstall / Verify Environment",
                                onClick = onReinstallRuntime,
                                leadingIcon = AppIcons.Refresh,
                                fullWidth = true
                            )
                        }
                    }
                }
            }

            // 3. Storage Permissions Section
            item(key = "section_storage") {
                SectionHeader(
                    title = "Device Storage & Scoped Access",
                    subtitle = "Host filesystem boundary for project workspaces"
                )
            }

            item(key = "card_storage") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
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
                                    imageVector = AppIcons.Folder,
                                    contentDescription = null,
                                    tint = AppTheme.colors.primary
                                )
                                Text(
                                    text = "All Files Access",
                                    style = AppTheme.typography.titleMedium,
                                    color = AppTheme.colors.textPrimary
                                )
                            }
                            StatusBadge(
                                text = if (hasStoragePermission) "Authorized" else "Denied",
                                type = if (hasStoragePermission) StatusType.Success else StatusType.Warning
                            )
                        }

                        Text(
                            text = "Project directory bind mounts require All Files Access so that file changes are live and shared directly between PRoot and Android.",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )

                        if (!hasStoragePermission) {
                            PrimaryButton(
                                text = "Authorize Storage Access",
                                onClick = onOpenStorageSettings,
                                leadingIcon = AppIcons.Check,
                                fullWidth = true
                            )
                        }
                    }
                }
            }

            // 4. About Section
            item(key = "section_about") {
                SectionHeader(title = "About", subtitle = "Application information")
            }

            item(key = "card_about") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)) {
                        Text(
                            text = "AI Developer Agent",
                            style = AppTheme.typography.titleMedium,
                            color = AppTheme.colors.textPrimary
                        )
                        Text(
                            text = "Version 1.0.0 • Native Android & PRoot Architecture",
                            style = AppTheme.typography.caption,
                            color = AppTheme.colors.textSecondary
                        )
                        Text(
                            text = "Autonomous coding agent inspired by Hermes Agent with native Linux userspace tool execution.",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textTertiary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@ThemePreviews
@Composable
fun SettingsScreenPreview() {
    AppTheme {
        SettingsScreen(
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
            linuxRuntimeState = RuntimeState.Ready(
                profile = io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile.DEBIAN_ARM64
            ),
            hasStoragePermission = true,
            onReconfigureProvider = {},
            onReinstallRuntime = {},
            onOpenStorageSettings = {},
            onNavigateBack = {}
        )
    }
}
