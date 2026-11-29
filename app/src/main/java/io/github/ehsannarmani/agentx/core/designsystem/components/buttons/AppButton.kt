package io.github.ehsannarmani.agentx.core.designsystem.components.buttons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme

enum class ButtonSize {
    Small,
    Medium,
    Large
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    size: ButtonSize = ButtonSize.Medium,
    fullWidth: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null
) {
    AppBaseButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        isLoading = isLoading,
        size = size,
        fullWidth = fullWidth,
        containerColor = AppTheme.colors.primary,
        contentColor = Color.White,
        disabledContainerColor = AppTheme.colors.surfaceVariant,
        disabledContentColor = AppTheme.colors.disabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon
    )
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    size: ButtonSize = ButtonSize.Medium,
    fullWidth: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null
) {
    AppBaseButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        isLoading = isLoading,
        size = size,
        fullWidth = fullWidth,
        containerColor = AppTheme.colors.surfaceElevated,
        contentColor = AppTheme.colors.textPrimary,
        disabledContainerColor = AppTheme.colors.surfaceVariant,
        disabledContentColor = AppTheme.colors.disabled,
        border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.borderSubtle),
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon
    )
}

@Composable
fun OutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    size: ButtonSize = ButtonSize.Medium,
    fullWidth: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null
) {
    AppBaseButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        isLoading = isLoading,
        size = size,
        fullWidth = fullWidth,
        containerColor = Color.Transparent,
        contentColor = AppTheme.colors.textPrimary,
        disabledContainerColor = Color.Transparent,
        disabledContentColor = AppTheme.colors.disabled,
        border = BorderStroke(
            AppTheme.dimensions.borderThin,
            if (enabled) AppTheme.colors.border else AppTheme.colors.borderSubtle
        ),
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon
    )
}

@Composable
fun TextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    size: ButtonSize = ButtonSize.Medium,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null
) {
    AppBaseButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        isLoading = isLoading,
        size = size,
        fullWidth = false,
        containerColor = Color.Transparent,
        contentColor = AppTheme.colors.primary,
        disabledContainerColor = Color.Transparent,
        disabledContentColor = AppTheme.colors.disabled,
        contentPadding = PaddingValues(horizontal = AppTheme.spacing.sm, vertical = AppTheme.spacing.xs),
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon
    )
}

@Composable
fun DestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    size: ButtonSize = ButtonSize.Medium,
    fullWidth: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null
) {
    AppBaseButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        isLoading = isLoading,
        size = size,
        fullWidth = fullWidth,
        containerColor = AppTheme.colors.error,
        contentColor = Color.White,
        disabledContainerColor = AppTheme.colors.surfaceVariant,
        disabledContentColor = AppTheme.colors.disabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon
    )
}

@Composable
fun IconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = AppTheme.colors.textSecondary,
    size: Dp = AppTheme.dimensions.minTouchTarget,
    iconSize: Dp = AppTheme.dimensions.iconMd
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.92f else 1f, label = "icon_btn_scale")

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = size / 2),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            tint = if (enabled) tint else AppTheme.colors.disabled
        )
    }
}

@Composable
fun TonalIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = AppTheme.colors.textPrimary,
    containerColor: Color = AppTheme.colors.surfaceElevated,
    size: Dp = 36.dp,
    iconSize: Dp = AppTheme.dimensions.iconSm
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.92f else 1f, label = "tonal_btn_scale")

    Surface(
        modifier = modifier
            .size(size)
            .scale(scale),
        shape = AppTheme.shapes.small,
        color = if (enabled) containerColor else AppTheme.colors.surfaceVariant,
        border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.borderSubtle)
    ) {
        Box(
            modifier = Modifier
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(iconSize),
                tint = if (enabled) tint else AppTheme.colors.disabled
            )
        }
    }
}

@Composable
private fun AppBaseButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    size: ButtonSize = ButtonSize.Medium,
    fullWidth: Boolean = false,
    containerColor: Color = AppTheme.colors.primary,
    contentColor: Color = Color.White,
    disabledContainerColor: Color = AppTheme.colors.surfaceVariant,
    disabledContentColor: Color = AppTheme.colors.disabled,
    border: BorderStroke? = null,
    shape: Shape = when (size) {
        ButtonSize.Small -> AppTheme.shapes.small
        ButtonSize.Medium -> AppTheme.shapes.medium
        ButtonSize.Large -> AppTheme.shapes.large
    },
    contentPadding: PaddingValues = when (size) {
        ButtonSize.Small -> PaddingValues(horizontal = AppTheme.spacing.md, vertical = 6.dp)
        ButtonSize.Medium -> PaddingValues(horizontal = AppTheme.spacing.lg, vertical = 10.dp)
        ButtonSize.Large -> PaddingValues(horizontal = AppTheme.spacing.xl, vertical = 14.dp)
    },
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed && enabled && !isLoading) 0.97f else 1f, label = "btn_scale")

    val minHeight = when (size) {
        ButtonSize.Small -> AppTheme.dimensions.buttonHeightSm
        ButtonSize.Medium -> AppTheme.dimensions.buttonHeightMd
        ButtonSize.Large -> AppTheme.dimensions.buttonHeightLg
    }

    val textStyle: TextStyle = when (size) {
        ButtonSize.Small -> AppTheme.typography.labelMedium
        ButtonSize.Medium -> AppTheme.typography.labelLarge
        ButtonSize.Large -> AppTheme.typography.titleSmall
    }

    val iconSize = when (size) {
        ButtonSize.Small -> AppTheme.dimensions.iconXs
        ButtonSize.Medium -> AppTheme.dimensions.iconSm
        ButtonSize.Large -> AppTheme.dimensions.iconMd
    }

    val currentColor = if (enabled) containerColor else disabledContainerColor
    val currentContentColor = if (enabled) contentColor else disabledContentColor

    Surface(
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .scale(scale),
        shape = shape,
        color = currentColor,
        border = border,
        enabled = enabled && !isLoading,
        onClick = onClick,
        interactionSource = interactionSource
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = minHeight)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(iconSize),
                    strokeWidth = 2.dp,
                    color = currentContentColor
                )
                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(iconSize),
                    tint = currentContentColor
                )
                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
            }

            Text(
                text = text,
                style = textStyle,
                color = currentContentColor,
                maxLines = 1
            )

            if (!isLoading && trailingIcon != null) {
                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(iconSize),
                    tint = currentContentColor
                )
            }
        }
    }
}

@ThemePreviews
@Composable
fun ButtonsPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(text = "Primary", onClick = {})
                PrimaryButton(text = "Loading", onClick = {}, isLoading = true)
                PrimaryButton(text = "Disabled", onClick = {}, enabled = false)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(text = "Secondary", onClick = {}, leadingIcon = AppIcons.Terminal)
                OutlinedButton(text = "Outlined", onClick = {})
                DestructiveButton(text = "Delete", onClick = {}, leadingIcon = AppIcons.Trash)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(text = "Text Action", onClick = {})
                IconButton(icon = AppIcons.Settings, contentDescription = "Settings", onClick = {})
                TonalIconButton(icon = AppIcons.Copy, contentDescription = "Copy", onClick = {})
            }

            PrimaryButton(
                text = "Full Width Action",
                onClick = {},
                fullWidth = true,
                leadingIcon = AppIcons.Play,
                trailingIcon = AppIcons.ArrowRight
            )
        }
    }
}
