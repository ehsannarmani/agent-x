package io.github.ehsannarmani.agentx.presentation.onboarding.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.PrimaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.SecondaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.TextButton
import io.github.ehsannarmani.agentx.core.designsystem.components.inputs.SearchTextField
import io.github.ehsannarmani.agentx.core.designsystem.components.status.EmptyState
import io.github.ehsannarmani.agentx.core.designsystem.components.status.ErrorState
import io.github.ehsannarmani.agentx.core.designsystem.components.status.LoadingIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppCard
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.SectionHeader
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.domain.provider.model.ConnectionValidationResult
import io.github.ehsannarmani.agentx.domain.provider.model.ModelInfo

@Composable
fun ModelDiscoveryStep(
    isLoading: Boolean,
    validationError: String?,
    validationResult: ConnectionValidationResult?,
    models: List<ModelInfo>,
    totalModelsCount: Int = models.size,
    selectedModelIds: Set<String>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onToggleModel: (String) -> Unit,
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = AppTheme.spacing.lg, vertical = AppTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
    ) {
        SectionHeader(
            title = "Model Discovery",
            subtitle = "Validate connection and select models for your workspace"
        )

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(AppTheme.spacing.xxl),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.lg)
                    ) {
                        LoadingIndicator(size = 40.dp)
                        Text(
                            text = "Querying provider endpoint...",
                            style = AppTheme.typography.titleMedium,
                            color = AppTheme.colors.textPrimary
                        )
                        Text(
                            text = "Validating API key and discovering models via GET /models",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )
                    }
                }
            }

            validationError != null -> {
                ErrorState(
                    title = "Connection Failed",
                    message = validationError,
                    onRetry = onRetry,
                    retryText = "Retry Connection"
                )
            }

            totalModelsCount == 0 && searchQuery.isBlank() -> {
                EmptyState(
                    title = "No Models Discovered",
                    description = "Connected successfully to the endpoint, but no models were returned by the API.",
                    actionText = "Refresh Models",
                    onActionClick = onRetry
                )
            }

            else -> {
                // Search & Filter Bar (Always visible when models exist or when searching)
                SearchTextField(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = "Filter models (e.g. gpt, sonnet, llama)..."
                )

                if (models.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(
                            title = "No Matching Models",
                            description = "No models match \"$searchQuery\". Try a different search term or clear the filter.",
                            actionText = "Clear Search",
                            onActionClick = { onSearchQueryChange("") }
                        )
                    }
                } else {
                    // Selection Summary Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val countText = if (searchQuery.isNotBlank() && models.size < totalModelsCount) {
                            "${selectedModelIds.size} of $totalModelsCount selected (${models.size} shown)"
                        } else {
                            "${selectedModelIds.size} of $totalModelsCount selected"
                        }
                        Text(
                            text = countText,
                            style = AppTheme.typography.labelMedium,
                            color = AppTheme.colors.textSecondary
                        )

                        Row {
                            TextButton(text = "Select All", onClick = onSelectAll)
                            Spacer(modifier = Modifier.width(AppTheme.spacing.xs))
                            TextButton(text = "Clear", onClick = onDeselectAll)
                        }
                    }

                    // Discovered Models List
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                    ) {
                        items(models, key = { it.id }) { model ->
                            val isSelected = selectedModelIds.contains(model.id)
                            ModelItemRow(
                                model = model,
                                isSelected = isSelected,
                                onToggle = { onToggleModel(model.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelItemRow(
    model: ModelInfo,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    val borderColor = if (isSelected) AppTheme.colors.primary else AppTheme.colors.borderSubtle
    val backgroundColor = if (isSelected) AppTheme.colors.primary.copy(alpha = 0.08f) else AppTheme.colors.surfaceElevated

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        shape = AppTheme.shapes.small,
        color = backgroundColor,
        border = BorderStroke(AppTheme.dimensions.borderThin, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = model.id,
                    style = AppTheme.typography.code,
                    color = AppTheme.colors.textPrimary
                )

                if (model.owner != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "owner: ${model.owner}",
                        style = AppTheme.typography.technicalMetadata,
                        color = AppTheme.colors.textTertiary
                    )
                }
            }

            Spacer(modifier = Modifier.width(AppTheme.spacing.sm))

            // Selection Checkbox Indicator
            Surface(
                modifier = Modifier.size(22.dp),
                shape = CircleShape,
                color = if (isSelected) AppTheme.colors.primary else AppTheme.colors.surface,
                border = BorderStroke(
                    AppTheme.dimensions.borderThin,
                    if (isSelected) AppTheme.colors.primary else AppTheme.colors.border
                )
            ) {
                if (isSelected) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcons.Check,
                            contentDescription = "Selected",
                            modifier = Modifier.size(14.dp),
                            tint = AppTheme.colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@ThemePreviews
@Composable
fun ModelDiscoveryStepPreview() {
    AppTheme {
        Surface(color = AppTheme.colors.background) {
            ModelDiscoveryStep(
                isLoading = false,
                validationError = null,
                validationResult = null,
                models = listOf(
                    ModelInfo(id = "gpt-4o", providerId = "p1", owner = "openai"),
                    ModelInfo(id = "gpt-4o-mini", providerId = "p1", owner = "openai"),
                    ModelInfo(id = "claude-3-5-sonnet", providerId = "p1", owner = "anthropic"),
                    ModelInfo(id = "llama-3.3-70b-instruct", providerId = "p1", owner = "meta")
                ),
                selectedModelIds = setOf("gpt-4o", "claude-3-5-sonnet"),
                searchQuery = "",
                onSearchQueryChange = {},
                onToggleModel = {},
                onSelectAll = {},
                onDeselectAll = {},
                onRetry = {}
            )
        }
    }
}
