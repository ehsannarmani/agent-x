package com.example.aiagent.core.designsystem.components.buttons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.aiagent.core.designsystem.icons.AppIcons
import com.example.aiagent.core.designsystem.preview.ThemePreviews
import com.example.aiagent.core.designsystem.theme.AppTheme

@ThemePreviews
@Composable
fun ButtonsPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(text = "Primary", onClick = {})
                PrimaryButton(text = "Loading", onClick = {}, isLoading = true)
                PrimaryButton(text = "Disabled", onClick = {}, enabled = false)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(text = "Secondary", onClick = {}, leadingIcon = AppIcons.Terminal)
                OutlinedButton(text = "Outlined", onClick = {})
                DestructiveButton(text = "Delete", onClick = {}, leadingIcon = AppIcons.Trash)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(text = "Text Action", onClick = {})
                IconButton(icon = AppIcons.Settings, contentDescription = "Settings", onClick = {})
                TonalIconButton(icon = AppIcons.Copy, contentDescription = "Copy", onClick = {})
            }

            PrimaryButton(
                text = "Full Width Action",
                onClick = {},
                fullWidth = true,
                leadingIcon = AppIcons.Play,
                trailingIcon = AppIcons.ArrowRight
            )
        }
    }
}
