package io.github.ehsannarmani.agentx.core.designsystem.components.surfaces

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.TextButton
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    shape: Shape = AppTheme.shapes.medium,
    backgroundColor: Color = AppTheme.colors.surface,
    borderColor: Color = AppTheme.colors.borderSubtle,
    borderWidth: Dp = AppTheme.dimensions.borderThin,
    contentPadding: PaddingValues = PaddingValues(AppTheme.spacing.lg),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(borderWidth, borderColor),
        onClick = onClick ?: {},
        enabled = onClick != null
    ) {
        Box(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
fun ElevatedSurface(
    modifier: Modifier = Modifier,
    shape: Shape = AppTheme.shapes.medium,
    backgroundColor: Color = AppTheme.colors.surfaceElevated,
    contentPadding: PaddingValues = PaddingValues(AppTheme.spacing.lg),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.borderSubtle)
    ) {
        Box(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
fun OutlinedSurface(
    modifier: Modifier = Modifier,
    shape: Shape = AppTheme.shapes.medium,
    borderColor: Color = AppTheme.colors.border,
    contentPadding: PaddingValues = PaddingValues(AppTheme.spacing.lg),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(AppTheme.dimensions.borderThin, borderColor)
    ) {
        Box(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AppTheme.spacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                text = title,
                style = AppTheme.typography.titleMedium,
                color = AppTheme.colors.textPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textTertiary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        if (action != null) {
            Box(modifier = Modifier.padding(start = AppTheme.spacing.sm)) {
                action()
            }
        }
    }
}

@Composable
fun AppDivider(
    modifier: Modifier = Modifier,
    color: Color = AppTheme.colors.borderSubtle,
    thickness: Dp = AppTheme.dimensions.borderThin
) {
    HorizontalDivider(
        modifier = modifier,
        thickness = thickness,
        color = color
    )
}

@Composable
fun HorizontalSpacing(size: Dp = AppTheme.spacing.md) {
    Spacer(modifier = Modifier.width(size))
}

@Composable
fun VerticalSpacing(size: Dp = AppTheme.spacing.md) {
    Spacer(modifier = Modifier.height(size))
}

@Composable
fun AdaptiveContentContainer(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 680.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = AppTheme.spacing.lg),
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .padding(contentPadding)
        ) {
            content()
        }
    }
}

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
