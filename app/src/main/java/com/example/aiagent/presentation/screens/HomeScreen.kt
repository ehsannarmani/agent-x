package com.example.aiagent.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.aiagent.core.designsystem.components.buttons.PrimaryButton
import com.example.aiagent.core.designsystem.components.buttons.SecondaryButton
import com.example.aiagent.core.designsystem.components.developer.IndicatorState
import com.example.aiagent.core.designsystem.components.developer.InlineCode
import com.example.aiagent.core.designsystem.components.developer.StatusIndicator
import com.example.aiagent.core.designsystem.components.navigation.AppToolbar
import com.example.aiagent.core.designsystem.components.status.StatusBadge
import com.example.aiagent.core.designsystem.components.status.StatusType
import com.example.aiagent.core.designsystem.components.surfaces.AppCard
import com.example.aiagent.core.designsystem.components.surfaces.SectionHeader
import com.example.aiagent.core.designsystem.icons.AppIcons
import com.example.aiagent.core.designsystem.preview.ThemePreviews
import com.example.aiagent.core.designsystem.theme.AppTheme

@Composable
fun HomeScreen(
    onNavigateToCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppTheme.colors.background,
        topBar = {
            AppToolbar(
                title = "AI Developer Agent",
                navigationIcon = AppIcons.Command,
                navigationIconContentDescription = "Agent Engine"
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(AppTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xl)
        ) {
            // Foundation Status Card
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusIndicator(state = IndicatorState.Ready)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Foundation Active",
                                style = AppTheme.typography.titleMedium,
                                color = AppTheme.colors.textPrimary
                            )
                        }
                        StatusBadge(text = "Phase 1", type = StatusType.Accent)
                    }

                    Text(
                        text = "Android project foundation established with high-contrast developer theme tokens, complete reusable component library, and Koin dependency injection.",
                        style = AppTheme.typography.bodyMedium,
                        color = AppTheme.colors.textSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InlineCode(code = "Kotlin 2.2.10")
                        InlineCode(code = "AGP 9.5.1")
                        InlineCode(code = "Compose 2026.02")
                    }
                }
            }

            SectionHeader(
                title = "Design System Environment",
                subtitle = "Inspect and verify component tokens and states"
            )

            // Primary Action to inspect catalog
            PrimaryButton(
                text = "Open Design System Catalog",
                onClick = onNavigateToCatalog,
                fullWidth = true,
                leadingIcon = AppIcons.Terminal,
                trailingIcon = AppIcons.ChevronRight
            )

            Spacer(modifier = Modifier.weight(1f))

            // Technical metadata caption
            Text(
                text = "AI Developer Agent • Architecture & Design System Foundation",
                style = AppTheme.typography.technicalMetadata,
                color = AppTheme.colors.textTertiary,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@ThemePreviews
@Composable
fun HomeScreenPreview() {
    AppTheme {
        HomeScreen(onNavigateToCatalog = {})
    }
}
