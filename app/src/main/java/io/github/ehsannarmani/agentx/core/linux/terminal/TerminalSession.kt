package io.github.ehsannarmani.agentx.core.linux.terminal

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.UUID

class TerminalSession(
    val id: String = UUID.randomUUID().toString(),
    val sessionName: String,
    private val process: TerminalProcess,
    private val config: TerminalConfiguration = TerminalConfiguration()
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _transcriptLines = MutableStateFlow<List<String>>(emptyList())
    val transcriptLines: StateFlow<List<String>> = _transcriptLines.asStateFlow()

    private val _isRunning = MutableStateFlow(true)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _exitCode = MutableStateFlow<Int?>(null)
    val exitCode: StateFlow<Int?> = _exitCode.asStateFlow()

    private val inputStream: InputStream = process.inputStream
    private val outputStream: OutputStream = process.outputStream

    private val lineBuffer = StringBuilder()
    private val lines = mutableListOf<String>()

    init {
        startOutputReader()
        startProcessWaiter()
    }

    private fun startOutputReader() {
        scope.launch {
            val buffer = ByteArray(4096)
            try {
                while (isActive) {
                    val bytesRead = inputStream.read(buffer)
                    if (bytesRead == -1) break
                    val chunk = String(buffer, 0, bytesRead, StandardCharsets.UTF_8)
                    processOutputChunk(chunk)
                }
            } catch (e: Throwable) {
                Timber.d(e, "Terminal input stream closed for session $id")
            } finally {
                if (lineBuffer.isNotEmpty()) {
                    appendLine(lineBuffer.toString())
                    lineBuffer.clear()
                }
            }
        }
    }

    private fun startProcessWaiter() {
        scope.launch {
            val code = process.waitFor()
            _exitCode.value = code
            _isRunning.value = false
            appendLine("[Process completed with exit code $code]")
        }
    }

    @Synchronized
    private fun processOutputChunk(chunk: String) {
        var i = 0
        val len = chunk.length
        while (i < len) {
            val c = chunk[i]
            when {
                c == '\r' -> {
                    if (i + 1 < len && chunk[i + 1] == '\n') {
                        // CRLF: standard line break
                        appendLine(lineBuffer.toString())
                        lineBuffer.clear()
                        i += 2
                        continue
                    } else {
                        // Lone CR: return cursor to beginning of current line to allow in-place overwrite
                        lineBuffer.clear()
                        i++
                    }
                }
                c == '\n' -> {
                    appendLine(lineBuffer.toString())
                    lineBuffer.clear()
                    i++
                }
                // Universal terminal backspace idiom: \b \b (BS + Space + BS)
                (c == '\b' || c == '\u007F') && i + 2 < len && chunk[i + 1] == ' ' && (chunk[i + 2] == '\b' || chunk[i + 2] == '\u007F') -> {
                    if (lineBuffer.isNotEmpty()) {
                        lineBuffer.deleteCharAt(lineBuffer.length - 1)
                    }
                    i += 3
                }
                c == '\b' || c == '\u007F' -> {
                    if (lineBuffer.isNotEmpty()) {
                        lineBuffer.deleteCharAt(lineBuffer.length - 1)
                    }
                    i++
                }
                c == '\u001B' -> {
                    // ANSI Escape sequences (CSI, OSC, etc.)
                    if (i + 1 < len && chunk[i + 1] == '[') {
                        var j = i + 2
                        while (j < len && (chunk[j] in '0'..'9' || chunk[j] == ';' || chunk[j] == '?' || chunk[j] == ' ')) {
                            j++
                        }
                        if (j < len) {
                            val cmdChar = chunk[j]
                            val param = chunk.substring(i + 2, j)
                            if (cmdChar == 'm') {
                                // SGR color / style sequence: retain in lineBuffer for rich ANSI rendering
                                lineBuffer.append(chunk.substring(i, j + 1))
                            } else {
                                handleCsiSequence(param, cmdChar)
                            }
                            i = j + 1
                            continue
                        }
                    } else if (i + 1 < len && chunk[i + 1] == ']') {
                        var j = i + 2
                        while (j < len && chunk[j] != '\u0007' && chunk[j] != '\u001B') {
                            j++
                        }
                        i = if (j < len) j + 1 else len
                        continue
                    }
                    i++
                }
                else -> {
                    lineBuffer.append(c)
                    i++
                }
            }
        }

        // Emit current active line if buffer has partial line (e.g. command prompt "root@localhost:~# ")
        val currentLines = if (lineBuffer.isNotEmpty()) {
            lines.toList() + lineBuffer.toString()
        } else {
            lines.toList()
        }
        _transcriptLines.value = currentLines
    }

    private fun handleCsiSequence(param: String, cmdChar: Char) {
        when (cmdChar) {
            'A' -> {
                // Cursor Up: move back to previous line in interactive menus (like gh auth login)
                val count = param.toIntOrNull() ?: 1
                repeat(count) {
                    if (lineBuffer.isNotEmpty()) {
                        lineBuffer.clear()
                    } else if (lines.isNotEmpty()) {
                        val last = lines.removeAt(lines.size - 1)
                        lineBuffer.setLength(0)
                        lineBuffer.append(last)
                    }
                }
            }
            'D' -> {
                // Cursor Left: move backwards and remove characters from active line
                val count = param.toIntOrNull() ?: 1
                repeat(count) {
                    if (lineBuffer.isNotEmpty()) {
                        lineBuffer.deleteCharAt(lineBuffer.length - 1)
                    }
                }
            }
            'K' -> {
                // Clear Line (0 = to end of line, 1 = from start, 2 = all)
                if (param == "2") {
                    lineBuffer.clear()
                }
            }
            'J' -> {
                // Clear Screen
                if (param == "2" || param == "3") {
                    lines.clear()
                    lineBuffer.clear()
                }
            }
        }
    }

    @Synchronized
    private fun appendLine(line: String) {
        lines.add(line)
        if (lines.size > config.maxTranscriptLines) {
            lines.removeAt(0)
        }
        _transcriptLines.value = lines.toList()
    }

    fun writeCommand(command: String) {
        val payload = (command.trimEnd('\n') + "\n").toByteArray(StandardCharsets.UTF_8)
        writeRaw(payload)
    }

    fun writeRaw(bytes: ByteArray) {
        if (!_isRunning.value) return
        scope.launch {
            try {
                outputStream.write(bytes)
                outputStream.flush()
            } catch (t: Throwable) {
                Timber.w(t, "Failed to write bytes to terminal process")
            }
        }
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
        writeRaw(key.sequence)
    }

    fun sendInterrupt() {
        process.sendInterrupt()
    }

    fun setWindowSize(rows: Int, columns: Int) {
        process.setWindowSize(rows, columns)
    }

    @Synchronized
    fun clear() {
        lines.clear()
        lineBuffer.clear()
        _transcriptLines.value = emptyList()
    }

    fun close() {
        _isRunning.value = false
        try {
            process.destroy()
        } catch (t: Throwable) {
            Timber.w(t, "Error destroying terminal process")
        }
    }
}
