package io.github.ehsannarmani.agentx.presentation.terminal.viewmodel

import androidx.lifecycle.viewModelScope
import io.github.ehsannarmani.agentx.core.linux.filesystem.LinuxFilesystemManager
import io.github.ehsannarmani.agentx.core.linux.manager.LinuxRuntimeManager
import io.github.ehsannarmani.agentx.core.linux.manager.RuntimeState
import io.github.ehsannarmani.agentx.core.linux.terminal.TerminalKey
import io.github.ehsannarmani.agentx.core.linux.terminal.TerminalSession
import io.github.ehsannarmani.agentx.core.workspace.WorkspaceSyncManager
import io.github.ehsannarmani.agentx.domain.workspace.repository.WorkspaceRepository
import io.github.ehsannarmani.agentx.presentation.common.BaseViewModel
import io.github.ehsannarmani.agentx.presentation.terminal.model.TerminalEffect
import io.github.ehsannarmani.agentx.presentation.terminal.model.TerminalIntent
import io.github.ehsannarmani.agentx.presentation.terminal.model.TerminalUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class TerminalViewModel(
    private val runtimeManager: LinuxRuntimeManager,
    private val workspaceRepository: WorkspaceRepository? = null,
    private val filesystemManager: LinuxFilesystemManager? = null,
    private val workspaceSyncManager: WorkspaceSyncManager? = null
) : BaseViewModel<TerminalUiState, TerminalIntent, TerminalEffect>(TerminalUiState()) {

    private var sessionObserveJob: Job? = null
    private var targetWorkspaceId: String? = null
    private var targetWorkDir: String? = null
    private var activeSessionWorkspaceId: String? = null

    init {
        observeRuntimeState()
        observeActiveSession()
    }

    private fun observeRuntimeState() {
        viewModelScope.launch {
            runtimeManager.runtimeState.collectLatest { rState ->
                val activeProfile = runtimeManager.getActiveProfile()
                updateState {
                    copy(
                        runtimeState = rState,
                        activeProfile = activeProfile
                    )
                }

                // If runtime just became ready and no session is active, auto-launch shell session
                if (rState is RuntimeState.Ready && runtimeManager.sessionManager.getActiveSession() == null) {
                    launchSession()
                }
            }
        }
    }

    private fun observeActiveSession() {
        viewModelScope.launch {
            runtimeManager.sessionManager.activeSession.collectLatest { session ->
                sessionObserveJob?.cancel()
                if (session != null) {
                    sessionObserveJob = viewModelScope.launch {
                        launch {
                            session.transcriptLines.collectLatest { lines ->
                                updateState { copy(transcriptLines = lines) }
                                sendEffect(TerminalEffect.ScrollToBottom)
                            }
                        }
                        launch {
                            session.isRunning.collectLatest { running ->
                                updateState { copy(isSessionRunning = running) }
                            }
                        }
                    }
                } else {
                    updateState {
                        copy(
                            transcriptLines = emptyList(),
                            isSessionRunning = false
                        )
                    }
                }
            }
        }
    }

    override fun handleIntent(intent: TerminalIntent) {
        when (intent) {
            is TerminalIntent.InitSession -> {
                targetWorkspaceId = intent.workspaceId
                targetWorkDir = intent.workingDirectory
                val session = runtimeManager.sessionManager.getActiveSession()
                if (session == null || !session.isRunning.value) {
                    if (currentState.runtimeState is RuntimeState.Ready) {
                        activeSessionWorkspaceId = intent.workspaceId
                        launchSession()
                    }
                } else if (intent.workspaceId != null && intent.workspaceId != activeSessionWorkspaceId) {
                    activeSessionWorkspaceId = intent.workspaceId
                    launchSession()
                } else {
                    activeSessionWorkspaceId = intent.workspaceId
                }
            }
            is TerminalIntent.StartInstallation -> {
                viewModelScope.launch {
                    runtimeManager.startInstallation(intent.forceReinstall)
                }
            }
            is TerminalIntent.CancelInstallation -> {
                runtimeManager.cancelInstallation()
            }
            is TerminalIntent.LaunchTerminalSession -> {
                launchSession()
            }
            is TerminalIntent.UpdateCommandInput -> {
                updateState { copy(commandInput = intent.text) }
            }
            is TerminalIntent.ExecuteCommand -> {
                val input = currentState.commandInput
                val session = runtimeManager.sessionManager.getActiveSession()
                if (session != null) {
                    session.writeCommand(input)
                    updateState { copy(commandInput = "") }
                    sendEffect(TerminalEffect.ScrollToBottom)
                } else if (currentState.runtimeState is RuntimeState.Ready) {
                    val newSession = launchSession()
                    newSession.writeCommand(input)
                    updateState { copy(commandInput = "") }
                }
            }
            is TerminalIntent.SendInput -> {
                handleSendInput(intent.text)
            }
            is TerminalIntent.SendRawBytes -> {
                val session = runtimeManager.sessionManager.getActiveSession() ?: launchSession()
                session.writeRaw(intent.bytes)
            }
            is TerminalIntent.SendSpecialKey -> {
                handleSpecialKey(intent.key)
            }
            is TerminalIntent.ToggleCtrl -> {
                updateState { copy(isCtrlActive = !isCtrlActive) }
            }
            is TerminalIntent.ToggleAlt -> {
                updateState { copy(isAltActive = !isAltActive) }
            }
            is TerminalIntent.ClearTerminal -> {
                runtimeManager.sessionManager.getActiveSession()?.clear()
                updateState { copy(transcriptLines = emptyList()) }
            }
            is TerminalIntent.CloseSession -> {
                runtimeManager.sessionManager.closeSession()
            }
            is TerminalIntent.RetryInstallation -> {
                viewModelScope.launch {
                    runtimeManager.startInstallation(forceReinstall = true)
                }
            }
        }
    }

    private fun handleSendInput(text: String) {
        val session = runtimeManager.sessionManager.getActiveSession() ?: launchSession()
        if (currentState.isCtrlActive && text.isNotEmpty()) {
            val firstChar = text[0].uppercaseChar()
            if (firstChar in 'A'..'Z') {
                val ctrlByte = (firstChar.code - 'A'.code + 1).toByte()
                session.writeRaw(byteArrayOf(ctrlByte))
            } else {
                session.writeRaw(text.toByteArray(java.nio.charset.StandardCharsets.UTF_8))
            }
            updateState { copy(isCtrlActive = false) }
        } else if (currentState.isAltActive && text.isNotEmpty()) {
            val bytes = byteArrayOf(0x1b) + text.toByteArray(java.nio.charset.StandardCharsets.UTF_8)
            session.writeRaw(bytes)
            updateState { copy(isAltActive = false) }
        } else {
            session.writeRaw(text.toByteArray(java.nio.charset.StandardCharsets.UTF_8))
        }
    }

    private fun handleSpecialKey(key: TerminalKey) {
        val session = runtimeManager.sessionManager.getActiveSession() ?: return
        if (currentState.isCtrlActive && key.sequence.isNotEmpty()) {
            // Apply Ctrl modifier: send character masked with 0x1f
            val firstByte = key.sequence[0]
            val ctrlByte = (firstByte.toInt() and 0x1f).toByte()
            session.writeRaw(byteArrayOf(ctrlByte))
            updateState { copy(isCtrlActive = false) }
        } else {
            session.sendSpecialKey(key)
        }
    }

    private fun launchSession(): TerminalSession {
        val ws = kotlinx.coroutines.runBlocking {
            val id = targetWorkspaceId
            if (id != null) {
                runCatching { workspaceRepository?.getWorkspaceById(id) }.getOrNull()
            } else {
                runCatching { workspaceRepository?.getActiveWorkspace() }.getOrNull()
            }
        }
        if (ws != null && workspaceSyncManager != null && filesystemManager != null) {
            val profile = runtimeManager.getActiveProfile() ?: io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile.DEBIAN_ARM64
            val rootfsDir = filesystemManager.getRootfsDir(profile)
            try {
                workspaceSyncManager.syncHostToGuest(ws, rootfsDir)
            } catch (e: Exception) {
                timber.log.Timber.w(e, "Terminal launch syncHostToGuest failed")
            }
        }
        val workDir = targetWorkDir ?: ws?.guestPath ?: "/workspace"
        return runtimeManager.launchTerminalSession(
            workspace = ws,
            workingDirectory = workDir
        )
    }

    override fun onCleared() {
        super.onCleared()
        sessionObserveJob?.cancel()
        if (workspaceSyncManager != null && filesystemManager != null) {
            kotlinx.coroutines.runBlocking {
                val ws = targetWorkspaceId?.let { workspaceRepository?.getWorkspaceById(it) }
                    ?: workspaceRepository?.getActiveWorkspace()
                if (ws != null) {
                    val profile = runtimeManager.getActiveProfile() ?: io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile.DEBIAN_ARM64
                    val rootfsDir = filesystemManager.getRootfsDir(profile)
                    try {
                        workspaceSyncManager.syncGuestToHost(ws, rootfsDir)
                    } catch (e: Exception) {
                        timber.log.Timber.w(e, "Terminal onCleared syncGuestToHost failed")
                    }
                }
            }
        }
    }
}
