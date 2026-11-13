package com.example.aiagent.core.designsystem.components.status

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.aiagent.core.designsystem.icons.AppIcons
import com.example.aiagent.core.designsystem.preview.ThemePreviews
import com.example.aiagent.core.designsystem.theme.AppTheme

@ThemePreviews
@Composable
fun StatusComponentsPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(text = "Ready", type = StatusType.Success)
                StatusBadge(text = "Running", type = StatusType.Warning)
                StatusBadge(text = "Failed", type = StatusType.Error)
                StatusBadge(text = "Syncing", type = StatusType.Accent)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip(text = "Kotlin 2.2", selected = true, leadingIcon = AppIcons.Code)
                StatusChip(text = "Gradle 9.6", selected = false, leadingIcon = AppIcons.Settings)
            }

            ProgressIndicator(progress = 0.65f)
            ProgressIndicator() // Indeterminate

            EmptyState(
                title = "No Projects Open",
                description = "Create or open a workspace project to begin development.",
                actionText = "Create Project",
                onActionClick = {}
            )
        }
    }
}
