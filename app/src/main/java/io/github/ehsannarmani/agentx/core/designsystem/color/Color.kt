package io.github.ehsannarmani.agentx.core.designsystem.color

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// ============================================================================
// Primary Brand & Semantic Palette — Graphite & Electric Blue
// ============================================================================
val BrandPrimary = Color(0xFF3B82F6)       // Electric Blue (Primary actions, active states)
val BrandPrimaryDark = Color(0xFF2563EB)   // Pressed / darker emphasis
val BrandPrimaryLight = Color(0xFF60A5FA)  // Primary Hover / focused states
val BrandSecondary = Color(0xFF475569)     // Slate secondary brand accent
val BrandAccentCyan = Color(0xFF38BDF8)    // Electric Sky highlight

val SemanticSuccess = Color(0xFF22C55E)    // Success operations
val SemanticWarning = Color(0xFFF59E0B)    // Amber warning
val SemanticError = Color(0xFFEF4444)      // Errors and destructive states
val SemanticInfo = Color(0xFF3B82F6)       // Electric Blue info

// Additional Technical & Neutral Tokens
val TerminalBlack = Color(0xFF07080D)
val PureWhite = Color(0xFFFFFFFF)
val PureBlack = Color(0xFF000000)

// ============================================================================
// Dark Theme Raw Palette (Graphite & Electric Blue Primary)
// ============================================================================
val DarkBackground = Color(0xFF101418)         // Main application background
val DarkBackgroundElevated = Color(0xFF151B22) // Elevated backdrops
val DarkSurface = Color(0xFF1A222B)            // Cards, panels, navigation surfaces
val DarkSurfaceElevated = Color(0xFF222D38)    // Dialogs, sheets, elevated components
val DarkSurfaceVariant = Color(0xFF1E2833)     // Subtle secondary surfaces, chips
val DarkBorder = Color(0xFF2B3540)             // Dividers and component borders
val DarkBorderSubtle = Color(0xFF232D37)       // Subtle component outlines
val DarkTextPrimary = Color(0xFFE8EDF2)        // Main text
val DarkTextSecondary = Color(0xFF8996A5)      // Secondary labels and descriptions
val DarkTextTertiary = Color(0xFF5C6B7A)       // Muted metadata & technical captions
val DarkDisabled = Color(0xFF333E4C)

// ============================================================================
// Light Theme Raw Palette (Adapted Developer Tool Aesthetic)
// ============================================================================
val LightBackground = Color(0xFFF4F6F8)
val LightBackgroundElevated = Color(0xFFFFFFFF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFF9FAFB)
val LightSurfaceVariant = Color(0xFFEAEEF3)
val LightBorder = Color(0xFFCBD5E1)
val LightBorderSubtle = Color(0xFFE2E8F0)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)
val LightTextTertiary = Color(0xFF64748B)
val LightDisabled = Color(0xFF94A3B8)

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
    codeBackground = Color(0xFF0C1014),
    codeBorder = DarkBorder,
    terminalBackground = TerminalBlack,
    isDark = true
)

val LightAppColors = AppColors(
    primary = BrandPrimary,
    primaryDark = BrandPrimaryDark,
    primaryLight = BrandPrimaryLight,
    secondary = BrandSecondary,
    accentCyan = Color(0xFF0284C7),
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
    codeBackground = Color(0xFFEEF2F6),
    codeBorder = LightBorder,
    terminalBackground = Color(0xFF131722),
    isDark = false
)
