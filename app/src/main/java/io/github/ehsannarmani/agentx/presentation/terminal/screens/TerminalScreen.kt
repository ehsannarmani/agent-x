package io.github.ehsannarmani.agentx.presentation.terminal.screens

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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppToolbar
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppDivider
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.core.linux.manager.RuntimeState
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import io.github.ehsannarmani.agentx.core.linux.terminal.TerminalKey
import io.github.ehsannarmani.agentx.presentation.terminal.model.TerminalIntent
import io.github.ehsannarmani.agentx.presentation.terminal.model.TerminalUiState

private val TerminalBgColor = Color(0xFF0B0F14)       // Deep Obsidian Dark Background
private val TerminalDefaultText = Color(0xFFE6EDF3)   // Crisp Off-White for standard output
private val TerminalPrimaryGreen = Color(0xFF22C55E)  // Phosphor Green for prompt symbols
private val TerminalBrightGreen = Color(0xFF4ADE80)   // Mint / Bright Green for user@host & commands
private val TerminalDimGreen = Color(0xFF166534)     // Border / Subtle Green
private val TerminalCyan = Color(0xFF38BDF8)          // Sky Blue / Cyan for directories & paths
private val TerminalPurple = Color(0xFFC084FC)        // Lavender for CLI flags & options
private val TerminalYellow = Color(0xFFFBBF24)        // Amber / Yellow for warnings & quotes
private val TerminalRed = Color(0xFFF87171)           // Vibrant Red for errors & failures
private val TerminalGray = Color(0xFF64748B)          // Slate Gray for system messages & colons
private val TerminalBarBg = Color(0xFF0F1722)
private val TerminalBorderGreen = Color(0xFF1E3A2F)
private const val INPUT_BUFFER_SENTINEL = "          " // 10 spaces buffer for reliable IME backspaces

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
    var inputBuffer by remember {
        mutableStateOf(
            TextFieldValue(
                text = INPUT_BUFFER_SENTINEL,
                selection = TextRange(INPUT_BUFFER_SENTINEL.length)
            )
        )
    }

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
            runCatching {
                listState.animateScrollToItem(state.transcriptLines.size - 1)
            }
        }
    }

    // Auto-focus soft keyboard when entering terminal after layout pass completes
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(200)
        runCatching {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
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
                        runCatching {
                            focusRequester.requestFocus()
                            keyboardController?.show()
                        }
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
                    runCatching {
                        focusRequester.requestFocus()
                        keyboardController?.show()
                    }
                }
        ) {
            // Invisible native text captor that streams keystrokes directly to the PTY
            BasicTextField(
                value = inputBuffer,
                onValueChange = { newValue ->
                    val newText = newValue.text
                    val oldLen = INPUT_BUFFER_SENTINEL.length
                    when {
                        newText.length > oldLen -> {
                            val typed = newText.substring(oldLen)
                            onIntent(TerminalIntent.SendInput(typed))
                        }
                        newText.length < oldLen -> {
                            val deletedCount = oldLen - newText.length
                            repeat(deletedCount) {
                                onIntent(TerminalIntent.SendRawBytes(byteArrayOf(0x7F)))
                            }
                        }
                    }
                    inputBuffer = TextFieldValue(
                        text = INPUT_BUFFER_SENTINEL,
                        selection = TextRange(INPUT_BUFFER_SENTINEL.length)
                    )
                },
                modifier = Modifier
                    .size(1.dp)
                    .alpha(0.001f)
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
                cursorBrush = SolidColor(Color.Transparent),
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
    val styledText = remember(line, isLastLine, cursorAlpha, isSessionRunning) {
        val base = parseTerminalLine(line)
        if (isLastLine && isSessionRunning) {
            buildAnnotatedString {
                append(base)
                withStyle(
                    SpanStyle(
                        color = TerminalBrightGreen.copy(alpha = cursorAlpha),
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append("█")
                }
            }
        } else {
            base
        }
    }

    Text(
        text = styledText,
        modifier = Modifier.fillMaxWidth(),
        style = AppTheme.typography.code.copy(
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
            fontFamily = FontFamily.Monospace
        )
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

        // Backspace
        TerminalKeyChip(
            label = "⌫",
            isAccent = true,
            onClick = { onSendKey(TerminalKey.BACKSPACE) }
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
 * Parses a terminal transcript line into a rich [AnnotatedString].
 * Preserves and translates real ANSI SGR color codes when present;
 * otherwise applies intelligent semantic syntax highlighting for prompts, commands, errors, and warnings.
 */
private fun parseTerminalLine(line: String): AnnotatedString {
    return if (line.contains("\u001B[")) {
        parseAnsiToAnnotatedString(line)
    } else {
        parseSemanticLine(line)
    }
}

private fun parseAnsiToAnnotatedString(rawText: String): AnnotatedString {
    return buildAnnotatedString {
        var currentColor = TerminalDefaultText
        var currentWeight = FontWeight.Normal
        var i = 0
        val len = rawText.length

        while (i < len) {
            val c = rawText[i]
            if (c == '\u001B' && i + 1 < len && rawText[i + 1] == '[') {
                var j = i + 2
                while (j < len && (rawText[j] in '0'..'9' || rawText[j] == ';')) {
                    j++
                }
                if (j < len) {
                    val cmd = rawText[j]
                    val params = rawText.substring(i + 2, j).split(';').mapNotNull { it.toIntOrNull() }
                    if (cmd == 'm') {
                        if (params.isEmpty() || params.contains(0)) {
                            currentColor = TerminalDefaultText
                            currentWeight = FontWeight.Normal
                        }
                        for (p in params) {
                            when (p) {
                                0 -> { currentColor = TerminalDefaultText; currentWeight = FontWeight.Normal }
                                1 -> currentWeight = FontWeight.Bold
                                2 -> currentWeight = FontWeight.Normal
                                30 -> currentColor = Color(0xFF64748B)
                                31 -> currentColor = TerminalRed
                                32 -> currentColor = TerminalPrimaryGreen
                                33 -> currentColor = TerminalYellow
                                34 -> currentColor = Color(0xFF60A5FA)
                                35 -> currentColor = TerminalPurple
                                36 -> currentColor = TerminalCyan
                                37 -> currentColor = Color(0xFFE2E8F0)
                                39 -> currentColor = TerminalDefaultText
                                90 -> currentColor = Color(0xFF94A3B8)
                                91 -> currentColor = Color(0xFFFCA5A5)
                                92 -> currentColor = TerminalBrightGreen
                                93 -> currentColor = Color(0xFFFDE047)
                                94 -> currentColor = Color(0xFF93C5FD)
                                95 -> currentColor = Color(0xFFE9D5FF)
                                96 -> currentColor = Color(0xFF7DD3FC)
                                97 -> currentColor = Color(0xFFFFFFFF)
                            }
                        }
                    }
                    i = j + 1
                    continue
                }
            } else if (c == '\u001B') {
                i++
                continue
            }
            withStyle(SpanStyle(color = currentColor, fontWeight = currentWeight)) {
                append(c)
            }
            i++
        }
    }
}

private fun parseSemanticLine(cleanLine: String): AnnotatedString {
    return buildAnnotatedString {
        when {
            cleanLine.startsWith("[Process") -> {
                withStyle(SpanStyle(color = TerminalGray, fontWeight = FontWeight.Normal)) {
                    append(cleanLine)
                }
            }
            cleanLine.contains("@") && (cleanLine.contains("#") || cleanLine.contains("$")) -> {
                val promptEndIdx = when {
                    cleanLine.contains("# ") -> cleanLine.indexOf("# ") + 2
                    cleanLine.contains("$ ") -> cleanLine.indexOf("$ ") + 2
                    cleanLine.endsWith("#") -> cleanLine.length
                    cleanLine.endsWith("$") -> cleanLine.length
                    else -> -1
                }

                if (promptEndIdx != -1) {
                    val promptPart = cleanLine.substring(0, promptEndIdx)
                    val commandPart = cleanLine.substring(promptEndIdx)

                    val colonIdx = promptPart.indexOf(':')
                    if (colonIdx != -1) {
                        val userHost = promptPart.substring(0, colonIdx)
                        val rest = promptPart.substring(colonIdx + 1)

                        withStyle(SpanStyle(color = TerminalBrightGreen, fontWeight = FontWeight.SemiBold)) {
                            append(userHost)
                        }
                        withStyle(SpanStyle(color = TerminalGray)) {
                            append(":")
                        }
                        val hashIdx = rest.indexOfAny(charArrayOf('#', '$'))
                        if (hashIdx != -1) {
                            val pathPart = rest.substring(0, hashIdx)
                            val symbolPart = rest.substring(hashIdx)
                            withStyle(SpanStyle(color = TerminalCyan, fontWeight = FontWeight.Medium)) {
                                append(pathPart)
                            }
                            withStyle(SpanStyle(color = TerminalPrimaryGreen, fontWeight = FontWeight.Bold)) {
                                append(symbolPart)
                            }
                        } else {
                            withStyle(SpanStyle(color = TerminalCyan)) {
                                append(rest)
                            }
                        }
                    } else {
                        withStyle(SpanStyle(color = TerminalBrightGreen, fontWeight = FontWeight.SemiBold)) {
                            append(promptPart)
                        }
                    }

                    if (commandPart.isNotEmpty()) {
                        highlightCommandLine(commandPart)
                    }
                } else {
                    withStyle(SpanStyle(color = TerminalDefaultText)) {
                        append(cleanLine)
                    }
                }
            }
            cleanLine.contains("error", ignoreCase = true) ||
            cleanLine.contains("failed", ignoreCase = true) ||
            cleanLine.contains("fatal", ignoreCase = true) ||
            cleanLine.contains("command not found", ignoreCase = true) ||
            cleanLine.contains("Permission denied", ignoreCase = true) ||
            cleanLine.contains("ERR!", ignoreCase = true) ||
            cleanLine.contains("No such file", ignoreCase = true) -> {
                withStyle(SpanStyle(color = TerminalRed, fontWeight = FontWeight.Normal)) {
                    append(cleanLine)
                }
            }
            cleanLine.contains("warning", ignoreCase = true) ||
            cleanLine.contains("warn", ignoreCase = true) ||
            cleanLine.contains("deprecated", ignoreCase = true) -> {
                withStyle(SpanStyle(color = TerminalYellow, fontWeight = FontWeight.Normal)) {
                    append(cleanLine)
                }
            }
            cleanLine.startsWith("success", ignoreCase = true) ||
            cleanLine.contains("Done in", ignoreCase = true) ||
            cleanLine.contains("BUILD SUCCESSFUL", ignoreCase = true) -> {
                withStyle(SpanStyle(color = TerminalBrightGreen, fontWeight = FontWeight.SemiBold)) {
                    append(cleanLine)
                }
            }
            else -> {
                withStyle(SpanStyle(color = TerminalDefaultText, fontWeight = FontWeight.Normal)) {
                    append(cleanLine)
                }
            }
        }
    }
}

private fun AnnotatedString.Builder.highlightCommandLine(cmdLine: String) {
    val tokens = cmdLine.split(" ")
    var isFirst = true
    tokens.forEachIndexed { index, token ->
        if (index > 0) append(" ")
        when {
            isFirst && token.isNotBlank() -> {
                withStyle(SpanStyle(color = TerminalBrightGreen, fontWeight = FontWeight.Bold)) {
                    append(token)
                }
                isFirst = false
            }
            token.startsWith("-") -> {
                withStyle(SpanStyle(color = TerminalPurple, fontWeight = FontWeight.Medium)) {
                    append(token)
                }
            }
            token.startsWith("\"") || token.startsWith("'") -> {
                withStyle(SpanStyle(color = TerminalYellow)) {
                    append(token)
                }
            }
            else -> {
                withStyle(SpanStyle(color = TerminalDefaultText)) {
                    append(token)
                }
            }
        }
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
