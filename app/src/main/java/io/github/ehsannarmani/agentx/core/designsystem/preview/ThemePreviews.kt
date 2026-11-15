package io.github.ehsannarmani.agentx.core.designsystem.preview

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview

/**
 * Multi-preview annotation providing both Light and Dark theme renderings.
 */
@Preview(
    name = "Light Theme",
    group = "Themes",
    showBackground = true,
    backgroundColor = 0xFFF4F6F8,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Preview(
    name = "Dark Theme",
    group = "Themes",
    showBackground = true,
    backgroundColor = 0xFF101418,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
annotation class ThemePreviews
