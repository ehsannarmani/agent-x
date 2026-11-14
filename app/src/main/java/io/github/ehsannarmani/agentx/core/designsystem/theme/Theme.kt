package io.github.ehsannarmani.agentx.core.designsystem.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import io.github.ehsannarmani.agentx.core.designsystem.color.AppColors
import io.github.ehsannarmani.agentx.core.designsystem.color.DarkAppColors
import io.github.ehsannarmani.agentx.core.designsystem.color.LightAppColors
import io.github.ehsannarmani.agentx.core.designsystem.dimensions.AppDimensions
import io.github.ehsannarmani.agentx.core.designsystem.dimensions.AppSpacing
import io.github.ehsannarmani.agentx.core.designsystem.dimensions.DefaultAppDimensions
import io.github.ehsannarmani.agentx.core.designsystem.shapes.AppShapes
import io.github.ehsannarmani.agentx.core.designsystem.shapes.toMaterial3Shapes
import io.github.ehsannarmani.agentx.core.designsystem.typography.AppTypography
import io.github.ehsannarmani.agentx.core.designsystem.typography.DefaultAppTypography
import io.github.ehsannarmani.agentx.core.designsystem.typography.toMaterial3Typography

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

val LocalAppColors = staticCompositionLocalOf { DarkAppColors }
val LocalAppTypography = staticCompositionLocalOf { DefaultAppTypography }
val LocalAppShapes = staticCompositionLocalOf { AppShapes() }
val LocalAppSpacing = staticCompositionLocalOf { AppSpacing() }
val LocalAppDimensions = staticCompositionLocalOf { DefaultAppDimensions }

private const val THEME_ANIMATION_DURATION_MS = 250

private val M3DarkColorScheme: ColorScheme = darkColorScheme(
    primary = DarkAppColors.primary,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = DarkAppColors.primaryDark,
    onPrimaryContainer = DarkAppColors.primaryLight,
    secondary = DarkAppColors.secondary,
    onSecondary = Color(0xFFFFFFFF),
    background = DarkAppColors.background,
    onBackground = DarkAppColors.textPrimary,
    surface = DarkAppColors.surface,
    onSurface = DarkAppColors.textPrimary,
    surfaceVariant = DarkAppColors.surfaceVariant,
    onSurfaceVariant = DarkAppColors.textSecondary,
    outline = DarkAppColors.border,
    outlineVariant = DarkAppColors.borderSubtle,
    error = DarkAppColors.error,
    onError = Color(0xFFFFFFFF)
)

private val M3LightColorScheme: ColorScheme = lightColorScheme(
    primary = LightAppColors.primary,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = LightAppColors.primaryLight,
    onPrimaryContainer = LightAppColors.primaryDark,
    secondary = LightAppColors.secondary,
    onSecondary = Color(0xFFFFFFFF),
    background = LightAppColors.background,
    onBackground = LightAppColors.textPrimary,
    surface = LightAppColors.surface,
    onSurface = LightAppColors.textPrimary,
    surfaceVariant = LightAppColors.surfaceVariant,
    onSurfaceVariant = LightAppColors.textSecondary,
    outline = LightAppColors.border,
    outlineVariant = LightAppColors.borderSubtle,
    error = LightAppColors.error,
    onError = Color(0xFFFFFFFF)
)

@Composable
private fun animateColor(
    targetValue: Color,
    animationSpec: AnimationSpec<Color>
): State<Color> {
    return animateColorAsState(
        targetValue = targetValue,
        animationSpec = animationSpec,
        label = "app_theme_color"
    )
}

@Composable
private fun AppColors.animated(animationSpec: AnimationSpec<Color>): AppColors {
    return this.copy(
        primary = animateColor(primary, animationSpec).value,
        primaryDark = animateColor(primaryDark, animationSpec).value,
        primaryLight = animateColor(primaryLight, animationSpec).value,
        secondary = animateColor(secondary, animationSpec).value,
        accentCyan = animateColor(accentCyan, animationSpec).value,
        background = animateColor(background, animationSpec).value,
        backgroundElevated = animateColor(backgroundElevated, animationSpec).value,
        surface = animateColor(surface, animationSpec).value,
        surfaceElevated = animateColor(surfaceElevated, animationSpec).value,
        surfaceVariant = animateColor(surfaceVariant, animationSpec).value,
        border = animateColor(border, animationSpec).value,
        borderSubtle = animateColor(borderSubtle, animationSpec).value,
        textPrimary = animateColor(textPrimary, animationSpec).value,
        textSecondary = animateColor(textSecondary, animationSpec).value,
        textTertiary = animateColor(textTertiary, animationSpec).value,
        disabled = animateColor(disabled, animationSpec).value,
        onDisabled = animateColor(onDisabled, animationSpec).value,
        success = animateColor(success, animationSpec).value,
        warning = animateColor(warning, animationSpec).value,
        error = animateColor(error, animationSpec).value,
        info = animateColor(info, animationSpec).value,
        codeBackground = animateColor(codeBackground, animationSpec).value,
        codeBorder = animateColor(codeBorder, animationSpec).value,
        terminalBackground = animateColor(terminalBackground, animationSpec).value
    )
}

/**
 * Main application theme wrapper.
 * Provides unified semantic tokens across colors, shapes, typography, and spacing.
 */
@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val targetAppColors = if (darkTheme) DarkAppColors else LightAppColors
    val targetM3ColorScheme = if (darkTheme) M3DarkColorScheme else M3LightColorScheme

    val animationSpec: AnimationSpec<Color> = tween(
        durationMillis = THEME_ANIMATION_DURATION_MS,
        easing = FastOutSlowInEasing
    )

    val animatedColors = targetAppColors.animated(animationSpec)
    val shapes = AppShapes()
    val spacing = AppSpacing()
    val dimensions = DefaultAppDimensions
    val typography = DefaultAppTypography

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            window?.let { w ->
                w.statusBarColor = animatedColors.background.toArgb()
                w.navigationBarColor = animatedColors.background.toArgb()
                val controller = WindowCompat.getInsetsController(w, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalAppColors provides animatedColors,
        LocalAppTypography provides typography,
        LocalAppShapes provides shapes,
        LocalAppSpacing provides spacing,
        LocalAppDimensions provides dimensions
    ) {
        MaterialTheme(
            colorScheme = targetM3ColorScheme,
            typography = typography.toMaterial3Typography(),
            shapes = shapes.toMaterial3Shapes(),
            content = content
        )
    }
}

/**
 * Accessor object for application design tokens.
 */
object AppTheme {
    val colors: AppColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current

    val typography: AppTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalAppTypography.current

    val shapes: AppShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalAppShapes.current

    val spacing: AppSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalAppSpacing.current

    val dimensions: AppDimensions
        @Composable
        @ReadOnlyComposable
        get() = LocalAppDimensions.current
}
