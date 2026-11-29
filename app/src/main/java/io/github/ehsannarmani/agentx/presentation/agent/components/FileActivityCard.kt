package io.github.ehsannarmani.agentx.presentation.agent.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.CodeBlock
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
    val extension = activity.path.substringAfterLast('.', "")
    val chevronRotation by animateFloatAsState(
        targetValue = if (activity.isExpanded) 90f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "file_chevron_rotation"
    )

    val titleText = when (activity.state) {
        ToolCardState.RUNNING, ToolCardState.PENDING, ToolCardState.APPROVAL_REQUIRED -> when (activity.operation) {
            FileOperationType.READ -> stringResource(R.string.file_analyzing_single)
            FileOperationType.LIST, FileOperationType.SEARCH -> stringResource(R.string.file_analyzing_plural)
            FileOperationType.WRITE -> stringResource(R.string.file_writing_single)
        }
        ToolCardState.SUCCESS -> when (activity.operation) {
            FileOperationType.READ -> stringResource(R.string.file_analyzed_single)
            FileOperationType.LIST, FileOperationType.SEARCH -> stringResource(R.string.file_analyzed_plural)
            FileOperationType.WRITE -> stringResource(R.string.file_wrote_single)
        }
        ToolCardState.FAILED -> when (activity.operation) {
            FileOperationType.READ -> stringResource(R.string.file_failed_read)
            FileOperationType.WRITE -> stringResource(R.string.file_failed_write)
            FileOperationType.LIST -> stringResource(R.string.file_failed_list)
            FileOperationType.SEARCH -> stringResource(R.string.file_failed_search)
        }
        ToolCardState.STOPPED -> stringResource(R.string.file_stopped)
    }

    val subtitleText = remember(activity.path, activity.details, activity.operation) {
        val shortPath = summarizeFilePath(activity.path)
        if (activity.operation == FileOperationType.SEARCH && activity.details.isNotBlank()) {
            "${activity.details} in $shortPath"
        } else {
            shortPath
        }
    }

    val hasExpandableContent = !activity.diffContent.isNullOrBlank() ||
        !activity.previewContent.isNullOrBlank() ||
        activity.path.isNotBlank() ||
        activity.details.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AppTheme.shapes.medium)
                .clickable(enabled = hasExpandableContent) { onToggleExpand() }
                .padding(vertical = 6.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FileOperationLeadingIndicator(
                operation = activity.operation,
                state = activity.state
            )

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
                if (subtitleText.isNotBlank()) {
                    Text(
                        text = subtitleText,
                        style = AppTheme.typography.filePath,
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
                if (activity.operation == FileOperationType.WRITE && (activity.linesAdded > 0 || activity.linesDeleted > 0)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (activity.linesAdded > 0 || (activity.linesAdded == 0 && activity.linesDeleted == 0)) {
                            Text(
                                text = "+${activity.linesAdded}",
                                style = AppTheme.typography.technicalMetadata.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = AppTheme.colors.success
                            )
                        }
                        if (activity.linesDeleted > 0) {
                            Text(
                                text = "-${activity.linesDeleted}",
                                style = AppTheme.typography.technicalMetadata.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = AppTheme.colors.error
                            )
                        }
                    }
                }

                if (activity.durationMs != null && activity.durationMs > 0) {
                    Text(
                        text = formatDurationMs(activity.durationMs),
                        style = AppTheme.typography.technicalMetadata,
                        color = AppTheme.colors.textTertiary
                    )
                }

                if (hasExpandableContent) {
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
        }

        AnimatedVisibility(
            visible = activity.isExpanded && hasExpandableContent,
            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 38.dp, top = 4.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
            ) {
                if (activity.path.isNotBlank()) {
                    Text(
                        text = activity.path,
                        style = AppTheme.typography.technicalMetadata,
                        color = AppTheme.colors.textTertiary
                    )
                }

                if (activity.details.isNotBlank() && activity.operation != FileOperationType.WRITE) {
                    Text(
                        text = activity.details,
                        style = AppTheme.typography.caption,
                        color = if (activity.state == ToolCardState.FAILED) AppTheme.colors.error else AppTheme.colors.textSecondary
                    )
                }

                if (activity.operation == FileOperationType.WRITE && !activity.diffContent.isNullOrBlank()) {
                    GitDiffView(
                        diffContent = activity.diffContent,
                        filename = activity.path.substringAfterLast('/').ifBlank { null },
                        linesAdded = activity.linesAdded,
                        linesDeleted = activity.linesDeleted
                    )
                } else if (!activity.previewContent.isNullOrBlank()) {
                    CodeBlock(
                        code = activity.previewContent,
                        filename = activity.path.substringAfterLast('/').ifBlank { null },
                        language = extension.ifBlank { null }
                    )
                }
            }
        }
    }
}

@Composable
private fun FileOperationLeadingIndicator(
    operation: FileOperationType,
    state: ToolCardState
) {
    val activeTint = when (operation) {
        FileOperationType.WRITE -> AppTheme.colors.primary
        FileOperationType.READ,
        FileOperationType.LIST,
        FileOperationType.SEARCH -> AppTheme.colors.accentCyan
    }

    val operationIcon = when (operation) {
        FileOperationType.READ -> AppIcons.FileText
        FileOperationType.WRITE -> AppIcons.FileCode
        FileOperationType.LIST -> AppIcons.Folder
        FileOperationType.SEARCH -> AppIcons.Search
    }

    val (bgColor, iconTint, icon) = when (state) {
        ToolCardState.RUNNING -> Triple(
            activeTint.copy(alpha = 0.14f),
            activeTint,
            operationIcon
        )
        ToolCardState.SUCCESS -> Triple(
            activeTint.copy(alpha = 0.12f),
            activeTint,
            operationIcon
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
            operationIcon
        )
    }

    val pulseAlpha = if (state == ToolCardState.RUNNING) {
        val infiniteTransition = rememberInfiniteTransition(label = "file_op_pulse")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700),
                repeatMode = RepeatMode.Reverse
            ),
            label = "file_op_alpha"
        )
        animated
    } else {
        1f
    }

    Box(
        modifier = Modifier
            .size(26.dp)
            .alpha(pulseAlpha)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        if (state == ToolCardState.RUNNING) {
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
}

internal fun summarizeFilePath(path: String): String {
    val normalized = path.trim().trimEnd('/')
    if (normalized.isEmpty()) return path
    val segments = normalized.split('/').filter { it.isNotEmpty() }
    return if (segments.size <= 2) {
        normalized
    } else {
        segments.takeLast(2).joinToString("/")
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
                    path = "/root/workspace/src/main.py",
                    state = ToolCardState.RUNNING
                ),
                onToggleExpand = {}
            )
            FileActivityCard(
                activity = TimelineItem.FileActivity(
                    id = "2",
                    callId = "call_2",
                    operation = FileOperationType.SEARCH,
                    path = "/root/workspace",
                    details = "\"AgentEngine\"",
                    state = ToolCardState.RUNNING
                ),
                onToggleExpand = {}
            )
            FileActivityCard(
                activity = TimelineItem.FileActivity(
                    id = "3",
                    callId = "call_3",
                    operation = FileOperationType.WRITE,
                    path = "/root/workspace/main.py",
                    state = ToolCardState.SUCCESS,
                    linesAdded = 4,
                    linesDeleted = 1,
                    diffContent = "@@ -1,3 +1,6 @@\n def main():\n-    print('Hello')\n+    # New greeting\n+    print('Hello from PRoot')\n+    return 0\n \n if __name__ == '__main__':",
                    durationMs = 15,
                    isExpanded = true
                ),
                onToggleExpand = {}
            )
        }
    }
}
