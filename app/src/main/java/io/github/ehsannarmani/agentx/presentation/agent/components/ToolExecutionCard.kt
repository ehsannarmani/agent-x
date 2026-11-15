package io.github.ehsannarmani.agentx.presentation.agent.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.CodeBlock
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.IndicatorState
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.InlineCode
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.StatusIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.presentation.agent.model.TimelineItem
import io.github.ehsannarmani.agentx.presentation.agent.model.ToolCardState

@Composable
fun ToolExecutionCard(
    activity: TimelineItem.GenericToolActivity,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AppTheme.shapes.small,
        color = AppTheme.colors.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.codeBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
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
                            contentDescription = "Approval Required",
                            modifier = Modifier.size(AppTheme.dimensions.iconSm),
                            tint = AppTheme.colors.warning
                        )
                        ToolCardState.PENDING -> StatusIndicator(state = IndicatorState.Idle)
                    }

                    Spacer(modifier = Modifier.width(AppTheme.spacing.sm))

                    Text(
                        text = activity.toolName,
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
                    StatusBadge(
                        text = if (activity.isSuccess) stringResource(R.string.status_success) else stringResource(R.string.status_error),
                        type = if (activity.isSuccess) StatusType.Success else StatusType.Error,
                        leadingDot = false
                    )

                    Icon(
                        imageVector = if (activity.isExpanded) AppIcons.ChevronDown else AppIcons.ChevronRight,
                        contentDescription = stringResource(R.string.toggle_expand),
                        modifier = Modifier.size(AppTheme.dimensions.iconSm),
                        tint = AppTheme.colors.textTertiary
                    )
                }
            }

            AnimatedVisibility(visible = activity.isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
                ) {
                    Text(
                        text = stringResource(R.string.tool_arguments_label),
                        style = AppTheme.typography.technicalMetadata,
                        color = AppTheme.colors.textTertiary
                    )
                    CodeBlock(
                        code = activity.arguments,
                        language = "json"
                    )

                    if (activity.resultText != null) {
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = stringResource(R.string.tool_result_label),
                            style = AppTheme.typography.technicalMetadata,
                            color = AppTheme.colors.textTertiary
                        )
                        CodeBlock(
                            code = activity.resultText,
                            language = "text"
                        )
                    }
                }
            }
        }
    }
}

@ThemePreviews
@Composable
fun ToolExecutionCardPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ToolExecutionCard(
                activity = TimelineItem.GenericToolActivity(
                    id = "1",
                    callId = "call_1",
                    toolName = "custom_tool",
                    arguments = "{\"query\": \"architecture\"}",
                    state = ToolCardState.SUCCESS,
                    resultText = "Found 3 matching symbols",
                    isSuccess = true,
                    durationMs = 95,
                    isExpanded = true
                ),
                onToggleExpand = {}
            )
        }
    }
}
