package com.example.aiagent.core.linux.terminal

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
        val sanitized = chunk.replace("\r\n", "\n").replace("\r", "\n")
        var startIndex = 0

        while (startIndex < sanitized.length) {
            val nextNewline = sanitized.indexOf('\n', startIndex)
            if (nextNewline != -1) {
                lineBuffer.append(sanitized.substring(startIndex, nextNewline))
                appendLine(lineBuffer.toString())
                lineBuffer.clear()
                startIndex = nextNewline + 1
            } else {
                lineBuffer.append(sanitized.substring(startIndex))
                break
            }
        }

        // Emit current active line if buffer has partial line (e.g. command prompt "root@localhost:~# ")
        if (lineBuffer.isNotEmpty()) {
            val currentLines = lines.toList() + lineBuffer.toString()
            _transcriptLines.value = currentLines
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
