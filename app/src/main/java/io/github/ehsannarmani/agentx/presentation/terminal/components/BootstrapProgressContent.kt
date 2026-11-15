package io.github.ehsannarmani.agentx.presentation.terminal.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.DestructiveButton
import io.github.ehsannarmani.agentx.core.designsystem.components.status.LoadingIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.status.ProgressIndicator
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.core.linux.bootstrap.BootstrapState

@Composable
fun BootstrapProgressContent(
    state: BootstrapState,
    modifier: Modifier = Modifier,
    onCancel: (() -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
    ) {
        when (state) {
            is BootstrapState.CheckingCompatibility -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LoadingIndicator(size = 20.dp)
                    Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                    Text(
                        text = stringResource(R.string.bootstrap_checking_compatibility),
                        style = AppTheme.typography.bodyMedium,
                        color = AppTheme.colors.textPrimary
                    )
                }
            }

            is BootstrapState.Downloading -> {
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)) {
                    Text(
                        text = stringResource(R.string.bootstrap_downloading, state.artifactName),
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
                        if (state.totalBytes > 0) {
                            Text(
                                text = "%.1f MB / %.1f MB (%.0f%%)".format(mbDownloaded, mbTotal, state.percent * 100),
                                style = AppTheme.typography.labelSmall,
                                color = AppTheme.colors.textSecondary
                            )
                        } else {
                            Text(
                                text = "Connecting & downloading...",
                                style = AppTheme.typography.labelSmall,
                                color = AppTheme.colors.textSecondary
                            )
                        }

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
            }

            is BootstrapState.VerifyingChecksum -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LoadingIndicator(size = 20.dp)
                    Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                    Text(
                        text = stringResource(R.string.bootstrap_verifying_checksum, state.artifactName),
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textPrimary
                    )
                }
            }

            is BootstrapState.Extracting -> {
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)) {
                    Text(
                        text = stringResource(R.string.bootstrap_extracting_title),
                        style = AppTheme.typography.titleSmall,
                        color = AppTheme.colors.textPrimary
                    )

                    ProgressIndicator(
                        progress = state.percent,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = stringResource(R.string.bootstrap_unpacking, state.currentEntry.takeLast(45)),
                        style = AppTheme.typography.labelSmall,
                        color = AppTheme.colors.textSecondary,
                        maxLines = 1
                    )
                }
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
                        text = stringResource(R.string.bootstrap_verifying_runtime),
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textPrimary
                    )
                }
            }

            is BootstrapState.Completed -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = null,
                        tint = AppTheme.colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                    Text(
                        text = stringResource(R.string.bootstrap_completed),
                        style = AppTheme.typography.bodyMedium,
                        color = AppTheme.colors.textPrimary
                    )
                }
            }

            is BootstrapState.Failed -> {
                Text(
                    text = stringResource(R.string.bootstrap_failed, state.message),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.error
                )
            }

            else -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LoadingIndicator(size = 20.dp)
                    Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                    Text(
                        text = stringResource(R.string.bootstrap_preparing),
                        style = AppTheme.typography.bodyMedium,
                        color = AppTheme.colors.textPrimary
                    )
                }
            }
        }

        if (onCancel != null && state !is BootstrapState.Completed && state !is BootstrapState.Failed && state !is BootstrapState.Idle) {
            DestructiveButton(
                text = stringResource(R.string.bootstrap_cancel_installation),
                onClick = onCancel,
                fullWidth = true
            )
        }
    }
}
