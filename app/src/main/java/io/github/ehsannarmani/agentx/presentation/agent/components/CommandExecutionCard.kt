package io.github.ehsannarmani.agentx.presentation.agent.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppDivider
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.core.designsystem.typography.UbuntuMono
import io.github.ehsannarmani.agentx.presentation.agent.model.TimelineItem
import io.github.ehsannarmani.agentx.presentation.agent.model.ToolCardState
import kotlinx.coroutines.delay
import java.util.Locale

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

    val infiniteTransition = rememberInfiniteTransition(label = "terminal_cursor_blink")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_alpha"
    )

    val titleText = remember(activity.title, activity.state) {
        val customTitle = activity.title?.trim()
        if (!customTitle.isNullOrEmpty()) {
            when (activity.state) {
                ToolCardState.RUNNING -> "${customTitle.removeSuffix("...")}..."
                ToolCardState.SUCCESS -> customTitle
                ToolCardState.FAILED -> "$customTitle (Failed)"
                ToolCardState.STOPPED -> "$customTitle (Stopped)"
                ToolCardState.APPROVAL_REQUIRED -> "$customTitle (Approval required)"
                ToolCardState.PENDING -> customTitle
            }
        } else {
            null
        }
    } ?: when (activity.state) {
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
    ) {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "$",
                            style = AppTheme.typography.technicalMetadata.copy(
                                fontFamily = UbuntuMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp
                            ),
                            color = AppTheme.colors.primary.copy(alpha = 0.75f)
                        )
                        Text(
                            text = commandSummary,
                            style = AppTheme.typography.technicalMetadata.copy(
                                fontFamily = UbuntuMono,
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            ),
                            color = AppTheme.colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
                        style = AppTheme.typography.technicalMetadata.copy(fontFamily = UbuntuMono),
                        color = AppTheme.colors.error
                    )
                } else if (activity.durationMs != null && activity.durationMs > 0) {
                    Text(
                        text = formatDurationMs(activity.durationMs),
                        style = AppTheme.typography.technicalMetadata.copy(fontFamily = UbuntuMono),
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

        // Animated Expandable Details (Sleek developer terminal presentation with Ubuntu font, no card container)
        AnimatedVisibility(
            visible = activity.isExpanded,
            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
        ) {
            val displayOutput = remember(activity.stdout, activity.stderr) {
                if (activity.stdout.isNotBlank() && activity.stderr.isNotBlank()) {
                    activity.stdout.trimEnd() + "\n" + activity.stderr.trimEnd()
                } else {
                    activity.stdout.ifBlank { activity.stderr }.trimEnd()
                }
            }

            val annotatedLogs = rememberHighlightedLogs(
                stdout = activity.stdout,
                stderr = activity.stderr,
                defaultColor = AppTheme.colors.textSecondary.copy(alpha = 0.85f),
                errorColor = AppTheme.colors.error,
                warningColor = AppTheme.colors.warning,
                infoColor = AppTheme.colors.primaryLight,
                successColor = AppTheme.colors.success
            )

            val verticalScrollState = rememberScrollState()
            val horizontalScrollState = rememberScrollState()
            var userScrolledUp by remember { mutableStateOf(false) }

            // Track if user manually scrolled up away from the bottom
            LaunchedEffect(verticalScrollState.isScrollInProgress) {
                if (verticalScrollState.isScrollInProgress) {
                    val atBottom = verticalScrollState.value >= (verticalScrollState.maxValue - 24)
                    userScrolledUp = !atBottom
                }
            }

            // Always scroll to the latest logs upon measurement or when new logs arrive,
            // unless the user has manually scrolled up to inspect earlier logs
            LaunchedEffect(verticalScrollState.maxValue, displayOutput) {
                if (verticalScrollState.maxValue > 0 && !userScrolledUp) {
                    verticalScrollState.scrollTo(verticalScrollState.maxValue)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(start = 2.dp, end = 4.dp, top = 2.dp, bottom = 6.dp)
            ) {
                // Left vertical guide rail aligned directly under the center of the 26dp circle
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(1.dp))
                            .background(
                                color = when (activity.state) {
                                    ToolCardState.RUNNING -> AppTheme.colors.primary.copy(alpha = 0.45f)
                                    ToolCardState.FAILED -> AppTheme.colors.error.copy(alpha = 0.45f)
                                    else -> AppTheme.colors.borderSubtle.copy(alpha = 0.75f)
                                }
                            )
                    )
                }

                Spacer(modifier = Modifier.width(AppTheme.spacing.md))

                // Terminal Command & Logs Column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Command execution row with Ubuntu Mono, prompt symbol, and copy action
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AppTheme.shapes.extraSmall)
                            .clickable {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Command", activity.command))
                                isCommandCopied = true
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "$",
                            style = AppTheme.typography.code.copy(
                                fontFamily = UbuntuMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                lineHeight = 17.sp
                            ),
                            color = AppTheme.colors.primary
                        )

                        SelectionContainer(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activity.command,
                                style = AppTheme.typography.code.copy(
                                    fontFamily = UbuntuMono,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp
                                ),
                                color = AppTheme.colors.textPrimary
                            )
                        }

                        if (isCommandCopied) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = AppTheme.colors.success
                                )
                                Text(
                                    text = stringResource(R.string.copied),
                                    style = AppTheme.typography.caption.copy(fontFamily = UbuntuMono),
                                    color = AppTheme.colors.success
                                )
                            }
                        } else {
                            Icon(
                                imageVector = AppIcons.Copy,
                                contentDescription = stringResource(R.string.copy_text),
                                modifier = Modifier.size(13.dp),
                                tint = AppTheme.colors.textTertiary.copy(alpha = 0.6f)
                            )
                        }
                    }

                    // Output logs (Ubuntu Mono, bounded to max 300dp, auto-scrolling to newest lines)
                    if (displayOutput.isNotBlank()) {
                        SelectionContainer {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 300.dp)
                                    .verticalScroll(verticalScrollState)
                                    .horizontalScroll(horizontalScrollState)
                            ) {
                                Column {
                                    Text(
                                        text = annotatedLogs,
                                        style = AppTheme.typography.terminalOutput.copy(
                                            fontFamily = UbuntuMono,
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.5.sp
                                        )
                                    )

                                    if (activity.state == ToolCardState.RUNNING) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(width = 6.dp, height = 12.dp)
                                                .alpha(cursorAlpha)
                                                .background(AppTheme.colors.primary, shape = RoundedCornerShape(1.dp))
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (activity.state == ToolCardState.RUNNING) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 6.dp, height = 12.dp)
                                        .alpha(cursorAlpha)
                                        .background(AppTheme.colors.primary, shape = RoundedCornerShape(1.dp))
                                )
                                Text(
                                    text = stringResource(R.string.status_running),
                                    style = AppTheme.typography.caption.copy(fontFamily = UbuntuMono),
                                    color = AppTheme.colors.textTertiary
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.terminal_no_output),
                                    style = AppTheme.typography.caption.copy(fontFamily = UbuntuMono),
                                    color = AppTheme.colors.textTertiary.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberHighlightedLogs(
    stdout: String,
    stderr: String,
    defaultColor: Color,
    errorColor: Color,
    warningColor: Color,
    infoColor: Color,
    successColor: Color
): AnnotatedString {
    return remember(stdout, stderr, defaultColor, errorColor, warningColor, infoColor, successColor) {
        val fullText = if (stdout.isNotBlank() && stderr.isNotBlank()) {
            stdout.trimEnd() + "\n" + stderr.trimEnd()
        } else {
            stdout.ifBlank { stderr }.trimEnd()
        }

        if (fullText.isEmpty()) return@remember AnnotatedString("")

        buildAnnotatedString {
            val lines = fullText.lines()
            lines.forEachIndexed { index, line ->
                val lower = line.lowercase()
                val lineStyle = when {
                    lower.contains("error") || lower.contains("fail") || lower.contains("fatal") ||
                            lower.contains("exception") || lower.startsWith("err:") -> {
                        SpanStyle(color = errorColor, fontWeight = FontWeight.Medium)
                    }
                    lower.contains("warn") || lower.startsWith("warning:") -> {
                        SpanStyle(color = warningColor)
                    }
                    lower.contains("success") || lower.contains("completed") || lower.startsWith("ok") -> {
                        SpanStyle(color = successColor)
                    }
                    lower.startsWith("$ ") || lower.startsWith("> ") || lower.startsWith(">>>") -> {
                        SpanStyle(color = infoColor, fontWeight = FontWeight.SemiBold)
                    }
                    else -> {
                        SpanStyle(color = defaultColor)
                    }
                }

                withStyle(lineStyle) {
                    append(line)
                }
                if (index < lines.size - 1) {
                    append("\n")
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
        String.format(Locale.US, "%.1fs", seconds)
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
