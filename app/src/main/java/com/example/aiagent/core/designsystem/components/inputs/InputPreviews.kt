package com.example.aiagent.core.designsystem.components.inputs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.aiagent.core.designsystem.preview.ThemePreviews
import com.example.aiagent.core.designsystem.theme.AppTheme

@ThemePreviews
@Composable
fun InputsPreview() {
    AppTheme {
        var text by remember { mutableStateOf("Build project workspace") }
        var search by remember { mutableStateOf("find . -name '*.kt'") }
        var password by remember { mutableStateOf("secret_key_123") }
        var multiline by remember { mutableStateOf("fun main() {\n    println(\"AI Agent\")\n}") }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AppTextField(
                value = text,
                onValueChange = { text = it },
                label = "Project Goal",
                placeholder = "Enter goal...",
                helperText = "Natural language prompt for the agent"
            )

            SearchTextField(
                query = search,
                onQueryChange = { search = it },
                placeholder = "Search files, symbols, commands..."
            )

            PasswordTextField(
                value = password,
                onValueChange = { password = it },
                label = "API Authentication Key"
            )

            MultilineTextField(
                value = multiline,
                onValueChange = { multiline = it },
                label = "Instructions",
                maxLength = 200,
                showCounter = true
            )

            AppTextField(
                value = "Invalid token",
                onValueChange = {},
                label = "Validation Status",
                errorMessage = "Failed to verify workspace credentials",
                isError = true
            )
        }
    }
}
