package com.example.aiagent.core.designsystem.components.surfaces

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.aiagent.core.designsystem.components.buttons.TextButton
import com.example.aiagent.core.designsystem.preview.ThemePreviews
import com.example.aiagent.core.designsystem.theme.AppTheme

@ThemePreviews
@Composable
fun SurfacesPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionHeader(
                title = "Workspace Architecture",
                subtitle = "Active modules and services",
                action = { TextButton(text = "Configure", onClick = {}) }
            )

            AppCard {
                Column {
                    Text(
                        text = "Standard Card Surface",
                        style = AppTheme.typography.titleMedium,
                        color = AppTheme.colors.textPrimary
                    )
                    Text(
                        text = "Default background surface with subtle border stroke.",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            ElevatedSurface {
                Text(
                    text = "Elevated Surface Container",
                    style = AppTheme.typography.bodyMedium,
                    color = AppTheme.colors.textPrimary
                )
            }

            OutlinedSurface {
                Text(
                    text = "Outlined Surface Container",
                    style = AppTheme.typography.bodyMedium,
                    color = AppTheme.colors.textSecondary
                )
            }

            AppDivider()
        }
    }
}
