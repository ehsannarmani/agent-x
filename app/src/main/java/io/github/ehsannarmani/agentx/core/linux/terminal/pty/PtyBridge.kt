package io.github.ehsannarmani.agentx.core.linux.terminal.pty

import android.os.ParcelFileDescriptor
import android.os.Process as AndroidProcess
import io.github.ehsannarmani.agentx.core.linux.terminal.TerminalProcess
import timber.log.Timber
import java.io.File
import java.io.FileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream

interface PtyBridge {
    fun isNativePtySupported(): Boolean

    fun spawnProcess(
        executable: File,
        workingDir: File,
        arguments: List<String>,
        environment: Map<String, String>,
        rows: Int = 24,
        columns: Int = 80
    ): TerminalProcess
}

class DefaultPtyBridge : PtyBridge {

    override fun isNativePtySupported(): Boolean = NativePty.isAvailable()

    override fun spawnProcess(
        executable: File,
        workingDir: File,
        arguments: List<String>,
        environment: Map<String, String>,
        rows: Int,
        columns: Int
    ): TerminalProcess {
        return if (NativePty.isAvailable()) {
            try {
                spawnNativePtyProcess(executable, workingDir, arguments, environment, rows, columns)
            } catch (t: Throwable) {
                Timber.w(t, "Native PTY spawn failed; falling back to ProcessBuilder")
                spawnStandardProcess(executable, workingDir, arguments, environment)
            }
        } else {
            spawnStandardProcess(executable, workingDir, arguments, environment)
        }
    }

    private fun spawnNativePtyProcess(
        executable: File,
        workingDir: File,
        arguments: List<String>,
        environment: Map<String, String>,
        rows: Int,
        columns: Int
    ): TerminalProcess {
        val pidArray = IntArray(1)
        val envArray = environment.map { "${it.key}=${it.value}" }.toTypedArray()
        val argsArray = (listOf(executable.name) + arguments).toTypedArray()

        val ptmFd = NativePty.createSubprocess(
            cmd = executable.absolutePath,
            cwd = workingDir.absolutePath,
            args = argsArray,
            envVars = envArray,
            processIdArray = pidArray,
            rows = rows,
            columns = columns
        )

        val pid = pidArray[0]
        val pfd = try {
            ParcelFileDescriptor.adoptFd(ptmFd)
        } catch (t: Throwable) {
            // Fallback reflection wrap if ParcelFileDescriptor is unavailable
            null
        }

        val fd = pfd?.fileDescriptor ?: wrapFileDescriptorReflection(ptmFd)
        val inStream = FileInputStream(fd)
        val outStream = FileOutputStream(fd)

        return NativePtyTerminalProcess(
            pid = pid,
            masterFd = ptmFd,
            pfd = pfd,
            inputStream = inStream,
            outputStream = outStream
        )
    }

    private fun spawnStandardProcess(
        executable: File,
        workingDir: File,
        arguments: List<String>,
        environment: Map<String, String>
    ): TerminalProcess {
        val command = listOf(executable.absolutePath) + arguments
        val pb = ProcessBuilder(command)
        pb.directory(workingDir)
        pb.environment().putAll(environment)
        pb.redirectErrorStream(true)

        val process = pb.start()
        return StandardPipeTerminalProcess(process)
    }

    private fun wrapFileDescriptorReflection(fdInt: Int): FileDescriptor {
        val fd = FileDescriptor()
        try {
            val field = try {
                FileDescriptor::class.java.getDeclaredField("descriptor")
            } catch (e: NoSuchFieldException) {
                FileDescriptor::class.java.getDeclaredField("fd")
            }
            field.isAccessible = true
            field.setInt(fd, fdInt)
        } catch (e: Throwable) {
            Timber.e(e, "Could not set file descriptor via reflection")
        }
        return fd
    }
}

private class NativePtyTerminalProcess(
    override val pid: Int,
    private val masterFd: Int,
    private val pfd: ParcelFileDescriptor?,
    override val inputStream: InputStream,
    override val outputStream: OutputStream
) : TerminalProcess {

    @Volatile
    private var isDestroyed = false

    override fun sendInterrupt() {
        // Send ASCII ETX (Ctrl+C) to PTY
        try {
            outputStream.write(byteArrayOf(0x03))
            outputStream.flush()
        } catch (t: Throwable) {
            Timber.w(t, "Failed to send interrupt signal to PTY")
        }
    }

    override fun setWindowSize(rows: Int, columns: Int) {
        if (!isDestroyed) {
            try {
                NativePty.setPtyWindowSize(masterFd, rows, columns)
            } catch (t: Throwable) {
                Timber.w(t, "Failed to set PTY window size")
            }
        }
    }

    override fun waitFor(): Int {
        return NativePty.waitFor(pid)
    }

    override fun destroy() {
        if (!isDestroyed) {
            isDestroyed = true
            try {
                inputStream.close()
            } catch (_: Throwable) {}
            try {
                outputStream.close()
            } catch (_: Throwable) {}
            try {
                pfd?.close() ?: NativePty.close(masterFd)
            } catch (_: Throwable) {}
            try {
                AndroidProcess.sendSignal(pid, 9) // SIGKILL
            } catch (_: Throwable) {}
        }
    }
}

private class StandardPipeTerminalProcess(
    private val process: Process
) : TerminalProcess {

    override val pid: Int = try {
        // Retrieve process pid if available
        val method = process.javaClass.getMethod("pid")
        (method.invoke(process) as? Long)?.toInt() ?: 0
    } catch (_: Throwable) {
        0
    }

    override val inputStream: InputStream = process.inputStream
    override val outputStream: OutputStream = process.outputStream

    override fun sendInterrupt() {
        try {
            outputStream.write(byteArrayOf(0x03))
            outputStream.flush()
        } catch (_: Throwable) {}
    }

    override fun setWindowSize(rows: Int, columns: Int) {
        // No-op for standard pipe process
    }

    override fun waitFor(): Int {
        return process.waitFor()
    }

    override fun destroy() {
        process.destroyForcibly()
    }
}
