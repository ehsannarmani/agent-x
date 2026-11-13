package com.example.aiagent.core.designsystem.components.developer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.aiagent.core.designsystem.preview.ThemePreviews
import com.example.aiagent.core.designsystem.theme.AppTheme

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
