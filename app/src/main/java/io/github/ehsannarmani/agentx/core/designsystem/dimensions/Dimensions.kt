package io.github.ehsannarmani.agentx.core.designsystem.dimensions

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Standardized component dimensions, icon sizes, and borders.
 */
@Immutable
data class AppDimensions(
    // Icon Sizes
    val iconXs: Dp = 12.dp,
    val iconSm: Dp = 16.dp,
    val iconMd: Dp = 20.dp,
    val iconLg: Dp = 24.dp,
    val iconXl: Dp = 32.dp,

    // Button Heights
    val buttonHeightSm: Dp = 32.dp,
    val buttonHeightMd: Dp = 40.dp,
    val buttonHeightLg: Dp = 48.dp,

    // Input Dimensions
    val inputHeight: Dp = 44.dp,
    val inputSearchHeight: Dp = 40.dp,
    val inputMultilineMinHeight: Dp = 88.dp,

    // Interactive Tap Targets
    val minTouchTarget: Dp = 48.dp,

    // Borders
    val borderThin: Dp = 1.dp,
    val borderMedium: Dp = 1.5.dp,
    val borderThick: Dp = 2.dp,

    // Indicators & Dots
    val indicatorDotSize: Dp = 8.dp,
    val indicatorBadgeHeight: Dp = 22.dp
)

val DefaultAppDimensions = AppDimensions()
