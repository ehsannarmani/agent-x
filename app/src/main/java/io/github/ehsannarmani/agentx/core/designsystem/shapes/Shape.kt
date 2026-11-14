package io.github.ehsannarmani.agentx.core.designsystem.shapes

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

/**
 * Shape tokens for refined, modern corner radii (consistent 6dp, 9dp, 12dp, 16dp, 20dp, 24dp).
 */
@Immutable
data class AppShapes(
    val extraSmall: CornerBasedShape = RoundedCornerShape(6.dp),
    val small: CornerBasedShape = RoundedCornerShape(9.dp),
    val medium: CornerBasedShape = RoundedCornerShape(12.dp),
    val large: CornerBasedShape = RoundedCornerShape(16.dp),
    val extraLarge: CornerBasedShape = RoundedCornerShape(20.dp),
    val dialog: CornerBasedShape = RoundedCornerShape(24.dp)
)

fun AppShapes.toMaterial3Shapes(): Shapes {
    return Shapes(
        extraSmall = extraSmall,
        small = small,
        medium = medium,
        large = large,
        extraLarge = extraLarge
    )
}
