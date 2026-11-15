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
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.FileTypeIcon
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.IndicatorState
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.StatusIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.presentation.agent.model.FileOperationType
import io.github.ehsannarmani.agentx.presentation.agent.model.TimelineItem
import io.github.ehsannarmani.agentx.presentation.agent.model.ToolCardState

@Composable
fun FileActivityCard(
    activity: TimelineItem.FileActivity,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (opName, opType) = when (activity.operation) {
        FileOperationType.READ -> "READ" to StatusType.Info
        FileOperationType.WRITE -> "WRITE" to StatusType.Accent
        FileOperationType.LIST -> "LIST" to StatusType.Neutral
        FileOperationType.SEARCH -> "SEARCH" to StatusType.Warning
    }

    val extension = activity.path.substringAfterLast('.', "")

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
                    if (activity.state == ToolCardState.RUNNING) {
                        StatusIndicator(state = IndicatorState.Running)
                    } else {
                        FileTypeIcon(extension = extension)
                    }

                    Spacer(modifier = Modifier.width(AppTheme.spacing.sm))

                    StatusBadge(
                        text = opName,
                        type = opType,
                        leadingDot = false
                    )

                    Spacer(modifier = Modifier.width(AppTheme.spacing.sm))

                    Text(
                        text = activity.path,
                        style = AppTheme.typography.filePath,
                        color = AppTheme.colors.textPrimary,
                        maxLines = 1
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (activity.durationMs != null) {
                        Text(
                            text = "${activity.durationMs}ms",
                            style = AppTheme.typography.technicalMetadata,
                            color = AppTheme.colors.textTertiary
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

            if (activity.details.isNotBlank()) {
                Text(
                    text = activity.details,
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.xs)
                )
            }

            AnimatedVisibility(visible = activity.isExpanded && activity.previewContent != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.sm)
                ) {
                    CodeBlock(
                        code = activity.previewContent.orEmpty(),
                        filename = activity.path.substringAfterLast('/'),
                        language = extension
                    )
                }
            }
        }
    }
}

@ThemePreviews
@Composable
fun FileActivityCardPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FileActivityCard(
                activity = TimelineItem.FileActivity(
                    id = "1",
                    callId = "call_1",
                    operation = FileOperationType.WRITE,
                    path = "/root/workspace/main.py",
                    state = ToolCardState.SUCCESS,
                    details = "Wrote 42 lines (1.2 KB)",
                    previewContent = "def main():\n    print('Hello from PRoot')\n\nif __name__ == '__main__':\n    main()",
                    durationMs = 15,
                    isExpanded = true
                ),
                onToggleExpand = {}
            )
        }
    }
}
