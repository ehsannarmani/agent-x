package com.example.aiagent.presentation.agent.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.aiagent.core.designsystem.components.buttons.DestructiveButton
import com.example.aiagent.core.designsystem.components.buttons.IconButton
import com.example.aiagent.core.designsystem.components.buttons.PrimaryButton
import com.example.aiagent.core.designsystem.components.inputs.AppTextField
import com.example.aiagent.core.designsystem.icons.AppIcons
import com.example.aiagent.core.designsystem.preview.ThemePreviews
import com.example.aiagent.core.designsystem.theme.AppTheme

@Composable
fun AgentInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    isRunning: Boolean,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = AppTheme.colors.surface,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppTheme.spacing.md),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
        ) {
            AppTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = if (isRunning) "Agent is executing task..." else "Describe a task (e.g., 'Create a Python script to fetch data')...",
                enabled = enabled && !isRunning,
                singleLine = false,
                maxLines = 4,
                modifier = Modifier.weight(1f)
            )

            if (isRunning) {
                DestructiveButton(
                    text = "Stop",
                    onClick = onStop,
                    leadingIcon = AppIcons.Close,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            } else {
                IconButton(
                    icon = AppIcons.Play,
                    contentDescription = "Send instruction",
                    onClick = onSend,
                    enabled = enabled && value.isNotBlank(),
                    tint = if (value.isNotBlank()) AppTheme.colors.accentCyan else AppTheme.colors.textTertiary,
                    size = 48.dp,
                    iconSize = AppTheme.dimensions.iconMd
                )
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
                isRunning = false
            )

            AgentInputBar(
                value = "",
                onValueChange = {},
                onSend = {},
                onStop = {},
                isRunning = true
            )
        }
    }
}
