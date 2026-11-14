package io.github.ehsannarmani.agentx.core.linux.daemon

import timber.log.Timber
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class DaemonProcessInfo(
    val id: String,
    val command: String,
    val workingDirectory: String,
    val startedAt: Long = System.currentTimeMillis(),
    val process: Process,
    val stdoutBuffer: StringBuffer = StringBuffer(),
    val stderrBuffer: StringBuffer = StringBuffer()
) {
    val isAlive: Boolean get() = process.isAlive

    val exitCode: Int?
        get() = try {
            if (process.isAlive) null else process.exitValue()
        } catch (_: Exception) {
            null
        }

    fun getRecentLogs(maxLines: Int = 100): String {
        val lines = stdoutBuffer.toString().lines()
        val takeLines = lines.takeLast(maxLines).joinToString("\n")
        val err = stderrBuffer.toString().trim()
        return if (err.isNotEmpty()) "$takeLines\n[stderr]:\n$err" else takeLines
    }

    fun stop() {
        try {
            if (process.isAlive) {
                process.destroy()
                Thread.sleep(100)
                if (process.isAlive) {
                    process.destroyForcibly()
                }
            }
        } catch (e: Exception) {
            Timber.w(e, "Error stopping daemon process $id")
        }
    }
}

interface DaemonProcessManager {
    fun registerProcess(
        command: String,
        workingDirectory: String,
        process: Process,
        initialStdout: String = "",
        initialStderr: String = "",
        onChunk: ((String, Boolean) -> Unit)? = null
    ): DaemonProcessInfo

    fun getActiveProcesses(): List<DaemonProcessInfo>
    fun getProcess(id: String): DaemonProcessInfo?
    fun stopProcess(id: String): Boolean
    fun stopAllProcesses()
    fun stopProcessesForDirectory(directory: String): Int
}

class DefaultDaemonProcessManager : DaemonProcessManager {
    private val processes = ConcurrentHashMap<String, DaemonProcessInfo>()
    private val counter = AtomicInteger(1)

    override fun registerProcess(
        command: String,
        workingDirectory: String,
        process: Process,
        initialStdout: String,
        initialStderr: String,
        onChunk: ((String, Boolean) -> Unit)?
    ): DaemonProcessInfo {
        val id = "daemon-${counter.getAndIncrement()}"
        val info = DaemonProcessInfo(
            id = id,
            command = command,
            workingDirectory = workingDirectory,
            process = process
        )
        if (initialStdout.isNotEmpty()) {
            info.stdoutBuffer.append(initialStdout)
        }
        if (initialStderr.isNotEmpty()) {
            info.stderrBuffer.append(initialStderr)
        }

        // Background stdout reader thread to keep OS pipe buffers clear
        Thread({
            try {
                BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                    var line = reader.readLine()
                    while (line != null) {
                        info.stdoutBuffer.append(line).append("\n")
                        onChunk?.invoke(line + "\n", false)
                        line = reader.readLine()
                    }
                }
            } catch (_: Exception) {
            }
        }, "daemon-$id-stdout").apply {
            isDaemon = true
            start()
        }

        // Background stderr reader thread
        Thread({
            try {
                BufferedReader(InputStreamReader(process.errorStream)).use { reader ->
                    var line = reader.readLine()
                    while (line != null) {
                        info.stderrBuffer.append(line).append("\n")
                        onChunk?.invoke(line + "\n", true)
                        line = reader.readLine()
                    }
                }
            } catch (_: Exception) {
            }
        }, "daemon-$id-stderr").apply {
            isDaemon = true
            start()
        }

        processes[id] = info
        Timber.i("Registered background daemon $id: $command (dir: $workingDirectory)")
        return info
    }

    override fun getActiveProcesses(): List<DaemonProcessInfo> {
        val dead = processes.filterValues { !it.isAlive }.keys
        dead.forEach { processes.remove(it) }
        return processes.values.toList()
    }

    override fun getProcess(id: String): DaemonProcessInfo? {
        val p = processes[id]
        if (p != null && !p.isAlive) {
            processes.remove(id)
            return null
        }
        return p
    }

    override fun stopProcess(id: String): Boolean {
        val p = processes.remove(id) ?: return false
        p.stop()
        Timber.i("Stopped daemon $id: ${p.command}")
        return true
    }

    override fun stopAllProcesses() {
        for ((id, p) in processes) {
            p.stop()
            Timber.i("Stopped daemon $id")
        }
        processes.clear()
    }

    override fun stopProcessesForDirectory(directory: String): Int {
        var count = 0
        val norm = directory.trimEnd('/')
        for ((id, p) in processes) {
            if (p.workingDirectory.trimEnd('/') == norm) {
                p.stop()
                processes.remove(id)
                count++
            }
        }
        return count
    }
}
