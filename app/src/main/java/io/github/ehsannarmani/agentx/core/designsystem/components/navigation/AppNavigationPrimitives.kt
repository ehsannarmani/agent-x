package io.github.ehsannarmani.agentx.core.designsystem.components.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuItemColors
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppDivider
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme

@Composable
fun AppToolbar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleLeadingContent: @Composable (RowScope.() -> Unit)? = null,
    navigationIcon: ImageVector? = null,
    navigationIconContentDescription: String? = null,
    onNavigationClick: (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit)? = null,
    showBottomDivider: Boolean = true,
    windowInsets: WindowInsets = WindowInsets(0.dp)
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AppTheme.colors.background)
            .windowInsetsPadding(windowInsets)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = AppTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (navigationIcon != null && onNavigationClick != null) {
                IconButton(
                    icon = navigationIcon,
                    contentDescription = navigationIconContentDescription,
                    onClick = onNavigationClick
                )
                Spacer(modifier = Modifier.width(AppTheme.spacing.xs))
            }else{
                Spacer(modifier = Modifier.width(AppTheme.spacing.lg    ))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
                ) {
                    Text(
                        text = title,
                        style = if (subtitle != null) AppTheme.typography.titleMedium else AppTheme.typography.titleLarge,
                        color = AppTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    titleLeadingContent?.invoke(this@Row)
                }
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (actions != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions
                )
            }
        }

        if (showBottomDivider) {
            AppDivider()
        }
    }
}

@Composable
fun DialogContainer(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    confirmButton: @Composable (() -> Unit)? = null,
    dismissButton: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = dismissOnClickOutside
        )
    ) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = AppTheme.shapes.dialog,
            color = AppTheme.colors.surfaceElevated,
            border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.border)
        ) {
            Column(
                modifier = Modifier.padding(AppTheme.spacing.xl)
            ) {
                if (title != null) {
                    Text(
                        text = title,
                        style = AppTheme.typography.titleLarge,
                        color = AppTheme.colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(AppTheme.spacing.md))
                }

                content()

                if (confirmButton != null || dismissButton != null) {
                    Spacer(modifier = Modifier.height(AppTheme.spacing.xl))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (dismissButton != null) {
                            dismissButton()
                            Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                        }
                        if (confirmButton != null) {
                            confirmButton()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState? = null,
    title: String? = null,
    confirmButton: @Composable (() -> Unit)? = null,
    dismissButton: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val actualSheetState = sheetState ?: rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = actualSheetState,
        modifier = modifier,
        containerColor = AppTheme.colors.surfaceElevated,
        contentColor = AppTheme.colors.textPrimary,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = AppTheme.spacing.md, bottom = AppTheme.spacing.sm)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(AppTheme.colors.border)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppTheme.spacing.xl)
                .padding(bottom = AppTheme.spacing.xxl)
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = AppTheme.typography.titleLarge,
                    color = AppTheme.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(AppTheme.spacing.md))
            }

            content()

            if (confirmButton != null || dismissButton != null) {
                Spacer(modifier = Modifier.height(AppTheme.spacing.xl))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (dismissButton != null) {
                        dismissButton()
                        Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                    }
                    if (confirmButton != null) {
                        confirmButton()
                    }
                }
            }
        }
    }
}

@Composable
fun BottomSheetContainer(
    modifier: Modifier = Modifier,
    backgroundColor: Color = AppTheme.colors.surfaceElevated,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        shape = AppTheme.shapes.extraLarge,
        color = backgroundColor,
        border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.borderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = AppTheme.spacing.md, bottom = AppTheme.spacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Drag handle
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(AppTheme.colors.border)
            )

            Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppTheme.spacing.lg),
                content = content
            )
        }
    }
}

@Composable
fun PopupContainer(
    modifier: Modifier = Modifier,
    shape: Shape = AppTheme.shapes.medium,
    backgroundColor: Color = AppTheme.colors.surfaceElevated,
    borderColor: Color = AppTheme.colors.border,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(AppTheme.dimensions.borderThin, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(AppTheme.spacing.md),
            content = content
        )
    }
}

/**
 * Dropdown menu styled to seamlessly match the Graphite & Electric Blue design system.
 * Features customizable corner radius (defaults to 12dp medium), elevated surface background,
 * and a crisp subtle border.
 */
@Composable
fun AppDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 4.dp),
    scrollState: ScrollState = rememberScrollState(),
    properties: PopupProperties = PopupProperties(focusable = true),
    shape: Shape = AppTheme.shapes.medium,
    containerColor: Color = AppTheme.colors.surfaceElevated,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 6.dp,
    border: BorderStroke? = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.border),
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        scrollState = scrollState,
        properties = properties,
        shape = shape,
        containerColor = containerColor,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation,
        border = border,
        content = content
    )
}

/**
 * Single item inside [AppDropdownMenu] with refined hover/selected states and typography.
 */
@Composable
fun AppDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    isSelected: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = AppTheme.spacing.md, vertical = 5.dp),
    interactionSource: MutableInteractionSource? = null
) {
    val itemColors = MenuDefaults.itemColors(
        textColor = if (isSelected) AppTheme.colors.primary else AppTheme.colors.textPrimary,
        leadingIconColor = if (isSelected) AppTheme.colors.primary else AppTheme.colors.textSecondary,
        trailingIconColor = if (isSelected) AppTheme.colors.primary else AppTheme.colors.textSecondary,
        disabledTextColor = AppTheme.colors.disabled,
        disabledLeadingIconColor = AppTheme.colors.disabled,
        disabledTrailingIconColor = AppTheme.colors.disabled
    )

    val itemModifier = if (isSelected) {
        modifier
            .padding(horizontal = 4.dp, vertical = 1.dp)
            .clip(AppTheme.shapes.small)
            .background(AppTheme.colors.primary.copy(alpha = 0.12f))
    } else {
        modifier
            .padding(horizontal = 4.dp, vertical = 1.dp)
            .clip(AppTheme.shapes.small)
    }

    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        DropdownMenuItem(
            text = text,
            onClick = onClick,
            modifier = itemModifier,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            enabled = enabled,
            colors = itemColors,
            contentPadding = contentPadding,
            interactionSource = interactionSource
        )
    }
}

@ThemePreviews
@Composable
fun NavigationPrimitivesPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
        ) {
            AppToolbar(
                title = "Navigation Toolbar",
                navigationIcon = AppIcons.ArrowLeft,
                onNavigationClick = {},
                windowInsets = WindowInsets(0.dp)
            )
            AppToolbar(
                title = "Navigation Toolbar",
                onNavigationClick = {},
                windowInsets = WindowInsets(0.dp)
            )

            PopupContainer(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Refined Popup Container",
                    style = AppTheme.typography.titleSmall,
                    color = AppTheme.colors.textPrimary
                )
                Text(
                    text = "12dp rounded corners with surfaceElevated (#222D38) and border",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
        }
    }
}
