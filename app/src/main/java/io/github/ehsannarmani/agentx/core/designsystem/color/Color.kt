package io.github.ehsannarmani.agentx.core.designsystem.color

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// ============================================================================
// Primary Brand & Semantic Palette
// ============================================================================
val BrandPrimary = Color(0xFF6366F1)       // Main brand indigo
val BrandPrimaryDark = Color(0xFF4F46E5)   // Pressed / stronger emphasis
val BrandPrimaryLight = Color(0xFF818CF8)  // Light indigo accent
val BrandSecondary = Color(0xFF8B5CF6)     // Secondary violet brand accent
val BrandAccentCyan = Color(0xFF22D3EE)    // Technical highlight cyan

val SemanticSuccess = Color(0xFF10B981)    // Emerald success
val SemanticWarning = Color(0xFFF59E0B)    // Amber warning
val SemanticError = Color(0xFFEF4444)      // Rose error
val SemanticInfo = Color(0xFF3B82F6)       // Blue info

// Additional Technical & Neutral Tokens
val TerminalBlack = Color(0xFF07080D)
val PureWhite = Color(0xFFFFFFFF)
val PureBlack = Color(0xFF000000)

// ============================================================================
// Dark Theme Raw Palette (Primary Visual Reference)
// ============================================================================
val DarkBackground = Color(0xFF0B0D14)
val DarkBackgroundElevated = Color(0xFF10131D)
val DarkSurface = Color(0xFF151925)
val DarkSurfaceElevated = Color(0xFF1B2130)
val DarkSurfaceVariant = Color(0xFF222A3A)
val DarkBorder = Color(0xFF293246)
val DarkBorderSubtle = Color(0xFF1D2533)
val DarkTextPrimary = Color(0xFFF1F5F9)
val DarkTextSecondary = Color(0xFFA1AABD)
val DarkTextTertiary = Color(0xFF6F7B91)
val DarkDisabled = Color(0xFF4B5568)

// ============================================================================
// Light Theme Raw Palette
// ============================================================================
val LightBackground = Color(0xFFF7F8FC)
val LightBackgroundElevated = Color(0xFFFFFFFF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEEF1F8)
val LightBorder = Color(0xFFE2E6EF)
val LightBorderSubtle = Color(0xFFEDF0F5)
val LightTextPrimary = Color(0xFF171B2A)
val LightTextSecondary = Color(0xFF555E73)
val LightTextTertiary = Color(0xFF8790A3)
val LightDisabled = Color(0xFFB6BECC)

// ============================================================================
// Semantic Design Tokens Model
// ============================================================================
@Immutable
data class AppColors(
    val primary: Color,
    val primaryDark: Color,
    val primaryLight: Color,
    val secondary: Color,
    val accentCyan: Color,
    val background: Color,
    val backgroundElevated: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceVariant: Color,
    val border: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val disabled: Color,
    val onDisabled: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val info: Color,
    val codeBackground: Color,
    val codeBorder: Color,
    val terminalBackground: Color,
    val isDark: Boolean
)

val DarkAppColors = AppColors(
    primary = BrandPrimary,
    primaryDark = BrandPrimaryDark,
    primaryLight = BrandPrimaryLight,
    secondary = BrandSecondary,
    accentCyan = BrandAccentCyan,
    background = DarkBackground,
    backgroundElevated = DarkBackgroundElevated,
    surface = DarkSurface,
    surfaceElevated = DarkSurfaceElevated,
    surfaceVariant = DarkSurfaceVariant,
    border = DarkBorder,
    borderSubtle = DarkBorderSubtle,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textTertiary = DarkTextTertiary,
    disabled = DarkDisabled,
    onDisabled = DarkTextTertiary,
    success = SemanticSuccess,
    warning = SemanticWarning,
    error = SemanticError,
    info = SemanticInfo,
    codeBackground = Color(0xFF0F131E),
    codeBorder = DarkBorderSubtle,
    terminalBackground = TerminalBlack,
    isDark = true
)

val LightAppColors = AppColors(
    primary = BrandPrimary,
    primaryDark = BrandPrimaryDark,
    primaryLight = BrandPrimaryLight,
    secondary = BrandSecondary,
    accentCyan = Color(0xFF0891B2), // Adjusted for light background contrast
    background = LightBackground,
    backgroundElevated = LightBackgroundElevated,
    surface = LightSurface,
    surfaceElevated = LightSurfaceElevated,
    surfaceVariant = LightSurfaceVariant,
    border = LightBorder,
    borderSubtle = LightBorderSubtle,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textTertiary = LightTextTertiary,
    disabled = LightDisabled,
    onDisabled = LightTextTertiary,
    success = SemanticSuccess,
    warning = SemanticWarning,
    error = SemanticError,
    info = SemanticInfo,
    codeBackground = Color(0xFFF1F4FA),
    codeBorder = LightBorder,
    terminalBackground = Color(0xFF131722),
    isDark = false
)
