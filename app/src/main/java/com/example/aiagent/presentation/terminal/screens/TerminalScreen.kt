package com.example.aiagent.presentation.terminal.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aiagent.core.designsystem.components.buttons.IconButton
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

private val TerminalBgColor = Color(0xFF070B0E)
private val TerminalPrimaryGreen = Color(0xFF22C55E) // Phosphor Terminal Green
private val TerminalBrightGreen = Color(0xFF4ADE80)  // Highlight / Prompt Green
private val TerminalDimGreen = Color(0xFF166534)     // Muted Green
private val TerminalBarBg = Color(0xFF0F171F)
private val TerminalBorderGreen = Color(0xFF1E3A2F)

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
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var inputBuffer by remember { mutableStateOf(TextFieldValue("")) }

    // Blinking cursor animation
    val infiniteTransition = rememberInfiniteTransition(label = "terminalCursor")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursorAlpha"
    )

    // Auto-scroll to bottom when new transcript lines arrive
    LaunchedEffect(state.transcriptLines.size) {
        if (state.transcriptLines.isNotEmpty()) {
            listState.animateScrollToItem(state.transcriptLines.size - 1)
        }
    }

    // Auto-focus soft keyboard when entering terminal
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = TerminalBgColor,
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
                    .background(TerminalBarBg)
            ) {
                AppDivider(color = TerminalBorderGreen)

                // Interactive Accessory Toolbar (ESC, TAB, CTRL, ALT, Arrows, Space, Enter, Ctrl+C)
                TerminalAccessoryBar(
                    isCtrlActive = state.isCtrlActive,
                    isAltActive = state.isAltActive,
                    onToggleCtrl = { onIntent(TerminalIntent.ToggleCtrl) },
                    onToggleAlt = { onIntent(TerminalIntent.ToggleAlt) },
                    onSendKey = { onIntent(TerminalIntent.SendSpecialKey(it)) },
                    onOpenKeyboard = {
                        focusRequester.requestFocus()
                        keyboardController?.show()
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(TerminalBgColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    focusRequester.requestFocus()
                    keyboardController?.show()
                }
        ) {
            // Hidden native text captor that streams keystrokes directly to the PTY
            BasicTextField(
                value = inputBuffer,
                onValueChange = { newValue ->
                    val newText = newValue.text
                    val oldText = inputBuffer.text
                    when {
                        newText.length > oldText.length -> {
                            val typed = newText.substring(oldText.length)
                            onIntent(TerminalIntent.SendInput(typed))
                        }
                        newText.length < oldText.length -> {
                            val deletedCount = oldText.length - newText.length
                            repeat(deletedCount) {
                                onIntent(TerminalIntent.SendRawBytes(byteArrayOf(0x7F)))
                            }
                        }
                    }
                    inputBuffer = TextFieldValue("")
                },
                modifier = Modifier
                    .size(1.dp)
                    .alpha(0.01f)
                    .focusRequester(focusRequester)
                    .onKeyEvent { keyEvent ->
                        if (keyEvent.type == KeyEventType.KeyDown) {
                            when (keyEvent.key) {
                                Key.Enter -> {
                                    onIntent(TerminalIntent.SendRawBytes(byteArrayOf(0x0D)))
                                    true
                                }
                                Key.Backspace -> {
                                    onIntent(TerminalIntent.SendRawBytes(byteArrayOf(0x7F)))
                                    true
                                }
                                Key.Tab -> {
                                    onIntent(TerminalIntent.SendSpecialKey(TerminalKey.TAB))
                                    true
                                }
                                Key.Escape -> {
                                    onIntent(TerminalIntent.SendSpecialKey(TerminalKey.ESC))
                                    true
                                }
                                Key.DirectionUp -> {
                                    onIntent(TerminalIntent.SendSpecialKey(TerminalKey.ARROW_UP))
                                    true
                                }
                                Key.DirectionDown -> {
                                    onIntent(TerminalIntent.SendSpecialKey(TerminalKey.ARROW_DOWN))
                                    true
                                }
                                Key.DirectionLeft -> {
                                    onIntent(TerminalIntent.SendSpecialKey(TerminalKey.ARROW_LEFT))
                                    true
                                }
                                Key.DirectionRight -> {
                                    onIntent(TerminalIntent.SendSpecialKey(TerminalKey.ARROW_RIGHT))
                                    true
                                }
                                Key.Spacebar -> {
                                    onIntent(TerminalIntent.SendRawBytes(byteArrayOf(0x20)))
                                    true
                                }
                                else -> false
                            }
                        } else false
                    },
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.None
                ),
                keyboardActions = KeyboardActions(
                    onAny = {
                        onIntent(TerminalIntent.SendRawBytes(byteArrayOf(0x0D)))
                    }
                )
            )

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
                    itemsIndexed(state.transcriptLines) { index, line ->
                        val isLast = (index == state.transcriptLines.size - 1)
                        TerminalLineText(
                            line = line,
                            isLastLine = isLast,
                            cursorAlpha = cursorAlpha,
                            isSessionRunning = state.isSessionRunning
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TerminalLineText(
    line: String,
    isLastLine: Boolean = false,
    cursorAlpha: Float = 1f,
    isSessionRunning: Boolean = true
) {
    val cleanLine = stripAnsiControlSequences(line)
    val isPrompt = cleanLine.startsWith("root@") || cleanLine.startsWith("$") || cleanLine.startsWith("#")
    val isError = cleanLine.contains("error", ignoreCase = true) || cleanLine.contains("failed", ignoreCase = true)

    val textColor = when {
        isPrompt -> TerminalBrightGreen
        isError -> Color(0xFFF87171)
        cleanLine.startsWith("[Process") -> Color(0xFF4B7A5C)
        else -> TerminalPrimaryGreen
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = cleanLine,
            style = AppTheme.typography.code.copy(
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = if (isPrompt) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = textColor
        )

        // Show blinking block cursor on the very last line of active session
        if (isLastLine && isSessionRunning) {
            Text(
                text = "█",
                style = AppTheme.typography.code.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    fontFamily = FontFamily.Monospace
                ),
                color = TerminalPrimaryGreen.copy(alpha = cursorAlpha)
            )
        }
    }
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
            color = TerminalBrightGreen
        )
        Text(
            text = "PRoot simulated root userspace ready. Tap anywhere to type.",
            style = AppTheme.typography.code,
            color = TerminalPrimaryGreen
        )
        Spacer(modifier = Modifier.height(AppTheme.spacing.xs))
        Text(
            text = "Sample commands:\n  uname -m\n  cat /etc/os-release\n  pwd\n  ls -la /\n  gh auth login",
            style = AppTheme.typography.code,
            color = TerminalDimGreen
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
    onOpenKeyboard: () -> Unit,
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
        // Keyboard toggle / trigger
        TerminalKeyChip(
            label = "⌨",
            onClick = onOpenKeyboard
        )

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
            isAccent = true,
            onClick = { onSendKey(TerminalKey.ARROW_UP) }
        )

        // Arrow Down
        TerminalKeyChip(
            label = "↓",
            isAccent = true,
            onClick = { onSendKey(TerminalKey.ARROW_DOWN) }
        )

        // Arrow Left
        TerminalKeyChip(
            label = "←",
            onClick = { onSendKey(TerminalKey.ARROW_LEFT) }
        )

        // Arrow Right
        TerminalKeyChip(
            label = "→",
            onClick = { onSendKey(TerminalKey.ARROW_RIGHT) }
        )

        // Space
        TerminalKeyChip(
            label = "SPACE",
            onClick = { onSendKey(TerminalKey.SPACE) }
        )

        // Enter
        TerminalKeyChip(
            label = "ENTER",
            isAccent = true,
            onClick = { onSendKey(TerminalKey.ENTER) }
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
    isAccent: Boolean = false,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val backgroundColor = when {
        isActive -> TerminalPrimaryGreen
        isDestructive -> Color(0x33EF4444)
        isAccent -> Color(0xFF143022)
        else -> Color(0xFF131D24)
    }

    val contentColor = when {
        isActive -> Color(0xFF052E16)
        isDestructive -> Color(0xFFF87171)
        isAccent -> TerminalBrightGreen
        else -> TerminalPrimaryGreen
    }

    val borderColor = when {
        isActive -> TerminalBrightGreen
        isDestructive -> Color(0x66EF4444)
        isAccent -> TerminalDimGreen
        else -> TerminalBorderGreen
    }

    Box(
        modifier = Modifier
            .clip(AppTheme.shapes.extraSmall)
            .background(backgroundColor)
            .border(
                BorderStroke(AppTheme.dimensions.borderThin, borderColor),
                AppTheme.shapes.extraSmall
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = AppTheme.typography.code.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            ),
            color = contentColor
        )
    }
}

/**
 * Strips ANSI escape sequences (colors, cursor positioning) for clean text rendering.
 */
private fun stripAnsiControlSequences(rawText: String): String {
    return rawText.replace(Regex("\u001B\\[[;?0-9]*[a-zA-Z]"), "")
}

@ThemePreviews
@Composable
fun TerminalScreenPreview() {
    AppTheme {
        Surface(color = TerminalBgColor) {
            TerminalScreen(
                state = TerminalUiState(
                    runtimeState = RuntimeState.Ready(RuntimeProfile.DEBIAN_ARM64),
                    activeProfile = RuntimeProfile.DEBIAN_ARM64,
                    transcriptLines = listOf(
                        "Debian GNU/Linux 12 (Bookworm) [aarch64]",
                        "root@localhost:~# uname -m",
                        "aarch64",
                        "root@localhost:~# gh auth login",
                        "? What account do you want to log into?",
                        "> GitHub.com",
                        "  GitHub Enterprise Server",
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
