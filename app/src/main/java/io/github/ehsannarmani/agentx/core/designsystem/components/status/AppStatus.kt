package io.github.ehsannarmani.agentx.core.designsystem.components.status

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.PrimaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.SecondaryButton
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme

enum class StatusType {
    Success,
    Warning,
    Error,
    Info,
    Neutral,
    Accent
}

@Composable
fun StatusBadge(
    text: String,
    modifier: Modifier = Modifier,
    type: StatusType = StatusType.Neutral,
    leadingDot: Boolean = true
) {
    val (baseColor, bgColor) = when (type) {
        StatusType.Success -> AppTheme.colors.success to AppTheme.colors.success.copy(alpha = 0.12f)
        StatusType.Warning -> AppTheme.colors.warning to AppTheme.colors.warning.copy(alpha = 0.12f)
        StatusType.Error -> AppTheme.colors.error to AppTheme.colors.error.copy(alpha = 0.12f)
        StatusType.Info -> AppTheme.colors.info to AppTheme.colors.info.copy(alpha = 0.12f)
        StatusType.Neutral -> AppTheme.colors.textSecondary to AppTheme.colors.surfaceVariant
        StatusType.Accent -> AppTheme.colors.accentCyan to AppTheme.colors.accentCyan.copy(alpha = 0.12f)
    }

    Surface(
        modifier = modifier,
        shape = AppTheme.shapes.extraSmall,
        color = bgColor,
        border = BorderStroke(AppTheme.dimensions.borderThin, baseColor.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppTheme.spacing.sm, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(baseColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = AppTheme.typography.labelSmall,
                color = baseColor
            )
        }
    }
}

@Composable
fun StatusChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    leadingIcon: ImageVector? = null
) {
    val containerColor = if (selected) AppTheme.colors.primary.copy(alpha = 0.15f) else AppTheme.colors.surface
    val contentColor = if (selected) AppTheme.colors.primary else AppTheme.colors.textSecondary
    val borderColor = if (selected) AppTheme.colors.primary else AppTheme.colors.borderSubtle

    Surface(
        modifier = modifier,
        shape = AppTheme.shapes.small,
        color = containerColor,
        border = BorderStroke(AppTheme.dimensions.borderThin, borderColor),
        onClick = onClick ?: {},
        enabled = onClick != null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppTheme.spacing.md, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(AppTheme.dimensions.iconXs),
                    tint = contentColor
                )
                Spacer(modifier = Modifier.width(AppTheme.spacing.xs))
            }
            Text(
                text = text,
                style = AppTheme.typography.labelMedium,
                color = contentColor
            )
        }
    }
}

@Composable
fun LoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    color: Color = AppTheme.colors.primary,
    strokeWidth: Dp = 2.5.dp
) {
    CircularProgressIndicator(
        modifier = modifier.size(size),
        color = color,
        strokeWidth = strokeWidth
    )
}

@Composable
fun ProgressIndicator(
    progress: Float? = null,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.colors.primary,
    trackColor: Color = AppTheme.colors.borderSubtle
) {
    if (progress != null) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(AppTheme.shapes.extraSmall),
            color = color,
            trackColor = trackColor
        )
    } else {
        LinearProgressIndicator(
            modifier = modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(AppTheme.shapes.extraSmall),
            color = color,
            trackColor = trackColor
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = AppIcons.Folder,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(AppTheme.spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(56.dp),
            shape = AppTheme.shapes.medium,
            color = AppTheme.colors.surfaceElevated,
            border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.borderSubtle)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = AppTheme.colors.textTertiary
                )
            }
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        Text(
            text = title,
            style = AppTheme.typography.titleMedium,
            color = AppTheme.colors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(AppTheme.spacing.xs))

        Text(
            text = description,
            style = AppTheme.typography.bodyMedium,
            color = AppTheme.colors.textSecondary,
            textAlign = TextAlign.Center
        )

        if (actionText != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
            SecondaryButton(
                text = actionText,
                onClick = onActionClick
            )
        }
    }
}

@Composable
fun ErrorState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    retryText: String = "Retry"
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(AppTheme.spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(56.dp),
            shape = AppTheme.shapes.medium,
            color = AppTheme.colors.error.copy(alpha = 0.1f),
            border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.error.copy(alpha = 0.25f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppIcons.Error,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = AppTheme.colors.error
                )
            }
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        Text(
            text = title,
            style = AppTheme.typography.titleMedium,
            color = AppTheme.colors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(AppTheme.spacing.xs))

        Text(
            text = message,
            style = AppTheme.typography.bodyMedium,
            color = AppTheme.colors.textSecondary,
            textAlign = TextAlign.Center
        )

        if (onRetry != null) {
            Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
            PrimaryButton(
                text = retryText,
                onClick = onRetry
            )
        }
    }
}

@Composable
fun SuccessState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(AppTheme.spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(56.dp),
            shape = AppTheme.shapes.medium,
            color = AppTheme.colors.success.copy(alpha = 0.1f),
            border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.success.copy(alpha = 0.25f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppIcons.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = AppTheme.colors.success
                )
            }
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        Text(
            text = title,
            style = AppTheme.typography.titleMedium,
            color = AppTheme.colors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(AppTheme.spacing.xs))

        Text(
            text = message,
            style = AppTheme.typography.bodyMedium,
            color = AppTheme.colors.textSecondary,
            textAlign = TextAlign.Center
        )

        if (actionText != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
            PrimaryButton(
                text = actionText,
                onClick = onActionClick
            )
        }
    }
}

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
            ProgressIndicator()

            EmptyState(
                title = "No Projects Open",
                description = "Create or open a workspace project to begin development.",
                actionText = "Create Project",
                onActionClick = {}
            )
        }
    }
}
