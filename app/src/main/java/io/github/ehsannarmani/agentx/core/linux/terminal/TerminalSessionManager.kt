package io.github.ehsannarmani.agentx.core.linux.terminal

import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import io.github.ehsannarmani.agentx.core.linux.proot.ProotManager
import io.github.ehsannarmani.agentx.core.linux.terminal.pty.PtyBridge
import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

interface TerminalSessionManager {
    val activeSession: StateFlow<TerminalSession?>
    fun startSession(
        profile: RuntimeProfile,
        workspace: Workspace? = null,
        workingDirectory: String? = null
    ): TerminalSession
    fun getActiveSession(): TerminalSession?
    fun closeSession()
}

class DefaultTerminalSessionManager(
    private val prootManager: ProotManager,
    private val ptyBridge: PtyBridge? = null,
    private val config: TerminalConfiguration = TerminalConfiguration()
) : TerminalSessionManager {

    private val _activeSession = MutableStateFlow<TerminalSession?>(null)
    override val activeSession: StateFlow<TerminalSession?> = _activeSession.asStateFlow()

    @Synchronized
    override fun startSession(
        profile: RuntimeProfile,
        workspace: Workspace?,
        workingDirectory: String?
    ): TerminalSession {
        closeSession()

        val prootCmd = prootManager.buildInteractiveShellCommand(
            profile = profile,
            workspace = workspace,
            workingDirectory = workingDirectory
        )
        Timber.i("Spawning Linux shell session: ${prootCmd.executable.absolutePath} ${prootCmd.arguments.joinToString(" ")}")

        // Ensure runtime binaries have executable permissions before spawning
        try {
            android.system.Os.chmod(prootCmd.executable.absolutePath, 493)
            prootCmd.executable.parentFile?.listFiles()?.forEach { file ->
                try {
                    android.system.Os.chmod(file.absolutePath, 493)
                } catch (_: Throwable) {
                    file.setExecutable(true, false)
                }
            }
        } catch (_: Throwable) {
            prootCmd.executable.setExecutable(true, false)
        }

        val args = (listOf(prootCmd.executable.name) + prootCmd.arguments).toTypedArray()
        val env = prootCmd.environment.map { "${it.key}=${it.value}" }.toTypedArray()

        val session = TerminalSession(
            sessionName = profile.distribution.name,
            shellPath = prootCmd.executable.absolutePath,
            cwd = prootCmd.workingDirectory.absolutePath,
            args = args,
            env = env,
            config = config,
            onSessionFinishedCallback = {
                // Keep session visible showing "[Process completed]" until user restarts or exits
            }
        )

        _activeSession.value = session
        return session
    }

    override fun getActiveSession(): TerminalSession? = _activeSession.value

    @Synchronized
    override fun closeSession() {
        val current = _activeSession.value
        if (current != null) {
            try {
                current.close()
            } catch (e: Exception) {
                Timber.w(e, "Error closing terminal session")
            } finally {
                _activeSession.value = null
            }
        }
    }
}
