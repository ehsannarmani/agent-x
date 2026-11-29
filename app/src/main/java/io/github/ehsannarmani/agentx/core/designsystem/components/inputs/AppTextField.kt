package io.github.ehsannarmani.agentx.core.designsystem.components.inputs

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.core.utils.BidiUtils

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    label: String? = null,
    helperText: String? = null,
    errorMessage: String? = null,
    isError: Boolean = errorMessage != null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    maxLength: Int? = null,
    showCounter: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    containerColor: Color? = null
) {
    BasicInputContainer(
        label = label,
        helperText = helperText,
        errorMessage = errorMessage,
        isError = isError,
        maxLength = maxLength,
        currentLength = value.length,
        showCounter = showCounter,
        modifier = modifier
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        val isFocused by interactionSource.collectIsFocusedAsState()

        val borderColor by animateColorAsState(
            targetValue = when {
                isError -> AppTheme.colors.error
                isFocused -> AppTheme.colors.primary
                else -> AppTheme.colors.border
            },
            animationSpec = tween(durationMillis = 150),
            label = "tf_border"
        )

        val backgroundColor = when {
            !enabled -> AppTheme.colors.surfaceVariant
            containerColor != null -> if (isFocused) AppTheme.colors.surfaceElevated else containerColor
            isFocused -> AppTheme.colors.surfaceElevated
            else -> AppTheme.colors.surface
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = AppTheme.dimensions.inputHeight)
                .clip(AppTheme.shapes.small)
                .background(backgroundColor)
                .border(BorderStroke(AppTheme.dimensions.borderThin, borderColor), AppTheme.shapes.small)
                .padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(AppTheme.dimensions.iconSm),
                    tint = if (isFocused) AppTheme.colors.primary else AppTheme.colors.textTertiary
                )
                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
            }

            val isRtl = remember(value) { BidiUtils.isRtl(value) }
            val textLayoutDir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 2.dp),
                contentAlignment = if (isRtl && value.isNotEmpty()) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                if (value.isEmpty() && placeholder != null) {
                    Text(
                        text = placeholder,
                        style = AppTheme.typography.bodyMedium,
                        color = AppTheme.colors.textTertiary
                    )
                }

                CompositionLocalProvider(LocalLayoutDirection provides textLayoutDir) {
                    BasicTextField(
                        value = value,
                        onValueChange = {
                            if (maxLength == null || it.length <= maxLength) {
                                onValueChange(it)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabled,
                        readOnly = readOnly,
                        singleLine = singleLine,
                        maxLines = maxLines,
                        textStyle = AppTheme.typography.bodyMedium.copy(
                            color = if (enabled) AppTheme.colors.textPrimary else AppTheme.colors.disabled,
                            textDirection = if (isRtl) TextDirection.Rtl else TextDirection.ContentOrLtr
                        ),
                        cursorBrush = SolidColor(AppTheme.colors.primary),
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        visualTransformation = visualTransformation,
                        interactionSource = interactionSource
                    )
                }
            }

            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                trailingIcon()
            }
        }
    }
}

@Composable
fun SearchTextField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search...",
    onClear: (() -> Unit)? = { onQueryChange("") }
) {
    AppTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = placeholder,
        leadingIcon = AppIcons.Search,
        trailingIcon = {
            if (query.isNotEmpty() && onClear != null) {
                IconButton(
                    icon = AppIcons.Close,
                    contentDescription = "Clear search",
                    onClick = onClear,
                    size = 28.dp,
                    iconSize = AppTheme.dimensions.iconSm
                )
            }
        },
        singleLine = true,
        modifier = modifier
    )
}

@Composable
fun PasswordTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = "••••••••",
    errorMessage: String? = null
) {
    var passwordVisible by remember { mutableStateOf(false) }

    AppTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = label,
        placeholder = placeholder,
        errorMessage = errorMessage,
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        trailingIcon = {
            IconButton(
                icon = if (passwordVisible) AppIcons.EyeOff else AppIcons.Eye,
                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                onClick = { passwordVisible = !passwordVisible },
                size = 28.dp,
                iconSize = AppTheme.dimensions.iconSm
            )
        }
    )
}

@Composable
fun MultilineTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    minHeight: Dp = AppTheme.dimensions.inputMultilineMinHeight,
    maxLines: Int = 8,
    maxLength: Int? = null,
    showCounter: Boolean = false,
    errorMessage: String? = null
) {
    AppTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.defaultMinSize(minHeight = minHeight),
        label = label,
        placeholder = placeholder,
        singleLine = false,
        maxLines = maxLines,
        maxLength = maxLength,
        showCounter = showCounter,
        errorMessage = errorMessage
    )
}

@Composable
fun BasicInputContainer(
    modifier: Modifier = Modifier,
    label: String? = null,
    helperText: String? = null,
    errorMessage: String? = null,
    isError: Boolean = errorMessage != null,
    maxLength: Int? = null,
    currentLength: Int = 0,
    showCounter: Boolean = false,
    content: @Composable () -> Unit
) {
    Column(modifier = modifier) {
        if (label != null) {
            Text(
                text = label,
                style = AppTheme.typography.labelMedium,
                color = AppTheme.colors.textSecondary,
                modifier = Modifier.padding(bottom = AppTheme.spacing.xs)
            )
        }

        content()

        if (helperText != null || errorMessage != null || (showCounter && maxLength != null)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AppTheme.spacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val feedbackText = errorMessage ?: helperText
                val feedbackColor = if (isError) AppTheme.colors.error else AppTheme.colors.textTertiary

                if (feedbackText != null) {
                    Text(
                        text = feedbackText,
                        style = AppTheme.typography.caption,
                        color = feedbackColor,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                if (showCounter && maxLength != null) {
                    Text(
                        text = "$currentLength/$maxLength",
                        style = AppTheme.typography.caption,
                        color = if (currentLength > maxLength) AppTheme.colors.error else AppTheme.colors.textTertiary
                    )
                }
            }
        }
    }
}

@ThemePreviews
@Composable
fun InputsPreview() {
    AppTheme {
        var text by remember { mutableStateOf("Build project workspace") }
        var search by remember { mutableStateOf("find . -name '*.kt'") }
        var password by remember { mutableStateOf("secret_key_123") }
        var multiline by remember { mutableStateOf("fun main() {\n    println(\"AI Agent\")\n}") }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AppTextField(
                value = text,
                onValueChange = { text = it },
                label = "Project Goal",
                placeholder = "Enter goal...",
                helperText = "Natural language prompt for the agent"
            )

            SearchTextField(
                query = search,
                onQueryChange = { search = it },
                placeholder = "Search files, symbols, commands..."
            )

            PasswordTextField(
                value = password,
                onValueChange = { password = it },
                label = "API Authentication Key"
            )

            MultilineTextField(
                value = multiline,
                onValueChange = { multiline = it },
                label = "Instructions",
                maxLength = 200,
                showCounter = true
            )

            AppTextField(
                value = "Invalid token",
                onValueChange = {},
                label = "Validation Status",
                errorMessage = "Failed to verify workspace credentials",
                isError = true
            )
        }
    }
}
