package io.github.ehsannarmani.agentx.core.designsystem.dimensions

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Consistent 4dp-based spacing scale for harmonious layout and negative space.
 */
@Immutable
data class AppSpacing(
    // Centralized screen/page horizontal padding token
    val screenHorizontal: Dp = 24.dp,

    val xxs: Dp = 2.dp,
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 20.dp,
    val xxl: Dp = 24.dp,
    val section: Dp = 32.dp,
    val sp40: Dp = 40.dp,
    val sp48: Dp = 48.dp,
    val sp64: Dp = 64.dp
)
