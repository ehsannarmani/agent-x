package io.github.ehsannarmani.agentx.presentation.onboarding.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.InlineCode
import io.github.ehsannarmani.agentx.core.designsystem.components.inputs.AppTextField
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppCard
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.SectionHeader
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.presentation.onboarding.components.OnboardingBackgroundPattern
import io.github.ehsannarmani.agentx.presentation.onboarding.components.OnboardingPatternStyle

@Composable
fun ProviderConfigStep(
    providerName: String,
    onProviderNameChange: (String) -> Unit,
    nameError: String?,
    baseUrl: String,
    onBaseUrlChange: (String) -> Unit,
    baseUrlError: String?,
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    apiKeyError: String?,
    isApiKeyVisible: Boolean,
    onToggleApiKeyVisibility: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.colors.background)
    ) {
        OnboardingBackgroundPattern(
            style = OnboardingPatternStyle.SUBTLE_CORNER,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppTheme.spacing.screenHorizontal, vertical = AppTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.lg)
        ) {
        SectionHeader(
            title = stringResource(R.string.onboarding_provider_config_title),
            subtitle = stringResource(R.string.onboarding_provider_config_subtitle)
        )

        // Informational Note Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = AppTheme.shapes.small,
            color = AppTheme.colors.surfaceElevated,
            border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.borderSubtle)
        ) {
            Row(
                modifier = Modifier.padding(AppTheme.spacing.md),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = AppIcons.Info,
                    contentDescription = null,
                    modifier = Modifier.size(AppTheme.dimensions.iconSm),
                    tint = AppTheme.colors.primaryLight
                )
                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                Text(
                    text = stringResource(R.string.onboarding_provider_compat_note),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
        }

        // Provider Name Field
        AppTextField(
            value = providerName,
            onValueChange = onProviderNameChange,
            label = stringResource(R.string.onboarding_provider_name_label),
            placeholder = stringResource(R.string.onboarding_provider_name_placeholder),
            errorMessage = nameError,
            helperText = stringResource(R.string.onboarding_provider_name_helper),
            leadingIcon = AppIcons.Settings,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next
            )
        )

        // API Base URL Field
        AppTextField(
            value = baseUrl,
            onValueChange = onBaseUrlChange,
            label = stringResource(R.string.onboarding_base_url_label),
            placeholder = stringResource(R.string.settings_field_base_url_placeholder),
            errorMessage = baseUrlError,
            helperText = stringResource(R.string.onboarding_base_url_helper),
            leadingIcon = AppIcons.Command,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Next
            )
        )

        // API Key Field
        AppTextField(
            value = apiKey,
            onValueChange = onApiKeyChange,
            label = stringResource(R.string.settings_field_api_key_optional),
            placeholder = stringResource(R.string.settings_field_api_key_placeholder),
            errorMessage = apiKeyError,
            helperText = stringResource(R.string.settings_field_api_key_helper),
            leadingIcon = AppIcons.Code,
            visualTransformation = if (isApiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(
                    icon = if (isApiKeyVisible) AppIcons.EyeOff else AppIcons.Eye,
                    contentDescription = if (isApiKeyVisible) stringResource(R.string.settings_desc_hide_key) else stringResource(R.string.settings_desc_show_key),
                    onClick = onToggleApiKeyVisibility,
                    size = 28.dp,
                    iconSize = AppTheme.dimensions.iconSm
                )
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            )
        )

        // Endpoint construction preview
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.onboarding_discovery_target),
                    style = AppTheme.typography.overline,
                    color = AppTheme.colors.primary
                )
                Text(
                    text = if (baseUrl.isNotBlank()) "${baseUrl.trim().trimEnd('/')}/models" else "https://.../models",
                    style = AppTheme.typography.filePath,
                    color = AppTheme.colors.textPrimary
                )
            }
        }
        }
    }
}

@ThemePreviews
@Composable
fun ProviderConfigStepPreview() {
    AppTheme {
        Surface(color = AppTheme.colors.background) {
            ProviderConfigStep(
                providerName = "OpenRouter",
                onProviderNameChange = {},
                nameError = null,
                baseUrl = "https://openrouter.ai/api/v1",
                onBaseUrlChange = {},
                baseUrlError = null,
                apiKey = "sk-or-v1-abc1234567890",
                onApiKeyChange = {},
                apiKeyError = null,
                isApiKeyVisible = false,
                onToggleApiKeyVisibility = {}
            )
        }
    }
}
