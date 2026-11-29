package io.github.ehsannarmani.agentx.presentation.terminal.screens

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.graphics.Typeface
import android.util.TypedValue
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Scaffold
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.res.ResourcesCompat
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.ehsannarmani.agentx.R
import com.termux.terminal.TerminalSession as TermuxTerminalSession
import com.termux.view.TerminalView
import com.termux.view.TerminalViewClient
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import timber.log.Timber

private val TerminalBgColor = Color(0xFF0B0F14)       // Deep Obsidian Dark Background
private val TerminalPrimaryGreen = Color(0xFF22C55E)  // Phosphor Green for prompt symbols
private val TerminalBrightGreen = Color(0xFF4ADE80)   // Mint / Bright Green for user@host & commands
private val TerminalDimGreen = Color(0xFF166534)     // Border / Subtle Green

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

    var terminalViewRef by remember { mutableStateOf<TerminalView?>(null) }
    val currentCtrlActive by rememberUpdatedState(state.isCtrlActive)
    val currentAltActive by rememberUpdatedState(state.isAltActive)
    val context = LocalContext.current
    val terminalTypeface = remember(context) {
        runCatching {
            ResourcesCompat.getFont(context, R.font.ubuntu_mono)
        }.getOrNull() ?: Typeface.MONOSPACE
    }

    fun openKeyboard() {
        terminalViewRef?.let { view ->
            view.requestFocus()
            val imm = view.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showSoftInput(view, 0)
        }
    }

    val terminalViewClient = remember {
        object : TerminalViewClient {
            override fun onScale(scale: Float): Float = 1.0f

            override fun onSingleTapUp(e: MotionEvent?) {
                if (e != null) {
                    val view = terminalViewRef
                    val termSession = state.activeSession?.termuxSession
                    if (view != null && termSession != null) {
                        try {
                            val colRow = view.getColumnAndRow(e, true)
                            val word = termSession.emulator?.screen?.getWordAtLocation(colRow[0], colRow[1])
                            if (!word.isNullOrBlank()) {
                                val cleanWord = word.trim().trim('\'', '"', '(', ')', '<', '>', '[', ']', '`', ',', ';')
                                if (cleanWord.startsWith("http://") || cleanWord.startsWith("https://")) {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanWord)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                    return
                                }
                            }
                        } catch (t: Throwable) {
                            Timber.w(t, "Failed to check or open URL on tap")
                        }
                    }
                }
                openKeyboard()
            }

            override fun shouldBackButtonBeMappedToEscape(): Boolean = false

            override fun shouldEnforceCharBasedInput(): Boolean = true

            override fun shouldUseCtrlSpaceWorkaround(): Boolean = false

            override fun isTerminalViewSelected(): Boolean = true

            override fun copyModeChanged(copyMode: Boolean) {}

            override fun onKeyDown(keyCode: Int, e: KeyEvent?, session: TermuxTerminalSession?): Boolean = false

            override fun onKeyUp(keyCode: Int, e: KeyEvent?): Boolean = false

            override fun onLongPress(event: MotionEvent?): Boolean = false

            override fun readControlKey(): Boolean {
                val active = currentCtrlActive
                if (active) {
                    onIntent(TerminalIntent.ToggleCtrl)
                }
                return active
            }

            override fun readAltKey(): Boolean {
                val active = currentAltActive
                if (active) {
                    onIntent(TerminalIntent.ToggleAlt)
                }
                return active
            }

            override fun readShiftKey(): Boolean = false

            override fun readFnKey(): Boolean = false

            override fun onCodePoint(codePoint: Int, ctrlDown: Boolean, session: TermuxTerminalSession?): Boolean = false

            override fun onEmulatorSet() {}

            override fun logError(tag: String?, message: String?) = Timber.tag(tag ?: "Terminal").e(message)
            override fun logWarn(tag: String?, message: String?) = Timber.tag(tag ?: "Terminal").w(message)
            override fun logInfo(tag: String?, message: String?) = Timber.tag(tag ?: "Terminal").i(message)
            override fun logDebug(tag: String?, message: String?) = Timber.tag(tag ?: "Terminal").d(message)
            override fun logVerbose(tag: String?, message: String?) = Timber.tag(tag ?: "Terminal").v(message)
            override fun logStackTraceWithMessage(tag: String?, message: String?, e: Exception?) = Timber.tag(tag ?: "Terminal").e(e, message)
            override fun logStackTrace(tag: String?, e: Exception?) = Timber.tag(tag ?: "Terminal").e(e)
        }
    }

    // Auto-focus soft keyboard when entering terminal after initial layout
    LaunchedEffect(state.activeSession) {
        if (state.activeSession != null) {
            delay(300)
            openKeyboard()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = TerminalBgColor,
        topBar = {
            AppToolbar(
                title = stringResource(R.string.terminal_title),
                navigationIcon = AppIcons.ArrowLeft,
                navigationIconContentDescription = stringResource(R.string.back),
                onNavigationClick = onNavigateBack,
                actions = {
                    StatusBadge(
                        text = if (state.isSessionRunning) stringResource(R.string.terminal_session_active) else stringResource(R.string.terminal_session_exited),
                        type = if (state.isSessionRunning) StatusType.Success else StatusType.Warning
                    )
                    Spacer(modifier = Modifier.width(AppTheme.spacing.xs))
                    IconButton(
                        icon = AppIcons.Trash,
                        contentDescription = stringResource(R.string.terminal_clear),
                        onClick = { onIntent(TerminalIntent.ClearTerminal) }
                    )
                    IconButton(
                        icon = AppIcons.Refresh,
                        contentDescription = stringResource(R.string.terminal_restart_shell),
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
            ) {
                AppDivider(color = AppTheme.colors.border)

                // Interactive Accessory Toolbar (ESC, TAB, CTRL, ALT, Arrows, Paste, Enter, Ctrl+C, Clear)
                TerminalAccessoryBar(
                    isCtrlActive = state.isCtrlActive,
                    isAltActive = state.isAltActive,
                    onToggleCtrl = { onIntent(TerminalIntent.ToggleCtrl) },
                    onToggleAlt = { onIntent(TerminalIntent.ToggleAlt) },
                    onSendKey = { key ->
                        onIntent(TerminalIntent.SendSpecialKey(key))
                    },
                    onPaste = {
                        try {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clip = clipboard?.primaryClip
                            if (clip != null && clip.itemCount > 0) {
                                val text = clip.getItemAt(0)?.coerceToText(context)?.toString()
                                if (!text.isNullOrEmpty()) {
                                    state.activeSession?.write(text) ?: onIntent(TerminalIntent.SendInput(text))
                                }
                            }
                        } catch (t: Throwable) {
                            Timber.e(t, "Failed to paste clipboard text to terminal")
                        }
                    },
                    onOpenKeyboard = {
                        terminalViewRef?.let { view ->
                            view.requestFocus()
                            val imm = view.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                            imm?.toggleSoftInput(InputMethodManager.SHOW_FORCED, 0)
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
        ) {
            val session = state.activeSession
            if (session != null) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    factory = { ctx ->
                        val dipInPixels = TypedValue.applyDimension(
                            TypedValue.COMPLEX_UNIT_DIP,
                            1f,
                            ctx.resources.displayMetrics
                        )
                        val fontSizePx = Math.round(13.5f * dipInPixels)
                        TerminalView(ctx, null).apply {
                            isFocusable = true
                            isFocusableInTouchMode = true
                            setTextSize(fontSizePx)
                            setTypeface(terminalTypeface)
                            setTerminalViewClient(terminalViewClient)
                            attachSession(session.termuxSession)
                            session.terminalView = this
                            terminalViewRef = this
                            post { openKeyboard() }
                        }
                    },
                    update = { view ->
                        terminalViewRef = view
                        session.terminalView = view
                        if (view.mTermSession != session.termuxSession) {
                            view.setTerminalViewClient(terminalViewClient)
                            view.attachSession(session.termuxSession)
                        }
                        view.setTypeface(terminalTypeface)
                        view.onScreenUpdated()
                    }
                )
            } else {
                TerminalWelcomeBanner(
                    profile = state.activeProfile,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.screenHorizontal, vertical = AppTheme.spacing.lg)
                )
            }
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
            text = "PRoot simulated root userspace ready. Tap anywhere to start.",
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
    onPaste: () -> Unit,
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
            autoRepeat = true,
            onClick = { onSendKey(TerminalKey.ARROW_LEFT) }
        )

        // Arrow Right
        TerminalKeyChip(
            label = "→",
            autoRepeat = true,
            onClick = { onSendKey(TerminalKey.ARROW_RIGHT) }
        )

        // Paste
        TerminalKeyChip(
            label = "PASTE",
            isAccent = true,
            onClick = onPaste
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
    autoRepeat: Boolean = false,
    onClick: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val effectiveActive = isActive || isPressed

    val backgroundColor = when {
        effectiveActive -> AppTheme.colors.primary
        isDestructive -> AppTheme.colors.error.copy(alpha = 0.15f)
        isAccent -> AppTheme.colors.primary.copy(alpha = 0.15f)
        else -> AppTheme.colors.surfaceElevated
    }

    val contentColor = when {
        effectiveActive -> Color.White
        isDestructive -> AppTheme.colors.error
        isAccent -> AppTheme.colors.primaryLight
        else -> AppTheme.colors.textPrimary
    }

    val borderColor = when {
        effectiveActive -> AppTheme.colors.primaryLight
        isDestructive -> AppTheme.colors.error.copy(alpha = 0.4f)
        isAccent -> AppTheme.colors.primary.copy(alpha = 0.35f)
        else -> AppTheme.colors.border
    }

    val clickModifier = if (autoRepeat) {
        Modifier.repeatingClickable(
            onPressedChange = { isPressed = it },
            onClick = onClick
        )
    } else {
        Modifier.clickable(onClick = onClick)
    }

    Box(
        modifier = Modifier
            .clip(AppTheme.shapes.extraSmall)
            .background(backgroundColor)
            .border(
                BorderStroke(AppTheme.dimensions.borderThin, borderColor),
                AppTheme.shapes.extraSmall
            )
            .then(clickModifier)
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

private fun Modifier.repeatingClickable(
    initialDelayMillis: Long = 350L,
    repeatIntervalMillis: Long = 60L,
    enabled: Boolean = true,
    onPressedChange: ((Boolean) -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnPressedChange by rememberUpdatedState(onPressedChange)
    val coroutineScope = rememberCoroutineScope()

    if (!enabled) return@composed this

    pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            down.consume()
            currentOnPressedChange?.invoke(true)
            currentOnClick()

            val repeatJob = coroutineScope.launch {
                delay(initialDelayMillis)
                while (isActive) {
                    currentOnClick()
                    delay(repeatIntervalMillis)
                }
            }

            try {
                val up = waitForUpOrCancellation()
                up?.consume()
            } finally {
                repeatJob.cancel()
                currentOnPressedChange?.invoke(false)
            }
        }
    }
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
                    isSessionRunning = true
                ),
                onIntent = {},
                onNavigateBack = {}
            )
        }
    }
}
