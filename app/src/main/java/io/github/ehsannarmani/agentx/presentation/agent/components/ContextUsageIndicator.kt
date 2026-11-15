package io.github.ehsannarmani.agentx.presentation.agent.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.agent.context.ContextUsageSnapshot
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.IndicatorState
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.StatusIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme

@Composable
fun ContextUsageIndicator(
    contextUsage: ContextUsageSnapshot?,
    isCompacting: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (contextUsage == null) return

    val animatedProgress by animateFloatAsState(
        targetValue = contextUsage.usedPercentage.coerceIn(0f, 1f),
        label = "context_usage_progress"
    )

    val progressColor by animateColorAsState(
        targetValue = when {
            contextUsage.usedPercentage > 0.85f -> AppTheme.colors.error
            contextUsage.usedPercentage > 0.70f -> AppTheme.colors.warning
            else -> AppTheme.colors.primary
        },
        label = "context_progress_color"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = AppTheme.colors.surfaceVariant.copy(alpha = 0.6f),
        shape = AppTheme.shapes.small
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.context_usage_title),
                        style = AppTheme.typography.captionBold,
                        color = AppTheme.colors.textSecondary
                    )
                    Spacer(modifier = Modifier.width(AppTheme.spacing.xs))
                    Text(
                        text = "${formatTokens(contextUsage.estimatedTokens)} / ${formatTokens(contextUsage.contextWindow)}",
                        style = AppTheme.typography.technicalMetadata,
                        color = AppTheme.colors.textPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isCompacting) {
                        StatusBadge(
                            text = stringResource(R.string.context_usage_compacting),
                            type = StatusType.Warning,
                            leadingDot = true
                        )
                    } else if (contextUsage.requiresCompaction) {
                        StatusBadge(
                            text = stringResource(R.string.context_usage_near_limit),
                            type = StatusType.Error,
                            leadingDot = true
                        )
                    }

                    Text(
                        text = "${(contextUsage.usedPercentage * 100).toInt()}%",
                        style = AppTheme.typography.captionBold,
                        color = progressColor
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(AppTheme.shapes.extraSmall),
                color = progressColor,
                trackColor = AppTheme.colors.borderSubtle,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

private fun formatTokens(count: Int): String {
    return when {
        count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f)
        count >= 1_000 -> String.format("%.1fk", count / 1_000f)
        else -> count.toString()
    }
}

@ThemePreviews
@Composable
fun ContextUsageIndicatorPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ContextUsageIndicator(
                contextUsage = ContextUsageSnapshot(
                    estimatedTokens = 14500,
                    contextWindow = 128000
                )
            )

            ContextUsageIndicator(
                contextUsage = ContextUsageSnapshot(
                    estimatedTokens = 105000,
                    contextWindow = 128000
                ),
                isCompacting = true
            )
        }
    }
}
