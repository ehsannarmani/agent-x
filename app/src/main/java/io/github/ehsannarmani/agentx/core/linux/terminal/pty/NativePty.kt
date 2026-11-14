package io.github.ehsannarmani.agentx.core.linux.terminal.pty

import timber.log.Timber

/**
 * JNI wrapper for pseudoterminal (PTY) subsystem in `terminal_pty.c`.
 */
object NativePty {

    private var loaded = false

    init {
        try {
            System.loadLibrary("terminal-pty")
            loaded = true
            Timber.i("Loaded native terminal-pty library successfully")
        } catch (t: Throwable) {
            loaded = false
            Timber.w(t, "Native terminal-pty library could not be loaded; falling back to pipe process execution")
        }
    }

    fun isAvailable(): Boolean = loaded

    @JvmStatic
    external fun createSubprocess(
        cmd: String,
        cwd: String?,
        args: Array<String>?,
        envVars: Array<String>?,
        processIdArray: IntArray,
        rows: Int,
        columns: Int
    ): Int

    @JvmStatic
    external fun setPtyWindowSize(fd: Int, rows: Int, cols: Int)

    @JvmStatic
    external fun waitFor(pid: Int): Int

    @JvmStatic
    external fun close(fileDescriptor: Int)
}
