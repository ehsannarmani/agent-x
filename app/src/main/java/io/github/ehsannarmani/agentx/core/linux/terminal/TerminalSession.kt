package io.github.ehsannarmani.agentx.core.linux.terminal

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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

        override fun onCopyTextToClipboard(session: TermuxTerminalSession, text: String) {
            terminalView?.let { view ->
                view.post {
                    try {
                        val clipboard = view.context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        if (clipboard != null && text.isNotEmpty()) {
                            val clip = ClipData.newPlainText("Terminal", text)
                            clipboard.setPrimaryClip(clip)
                            Timber.d("Copied terminal text to clipboard (${text.length} chars)")
                        }
                    } catch (t: Throwable) {
                        Timber.e(t, "Failed to copy text to clipboard")
                    }
                }
            }
        }

        override fun onPasteTextFromClipboard(session: TermuxTerminalSession?) {
            val termSession = session ?: termuxSession
            terminalView?.let { view ->
                view.post {
                    try {
                        val clipboard = view.context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clip = clipboard?.primaryClip
                        if (clip != null && clip.itemCount > 0) {
                            val text = clip.getItemAt(0)?.coerceToText(view.context)?.toString()
                            if (!text.isNullOrEmpty()) {
                                termSession.write(text)
                                Timber.d("Pasted text into terminal (${text.length} chars)")
                            }
                        }
                    } catch (t: Throwable) {
                        Timber.e(t, "Failed to paste text into terminal")
                    }
                }
            }
        }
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

    fun write(text: String) {
        termuxSession.write(text)
    }

    fun pasteFromClipboard() {
        sessionClient.onPasteTextFromClipboard(termuxSession)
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
