package io.github.ehsannarmani.agentx.presentation.agent.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppDropdownMenu
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppDropdownMenuItem
import io.github.ehsannarmani.agentx.core.utils.PathUtils
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.core.agent.context.ContextUsageSnapshot
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.DestructiveButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.InlineCode
import io.github.ehsannarmani.agentx.core.designsystem.components.inputs.AppTextField
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppDivider
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme

@Composable
fun AgentInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    isRunning: Boolean,
    enabled: Boolean = true,
    currentModel: String = "",
    availableModels: List<String> = emptyList(),
    onSelectModel: (String) -> Unit = {},
    workingDirectory: String = "",
    contextUsage: ContextUsageSnapshot? = null,
    isCompacting: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppTheme.spacing.screenHorizontal),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (currentModel.isNotBlank()) {
                var showModelMenu by remember { mutableStateOf(false) }
                var showContextPopup by remember { mutableStateOf(false) }
                val canSwitchModel = availableModels.size > 1 && !isRunning

                val effectiveSnapshot = contextUsage ?: ContextUsageSnapshot(
                    estimatedTokens = 0,
                    contextWindow = 128_000
                )
                val progressColor = when {
                    effectiveSnapshot.usedPercentage > 0.85f -> AppTheme.colors.error
                    effectiveSnapshot.usedPercentage > 0.70f -> AppTheme.colors.warning
                    else -> AppTheme.colors.primary
                }

                Box {
                    Surface(
                        onClick = {
                            if (canSwitchModel) {
                                showModelMenu = true
                            }
                        },
                        shape = AppTheme.shapes.small,
                        color = Color.Transparent,
                        enabled = canSwitchModel
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = AppTheme.spacing.sm, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                        ) {
                            // Circular context progress in place of icon behind model name
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .clickable { showContextPopup = true },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCompacting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 2.dp,
                                        color = AppTheme.colors.warning
                                    )
                                } else {
                                    CircularProgressIndicator(
                                        progress = { effectiveSnapshot.usedPercentage.coerceIn(0f, 1f) },
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 2.dp,
                                        color = progressColor,
                                        trackColor = AppTheme.colors.borderSubtle,
                                        strokeCap = StrokeCap.Round
                                    )
                                }
                            }

                            Text(
                                text = currentModel,
                                style = AppTheme.typography.code,
                                color = AppTheme.colors.textPrimary
                            )
                            if (canSwitchModel) {
                                Icon(
                                    imageVector = AppIcons.ChevronDown,
                                    contentDescription = stringResource(R.string.agent_switch_model),
                                    tint = AppTheme.colors.textSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    if (canSwitchModel && showModelMenu) {
                        AppDropdownMenu(
                            expanded = showModelMenu,
                            onDismissRequest = { showModelMenu = false }
                        ) {
                            Text(
                                text = stringResource(R.string.agent_select_model),
                                style = AppTheme.typography.captionBold,
                                color = AppTheme.colors.textSecondary,
                                modifier = Modifier.padding(horizontal = AppTheme.spacing.md, vertical = 5.dp)
                            )
                            availableModels.forEach { model ->
                                val isSelected = model == currentModel
                                AppDropdownMenuItem(
                                    isSelected = isSelected,
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = model,
                                                style = AppTheme.typography.bodySmall,
                                                color = if (isSelected) AppTheme.colors.primary else AppTheme.colors.textPrimary,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                            if (isSelected) {
                                                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                                                Icon(
                                                    imageVector = AppIcons.Check,
                                                    contentDescription = null,
                                                    tint = AppTheme.colors.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        showModelMenu = false
                                        onSelectModel(model)
                                    }
                                )
                            }
                        }
                    }

                    if (showContextPopup) {
                        AppDropdownMenu(
                            expanded = showContextPopup,
                            onDismissRequest = { showContextPopup = false },
                            modifier = Modifier.width(300.dp)
                        ) {
                            ContextUsageIndicator(
                                contextUsage = effectiveSnapshot,
                                isCompacting = isCompacting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(AppTheme.spacing.xs)
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Text(
                    text = stringResource(R.string.dir_label),
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textTertiary
                )
                Text(
                    text = PathUtils.formatDisplayPath(workingDirectory),
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        // Model selector pill above text field
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = AppTheme.colors.surface,
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {

                AppDivider()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = AppTheme.spacing.screenHorizontal,
                            end = 8.dp
                        )
                        .padding( vertical = AppTheme.spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
                ) {
                    // Main Input Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
                    ) {
                        AppTextField(
                            value = value,
                            onValueChange = onValueChange,
                            placeholder = if (isRunning) stringResource(R.string.agent_input_placeholder_running) else stringResource(R.string.agent_input_placeholder_idle),
                            enabled = enabled && !isRunning,
                            singleLine = false,
                            maxLines = 4,
                            containerColor = AppTheme.colors.surfaceElevated,
                            modifier = Modifier.weight(1f)
                        )

                        AnimatedContent(
                            targetState = isRunning,
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(200, delayMillis = 60)) + scaleIn(initialScale = 0.82f, animationSpec = tween(200, delayMillis = 60)))
                                    .togetherWith(fadeOut(animationSpec = tween(150)) + scaleOut(targetScale = 0.82f, animationSpec = tween(150)))
                            },
                            label = "send_stop_transition"
                        ) { running ->
                            if (running) {
                                DestructiveButton(
                                    text = stringResource(R.string.stop),
                                    onClick = onStop,
                                    leadingIcon = AppIcons.Close,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            } else {
                                IconButton(
                                    icon = AppIcons.ArrowRight,
                                    contentDescription = stringResource(R.string.agent_send_instruction),
                                    onClick = onSend,
                                    enabled = enabled && value.isNotBlank(),
                                    tint = if (value.isNotBlank()) AppTheme.colors.primary else AppTheme.colors.textTertiary,
                                    size = 48.dp,
                                    iconSize = AppTheme.dimensions.iconLg
                                )
                            }
                        }
                    }
                }
            }
        }

    }
}

@ThemePreviews
@Composable
fun AgentInputBarPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AgentInputBar(
                value = "Write a bash script to test network connectivity",
                onValueChange = {},
                onSend = {},
                onStop = {},
                isRunning = false,
                currentModel = "gpt-4o",
                availableModels = listOf("gpt-4o", "gpt-4o-mini", "claude-3-5-sonnet"),
                workingDirectory = "/Downloads/Agent",
                contextUsage = ContextUsageSnapshot(
                    estimatedTokens = 14500,
                    contextWindow = 128000
                )
            )

            AgentInputBar(
                value = "",
                onValueChange = {},
                onSend = {},
                onStop = {},
                isRunning = true,
                currentModel = "gpt-4o",
                workingDirectory = "/Downloads/Agent"
            )
        }
    }
}
