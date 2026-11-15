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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.PrimaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.FileTypeIcon
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.IndicatorState
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.InlineCode
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.StatusIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.TerminalLine
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppCard
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme

@Composable
fun WelcomeStep(
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = AppTheme.spacing.lg, vertical = AppTheme.spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Spacer(modifier = Modifier.height(AppTheme.spacing.md))

            // Abstract Technical Visual Banner
            TechnicalBannerGraphic(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppTheme.spacing.xs)
            )

            Spacer(modifier = Modifier.height(AppTheme.spacing.xl))

            // Title & Description
            Text(
                text = stringResource(R.string.onboarding_welcome_title),
                style = AppTheme.typography.headlineLarge,
                color = AppTheme.colors.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(AppTheme.spacing.sm))

            Text(
                text = stringResource(R.string.onboarding_welcome_desc),
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = AppTheme.spacing.sm)
            )

            Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

            // Capabilities Highlights
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                StatusBadge(text = stringResource(R.string.onboarding_badge_private_endpoints), type = StatusType.Accent)
                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                StatusBadge(text = stringResource(R.string.onboarding_badge_keystore_encrypted), type = StatusType.Success)
                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                StatusBadge(text = stringResource(R.string.onboarding_badge_auto_discovery), type = StatusType.Info)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AppTheme.spacing.md)
        ) {
            PrimaryButton(
                text = stringResource(R.string.onboarding_get_started),
                onClick = onContinue,
                fullWidth = true,
                leadingIcon = AppIcons.Terminal,
                trailingIcon = AppIcons.ArrowRight
            )
        }
    }
}

@Composable
private fun TechnicalBannerGraphic(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AppTheme.shapes.large,
        color = AppTheme.colors.surfaceElevated,
        border = BorderStroke(
            AppTheme.dimensions.borderThin,
            Brush.linearGradient(
                listOf(
                    AppTheme.colors.borderSubtle,
                    AppTheme.colors.primary.copy(alpha = 0.4f),
                    AppTheme.colors.accentCyan.copy(alpha = 0.2f),
                    AppTheme.colors.borderSubtle
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
        ) {
            // Simulated Window Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AppTheme.colors.error.copy(alpha = 0.8f)))
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AppTheme.colors.warning.copy(alpha = 0.8f)))
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AppTheme.colors.success.copy(alpha = 0.8f)))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusIndicator(state = IndicatorState.Technical, size = 6.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "provider://openai-compatible",
                        style = AppTheme.typography.technicalMetadata,
                        color = AppTheme.colors.textTertiary
                    )
                }
            }

            // Command Line Demo Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppTheme.colors.terminalBackground, AppTheme.shapes.small)
                    .padding(AppTheme.spacing.md)
            ) {
                TerminalLine(
                    text = "ai-agent init --provider custom",
                    isCommand = true,
                    timestamp = "00:01"
                )
                TerminalLine(
                    text = "Resolving models from configured endpoint...",
                    timestamp = "00:02"
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    StatusIndicator(state = IndicatorState.Ready, size = 8.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Endpoint ready for developer agent tasks",
                        style = AppTheme.typography.terminalOutput,
                        color = AppTheme.colors.success
                    )
                }
            }

            // Supported Technologies Preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FileTypeIcon(extension = "kt")
                    Spacer(modifier = Modifier.width(6.dp))
                    FileTypeIcon(extension = "json")
                    Spacer(modifier = Modifier.width(6.dp))
                    FileTypeIcon(extension = "gradle")
                }

                InlineCode(code = "GET /v1/models")
            }
        }
    }
}

@ThemePreviews
@Composable
fun WelcomeStepPreview() {
    AppTheme {
        Surface(color = AppTheme.colors.background) {
            WelcomeStep(onContinue = {})
        }
    }
}
