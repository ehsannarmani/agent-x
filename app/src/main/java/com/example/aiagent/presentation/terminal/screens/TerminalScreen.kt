package com.example.aiagent.presentation.terminal.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aiagent.core.designsystem.components.buttons.IconButton
import com.example.aiagent.core.designsystem.components.buttons.PrimaryButton
import com.example.aiagent.core.designsystem.components.developer.FileTypeIcon
import com.example.aiagent.core.designsystem.components.developer.IndicatorState
import com.example.aiagent.core.designsystem.components.developer.StatusIndicator
import com.example.aiagent.core.designsystem.components.navigation.AppToolbar
import com.example.aiagent.core.designsystem.components.status.StatusBadge
import com.example.aiagent.core.designsystem.components.status.StatusType
import com.example.aiagent.core.designsystem.components.surfaces.AppDivider
import com.example.aiagent.core.designsystem.icons.AppIcons
import com.example.aiagent.core.designsystem.preview.ThemePreviews
import com.example.aiagent.core.designsystem.theme.AppTheme
import com.example.aiagent.core.linux.manager.RuntimeState
import com.example.aiagent.core.linux.profile.RuntimeProfile
import com.example.aiagent.core.linux.terminal.TerminalKey
import com.example.aiagent.presentation.terminal.model.TerminalIntent
import com.example.aiagent.presentation.terminal.model.TerminalUiState

@Composable
fun TerminalScreen(
    state: TerminalUiState,
    onIntent: (TerminalIntent) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.runtimeState !is RuntimeState.Ready) {
        BootstrapScreen(
            runtimeState = state.runtimeState,
            activeProfile = state.activeProfile,
            onStartInstall = { onIntent(TerminalIntent.StartInstallation(it)) },
            onCancelInstall = { onIntent(TerminalIntent.CancelInstallation) },
            onNavigateBack = onNavigateBack,
            modifier = modifier
        )
        return
    }

    val listState = rememberLazyListState()

    // Auto-scroll to bottom when new transcript lines arrive
    LaunchedEffect(state.transcriptLines.size) {
        if (state.transcriptLines.isNotEmpty()) {
            listState.animateScrollToItem(state.transcriptLines.size - 1)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = AppTheme.colors.background,
        topBar = {
            AppToolbar(
                title = "Linux Terminal",
                navigationIcon = AppIcons.ArrowLeft,
                navigationIconContentDescription = "Back",
                onNavigationClick = onNavigateBack,
                actions = {
                    StatusBadge(
                        text = if (state.isSessionRunning) "Active" else "Exited",
                        type = if (state.isSessionRunning) StatusType.Success else StatusType.Warning
                    )
                    Spacer(modifier = Modifier.width(AppTheme.spacing.xs))
                    IconButton(
                        icon = AppIcons.Trash,
                        contentDescription = "Clear Terminal",
                        onClick = { onIntent(TerminalIntent.ClearTerminal) }
                    )
                    IconButton(
                        icon = AppIcons.Refresh,
                        contentDescription = "Restart Shell",
                        onClick = { onIntent(TerminalIntent.LaunchTerminalSession) }
                    )
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppTheme.colors.surface)
                    .navigationBarsPadding()
            ) {
                AppDivider()

                // Special Keys Toolbar
                if (state.showSpecialKeys) {
                    TerminalAccessoryBar(
                        isCtrlActive = state.isCtrlActive,
                        isAltActive = state.isAltActive,
                        onToggleCtrl = { onIntent(TerminalIntent.ToggleCtrl) },
                        onToggleAlt = { onIntent(TerminalIntent.ToggleAlt) },
                        onSendKey = { onIntent(TerminalIntent.SendSpecialKey(it)) }
                    )
                    AppDivider()
                }

                // Command Input Bar
                TerminalInputBar(
                    input = state.commandInput,
                    onInputChange = { onIntent(TerminalIntent.UpdateCommandInput(it)) },
                    onExecute = { onIntent(TerminalIntent.ExecuteCommand) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF090D12)) // Pure terminal dark slate
        ) {
            if (state.transcriptLines.isEmpty()) {
                TerminalWelcomeBanner(
                    profile = state.activeProfile,
                    modifier = Modifier.padding(AppTheme.spacing.lg)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.sm)
                ) {
                    items(state.transcriptLines) { line ->
                        TerminalLineText(line = line)
                    }
                }
            }
        }
    }
}

@Composable
private fun TerminalLineText(line: String) {
    val cleanLine = stripAnsiControlSequences(line)
    val isPrompt = cleanLine.startsWith("root@") || cleanLine.startsWith("$") || cleanLine.startsWith("#")
    val isError = cleanLine.contains("error", ignoreCase = true) || cleanLine.contains("failed", ignoreCase = true)

    val textColor = when {
        isPrompt -> AppTheme.colors.accentCyan
        isError -> AppTheme.colors.error
        cleanLine.startsWith("[Process") -> AppTheme.colors.textTertiary
        else -> AppTheme.colors.textPrimary
    }

    Text(
        text = cleanLine,
        style = AppTheme.typography.code.copy(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontFamily = FontFamily.Monospace
        ),
        color = textColor,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun TerminalWelcomeBanner(
    profile: RuntimeProfile?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
    ) {
        Text(
            text = "Debian GNU/Linux 12 (Bookworm) [${profile?.linuxArchitecture?.archName ?: "aarch64"}]",
            style = AppTheme.typography.code.copy(fontWeight = FontWeight.Bold),
            color = AppTheme.colors.accentCyan
        )
        Text(
            text = "PRoot simulated root userspace ready. Type Linux shell commands below.",
            style = AppTheme.typography.code,
            color = AppTheme.colors.textSecondary
        )
        Spacer(modifier = Modifier.height(AppTheme.spacing.xs))
        Text(
            text = "Sample commands:\n  uname -m\n  cat /etc/os-release\n  pwd\n  ls -la /\n  apt update",
            style = AppTheme.typography.code,
            color = AppTheme.colors.textTertiary
        )
    }
}

@Composable
private fun TerminalAccessoryBar(
    isCtrlActive: Boolean,
    isAltActive: Boolean,
    onToggleCtrl: () -> Unit,
    onToggleAlt: () -> Unit,
    onSendKey: (TerminalKey) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = AppTheme.spacing.sm, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Modifier: CTRL
        TerminalKeyChip(
            label = "CTRL",
            isActive = isCtrlActive,
            onClick = onToggleCtrl
        )

        // Modifier: ALT
        TerminalKeyChip(
            label = "ALT",
            isActive = isAltActive,
            onClick = onToggleAlt
        )

        // TAB
        TerminalKeyChip(
            label = "TAB",
            onClick = { onSendKey(TerminalKey.TAB) }
        )

        // ESC
        TerminalKeyChip(
            label = "ESC",
            onClick = { onSendKey(TerminalKey.ESC) }
        )

        // Arrow Up
        TerminalKeyChip(
            label = "↑",
            onClick = { onSendKey(TerminalKey.ARROW_UP) }
        )

        // Arrow Down
        TerminalKeyChip(
            label = "↓",
            onClick = { onSendKey(TerminalKey.ARROW_DOWN) }
        )

        // Interrupt Ctrl+C
        TerminalKeyChip(
            label = "CTRL+C",
            isDestructive = true,
            onClick = { onSendKey(TerminalKey.CTRL_C) }
        )

        // Clear
        TerminalKeyChip(
            label = "CLEAR",
            onClick = { onSendKey(TerminalKey.CLEAR) }
        )
    }
}

@Composable
private fun TerminalKeyChip(
    label: String,
    isActive: Boolean = false,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val backgroundColor = when {
        isActive -> AppTheme.colors.primary
        isDestructive -> AppTheme.colors.error.copy(alpha = 0.15f)
        else -> AppTheme.colors.surfaceElevated
    }

    val contentColor = when {
        isActive -> AppTheme.colors.primaryDark
        isDestructive -> AppTheme.colors.error
        else -> AppTheme.colors.textPrimary
    }

    Box(
        modifier = Modifier
            .clip(AppTheme.shapes.extraSmall)
            .background(backgroundColor)
            .border(
                BorderStroke(
                    AppTheme.dimensions.borderThin,
                    if (isActive) AppTheme.colors.primary else AppTheme.colors.borderSubtle
                ),
                AppTheme.shapes.extraSmall
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = AppTheme.typography.code.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            ),
            color = contentColor
        )
    }
}

@Composable
private fun TerminalInputBar(
    input: String,
    onInputChange: (String) -> Unit,
    onExecute: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppTheme.spacing.md, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "root@localhost:~# ",
            style = AppTheme.typography.code.copy(
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            ),
            color = AppTheme.colors.accentCyan
        )

        BasicTextField(
            value = input,
            onValueChange = onInputChange,
            modifier = Modifier.weight(1f),
            textStyle = AppTheme.typography.code.copy(
                fontSize = 12.sp,
                color = AppTheme.colors.textPrimary,
                fontFamily = FontFamily.Monospace
            ),
            cursorBrush = SolidColor(AppTheme.colors.primary),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onExecute() })
        )

        Spacer(modifier = Modifier.width(AppTheme.spacing.xs))

        PrimaryButton(
            text = "Run",
            onClick = onExecute,
            enabled = input.isNotBlank(),
            leadingIcon = AppIcons.Terminal
        )
    }
}

/**
 * Strips ANSI escape sequences (colors, cursor positioning) for clean rendering.
 */
private fun stripAnsiControlSequences(rawText: String): String {
    return rawText.replace(Regex("\u001B\\[[;?0-9]*[a-zA-Z]"), "")
}

@ThemePreviews
@Composable
fun TerminalScreenPreview() {
    AppTheme {
        Surface(color = AppTheme.colors.background) {
            TerminalScreen(
                state = TerminalUiState(
                    runtimeState = RuntimeState.Ready(RuntimeProfile.DEBIAN_ARM64),
                    activeProfile = RuntimeProfile.DEBIAN_ARM64,
                    transcriptLines = listOf(
                        "Debian GNU/Linux 12 (Bookworm) [aarch64]",
                        "root@localhost:~# uname -m",
                        "aarch64",
                        "root@localhost:~# cat /etc/os-release",
                        "PRETTY_NAME=\"Debian GNU/Linux 12 (bookworm)\"",
                        "NAME=\"Debian GNU/Linux\"",
                        "VERSION_ID=\"12\"",
                        "VERSION=\"12 (bookworm)\"",
                        "root@localhost:~# "
                    ),
                    isSessionRunning = true
                ),
                onIntent = {},
                onNavigateBack = {}
            )
        }
    }
}
