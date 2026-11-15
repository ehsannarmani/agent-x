package io.github.ehsannarmani.agentx.presentation.terminal.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.DestructiveButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.PrimaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.SecondaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.CodeBlock
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.IndicatorState
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.InlineCode
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.StatusIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppToolbar
import io.github.ehsannarmani.agentx.core.designsystem.components.status.ErrorState
import io.github.ehsannarmani.agentx.core.designsystem.components.status.LoadingIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.status.ProgressIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppCard
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppDivider
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.SectionHeader
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.core.linux.architecture.AndroidAbi
import io.github.ehsannarmani.agentx.core.linux.bootstrap.BootstrapState
import io.github.ehsannarmani.agentx.core.linux.manager.RuntimeState
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import io.github.ehsannarmani.agentx.presentation.terminal.components.BootstrapProgressContent

@Composable
fun BootstrapScreen(
    runtimeState: RuntimeState,
    activeProfile: RuntimeProfile?,
    onStartInstall: (forceReinstall: Boolean) -> Unit,
    onCancelInstall: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppTheme.colors.background,
        topBar = {
            AppToolbar(
                title = "Linux Environment Setup",
                navigationIcon = AppIcons.ArrowLeft,
                navigationIconContentDescription = "Back",
                onNavigationClick = onNavigateBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = AppTheme.spacing.screenHorizontal, vertical = AppTheme.spacing.md)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.lg)
        ) {
            // Profile & Target Architecture Header Card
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
                                text = activeProfile?.name ?: "Debian ARM64",
                                style = AppTheme.typography.titleMedium,
                                color = AppTheme.colors.textPrimary
                            )
                        }
                        StatusBadge(
                            text = activeProfile?.linuxArchitecture?.archName ?: "aarch64",
                            type = StatusType.Accent
                        )
                    }

                    Text(
                        text = "Self-contained Debian GNU/Linux userspace running via PRoot. Allows executing full Linux CLI tools and package management directly on Android without root access.",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary
                    )

                    AppDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "DISTRIBUTION",
                                style = AppTheme.typography.overline,
                                color = AppTheme.colors.textTertiary
                            )
                            Text(
                                text = activeProfile?.distribution?.name ?: "Debian Bookworm",
                                style = AppTheme.typography.labelSmall,
                                color = AppTheme.colors.textPrimary
                            )
                        }
                        Column {
                            Text(
                                text = "RUNTIME ENGINE",
                                style = AppTheme.typography.overline,
                                color = AppTheme.colors.textTertiary
                            )
                            Text(
                                text = "PRoot Userland",
                                style = AppTheme.typography.labelSmall,
                                color = AppTheme.colors.textPrimary
                            )
                        }
                        Column {
                            Text(
                                text = "SHELL",
                                style = AppTheme.typography.overline,
                                color = AppTheme.colors.textTertiary
                            )
                            InlineCode(code = "/bin/bash")
                        }
                    }
                }
            }

            // State-Specific Action & Progress Section
            when (runtimeState) {
                is RuntimeState.Uninitialized -> {
                    UninitializedView(
                        onStartInstall = { onStartInstall(false) }
                    )
                }

                is RuntimeState.Bootstrapping -> {
                    BootstrapProgressView(
                        state = runtimeState.state,
                        onCancel = onCancelInstall
                    )
                }

                is RuntimeState.Ready -> {
                    ReadyView(
                        profile = runtimeState.profile,
                        onReinstall = { onStartInstall(true) }
                    )
                }

                is RuntimeState.Error -> {
                    ErrorState(
                        title = "Installation Failed",
                        message = runtimeState.message,
                        retryText = "Retry Setup",
                        onRetry = if (runtimeState.canRetry) { { onStartInstall(true) } } else null
                    )
                }

                is RuntimeState.UnsupportedDevice -> {
                    UnsupportedDeviceView(supportedAbis = runtimeState.supportedAbis)
                }

                is RuntimeState.CheckingCompatibility -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppTheme.spacing.xxl),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingIndicator(size = 32.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun UninitializedView(
    onStartInstall: () -> Unit
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
            SectionHeader(
                title = "Environment Not Installed",
                subtitle = "The local Linux root filesystem and PRoot runtime need to be downloaded and verified."
            )

            CodeBlock(
                code = """
                # Required Artifacts:
                - PRoot Static Engine (ARM64)
                - Debian 12 (Bookworm) Rootfs (~42 MB compressed)
                - Automatic SHA-256 Checksum Verification
                """.trimIndent(),
                language = "bash"
            )

            PrimaryButton(
                text = "Install Linux Environment",
                onClick = onStartInstall,
                fullWidth = true,
                leadingIcon = AppIcons.Terminal,
                trailingIcon = AppIcons.ArrowRight
            )
        }
    }
}

@Composable
private fun BootstrapProgressView(
    state: BootstrapState,
    onCancel: () -> Unit
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        BootstrapProgressContent(
            state = state,
            onCancel = onCancel
        )
    }
}

@Composable
private fun ReadyView(
    profile: RuntimeProfile,
    onReinstall: () -> Unit
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusIndicator(state = IndicatorState.Ready)
                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                Text(
                    text = "Linux Environment Ready",
                    style = AppTheme.typography.titleMedium,
                    color = AppTheme.colors.textPrimary
                )
            }

            Text(
                text = "Debian userspace is installed and verified. You can launch interactive shell sessions with full APT support.",
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary
            )

            SecondaryButton(
                text = "Reinstall / Reset Environment",
                onClick = onReinstall,
                fullWidth = true,
                leadingIcon = AppIcons.Refresh
            )
        }
    }
}

@Composable
private fun UnsupportedDeviceView(
    supportedAbis: List<AndroidAbi>
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusIndicator(state = IndicatorState.Failed)
                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                Text(
                    text = "Unsupported Device Architecture",
                    style = AppTheme.typography.titleMedium,
                    color = AppTheme.colors.error
                )
            }

            Text(
                text = "This build currently requires an ARM64 (aarch64 / arm64-v8a) processor to run Debian PRoot userspace. Your device reports the following ABIs:",
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary
            )

            CodeBlock(
                code = supportedAbis.joinToString("\n") { it.abiName },
                language = "txt"
            )
        }
    }
}

@ThemePreviews
@Composable
fun BootstrapScreenPreview() {
    AppTheme {
        Surface(color = AppTheme.colors.background) {
            BootstrapScreen(
                runtimeState = RuntimeState.Uninitialized,
                activeProfile = RuntimeProfile.DEBIAN_ARM64,
                onStartInstall = {},
                onCancelInstall = {},
                onNavigateBack = {}
            )
        }
    }
}
