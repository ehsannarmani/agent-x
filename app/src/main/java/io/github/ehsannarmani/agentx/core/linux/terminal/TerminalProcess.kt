package io.github.ehsannarmani.agentx.core.linux.terminal

import java.io.InputStream
import java.io.OutputStream

/**
 * Common abstraction representing an active Linux terminal process (native PTY or process fallback).
 */
interface TerminalProcess {
    val pid: Int
    val inputStream: InputStream
    val outputStream: OutputStream

    /**
     * Sends an interrupt signal (Ctrl+C / SIGINT) to the running process.
     */
    fun sendInterrupt()

    /**
     * Informs the process of terminal window dimension changes.
     */
    fun setWindowSize(rows: Int, columns: Int)

    /**
     * Waits for process completion and returns exit status.
     */
    fun waitFor(): Int

    /**
     * Terminates and cleans up the process.
     */
    fun destroy()
}
