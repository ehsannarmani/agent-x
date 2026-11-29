package io.github.ehsannarmani.agentx.presentation.onboarding.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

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
        WelcomeBackgroundPattern(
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

@Composable
private fun WelcomeBackgroundPattern(
    focalCenter: Offset?,
    modifier: Modifier = Modifier
) {
    val primaryColor = AppTheme.colors.primary
    val primaryLightColor = AppTheme.colors.primaryLight
    val accentCyan = AppTheme.colors.accentCyan
    val gridDotColor = AppTheme.colors.textTertiary
    val isDark = AppTheme.colors.isDark

    val infiniteTransition = rememberInfiniteTransition(label = "welcome_pattern_orbit")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    Canvas(modifier = modifier) {
        val center = focalCenter ?: Offset(size.width * 0.5f, size.height * 0.34f)
        val maxFadeRadius = size.minDimension * 0.78f

        // 1. Subtle architectural dot-matrix & macro crosshairs fading away from focal center
        val spacing = 24.dp.toPx()
        val dotRadius = 1.1.dp.toPx()
        val crossArm = 2.6.dp.toPx()
        val strokeWidth = 0.9.dp.toPx()

        val cols = (size.width / spacing).toInt() + 1
        val rows = (size.height / spacing).toInt() + 1
        val startX = (size.width - (cols - 1) * spacing) * 0.5f
        val startY = (size.height - (rows - 1) * spacing) * 0.5f

        for (row in 0 until rows) {
            val y = startY + row * spacing
            for (col in 0 until cols) {
                val x = startX + col * spacing
                val dist = hypot(x - center.x, y - center.y)
                val normalized = (1f - (dist / maxFadeRadius)).coerceIn(0f, 1f)
                val falloff = normalized * normalized
                if (falloff <= 0.01f) continue

                val isCrosshair = (row % 4 == 0) && (col % 4 == 0)
                if (isCrosshair) {
                    val crossAlpha = (if (isDark) 0.26f else 0.22f) * falloff
                    drawLine(
                        color = primaryColor.copy(alpha = crossAlpha),
                        start = Offset(x - crossArm, y),
                        end = Offset(x + crossArm, y),
                        strokeWidth = strokeWidth
                    )
                    drawLine(
                        color = primaryColor.copy(alpha = crossAlpha),
                        start = Offset(x, y - crossArm),
                        end = Offset(x, y + crossArm),
                        strokeWidth = strokeWidth
                    )
                } else {
                    val dotAlpha = (if (isDark) 0.22f else 0.16f) * falloff
                    drawCircle(
                        color = gridDotColor.copy(alpha = dotAlpha),
                        radius = dotRadius,
                        center = Offset(x, y)
                    )
                }
            }
        }

        // 2. Soft radial ambient glow behind hero emblem
        val glowRadius = size.minDimension * 0.65f * pulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = if (isDark) 0.18f else 0.10f),
                    accentCyan.copy(alpha = if (isDark) 0.06f else 0.04f),
                    Color.Transparent
                ),
                center = center,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = center
        )

        // 3. Thin concentric orbital rings & orbiting nodes
        val innerRingRadius = 86.dp.toPx()
        val outerRingRadius = 136.dp.toPx()
        val ringStroke = 0.8.dp.toPx()

        drawCircle(
            color = primaryLightColor.copy(alpha = if (isDark) 0.14f else 0.12f),
            radius = innerRingRadius,
            center = center,
            style = Stroke(width = ringStroke)
        )
        drawCircle(
            color = primaryColor.copy(alpha = if (isDark) 0.09f else 0.08f),
            radius = outerRingRadius,
            center = center,
            style = Stroke(width = ringStroke)
        )

        val node1 = Offset(
            x = center.x + outerRingRadius * cos(orbitAngle),
            y = center.y + outerRingRadius * sin(orbitAngle)
        )
        val node2 = Offset(
            x = center.x + innerRingRadius * cos(-orbitAngle * 1.4f + 1.2f),
            y = center.y + innerRingRadius * sin(-orbitAngle * 1.4f + 1.2f)
        )
        drawCircle(
            color = accentCyan.copy(alpha = 0.55f),
            radius = 2.5.dp.toPx(),
            center = node1
        )
        drawCircle(
            color = primaryLightColor.copy(alpha = 0.6f),
            radius = 2.dp.toPx(),
            center = node2
        )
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
