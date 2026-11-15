package io.github.ehsannarmani.agentx.core.linux.terminal

import com.termux.terminal.TerminalSession as TermuxTerminalSession
import com.termux.terminal.TerminalSessionClient
import com.termux.view.TerminalView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import java.nio.charset.StandardCharsets
import java.util.UUID

class TerminalSession(
    val id: String = UUID.randomUUID().toString(),
    val sessionName: String,
    val shellPath: String,
    val cwd: String,
    val args: Array<String>,
    val env: Array<String>,
    val config: TerminalConfiguration = TerminalConfiguration(),
    private val onSessionFinishedCallback: ((TerminalSession) -> Unit)? = null
) {
    private val _isRunning = MutableStateFlow(true)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _title = MutableStateFlow<String?>(null)
    val title: StateFlow<String?> = _title.asStateFlow()

    @Volatile
    var terminalView: TerminalView? = null
        set(value) {
            field = value
            value?.post {
                value.onScreenUpdated()
            }
        }

    private val sessionClient = object : TerminalSessionClient {
        override fun onTextChanged(changedSession: TermuxTerminalSession) {
            terminalView?.let { view ->
                view.post {
                    view.onScreenUpdated()
                }
            }
        }

        override fun onTitleChanged(changedSession: TermuxTerminalSession) {
            _title.value = changedSession.title
        }

        override fun onSessionFinished(finishedSession: TermuxTerminalSession) {
            _isRunning.value = false
            onSessionFinishedCallback?.invoke(this@TerminalSession)
            terminalView?.let { view ->
                view.post {
                    view.onScreenUpdated()
                }
            }
        }

        override fun onCopyTextToClipboard(session: TermuxTerminalSession, text: String) {}
        override fun onPasteTextFromClipboard(session: TermuxTerminalSession?) {}
        override fun onBell(session: TermuxTerminalSession) {}
        override fun onColorsChanged(session: TermuxTerminalSession) {
            terminalView?.let { view ->
                view.post {
                    view.onScreenUpdated()
                }
            }
        }

        override fun onTerminalCursorStateChange(state: Boolean) {
            terminalView?.let { view ->
                view.post {
                    view.setTerminalCursorBlinkerState(state, true)
                }
            }
        }

        override fun setTerminalShellPid(session: TermuxTerminalSession, pid: Int) {}
        override fun getTerminalCursorStyle(): Int? = null

        override fun logError(tag: String?, message: String?) = Timber.tag(tag ?: "Terminal").e(message)
        override fun logWarn(tag: String?, message: String?) = Timber.tag(tag ?: "Terminal").w(message)
        override fun logInfo(tag: String?, message: String?) = Timber.tag(tag ?: "Terminal").i(message)
        override fun logDebug(tag: String?, message: String?) = Timber.tag(tag ?: "Terminal").d(message)
        override fun logVerbose(tag: String?, message: String?) = Timber.tag(tag ?: "Terminal").v(message)
        override fun logStackTraceWithMessage(tag: String?, message: String?, e: Exception?) = Timber.tag(tag ?: "Terminal").e(e, message)
        override fun logStackTrace(tag: String?, e: Exception?) = Timber.tag(tag ?: "Terminal").e(e)
    }

    val termuxSession: TermuxTerminalSession = TermuxTerminalSession(
        shellPath,
        cwd,
        args,
        env,
        config.maxTranscriptLines,
        sessionClient
    )

    fun write(data: ByteArray) {
        termuxSession.write(data, 0, data.size)
    }

    fun writeCommand(command: String) {
        val payload = (command.trimEnd('\n') + "\r").toByteArray(StandardCharsets.UTF_8)
        write(payload)
    }

    fun sendSpecialKey(key: TerminalKey) {
        if (key == TerminalKey.CLEAR) {
            clear()
            return
        }
        if (key == TerminalKey.CTRL_C) {
            sendInterrupt()
            return
        }
        write(key.sequence)
    }

    fun sendInterrupt() {
        write(byteArrayOf(0x03)) // Ctrl+C / ETX
    }

    fun clear() {
        termuxSession.reset()
    }

    fun close() {
        try {
            termuxSession.finishIfRunning()
        } catch (t: Throwable) {
            Timber.w(t, "Error closing terminal session")
        }
        _isRunning.value = false
    }
}
