package io.github.ehsannarmani.agentx.presentation.onboarding.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.PrimaryButton
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.presentation.onboarding.components.OnboardingBackgroundPattern
import io.github.ehsannarmani.agentx.presentation.onboarding.components.OnboardingPatternStyle

@Composable
fun WelcomeStep(
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    var containerPositionInRoot by remember { mutableStateOf(Offset.Zero) }
    var emblemCenter by remember { mutableStateOf<Offset?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.colors.background)
            .onGloballyPositioned { coords ->
                containerPositionInRoot = coords.positionInRoot()
            }
    ) {
        OnboardingBackgroundPattern(
            style = OnboardingPatternStyle.WELCOME,
            focalCenter = emblemCenter,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = AppTheme.spacing.screenHorizontal, vertical = AppTheme.spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                WelcomeHeroEmblem(
                    modifier = Modifier.onGloballyPositioned { coords ->
                        val topLeft = coords.positionInRoot() - containerPositionInRoot
                        emblemCenter = Offset(
                            x = topLeft.x + coords.size.width * 0.5f,
                            y = topLeft.y + coords.size.height * 0.5f
                        )
                    }
                )

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    style = AppTheme.typography.overline.copy(
                        letterSpacing = 2.4.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = AppTheme.colors.primaryLight
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.onboarding_welcome_title),
                    style = AppTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = AppTheme.colors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.onboarding_welcome_desc),
                    style = AppTheme.typography.bodyMedium.copy(
                        lineHeight = 22.sp
                    ),
                    color = AppTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.md)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = AppTheme.spacing.md)
            ) {
                PrimaryButton(
                    text = stringResource(R.string.onboarding_get_started),
                    onClick = onContinue,
                    fullWidth = true,
                    trailingIcon = AppIcons.ArrowRight
                )
            }
        }
    }
}

@Composable
private fun WelcomeHeroEmblem(modifier: Modifier = Modifier) {
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            AppTheme.colors.primary.copy(alpha = 0.55f),
            AppTheme.colors.accentCyan.copy(alpha = 0.25f),
            AppTheme.colors.border.copy(alpha = 0.6f)
        )
    )

    Surface(
        modifier = modifier.size(84.dp),
        shape = RoundedCornerShape(24.dp),
        color = AppTheme.colors.surfaceElevated,
        border = BorderStroke(1.2.dp, borderBrush),
        shadowElevation = if (AppTheme.colors.isDark) 0.dp else 6.dp
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            AppTheme.colors.primary.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Icon(
                imageVector = AppIcons.Terminal,
                contentDescription = null,
                tint = AppTheme.colors.primaryLight,
                modifier = Modifier.size(36.dp)
            )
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
