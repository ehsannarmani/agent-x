package io.github.ehsannarmani.agentx.presentation.agent.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppDivider
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.presentation.agent.model.TimelineItem
import io.github.ehsannarmani.agentx.presentation.agent.model.ToolCardState
import kotlinx.coroutines.delay

@Composable
fun CommandExecutionCard(
    activity: TimelineItem.CommandActivity,
    onToggleExpand: () -> Unit,
    onStopCommand: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isCommandCopied by remember { mutableStateOf(false) }

    LaunchedEffect(isCommandCopied) {
        if (isCommandCopied) {
            delay(1800)
            isCommandCopied = false
        }
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (activity.isExpanded) 90f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "command_chevron_rotation"
    )

    val titleText = when (activity.state) {
        ToolCardState.RUNNING -> stringResource(R.string.command_running_title)
        ToolCardState.SUCCESS -> stringResource(R.string.command_ran_title)
        ToolCardState.FAILED -> stringResource(R.string.command_failed_title)
        ToolCardState.STOPPED -> stringResource(R.string.command_stopped_title)
        ToolCardState.APPROVAL_REQUIRED -> stringResource(R.string.command_approval_title)
        ToolCardState.PENDING -> stringResource(R.string.command_pending_title)
    }

    val commandSummary = remember(activity.command) {
        summarizeCommand(activity.command)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Cardless inline activity row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AppTheme.shapes.medium)
                .clickable { onToggleExpand() }
                .padding(vertical = 6.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CommandLeadingStatus(state = activity.state)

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
                if (commandSummary.isNotBlank()) {
                    Text(
                        text = commandSummary,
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
                if (activity.state == ToolCardState.RUNNING && onStopCommand != null) {
                    Surface(
                        onClick = onStopCommand,
                        shape = CircleShape,
                        color = AppTheme.colors.error.copy(alpha = 0.14f),
                        border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.error.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(RoundedCornerShape(1.5.dp))
                                    .background(AppTheme.colors.error)
                            )
                            Text(
                                text = stringResource(R.string.stop_command),
                                style = AppTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = AppTheme.colors.error
                            )
                        }
                    }
                } else if (activity.state == ToolCardState.FAILED && activity.exitCode != null && activity.exitCode != 0) {
                    Text(
                        text = stringResource(R.string.terminal_exit_code, activity.exitCode),
                        style = AppTheme.typography.technicalMetadata,
                        color = AppTheme.colors.error
                    )
                } else if (activity.durationMs != null && activity.durationMs > 0) {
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

        // Animated Expandable Details (Full Command + Output)
        AnimatedVisibility(
            visible = activity.isExpanded,
            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 38.dp, top = 4.dp, bottom = 4.dp),
                shape = AppTheme.shapes.medium,
                color = AppTheme.colors.terminalBackground,
                border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.borderSubtle)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Full Command Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = AppTheme.spacing.md, end = AppTheme.spacing.xs, top = AppTheme.spacing.xs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.full_command_label),
                            style = AppTheme.typography.overline,
                            color = AppTheme.colors.textTertiary
                        )
                        IconButton(
                            icon = if (isCommandCopied) AppIcons.Check else AppIcons.Copy,
                            contentDescription = stringResource(R.string.copy_text),
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Command", activity.command))
                                isCommandCopied = true
                            },
                            size = 28.dp,
                            iconSize = 14.dp,
                            tint = if (isCommandCopied) AppTheme.colors.success else AppTheme.colors.textTertiary
                        )
                    }

                    SelectionContainer {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = AppTheme.spacing.md)
                                .padding(bottom = AppTheme.spacing.sm)
                                .horizontalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = "$ ${activity.command}",
                                style = AppTheme.typography.code,
                                color = AppTheme.colors.primaryLight
                            )
                        }
                    }

                    AppDivider(color = AppTheme.colors.borderSubtle)

                    // Output Section
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppTheme.spacing.md),
                        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                    ) {
                        if (activity.stdout.isNotBlank()) {
                            SelectionContainer {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    Text(
                                        text = activity.stdout.trimEnd(),
                                        style = AppTheme.typography.terminalOutput,
                                        color = AppTheme.colors.textPrimary
                                    )
                                }
                            }
                        }

                        if (activity.stderr.isNotBlank()) {
                            if (activity.stdout.isNotBlank()) {
                                AppDivider(color = AppTheme.colors.borderSubtle)
                            }
                            Text(
                                text = stringResource(R.string.terminal_stderr_label),
                                style = AppTheme.typography.overline,
                                color = AppTheme.colors.error
                            )
                            SelectionContainer {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    Text(
                                        text = activity.stderr.trimEnd(),
                                        style = AppTheme.typography.terminalOutput,
                                        color = AppTheme.colors.error.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }

                        if (activity.stdout.isBlank() && activity.stderr.isBlank()) {
                            Text(
                                text = if (activity.state == ToolCardState.RUNNING) {
                                    stringResource(R.string.status_running)
                                } else {
                                    stringResource(R.string.terminal_no_output)
                                },
                                style = AppTheme.typography.caption,
                                color = AppTheme.colors.textTertiary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandLeadingStatus(state: ToolCardState) {
    val (bgColor, iconTint, icon) = when (state) {
        ToolCardState.RUNNING -> Triple(
            AppTheme.colors.primary.copy(alpha = 0.14f),
            AppTheme.colors.primary,
            AppIcons.Terminal
        )
        ToolCardState.SUCCESS -> Triple(
            AppTheme.colors.success.copy(alpha = 0.14f),
            AppTheme.colors.success,
            AppIcons.Check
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
            AppIcons.Terminal
        )
    }

    Box(
        modifier = Modifier
            .size(26.dp)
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

internal fun summarizeCommand(command: String): String {
    val singleLine = command
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" && ")
    return if (singleLine.length > 68) {
        singleLine.take(65).trimEnd() + "…"
    } else {
        singleLine
    }
}

internal fun formatDurationMs(durationMs: Long): String {
    return if (durationMs >= 1000L) {
        val seconds = durationMs / 1000.0
        String.format(java.util.Locale.US, "%.1fs", seconds)
    } else {
        "${durationMs}ms"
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
                    command = "python3 -m unittest discover -s tests",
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
                    command = "apt-get update && apt-get install -y nodejs npm",
                    state = ToolCardState.RUNNING,
                    isExpanded = false
                ),
                onToggleExpand = {},
                onStopCommand = {}
            )
        }
    }
}
