package com.example.aiagent.presentation.terminal.screens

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
import com.example.aiagent.core.designsystem.components.buttons.DestructiveButton
import com.example.aiagent.core.designsystem.components.buttons.PrimaryButton
import com.example.aiagent.core.designsystem.components.buttons.SecondaryButton
import com.example.aiagent.core.designsystem.components.developer.CodeBlock
import com.example.aiagent.core.designsystem.components.developer.IndicatorState
import com.example.aiagent.core.designsystem.components.developer.InlineCode
import com.example.aiagent.core.designsystem.components.developer.StatusIndicator
import com.example.aiagent.core.designsystem.components.navigation.AppToolbar
import com.example.aiagent.core.designsystem.components.status.ErrorState
import com.example.aiagent.core.designsystem.components.status.LoadingIndicator
import com.example.aiagent.core.designsystem.components.status.ProgressIndicator
import com.example.aiagent.core.designsystem.components.status.StatusBadge
import com.example.aiagent.core.designsystem.components.status.StatusType
import com.example.aiagent.core.designsystem.components.surfaces.AppCard
import com.example.aiagent.core.designsystem.components.surfaces.AppDivider
import com.example.aiagent.core.designsystem.components.surfaces.SectionHeader
import com.example.aiagent.core.designsystem.icons.AppIcons
import com.example.aiagent.core.designsystem.preview.ThemePreviews
import com.example.aiagent.core.designsystem.theme.AppTheme
import com.example.aiagent.core.linux.architecture.AndroidAbi
import com.example.aiagent.core.linux.bootstrap.BootstrapState
import com.example.aiagent.core.linux.manager.RuntimeState
import com.example.aiagent.core.linux.profile.RuntimeProfile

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
                .padding(horizontal = AppTheme.spacing.lg, vertical = AppTheme.spacing.md)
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
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
            when (state) {
                is BootstrapState.CheckingCompatibility -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LoadingIndicator(size = 20.dp)
                        Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                        Text(
                            text = "Checking device architecture compatibility...",
                            style = AppTheme.typography.bodyMedium,
                            color = AppTheme.colors.textPrimary
                        )
                    }
                }

                is BootstrapState.Downloading -> {
                    Text(
                        text = "Downloading ${state.artifactName}",
                        style = AppTheme.typography.titleSmall,
                        color = AppTheme.colors.textPrimary
                    )

                    ProgressIndicator(
                        progress = state.percent,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val mbDownloaded = state.bytesDownloaded / (1024 * 1024f)
                        val mbTotal = state.totalBytes / (1024 * 1024f)
                        Text(
                            text = "%.1f MB / %.1f MB (%.0f%%)".format(mbDownloaded, mbTotal, state.percent * 100),
                            style = AppTheme.typography.labelSmall,
                            color = AppTheme.colors.textSecondary
                        )

                        if (state.speedBytesPerSec > 0) {
                            val speedMb = state.speedBytesPerSec / (1024 * 1024f)
                            Text(
                                text = "%.1f MB/s".format(speedMb),
                                style = AppTheme.typography.labelSmall,
                                color = AppTheme.colors.textTertiary
                            )
                        }
                    }
                }

                is BootstrapState.VerifyingChecksum -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LoadingIndicator(size = 20.dp)
                        Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                        Text(
                            text = "Verifying cryptographic SHA-256 checksum for ${state.artifactName}...",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textPrimary
                        )
                    }
                }

                is BootstrapState.Extracting -> {
                    Text(
                        text = "Extracting Linux Filesystem",
                        style = AppTheme.typography.titleSmall,
                        color = AppTheme.colors.textPrimary
                    )

                    ProgressIndicator(
                        progress = state.percent,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Unpacking: ${state.currentEntry.takeLast(40)}",
                        style = AppTheme.typography.labelSmall,
                        color = AppTheme.colors.textSecondary,
                        maxLines = 1
                    )
                }

                is BootstrapState.ConfiguringFilesystem -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LoadingIndicator(size = 20.dp)
                        Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                        Text(
                            text = state.stepDescription,
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textPrimary
                        )
                    }
                }

                is BootstrapState.VerifyingRuntime -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LoadingIndicator(size = 20.dp)
                        Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                        Text(
                            text = "Testing basic Linux command execution in PRoot...",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textPrimary
                        )
                    }
                }

                else -> {}
            }

            DestructiveButton(
                text = "Cancel Installation",
                onClick = onCancel,
                fullWidth = true
            )
        }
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
