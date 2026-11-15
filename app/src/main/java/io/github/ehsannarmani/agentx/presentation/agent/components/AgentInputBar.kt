package io.github.ehsannarmani.agentx.presentation.agent.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppDropdownMenu
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppDropdownMenuItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.DestructiveButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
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
    modifier: Modifier = Modifier
) {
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
                    .padding(horizontal = AppTheme.spacing.screenHorizontal, vertical = AppTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
            ) {
            // Model selector pill above text field
            if (currentModel.isNotBlank()) {
                var showModelMenu by remember { mutableStateOf(false) }
                val canSwitchModel = availableModels.size > 1 && !isRunning

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Surface(
                            onClick = {
                                if (canSwitchModel) {
                                    showModelMenu = true
                                }
                            },
                            shape = AppTheme.shapes.small,
                            color = AppTheme.colors.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (canSwitchModel) AppTheme.colors.primary.copy(alpha = 0.5f) else AppTheme.colors.borderSubtle
                            ),
                            enabled = canSwitchModel
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = AppTheme.spacing.sm, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Prompt,
                                    contentDescription = null,
                                    tint = AppTheme.colors.primary,
                                    modifier = Modifier.size(13.dp)
                                )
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

                        if (canSwitchModel) {
                            AppDropdownMenu(
                                expanded = showModelMenu,
                                onDismissRequest = { showModelMenu = false }
                            ) {
                                Text(
                                    text = stringResource(R.string.agent_select_model),
                                    style = AppTheme.typography.captionBold,
                                    color = AppTheme.colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = AppTheme.spacing.md, vertical = 8.dp)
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
                    }
                }
            }

            // Main Input Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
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

                if (isRunning) {
                    DestructiveButton(
                        text = stringResource(R.string.stop),
                        onClick = onStop,
                        leadingIcon = AppIcons.Close,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                } else {
                    IconButton(
                        icon = AppIcons.Play,
                        contentDescription = stringResource(R.string.agent_send_instruction),
                        onClick = onSend,
                        enabled = enabled && value.isNotBlank(),
                        tint = if (value.isNotBlank()) AppTheme.colors.primary else AppTheme.colors.textTertiary,
                        size = 48.dp,
                        iconSize = AppTheme.dimensions.iconMd
                    )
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
                availableModels = listOf("gpt-4o", "gpt-4o-mini", "claude-3-5-sonnet")
            )

            AgentInputBar(
                value = "",
                onValueChange = {},
                onSend = {},
                onStop = {},
                isRunning = true,
                currentModel = "gpt-4o"
            )
        }
    }
}
