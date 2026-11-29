package io.github.ehsannarmani.agentx.presentation.terminal.model

import io.github.ehsannarmani.agentx.core.linux.manager.RuntimeState
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import io.github.ehsannarmani.agentx.core.linux.terminal.TerminalKey
import io.github.ehsannarmani.agentx.core.linux.terminal.TerminalSession

data class TerminalUiState(
    val runtimeState: RuntimeState = RuntimeState.Uninitialized,
    val activeProfile: RuntimeProfile? = null,
    val activeSession: TerminalSession? = null,
    val transcriptLines: List<String> = emptyList(),
    val isSessionRunning: Boolean = false,
    val commandInput: String = "",
    val isCtrlActive: Boolean = false,
    val isAltActive: Boolean = false,
    val showSpecialKeys: Boolean = true
)

sealed interface TerminalIntent {
    data class InitSession(val workspaceId: String? = null, val workingDirectory: String? = null) : TerminalIntent
    data class StartInstallation(val forceReinstall: Boolean = false) : TerminalIntent
    data object CancelInstallation : TerminalIntent
    data object LaunchTerminalSession : TerminalIntent
    data class UpdateCommandInput(val text: String) : TerminalIntent
    data object ExecuteCommand : TerminalIntent
    data class SendInput(val text: String) : TerminalIntent
    data class SendRawBytes(val bytes: ByteArray) : TerminalIntent
    data class SendSpecialKey(val key: TerminalKey) : TerminalIntent
    data object ToggleCtrl : TerminalIntent
    data object ToggleAlt : TerminalIntent
    data object Paste : TerminalIntent
    data object ClearTerminal : TerminalIntent
    data object CloseSession : TerminalIntent
    data object RetryInstallation : TerminalIntent
}

sealed interface TerminalEffect {
    data object ScrollToBottom : TerminalEffect
    data class ShowToast(val message: String) : TerminalEffect
}
