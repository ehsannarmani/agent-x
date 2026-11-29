package io.github.ehsannarmani.agentx.presentation.onboarding.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class OnboardingPatternStyle {
    WELCOME,
    SUBTLE_CORNER,
    COMPLETION
}

@Composable
fun OnboardingBackgroundPattern(
    style: OnboardingPatternStyle,
    modifier: Modifier = Modifier,
    focalCenter: Offset? = null
) {
    val primaryColor = AppTheme.colors.primary
    val primaryLightColor = AppTheme.colors.primaryLight
    val accentCyan = AppTheme.colors.accentCyan
    val successColor = AppTheme.colors.success
    val gridDotColor = AppTheme.colors.textTertiary
    val isDark = AppTheme.colors.isDark
    val layoutDirection = LocalLayoutDirection.current

    val animateOrbit = style == OnboardingPatternStyle.WELCOME || style == OnboardingPatternStyle.COMPLETION
    val infiniteTransition = rememberInfiniteTransition(label = "onboarding_pattern_${style.name}")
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
        when (style) {
            OnboardingPatternStyle.WELCOME -> {
                val center = focalCenter ?: Offset(size.width * 0.5f, size.height * 0.34f)
                drawArchitecturalDotGrid(
                    center = center,
                    maxFadeRadius = size.minDimension * 0.78f,
                    dotColor = gridDotColor,
                    accentColor = primaryColor,
                    secondarySparkColor = null,
                    dotMaxAlpha = if (isDark) 0.22f else 0.16f,
                    crossMaxAlpha = if (isDark) 0.26f else 0.22f
                )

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

                if (animateOrbit) {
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

            OnboardingPatternStyle.SUBTLE_CORNER -> {
                val cornerX = if (layoutDirection == LayoutDirection.Rtl) size.width * 0.12f else size.width * 0.88f
                val corner = focalCenter ?: Offset(cornerX, size.height * 0.06f)
                drawArchitecturalDotGrid(
                    center = corner,
                    maxFadeRadius = size.minDimension * 0.75f,
                    dotColor = gridDotColor,
                    accentColor = primaryColor,
                    secondarySparkColor = null,
                    dotMaxAlpha = if (isDark) 0.15f else 0.11f,
                    crossMaxAlpha = if (isDark) 0.18f else 0.14f
                )

                val glowRadius = size.minDimension * 0.62f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = if (isDark) 0.11f else 0.06f),
                            accentCyan.copy(alpha = if (isDark) 0.04f else 0.02f),
                            Color.Transparent
                        ),
                        center = corner,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = corner
                )

                val ringStroke = 0.75.dp.toPx()
                drawCircle(
                    color = primaryLightColor.copy(alpha = if (isDark) 0.08f else 0.07f),
                    radius = 104.dp.toPx(),
                    center = corner,
                    style = Stroke(width = ringStroke)
                )
                drawCircle(
                    color = primaryColor.copy(alpha = if (isDark) 0.05f else 0.04f),
                    radius = 168.dp.toPx(),
                    center = corner,
                    style = Stroke(width = ringStroke)
                )
            }

            OnboardingPatternStyle.COMPLETION -> {
                val center = focalCenter ?: Offset(size.width * 0.22f, size.height * 0.12f)
                drawArchitecturalDotGrid(
                    center = center,
                    maxFadeRadius = size.minDimension * 0.85f,
                    dotColor = gridDotColor,
                    accentColor = successColor,
                    secondarySparkColor = accentCyan,
                    dotMaxAlpha = if (isDark) 0.19f else 0.14f,
                    crossMaxAlpha = if (isDark) 0.24f else 0.19f
                )

                val glowRadius = size.minDimension * 0.7f * pulse
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            successColor.copy(alpha = if (isDark) 0.18f else 0.11f),
                            primaryColor.copy(alpha = if (isDark) 0.07f else 0.04f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = center
                )

                val ringStroke = 0.85.dp.toPx()
                val ring1 = 54.dp.toPx() * (0.96f + 0.04f * pulse)
                val ring2 = 96.dp.toPx()
                val ring3 = 148.dp.toPx()

                drawCircle(
                    color = successColor.copy(alpha = if (isDark) 0.18f else 0.14f),
                    radius = ring1,
                    center = center,
                    style = Stroke(width = ringStroke)
                )
                drawCircle(
                    color = successColor.copy(alpha = if (isDark) 0.10f else 0.08f),
                    radius = ring2,
                    center = center,
                    style = Stroke(width = ringStroke)
                )
                drawCircle(
                    color = accentCyan.copy(alpha = if (isDark) 0.07f else 0.06f),
                    radius = ring3,
                    center = center,
                    style = Stroke(width = ringStroke)
                )

                val node1 = Offset(
                    x = center.x + ring2 * cos(orbitAngle * 0.9f),
                    y = center.y + ring2 * sin(orbitAngle * 0.9f)
                )
                val node2 = Offset(
                    x = center.x + ring3 * cos(-orbitAngle * 0.7f + 2.1f),
                    y = center.y + ring3 * sin(-orbitAngle * 0.7f + 2.1f)
                )
                drawCircle(
                    color = successColor.copy(alpha = 0.65f),
                    radius = 2.4.dp.toPx(),
                    center = node1
                )
                drawCircle(
                    color = accentCyan.copy(alpha = 0.5f),
                    radius = 2.dp.toPx(),
                    center = node2
                )
            }
        }
    }
}

private fun DrawScope.drawArchitecturalDotGrid(
    center: Offset,
    maxFadeRadius: Float,
    dotColor: Color,
    accentColor: Color,
    secondarySparkColor: Color?,
    dotMaxAlpha: Float,
    crossMaxAlpha: Float,
    spacing: Dp = 24.dp
) {
    val spacingPx = spacing.toPx()
    val dotRadius = 1.1.dp.toPx()
    val crossArm = 2.6.dp.toPx()
    val diamondRadius = 2.8.dp.toPx()
    val strokeWidth = 0.9.dp.toPx()

    val cols = (size.width / spacingPx).toInt() + 1
    val rows = (size.height / spacingPx).toInt() + 1
    val startX = (size.width - (cols - 1) * spacingPx) * 0.5f
    val startY = (size.height - (rows - 1) * spacingPx) * 0.5f

    for (row in 0 until rows) {
        val y = startY + row * spacingPx
        for (col in 0 until cols) {
            val x = startX + col * spacingPx
            val dist = hypot(x - center.x, y - center.y)
            val normalized = (1f - (dist / maxFadeRadius)).coerceIn(0f, 1f)
            val falloff = normalized * normalized
            if (falloff <= 0.01f) continue

            val isCrosshair = (row % 4 == 0) && (col % 4 == 0)
            val isDiamondSpark = secondarySparkColor != null && (row % 6 == 2) && (col % 6 == 3)

            when {
                isCrosshair -> {
                    val alpha = crossMaxAlpha * falloff
                    drawLine(
                        color = accentColor.copy(alpha = alpha),
                        start = Offset(x - crossArm, y),
                        end = Offset(x + crossArm, y),
                        strokeWidth = strokeWidth
                    )
                    drawLine(
                        color = accentColor.copy(alpha = alpha),
                        start = Offset(x, y - crossArm),
                        end = Offset(x, y + crossArm),
                        strokeWidth = strokeWidth
                    )
                }

                isDiamondSpark && secondarySparkColor != null -> {
                    val alpha = crossMaxAlpha * falloff
                    val path = Path().apply {
                        moveTo(x, y - diamondRadius)
                        lineTo(x + diamondRadius, y)
                        lineTo(x, y + diamondRadius)
                        lineTo(x - diamondRadius, y)
                        close()
                    }
                    drawPath(
                        path = path,
                        color = secondarySparkColor.copy(alpha = alpha),
                        style = Stroke(width = strokeWidth)
                    )
                }

                else -> {
                    drawCircle(
                        color = dotColor.copy(alpha = dotMaxAlpha * falloff),
                        radius = dotRadius,
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}
