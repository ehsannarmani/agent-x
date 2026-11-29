package io.github.ehsannarmani.agentx.presentation.agent.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.CodeBlock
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
    val chevronRotation by animateFloatAsState(
        targetValue = if (activity.isExpanded) 90f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "generic_tool_chevron_rotation"
    )

    val titleText = when (activity.toolName) {
        "stop_daemon" -> when (activity.state) {
            ToolCardState.RUNNING, ToolCardState.PENDING -> stringResource(R.string.tool_stopping_daemon)
            else -> stringResource(R.string.tool_stopped_daemon)
        }
        else -> remember(activity.toolName) {
            activity.toolName
                .replace('_', ' ')
                .split(' ')
                .filter { it.isNotBlank() }
                .joinToString(" ") { word ->
                    word.replaceFirstChar { it.uppercase() }
                }
        }
    }

    val subtitleText = remember(activity.arguments) {
        activity.arguments
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .take(60)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AppTheme.shapes.medium)
                .clickable { onToggleExpand() }
                .padding(vertical = 6.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (bgColor, iconTint, icon) = when (activity.state) {
                ToolCardState.RUNNING -> Triple(
                    AppTheme.colors.primary.copy(alpha = 0.14f),
                    AppTheme.colors.primary,
                    when (activity.toolName) {
                        "open_url" -> AppIcons.Global
                        "open_file" -> AppIcons.File
                        else -> AppIcons.Server
                    }
                )
                ToolCardState.SUCCESS -> Triple(
                    AppTheme.colors.success.copy(alpha = 0.14f),
                    AppTheme.colors.success,
                    when (activity.toolName) {
                        "open_url" -> AppIcons.ExternalLink
                        "open_file" -> AppIcons.File
                        else -> AppIcons.Check
                    }
                )
                ToolCardState.FAILED -> Triple(
                    AppTheme.colors.error.copy(alpha = 0.14f),
                    AppTheme.colors.error,
                    AppIcons.Error
                )
                ToolCardState.STOPPED -> Triple(
                    AppTheme.colors.warning.copy(alpha = 0.14f),
                    AppTheme.colors.warning,
                    AppIcons.Close
                )
                ToolCardState.APPROVAL_REQUIRED -> Triple(
                    AppTheme.colors.warning.copy(alpha = 0.14f),
                    AppTheme.colors.warning,
                    AppIcons.Warning
                )
                ToolCardState.PENDING -> Triple(
                    AppTheme.colors.surfaceVariant,
                    AppTheme.colors.textTertiary,
                    when (activity.toolName) {
                        "open_url" -> AppIcons.Global
                        "open_file" -> AppIcons.File
                        else -> AppIcons.Server
                    }
                )
            }

            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                if (activity.state == ToolCardState.RUNNING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = iconTint,
                        strokeCap = StrokeCap.Round
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = iconTint
                    )
                }
            }

            Spacer(modifier = Modifier.width(AppTheme.spacing.md))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = titleText,
                    style = AppTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = when (activity.state) {
                        ToolCardState.FAILED -> AppTheme.colors.error
                        ToolCardState.STOPPED -> AppTheme.colors.warning
                        else -> AppTheme.colors.textPrimary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitleText.isNotBlank() && subtitleText != "{}") {
                    Text(
                        text = subtitleText,
                        style = AppTheme.typography.technicalMetadata,
                        color = AppTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(AppTheme.spacing.sm))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
            ) {
                if (activity.durationMs != null && activity.durationMs > 0) {
                    Text(
                        text = formatDurationMs(activity.durationMs),
                        style = AppTheme.typography.technicalMetadata,
                        color = AppTheme.colors.textTertiary
                    )
                }

                Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = stringResource(R.string.toggle_expand),
                    modifier = Modifier
                        .size(AppTheme.dimensions.iconSm)
                        .rotate(chevronRotation),
                    tint = AppTheme.colors.textTertiary
                )
            }
        }

        AnimatedVisibility(
            visible = activity.isExpanded,
            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 38.dp, top = 4.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
            ) {
                if (activity.arguments.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.tool_arguments_label),
                        style = AppTheme.typography.technicalMetadata,
                        color = AppTheme.colors.textTertiary
                    )
                    CodeBlock(
                        code = activity.arguments,
                        language = "json"
                    )
                }

                if (!activity.resultText.isNullOrBlank()) {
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
                    toolName = "stop_daemon",
                    arguments = "{\"daemon_id\": \"daemon-1\"}",
                    state = ToolCardState.SUCCESS,
                    resultText = "Successfully stopped daemon 'daemon-1'.",
                    isSuccess = true,
                    durationMs = 45,
                    isExpanded = true
                ),
                onToggleExpand = {}
            )
        }
    }
}
