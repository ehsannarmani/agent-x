package io.github.ehsannarmani.agentx.presentation.agent.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.CodeBlock
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.IndicatorState
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.StatusIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.presentation.agent.model.TimelineItem
import io.github.ehsannarmani.agentx.presentation.agent.model.ToolCardState

@Composable
fun CommandExecutionCard(
    activity: TimelineItem.CommandActivity,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when (activity.state) {
        ToolCardState.RUNNING -> AppTheme.colors.primary.copy(alpha = 0.5f)
        ToolCardState.SUCCESS -> AppTheme.colors.codeBorder
        ToolCardState.FAILED -> AppTheme.colors.error.copy(alpha = 0.5f)
        ToolCardState.APPROVAL_REQUIRED -> AppTheme.colors.warning.copy(alpha = 0.5f)
        ToolCardState.PENDING -> AppTheme.colors.codeBorder
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AppTheme.shapes.small,
        color = AppTheme.colors.codeBackground,
        border = BorderStroke(AppTheme.dimensions.borderThin, borderColor)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppTheme.colors.surfaceVariant.copy(alpha = 0.5f))
                    .clickable { onToggleExpand() }
                    .padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    when (activity.state) {
                        ToolCardState.RUNNING -> StatusIndicator(state = IndicatorState.Running)
                        ToolCardState.SUCCESS -> Icon(
                            imageVector = AppIcons.Check,
                            contentDescription = "Success",
                            modifier = Modifier.size(AppTheme.dimensions.iconSm),
                            tint = AppTheme.colors.success
                        )
                        ToolCardState.FAILED -> Icon(
                            imageVector = AppIcons.Error,
                            contentDescription = "Failed",
                            modifier = Modifier.size(AppTheme.dimensions.iconSm),
                            tint = AppTheme.colors.error
                        )
                        ToolCardState.APPROVAL_REQUIRED -> Icon(
                            imageVector = AppIcons.Warning,
                            contentDescription = "Approval",
                            modifier = Modifier.size(AppTheme.dimensions.iconSm),
                            tint = AppTheme.colors.warning
                        )
                        ToolCardState.PENDING -> StatusIndicator(state = IndicatorState.Idle)
                    }

                    Spacer(modifier = Modifier.width(AppTheme.spacing.sm))

                    Text(
                        text = "run_command",
                        style = AppTheme.typography.captionBold,
                        color = AppTheme.colors.primaryLight
                    )

                    if (activity.durationMs != null) {
                        Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                        Text(
                            text = "${activity.durationMs}ms",
                            style = AppTheme.typography.technicalMetadata,
                            color = AppTheme.colors.textTertiary
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (activity.exitCode != null) {
                        StatusBadge(
                            text = stringResource(R.string.terminal_exit_code, activity.exitCode),
                            type = if (activity.exitCode == 0) StatusType.Success else StatusType.Error,
                            leadingDot = false
                        )
                    } else if (activity.state == ToolCardState.RUNNING) {
                        StatusBadge(
                            text = stringResource(R.string.status_running),
                            type = StatusType.Accent,
                            leadingDot = true
                        )
                    }

                    Icon(
                        imageVector = if (activity.isExpanded) AppIcons.ChevronDown else AppIcons.ChevronRight,
                        contentDescription = stringResource(R.string.toggle_expand),
                        modifier = Modifier.size(AppTheme.dimensions.iconSm),
                        tint = AppTheme.colors.textTertiary
                    )
                }
            }

            // Command Display Line
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$ ",
                    style = AppTheme.typography.code,
                    color = AppTheme.colors.primaryLight
                )
                Text(
                    text = activity.command,
                    style = AppTheme.typography.code,
                    color = AppTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Expandable Output Body
            AnimatedVisibility(visible = activity.isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                ) {
                    if (activity.stdout.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.terminal_stdout_label),
                            style = AppTheme.typography.technicalMetadata,
                            color = AppTheme.colors.textTertiary
                        )
                        CodeBlock(
                            code = activity.stdout,
                            language = "sh"
                        )
                    }

                    if (activity.stderr.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.terminal_stderr_label),
                            style = AppTheme.typography.technicalMetadata,
                            color = AppTheme.colors.error
                        )
                        CodeBlock(
                            code = activity.stderr,
                            language = "sh"
                        )
                    }

                    if (activity.stdout.isBlank() && activity.stderr.isBlank() && activity.state != ToolCardState.RUNNING) {
                        Text(
                            text = stringResource(R.string.terminal_no_output),
                            style = AppTheme.typography.caption,
                            color = AppTheme.colors.textTertiary,
                            modifier = Modifier.padding(vertical = AppTheme.spacing.xs)
                        )
                    }
                }
            }
        }
    }
}

@ThemePreviews
@Composable
fun CommandExecutionCardPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CommandExecutionCard(
                activity = TimelineItem.CommandActivity(
                    id = "1",
                    callId = "call_1",
                    command = "python3 -m unittest discover",
                    state = ToolCardState.SUCCESS,
                    exitCode = 0,
                    stdout = "Ran 12 tests in 0.045s\n\nOK",
                    durationMs = 180,
                    isExpanded = true
                ),
                onToggleExpand = {}
            )

            CommandExecutionCard(
                activity = TimelineItem.CommandActivity(
                    id = "2",
                    callId = "call_2",
                    command = "apt update",
                    state = ToolCardState.RUNNING,
                    isExpanded = false
                ),
                onToggleExpand = {}
            )
        }
    }
}
