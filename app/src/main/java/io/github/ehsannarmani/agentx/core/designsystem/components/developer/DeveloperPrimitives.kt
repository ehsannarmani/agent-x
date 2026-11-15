package io.github.ehsannarmani.agentx.core.designsystem.components.developer

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme

enum class IndicatorState {
    Ready,       // Green / Success
    Running,     // Amber / Pulsing
    Failed,      // Red / Error
    Idle,        // Neutral / Dim
    Technical    // Cyan accent
}

@Composable
fun StatusIndicator(
    state: IndicatorState,
    modifier: Modifier = Modifier,
    size: Dp = AppTheme.dimensions.indicatorDotSize,
    pulse: Boolean = state == IndicatorState.Running
) {
    val baseColor = when (state) {
        IndicatorState.Ready -> AppTheme.colors.success
        IndicatorState.Running -> AppTheme.colors.warning
        IndicatorState.Failed -> AppTheme.colors.error
        IndicatorState.Idle -> AppTheme.colors.textTertiary
        IndicatorState.Technical -> AppTheme.colors.primaryLight
    }

    val alpha = if (pulse) {
        val infiniteTransition = rememberInfiniteTransition(label = "indicator_pulse")
        val animatedAlpha by infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 800),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_alpha"
        )
        animatedAlpha
    } else {
        1f
    }

    Box(
        modifier = modifier
            .size(size)
            .alpha(alpha)
            .clip(CircleShape)
            .background(baseColor)
    )
}

@Composable
fun CodeBlock(
    code: String,
    modifier: Modifier = Modifier,
    filename: String? = null,
    language: String? = null,
    onCopy: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AppTheme.shapes.small,
        color = AppTheme.colors.codeBackground,
        border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.codeBorder)
    ) {
        Column {
            if (filename != null || language != null || onCopy != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppTheme.colors.surfaceVariant.copy(alpha = 0.5f))
                        .padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (filename != null) {
                            Icon(
                                imageVector = AppIcons.FileCode,
                                contentDescription = null,
                                modifier = Modifier.size(AppTheme.dimensions.iconXs),
                                tint = AppTheme.colors.primaryLight
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = filename,
                                style = AppTheme.typography.filePath,
                                color = AppTheme.colors.textPrimary
                            )
                        } else if (language != null) {
                            Text(
                                text = language.lowercase(),
                                style = AppTheme.typography.technicalMetadata,
                                color = AppTheme.colors.textTertiary
                            )
                        }
                    }

                    if (onCopy != null) {
                        IconButton(
                            icon = AppIcons.Copy,
                            contentDescription = "Copy code",
                            onClick = onCopy,
                            size = 28.dp,
                            iconSize = AppTheme.dimensions.iconXs
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppTheme.spacing.md)
                    .horizontalScroll(rememberScrollState())
            ) {
                Text(
                    text = code,
                    style = AppTheme.typography.code,
                    color = AppTheme.colors.textPrimary
                )
            }
        }
    }
}

@Composable
fun InlineCode(
    code: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = AppTheme.shapes.extraSmall,
        color = AppTheme.colors.codeBackground,
        border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.codeBorder)
    ) {
        Text(
            text = code,
            style = AppTheme.typography.inlineCode,
            color = AppTheme.colors.primaryLight,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun TerminalLine(
    text: String,
    modifier: Modifier = Modifier,
    isCommand: Boolean = false,
    isError: Boolean = false,
    timestamp: String? = null
) {
    val prefixColor = if (isCommand) AppTheme.colors.primaryLight else AppTheme.colors.textTertiary
    val textColor = when {
        isError -> AppTheme.colors.error
        isCommand -> AppTheme.colors.textPrimary
        else -> AppTheme.colors.textSecondary
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (timestamp != null) {
            Text(
                text = timestamp,
                style = AppTheme.typography.technicalMetadata,
                color = AppTheme.colors.textTertiary,
                modifier = Modifier.padding(end = AppTheme.spacing.sm)
            )
        }

        Text(
            text = if (isCommand) "$ " else "> ",
            style = AppTheme.typography.terminalOutput,
            color = prefixColor
        )

        Text(
            text = text,
            style = AppTheme.typography.terminalOutput,
            color = textColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun FileTypeIcon(
    extension: String,
    modifier: Modifier = Modifier,
    size: Dp = AppTheme.dimensions.iconSm
) {
    val (icon, color) = when (extension.lowercase().removePrefix(".")) {
        "kt", "kts" -> AppIcons.Code to AppTheme.colors.primary
        "json" -> AppIcons.FileCode to AppTheme.colors.warning
        "md", "txt" -> AppIcons.FileText to AppTheme.colors.textSecondary
        "gradle" -> AppIcons.Settings to AppTheme.colors.primaryLight
        "git", "gitignore" -> AppIcons.GitBranch to AppTheme.colors.error
        else -> AppIcons.File to AppTheme.colors.textTertiary
    }

    Icon(
        imageVector = icon,
        contentDescription = "$extension file",
        modifier = modifier.size(size),
        tint = color
    )
}

@ThemePreviews
@Composable
fun DeveloperPrimitivesPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatusIndicator(state = IndicatorState.Ready)
                StatusIndicator(state = IndicatorState.Running)
                StatusIndicator(state = IndicatorState.Failed)
                StatusIndicator(state = IndicatorState.Technical)

                FileTypeIcon(extension = "kt")
                FileTypeIcon(extension = "json")
                FileTypeIcon(extension = "gradle")
                FileTypeIcon(extension = "md")

                InlineCode(code = "git commit -m 'feat'")
            }

            CodeBlock(
                code = """
                val engine = AgentEngine.Builder()
                    .setModel("gemini-2.5-pro")
                    .setSandboxEnabled(true)
                    .build()
                """.trimIndent(),
                filename = "AgentEngine.kt",
                language = "kotlin",
                onCopy = {}
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppTheme.colors.terminalBackground, AppTheme.shapes.small)
                    .padding(12.dp)
            ) {
                TerminalLine(
                    text = "gradlew assembleDebug",
                    isCommand = true,
                    timestamp = "10:14:22"
                )
                TerminalLine(
                    text = "BUILD SUCCESSFUL in 1m 16s",
                    isCommand = false,
                    timestamp = "10:15:38"
                )
            }
        }
    }
}
