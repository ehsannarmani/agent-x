package io.github.ehsannarmani.agentx.core.agent.tool

import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import timber.log.Timber
import java.io.BufferedReader
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.io.InterruptedIOException
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.system.measureTimeMillis

class RunCommandTool(
    private val json: Json
) : AgentTool {

    override val definition = ToolDefinition(
        name = "run_command",
        description = "Execute a Linux command inside the Debian PRoot environment. Returns stdout, stderr, and exit code. To run long-running servers or background daemons (like 'npm run dev', 'vite', 'python -m http.server', 'node server.js'), set 'is_daemon' to true so the server continues running in the background.",
        parametersSchema = buildJsonObject {
            put("type", "object")
            putJsonObject("properties") {
                putJsonObject("command") {
                    put("type", "string")
                    put("description", "The Linux shell command to execute in Bash.")
                }
                putJsonObject("working_directory") {
                    put("type", "string")
                    put("description", "Optional working directory in the guest Linux filesystem (defaults to /root).")
                }
                putJsonObject("timeout_seconds") {
                    put("type", "integer")
                    put("description", "Optional execution timeout in seconds (default 60).")
                }
                putJsonObject("is_daemon") {
                    put("type", "boolean")
                    put("description", "Set to true for long-running support processes, dev servers, or background services (e.g. 'npm run dev', 'vite', 'node server.js', 'python -m http.server'). When true, the command starts and continues running indefinitely in the background.")
                }
            }
            putJsonArray("required") {
                add(kotlinx.serialization.json.JsonPrimitive("command"))
            }
        }
    )

    override suspend fun execute(argumentsJson: String, context: ToolExecutionContext): ToolExecutionResult = withContext(Dispatchers.IO) {
        val rootObj = try {
            json.parseToJsonElement(argumentsJson).jsonObject
        } catch (e: Exception) {
            return@withContext ToolExecutionResult.failure("Invalid JSON arguments: ${e.message}")
        }

        val rawCommand = rootObj["command"]?.jsonPrimitive?.content ?: ""
        if (rawCommand.isBlank()) {
            return@withContext ToolExecutionResult.failure("Command parameter is required and cannot be empty.")
        }

        val workDir = rootObj["working_directory"]?.jsonPrimitive?.content ?: context.workingDirectory
        val timeoutSeconds = rootObj["timeout_seconds"]?.jsonPrimitive?.intOrNull ?: context.timeoutSeconds

        val explicitDaemon = rootObj["is_daemon"]?.jsonPrimitive?.booleanOrNull ?: false
        val trimmedCommand = rawCommand.trim()

        // Detect if command is wrapped in nohup / background &
        val nohupMatch = Regex("""^nohup\s+(.*?)\s*(?:>.*?)?\s*&\s*(?:sleep\s+\d+;\s*)?(?:cat\s+.*)?$""").find(trimmedCommand)
        val cleanCommand: String
        val isDaemon: Boolean

        if (nohupMatch != null) {
            cleanCommand = nohupMatch.groupValues[1].trim()
            isDaemon = true
        } else if (trimmedCommand.endsWith("&")) {
            cleanCommand = trimmedCommand.removeSuffix("&").trim()
            isDaemon = true
        } else {
            cleanCommand = trimmedCommand
            isDaemon = explicitDaemon
        }

        val daemonMgr = context.daemonProcessManager
        val effectiveDaemon = isDaemon && daemonMgr != null

        // Stop any previously running daemon in the same directory to avoid port conflicts
        if (effectiveDaemon) {
            val stoppedCount = daemonMgr?.stopProcessesForDirectory(workDir) ?: 0
            if (stoppedCount > 0) {
                Timber.d("Stopped $stoppedCount previous daemon(s) in $workDir")
            }
        }

        val profile = context.runtimeManager.getActiveProfile() ?: RuntimeProfile.DEBIAN_ARM64
        val prootCmd = context.prootManager.buildExecuteCommand(
            profile = profile,
            commandToRun = cleanCommand,
            workspace = context.workspace,
            workingDirectory = workDir,
            isDaemon = effectiveDaemon
        )

        val fullCommandList = listOf(prootCmd.executable.absolutePath) + prootCmd.arguments
        Timber.i("Executing agent command in PRoot (daemon=$effectiveDaemon): $cleanCommand (timeout: ${timeoutSeconds}s)")

        // Daemon Execution Branch
        if (effectiveDaemon && daemonMgr != null) {
            val startupWaitMs = 4000L
            val startTime = System.currentTimeMillis()
            val initialStdout = StringBuilder()
            val initialStderr = StringBuilder()
            val stopRequested = AtomicBoolean(false)
            var daemonProcess: Process? = null

            try {
                val pb = ProcessBuilder(fullCommandList)
                pb.directory(prootCmd.workingDirectory)
                pb.environment().putAll(prootCmd.environment)
                val process = pb.start()
                daemonProcess = process

                context.onRegisterCancelCallback?.invoke {
                    stopRequested.set(true)
                    process.destroyForcibly()
                }

                val stdReader = process.inputStream.bufferedReader()
                val errReader = process.errorStream.bufferedReader()

                while (System.currentTimeMillis() - startTime < startupWaitMs && !stopRequested.get()) {
                    while (stdReader.ready()) {
                        val line = stdReader.readLine() ?: break
                        initialStdout.append(line).append("\n")
                        context.onOutputChunk?.invoke(line + "\n", false)
                    }
                    while (errReader.ready()) {
                        val line = errReader.readLine() ?: break
                        initialStderr.append(line).append("\n")
                        context.onOutputChunk?.invoke(line + "\n", true)
                    }
                    if (!process.isAlive) {
                        break
                    }
                    delay(100)
                }

                if (stopRequested.get()) {
                    if (process.isAlive) process.destroyForcibly()
                    val partial = buildString {
                        if (initialStdout.isNotBlank()) append(initialStdout.toString().trimEnd()).append("\n")
                        if (initialStderr.isNotBlank()) append(initialStderr.toString().trimEnd()).append("\n")
                        append("[Command stopped by user]")
                    }
                    return@withContext ToolExecutionResult(
                        success = false,
                        output = partial,
                        exitCode = 130,
                        error = "Command stopped by user",
                        durationMs = System.currentTimeMillis() - startTime
                    )
                }

                while (stdReader.ready()) {
                    val line = stdReader.readLine() ?: break
                    initialStdout.append(line).append("\n")
                }
                while (errReader.ready()) {
                    val line = errReader.readLine() ?: break
                    initialStderr.append(line).append("\n")
                }

                if (!process.isAlive) {
                    val exitCode = process.exitValue()
                    val err = initialStderr.toString().trim().ifEmpty { initialStdout.toString().trim() }
                    return@withContext ToolExecutionResult.failure("Daemon process exited immediately with code $exitCode:\n$err")
                }

                val daemonInfo = daemonMgr.registerProcess(
                    command = cleanCommand,
                    workingDirectory = workDir,
                    process = process,
                    initialStdout = initialStdout.toString(),
                    initialStderr = initialStderr.toString(),
                    onChunk = context.onOutputChunk
                )

                val output = buildString {
                    appendLine("✓ Daemon process started successfully and is running in the background.")
                    appendLine("Daemon ID: ${daemonInfo.id}")
                    appendLine("Command: $cleanCommand")
                    appendLine("Working Directory: $workDir")
                    if (initialStdout.isNotBlank()) {
                        appendLine("\n--- Startup Output ---")
                        appendLine(initialStdout.toString().trim())
                    }
                    if (initialStderr.isNotBlank()) {
                        appendLine("\n--- Stderr ---")
                        appendLine(initialStderr.toString().trim())
                    }
                }

                return@withContext ToolExecutionResult(
                    success = true,
                    output = output.trim(),
                    durationMs = System.currentTimeMillis() - startTime
                )
            } catch (c: kotlinx.coroutines.CancellationException) {
                if (daemonProcess?.isAlive == true) daemonProcess.destroyForcibly()
                throw c
            } catch (t: Throwable) {
                if (daemonProcess?.isAlive == true) daemonProcess.destroyForcibly()
                Timber.e(t, "Failed to launch background daemon")
                return@withContext ToolExecutionResult.failure("Failed to launch background daemon: ${t.message}")
            }
        }

        // Synchronous Command Execution Branch
        var exitCode: Int? = null
        val stdoutOutput = StringBuilder()
        val stderrOutput = StringBuilder()
        var timedOut = false
        var isTruncated = false
        val stopRequested = AtomicBoolean(false)
        var runningProcess: Process? = null

        val duration = measureTimeMillis {
            try {
                val pb = ProcessBuilder(fullCommandList)
                pb.directory(prootCmd.workingDirectory)
                pb.environment().putAll(prootCmd.environment)

                val process = pb.start()
                runningProcess = process

                context.onRegisterCancelCallback?.invoke {
                    stopRequested.set(true)
                    process.destroyForcibly()
                }

                val stdoutReader = Thread {
                    try {
                        process.inputStream.bufferedReader().use { br ->
                            var line: String? = br.readLine()
                            var linesCount = 0
                            while (line != null) {
                                if (linesCount < 1000 && stdoutOutput.length < 50_000) {
                                    stdoutOutput.append(line).append("\n")
                                    context.onOutputChunk?.invoke(line + "\n", false)
                                } else {
                                    isTruncated = true
                                }
                                linesCount++
                                line = br.readLine()
                            }
                        }
                    } catch (_: InterruptedIOException) {
                        Timber.d("stdout reader interrupted as process finished or terminated")
                    } catch (_: IOException) {
                        Timber.d("stdout stream closed")
                    } catch (t: Throwable) {
                        Timber.w(t, "stdout reader error")
                    }
                }

                val stderrReader = Thread {
                    try {
                        process.errorStream.bufferedReader().use { br ->
                            var line: String? = br.readLine()
                            var linesCount = 0
                            while (line != null) {
                                if (linesCount < 500 && stderrOutput.length < 25_000) {
                                    stderrOutput.append(line).append("\n")
                                    context.onOutputChunk?.invoke(line + "\n", true)
                                } else {
                                    isTruncated = true
                                }
                                linesCount++
                                line = br.readLine()
                            }
                        }
                    } catch (_: InterruptedIOException) {
                        Timber.d("stderr reader interrupted as process finished or terminated")
                    } catch (_: IOException) {
                        Timber.d("stderr stream closed")
                    } catch (t: Throwable) {
                        Timber.w(t, "stderr reader error")
                    }
                }

                stdoutReader.start()
                stderrReader.start()

                val waitStartMs = System.currentTimeMillis()
                val timeoutMs = timeoutSeconds.toLong() * 1000L
                while (process.isAlive && !stopRequested.get()) {
                    if (System.currentTimeMillis() - waitStartMs >= timeoutMs) {
                        process.destroyForcibly()
                        timedOut = true
                        break
                    }
                    delay(50)
                }

                if (stopRequested.get() && process.isAlive) {
                    process.destroyForcibly()
                } else if (!timedOut && !stopRequested.get()) {
                    exitCode = runCatching { process.exitValue() }.getOrNull()
                }

                stdoutReader.join(500)
                stderrReader.join(500)

            } catch (c: kotlinx.coroutines.CancellationException) {
                if (runningProcess?.isAlive == true) runningProcess?.destroyForcibly()
                throw c
            } catch (t: Throwable) {
                if (runningProcess?.isAlive == true) runningProcess?.destroyForcibly()
                Timber.e(t, "Process execution failed")
                return@withContext ToolExecutionResult.failure("Process execution failed: ${t.message}")
            }
        }

        if (stopRequested.get()) {
            val stoppedOutput = buildString {
                if (stdoutOutput.isNotEmpty()) {
                    append(stdoutOutput.toString().trimEnd())
                }
                if (stderrOutput.isNotEmpty()) {
                    if (isNotEmpty()) append("\n[stderr]:\n")
                    append(stderrOutput.toString().trimEnd())
                }
                if (isNotEmpty()) append("\n")
                append("[Command stopped by user]")
            }
            return@withContext ToolExecutionResult(
                success = false,
                output = stoppedOutput,
                exitCode = 130,
                error = "Command stopped by user",
                durationMs = duration,
                isTruncated = isTruncated
            )
        }

        if (timedOut) {
            return@withContext ToolExecutionResult(
                success = false,
                output = stdoutOutput.toString() + "\n[Command timed out after ${timeoutSeconds} seconds]",
                exitCode = -1,
                error = "Command execution timed out after $timeoutSeconds seconds",
                durationMs = duration
            )
        }

        val resultOutput = buildString {
            if (stdoutOutput.isNotEmpty()) {
                append(stdoutOutput.toString().trimEnd())
            }
            if (stderrOutput.isNotEmpty()) {
                if (isNotEmpty()) append("\n[stderr]:\n")
                append(stderrOutput.toString().trimEnd())
            }
            if (isTruncated) {
                append("\n[Notice: Output truncated after exceeding 50KB / 1000 lines]")
            }
            if (isEmpty()) {
                append("(Command produced no output)")
            }
        }

        ToolExecutionResult(
            success = (exitCode == 0),
            output = resultOutput,
            exitCode = exitCode,
            error = if (exitCode != 0) "Process exited with non-zero code $exitCode" else null,
            durationMs = duration,
            isTruncated = isTruncated
        )
    }
}

class StopDaemonTool(
    private val json: Json
) : AgentTool {

    override val definition = ToolDefinition(
        name = "stop_daemon",
        description = "Stop a running background daemon or dev server (e.g. to restart it or free a port).",
        parametersSchema = buildJsonObject {
            put("type", "object")
            putJsonObject("properties") {
                putJsonObject("daemon_id") {
                    put("type", "string")
                    put("description", "Optional daemon ID (e.g. 'daemon-1'). If omitted or 'all', stops all running background daemons.")
                }
            }
        }
    )

    override suspend fun execute(argumentsJson: String, context: ToolExecutionContext): ToolExecutionResult = withContext(Dispatchers.IO) {
        val daemonMgr = context.daemonProcessManager
            ?: return@withContext ToolExecutionResult.failure("Daemon process manager not available.")

        val rootObj = try {
            json.parseToJsonElement(argumentsJson).jsonObject
        } catch (_: Exception) {
            buildJsonObject {}
        }

        val daemonId = rootObj["daemon_id"]?.jsonPrimitive?.content?.trim()
        if (daemonId.isNullOrBlank() || daemonId.equals("all", ignoreCase = true)) {
            val active = daemonMgr.getActiveProcesses()
            val count = active.size
            daemonMgr.stopAllProcesses()
            return@withContext ToolExecutionResult.success("Stopped all $count active background daemon(s).")
        }

        val stopped = daemonMgr.stopProcess(daemonId)
        if (stopped) {
            ToolExecutionResult.success("Successfully stopped daemon '$daemonId'.")
        } else {
            ToolExecutionResult.failure("Daemon '$daemonId' not found or was already stopped.")
        }
    }
}

class ReadFileTool(
    private val json: Json
) : AgentTool {

    override val definition = ToolDefinition(
        name = "read_file",
        description = "Read text content from a file inside the Debian Linux environment.",
        parametersSchema = buildJsonObject {
            put("type", "object")
            putJsonObject("properties") {
                putJsonObject("path") {
                    put("type", "string")
                    put("description", "Absolute or relative file path in the guest filesystem (e.g. /root/project/main.py).")
                }
                putJsonObject("start_line") {
                    put("type", "integer")
                    put("description", "Optional 1-based start line index.")
                }
                putJsonObject("end_line") {
                    put("type", "integer")
                    put("description", "Optional 1-based end line index.")
                }
            }
            putJsonArray("required") {
                add(kotlinx.serialization.json.JsonPrimitive("path"))
            }
        }
    )

    override suspend fun execute(argumentsJson: String, context: ToolExecutionContext): ToolExecutionResult = withContext(Dispatchers.IO) {
        val rootObj = try {
            json.parseToJsonElement(argumentsJson).jsonObject
        } catch (e: Exception) {
            return@withContext ToolExecutionResult.failure("Invalid JSON: ${e.message}")
        }

        val rawPath = rootObj["path"]?.jsonPrimitive?.content ?: ""
        if (rawPath.isBlank()) {
            return@withContext ToolExecutionResult.failure("Path parameter is required.")
        }

        val startLine = rootObj["start_line"]?.jsonPrimitive?.intOrNull ?: 1
        val endLine = rootObj["end_line"]?.jsonPrimitive?.intOrNull

        val profile = context.runtimeManager.getActiveProfile() ?: RuntimeProfile.DEBIAN_ARM64
        val rootfsDir = context.filesystemManager.getRootfsDir(profile)

        val targetFile = resolveGuestFile(rootfsDir, rawPath, context.workingDirectory, context.workspace)
        if (!targetFile.exists()) {
            return@withContext ToolExecutionResult.failure("File not found at path: '$rawPath' (resolved: ${targetFile.name})")
        }
        if (targetFile.isDirectory) {
            return@withContext ToolExecutionResult.failure("Target path is a directory, not a file: '$rawPath'")
        }

        val lines = try {
            targetFile.readLines()
        } catch (e: Exception) {
            return@withContext ToolExecutionResult.failure("Could not read file: ${e.message}")
        }

        val totalLines = lines.size
        val effectiveStart = (startLine - 1).coerceIn(0, totalLines)
        val effectiveEnd = if (endLine != null) endLine.coerceIn(effectiveStart, totalLines) else totalLines

        val selectedLines = lines.subList(effectiveStart, effectiveEnd)
        var isTruncated = false

        val sb = StringBuilder()
        sb.append("File: $rawPath ($totalLines lines total, viewing ${effectiveStart + 1} to $effectiveEnd)\n")
        sb.append("--------------------------------------------------\n")

        var charCount = 0
        for ((idx, line) in selectedLines.withIndex()) {
            val lineNum = effectiveStart + idx + 1
            val formattedLine = "$lineNum | $line\n"
            if (charCount + formattedLine.length > 40_000) {
                sb.append("... [Content truncated after 40KB]\n")
                isTruncated = true
                break
            }
            sb.append(formattedLine)
            charCount += formattedLine.length
        }

        ToolExecutionResult(
            success = true,
            output = sb.toString(),
            durationMs = 10,
            isTruncated = isTruncated
        )
    }
}

class WriteFileTool(
    private val json: Json
) : AgentTool {

    override val definition = ToolDefinition(
        name = "write_file",
        description = "Create or overwrite a file with given content inside the Debian Linux environment.",
        parametersSchema = buildJsonObject {
            put("type", "object")
            putJsonObject("properties") {
                putJsonObject("path") {
                    put("type", "string")
                    put("description", "Absolute or relative file path in the guest filesystem (e.g. /root/project/index.js).")
                }
                putJsonObject("content") {
                    put("type", "string")
                    put("description", "The text content to write into the file.")
                }
                putJsonObject("append") {
                    put("type", "boolean")
                    put("description", "Whether to append to existing file instead of overwriting (default: false).")
                }
            }
            putJsonArray("required") {
                add(kotlinx.serialization.json.JsonPrimitive("path"))
                add(kotlinx.serialization.json.JsonPrimitive("content"))
            }
        }
    )

    override suspend fun execute(argumentsJson: String, context: ToolExecutionContext): ToolExecutionResult = withContext(Dispatchers.IO) {
        val rootObj = try {
            json.parseToJsonElement(argumentsJson).jsonObject
        } catch (e: Exception) {
            return@withContext ToolExecutionResult.failure("Invalid JSON: ${e.message}")
        }

        val rawPath = rootObj["path"]?.jsonPrimitive?.content ?: ""
        val content = rootObj["content"]?.jsonPrimitive?.content ?: ""
        val append = rootObj["append"]?.jsonPrimitive?.booleanOrNull ?: false

        if (rawPath.isBlank()) {
            return@withContext ToolExecutionResult.failure("Path parameter is required.")
        }

        val profile = context.runtimeManager.getActiveProfile() ?: RuntimeProfile.DEBIAN_ARM64
        val rootfsDir = context.filesystemManager.getRootfsDir(profile)
        val targetFile = resolveGuestFile(rootfsDir, rawPath, context.workingDirectory, context.workspace)

        try {
            targetFile.parentFile?.mkdirs()
            if (append) {
                targetFile.appendText(content)
            } else {
                targetFile.writeText(content)
            }

            val byteCount = content.toByteArray().size
            val linesCount = content.lines().size
            val action = if (append) "appended to" else "written to"

            ToolExecutionResult(
                success = true,
                output = "Successfully $action '$rawPath' ($byteCount bytes, $linesCount lines).",
                durationMs = 15
            )
        } catch (e: Exception) {
            ToolExecutionResult.failure("Failed to write to file '$rawPath': ${e.message}")
        }
    }
}

class ListFilesTool(
    private val json: Json
) : AgentTool {

    override val definition = ToolDefinition(
        name = "list_files",
        description = "List files and directories in a given path in the Debian Linux environment.",
        parametersSchema = buildJsonObject {
            put("type", "object")
            putJsonObject("properties") {
                putJsonObject("path") {
                    put("type", "string")
                    put("description", "Guest path to inspect (defaults to /root).")
                }
                putJsonObject("recursive") {
                    put("type", "boolean")
                    put("description", "Whether to list subdirectories recursively (default: false).")
                }
            }
        }
    )

    override suspend fun execute(argumentsJson: String, context: ToolExecutionContext): ToolExecutionResult = withContext(Dispatchers.IO) {
        val rootObj = try {
            json.parseToJsonElement(argumentsJson).jsonObject
        } catch (_: Exception) {
            buildJsonObject {}
        }

        val rawPath = rootObj["path"]?.jsonPrimitive?.content ?: context.workingDirectory
        val recursive = rootObj["recursive"]?.jsonPrimitive?.booleanOrNull ?: false

        val profile = context.runtimeManager.getActiveProfile() ?: RuntimeProfile.DEBIAN_ARM64
        val rootfsDir = context.filesystemManager.getRootfsDir(profile)
        val targetDir = resolveGuestFile(rootfsDir, rawPath, context.workingDirectory, context.workspace)

        if (!targetDir.exists()) {
            return@withContext ToolExecutionResult.failure("Directory not found: '$rawPath'")
        }
        if (!targetDir.isDirectory) {
            return@withContext ToolExecutionResult.failure("Path is not a directory: '$rawPath'")
        }

        val sb = StringBuilder()
        sb.append("Directory listing for: $rawPath\n")
        sb.append("--------------------------------------------------\n")

        var count = 0
        if (recursive) {
            targetDir.walkTopDown().maxDepth(4).forEach { file ->
                if (count > 250) return@forEach
                val rel = file.relativeTo(targetDir).path
                if (rel.isNotEmpty()) {
                    val type = if (file.isDirectory) "[DIR] " else "[FILE]"
                    val size = if (file.isFile) " (${file.length()} bytes)" else ""
                    sb.append("$type $rel$size\n")
                    count++
                }
            }
        } else {
            targetDir.listFiles()?.sortedBy { it.name }?.forEach { file ->
                val type = if (file.isDirectory) "[DIR] " else "[FILE]"
                val size = if (file.isFile) " (${file.length()} bytes)" else ""
                sb.append("$type ${file.name}$size\n")
                count++
            }
        }

        if (count == 0) {
            sb.append("(Directory is empty)\n")
        }

        ToolExecutionResult(
            success = true,
            output = sb.toString(),
            durationMs = 15
        )
    }
}

class SearchFilesTool(
    private val json: Json
) : AgentTool {

    override val definition = ToolDefinition(
        name = "search_files",
        description = "Search for files by name pattern or search inside file contents in the Debian Linux environment.",
        parametersSchema = buildJsonObject {
            put("type", "object")
            putJsonObject("properties") {
                putJsonObject("path") {
                    put("type", "string")
                    put("description", "Path to search within (defaults to /root).")
                }
                putJsonObject("query") {
                    put("type", "string")
                    put("description", "File name pattern or text to search for.")
                }
                putJsonObject("content_search") {
                    put("type", "boolean")
                    put("description", "If true, search inside file contents instead of file names (default: false).")
                }
            }
            putJsonArray("required") {
                add(kotlinx.serialization.json.JsonPrimitive("query"))
            }
        }
    )

    override suspend fun execute(argumentsJson: String, context: ToolExecutionContext): ToolExecutionResult = withContext(Dispatchers.IO) {
        val rootObj = try {
            json.parseToJsonElement(argumentsJson).jsonObject
        } catch (e: Exception) {
            return@withContext ToolExecutionResult.failure("Invalid JSON: ${e.message}")
        }

        val query = rootObj["query"]?.jsonPrimitive?.content ?: ""
        if (query.isBlank()) {
            return@withContext ToolExecutionResult.failure("Query parameter cannot be empty.")
        }

        val rawPath = rootObj["path"]?.jsonPrimitive?.content ?: context.workingDirectory
        val contentSearch = rootObj["content_search"]?.jsonPrimitive?.booleanOrNull ?: false

        val profile = context.runtimeManager.getActiveProfile() ?: RuntimeProfile.DEBIAN_ARM64
        val rootfsDir = context.filesystemManager.getRootfsDir(profile)
        val targetDir = resolveGuestFile(rootfsDir, rawPath, context.workingDirectory, context.workspace)

        if (!targetDir.exists() || !targetDir.isDirectory) {
            return@withContext ToolExecutionResult.failure("Search path does not exist or is not a directory: '$rawPath'")
        }

        val matches = mutableListOf<String>()
        val maxMatches = 50

        targetDir.walkTopDown().maxDepth(5).forEach { file ->
            if (matches.size >= maxMatches) return@forEach

            val relPath = file.relativeTo(rootfsDir).path.replace('\\', '/')
            if (contentSearch) {
                if (file.isFile && file.length() < 500_000) {
                    try {
                        file.useLines { lines ->
                            lines.forEachIndexed { idx, line ->
                                if (line.contains(query, ignoreCase = true) && matches.size < maxMatches) {
                                    matches.add("/$relPath:${idx + 1}: ${line.trim().take(100)}")
                                }
                            }
                        }
                    } catch (_: Exception) {}
                }
            } else {
                if (file.name.contains(query, ignoreCase = true)) {
                    matches.add("/$relPath")
                }
            }
        }

        val sb = StringBuilder()
        sb.append("Search results for '$query' in '$rawPath' (${matches.size} matches found):\n")
        sb.append("--------------------------------------------------\n")
        if (matches.isEmpty()) {
            sb.append("(No matches found)\n")
        } else {
            matches.forEach { sb.append("- $it\n") }
            if (matches.size >= maxMatches) {
                sb.append("... [Showing first $maxMatches matches]\n")
            }
        }

        ToolExecutionResult(
            success = true,
            output = sb.toString(),
            durationMs = 20
        )
    }
}

/**
 * Resolves a guest path (e.g. "/storage/emulated/0/project/main.py", "/workspace/main.py", or "main.py") to its real location.
 * When pointing to the workspace or /workspace, maps directly to hostPath.
 */
private fun resolveGuestFile(
    rootfsDir: File,
    guestPath: String,
    currentWorkingDir: String,
    workspace: io.github.ehsannarmani.agentx.domain.workspace.model.Workspace? = null
): File {
    val normalizedGuest = guestPath.replace('\\', '/')
    val effectiveGuest = if (normalizedGuest.startsWith("/")) {
        normalizedGuest
    } else {
        val cwd = if (currentWorkingDir.endsWith("/")) currentWorkingDir else "$currentWorkingDir/"
        cwd + normalizedGuest
    }

    if (workspace != null) {
        val isInternalGuest = workspace.guestPath.startsWith("/root/workspaces") ||
                workspace.guestPath.startsWith("/workspaces") ||
                workspace.guestPath == "/workspace"

        val ext4WorkspaceDir = if (isInternalGuest) {
            val rel = if (workspace.guestPath == "/workspace") "root/workspaces/${workspace.id}" else workspace.guestPath.removePrefix("/")
            File(rootfsDir, rel).apply { mkdirs() }
        } else {
            null
        }

        // 1. Check workspace.guestPath
        val wsGuest = workspace.guestPath.trimEnd('/')
        if (effectiveGuest == wsGuest || effectiveGuest.startsWith("$wsGuest/")) {
            val relative = effectiveGuest.removePrefix(wsGuest).trimStart('/')
            return if (ext4WorkspaceDir != null) {
                if (relative.isEmpty()) ext4WorkspaceDir else File(ext4WorkspaceDir, relative)
            } else {
                if (relative.isEmpty()) File(workspace.hostPath) else File(workspace.hostPath, relative)
            }
        }

        // 2. Check /workspace alias
        if (effectiveGuest == "/workspace" || effectiveGuest.startsWith("/workspace/")) {
            val relative = effectiveGuest.removePrefix("/workspace").trimStart('/')
            return if (ext4WorkspaceDir != null) {
                if (relative.isEmpty()) ext4WorkspaceDir else File(ext4WorkspaceDir, relative)
            } else {
                if (relative.isEmpty()) File(workspace.hostPath) else File(workspace.hostPath, relative)
            }
        }

        // 3. Check workspace.hostPath
        val wsHost = workspace.hostPath.trimEnd('/')
        if (effectiveGuest == wsHost || effectiveGuest.startsWith("$wsHost/")) {
            val relative = effectiveGuest.removePrefix(wsHost).trimStart('/')
            return if (ext4WorkspaceDir != null) {
                if (relative.isEmpty()) ext4WorkspaceDir else File(ext4WorkspaceDir, relative)
            } else {
                if (relative.isEmpty()) File(workspace.hostPath) else File(workspace.hostPath, relative)
            }
        }
    }

    // Direct access to host storage if path is in /storage or /sdcard
    if (effectiveGuest.startsWith("/storage/") || effectiveGuest.startsWith("/sdcard")) {
        val candidate = File(effectiveGuest)
        if (candidate.exists() || candidate.parentFile?.exists() == true) {
            return candidate
        }
    }

    val trimmedRelative = effectiveGuest.trimStart('/')
    return File(rootfsDir, trimmedRelative)
}
