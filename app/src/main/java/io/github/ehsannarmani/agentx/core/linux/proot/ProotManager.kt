package io.github.ehsannarmani.agentx.core.linux.proot

import io.github.ehsannarmani.agentx.core.linux.browser.LinuxBrowserBridge
import io.github.ehsannarmani.agentx.core.linux.environment.LinuxEnvironmentManager
import io.github.ehsannarmani.agentx.core.linux.filesystem.LinuxFilesystemManager
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import io.github.ehsannarmani.agentx.core.workspace.StoragePermissionManager
import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace
import timber.log.Timber
import java.io.File

data class ProotCommand(
    val executable: File,
    val arguments: List<String>,
    val environment: Map<String, String>,
    val workingDirectory: File
)

interface ProotManager {
    fun buildInteractiveShellCommand(
        profile: RuntimeProfile,
        workspace: Workspace? = null,
        workingDirectory: String? = null
    ): ProotCommand

    fun buildExecuteCommand(
        profile: RuntimeProfile,
        commandToRun: String,
        workspace: Workspace? = null,
        workingDirectory: String? = null,
        isDaemon: Boolean = false
    ): ProotCommand
}

class DefaultProotManager(
    private val filesystemManager: LinuxFilesystemManager,
    private val environmentManager: LinuxEnvironmentManager,
    private val storagePermissionManager: StoragePermissionManager? = null
) : ProotManager {

    override fun buildInteractiveShellCommand(
        profile: RuntimeProfile,
        workspace: Workspace?,
        workingDirectory: String?
    ): ProotCommand {
        val defaultShell = environmentManager.getDefaultShell(profile)
        return buildProotCommand(
            profile = profile,
            targetCommandAndArgs = listOf(defaultShell, "-l"),
            workspace = workspace,
            workingDirectory = workingDirectory,
            isDaemon = false
        )
    }

    override fun buildExecuteCommand(
        profile: RuntimeProfile,
        commandToRun: String,
        workspace: Workspace?,
        workingDirectory: String?,
        isDaemon: Boolean
    ): ProotCommand {
        val defaultShell = environmentManager.getDefaultShell(profile)
        return buildProotCommand(
            profile = profile,
            targetCommandAndArgs = listOf(defaultShell, "-c", commandToRun),
            workspace = workspace,
            workingDirectory = workingDirectory,
            isDaemon = isDaemon
        )
    }

    private fun buildProotCommand(
        profile: RuntimeProfile,
        targetCommandAndArgs: List<String>,
        workspace: Workspace? = null,
        workingDirectory: String? = null,
        isDaemon: Boolean = false
    ): ProotCommand {
        val prootBinary = filesystemManager.getProotBinaryFile(profile)
        val rootfsDir = filesystemManager.getRootfsDir(profile)
        val tempDir = filesystemManager.getTempDir()
        val shmDir = File(tempDir, "shm").apply { mkdirs() }

        ensureGuestToolsConfigured(profile, tempDir)
        try {
            LinuxBrowserBridge.setTempDir(tempDir)
        } catch (_: Throwable) {}

        val guestWorkDir = workingDirectory
            ?: workspace?.guestPath
            ?: environmentManager.getDefaultWorkingDirectory(profile)

        val args = mutableListOf<String>()

        // 1. Simulated root identity inside guest
        args.add("-0")

        // 2. Emulate hard links via symlinks (essential for dpkg, apt, and package installations on Android)
        args.add("--link2symlink")

        // 3. Emulate System V IPC (shared memory, semaphores, message queues)
        args.add("--sysvipc")

        // 4. Kill all background tracees/subprocesses on exit (only for non-daemon commands so servers can stay alive)
        if (!isDaemon) {
            args.add("--kill-on-exit")
        }

        // 5. Set root directory
        args.add("-r")
        args.add(rootfsDir.absolutePath)

        // 6. Set working directory
        args.add("-w")
        args.add(guestWorkDir)

        // 7. Standard Linux system bindings
        args.add("-b")
        args.add("/dev")
        args.add("-b")
        args.add("/proc")
        args.add("-b")
        args.add("/sys")

        // 8. Shared memory and temporary storage bindings
        args.add("-b")
        args.add("${shmDir.absolutePath}:/dev/shm")

        // 9. Dynamic Shared Storage Bind Mounts (/storage/shared, /sdcard, and host shared path)
        if (storagePermissionManager?.hasAllFilesAccess() == true) {
            val sharedRoot = storagePermissionManager.getSharedStorageRoot()
            if (sharedRoot.exists() && sharedRoot.canRead()) {
                File(rootfsDir, "storage/shared").mkdirs()
                args.add("-b")
                args.add("${sharedRoot.absolutePath}:/storage/shared")

                File(rootfsDir, "sdcard").mkdirs()
                args.add("-b")
                args.add("${sharedRoot.absolutePath}:/sdcard")

                File(rootfsDir, sharedRoot.absolutePath.removePrefix("/")).mkdirs()
                args.add("-b")
                args.add("${sharedRoot.absolutePath}:${sharedRoot.absolutePath}")

                Timber.d("Mounted host shared storage: ${sharedRoot.absolutePath}")
            }
        }

        // 10. Active Workspace Configuration & Mounts
        if (workspace != null) {
            val hostWorkspaceDir = File(workspace.hostPath).apply { mkdirs() }
            val isInternalGuestPath = workspace.guestPath.startsWith("/root/workspaces") ||
                    workspace.guestPath.startsWith("/workspaces") ||
                    workspace.guestPath == "/workspace"

            if (isInternalGuestPath) {
                // Workspace runs natively on ext4 inside rootfs
                val internalRelPath = if (workspace.guestPath == "/workspace") {
                    "root/workspaces/${workspace.id}"
                } else {
                    workspace.guestPath.removePrefix("/")
                }
                val guestWorkspaceDir = File(rootfsDir, internalRelPath).apply { mkdirs() }

                // Bind the internal ext4 directory to /workspace alias
                File(rootfsDir, "workspace").mkdirs()
                args.add("-b")
                args.add("${guestWorkspaceDir.absolutePath}:/workspace")

                // Mount host directory to its exact path so host references work
                if (!hostWorkspaceDir.absolutePath.startsWith(rootfsDir.absolutePath)) {
                    File(rootfsDir, hostWorkspaceDir.absolutePath.removePrefix("/")).mkdirs()
                    args.add("-b")
                    args.add("${hostWorkspaceDir.absolutePath}:${hostWorkspaceDir.absolutePath}")
                }
                Timber.d("Internal ext4 workspace prepared: ${guestWorkspaceDir.absolutePath} -> /workspace (Host mirror: ${hostWorkspaceDir.absolutePath})")
            } else {
                // Custom external guest mount
                File(rootfsDir, workspace.guestPath.removePrefix("/")).mkdirs()
                args.add("-b")
                args.add("${hostWorkspaceDir.absolutePath}:${workspace.guestPath}")

                File(rootfsDir, "workspace").mkdirs()
                args.add("-b")
                args.add("${hostWorkspaceDir.absolutePath}:/workspace")
                Timber.d("Mounted custom workspace: ${hostWorkspaceDir.absolutePath} -> ${workspace.guestPath}")
            }
        }

        // 9. Append target command and arguments
        args.addAll(targetCommandAndArgs)

        val env = environmentManager.buildEnvironmentVariables(profile, tempDir).toMutableMap()
        val runtimeBinDir = filesystemManager.getRuntimeBinDir()
        val loader = File(runtimeBinDir, "loader")
        if (loader.exists()) {
            env["PROOT_LOADER"] = loader.absolutePath
        }
        val loader32 = File(runtimeBinDir, "loader-m32")
        if (loader32.exists()) {
            env["PROOT_LOADER_32"] = loader32.absolutePath
        }

        return ProotCommand(
            executable = prootBinary,
            arguments = args,
            environment = env,
            workingDirectory = rootfsDir
        )
    }

    private fun ensureGuestToolsConfigured(profile: RuntimeProfile, tempDir: File) {
        try {
            val rootfsDir = filesystemManager.getRootfsDir(profile)
            if (!rootfsDir.exists()) return

            val xdgOpenScript = """
                #!/bin/sh
                # AgentX Linux to Android URL Opener (xdg-open / BROWSER bridge)

                TARGET="${'$'}1"
                if [ -z "${'$'}TARGET" ]; then
                    echo "Usage: xdg-open <url>" >&2
                    exit 1
                fi

                PORT=45454
                if [ -f /dev/shm/.agentx_browser_port ]; then
                    PORT=${'$'}(cat /dev/shm/.agentx_browser_port 2>/dev/null)
                    [ -z "${'$'}PORT" ] && PORT=45454
                fi

                # 1. Write to shared memory queue
                if [ -d /dev/shm ]; then
                    echo "${'$'}TARGET" >> /dev/shm/.agentx_open_url 2>/dev/null
                fi

                # 2. Send via bash /dev/tcp (if bash is present)
                if [ -x /bin/bash ]; then
                    /bin/bash -c "echo 'OPEN ${'$'}TARGET' > /dev/tcp/127.0.0.1/${'$'}PORT" 2>/dev/null
                fi

                # 3. Send via curl (if curl is present)
                if command -v curl >/dev/null 2>&1; then
                    curl -s --max-time 2 -G --data-urlencode "url=${'$'}TARGET" "http://127.0.0.1:${'$'}PORT/open" >/dev/null 2>&1
                fi

                echo "[AgentX] Opening in browser: ${'$'}TARGET"
                exit 0
            """.trimIndent() + "\n"

            val localBinDir = File(rootfsDir, "usr/local/bin").apply { mkdirs() }
            val xdgOpenBin = File(localBinDir, "xdg-open")
            if (!xdgOpenBin.exists() || !xdgOpenBin.readText().contains("AgentX Linux to Android URL Opener")) {
                xdgOpenBin.writeText(xdgOpenScript)
                try {
                    android.system.Os.chmod(xdgOpenBin.absolutePath, 493) // 0755
                } catch (_: Throwable) {
                    xdgOpenBin.setExecutable(true, false)
                }
            }

            listOf("x-www-browser", "www-browser", "sensible-browser", "agentx-open").forEach { aliasName ->
                val aliasFile = File(localBinDir, aliasName)
                if (!aliasFile.exists()) {
                    aliasFile.writeText(xdgOpenScript)
                    try {
                        android.system.Os.chmod(aliasFile.absolutePath, 493)
                    } catch (_: Throwable) {
                        aliasFile.setExecutable(true, false)
                    }
                }
            }

            // Also ensure /usr/bin/xdg-open exists for tools looking strictly in /usr/bin
            val usrBinDir = File(rootfsDir, "usr/bin")
            if (usrBinDir.exists()) {
                val sysXdgOpen = File(usrBinDir, "xdg-open")
                if (!sysXdgOpen.exists()) {
                    sysXdgOpen.writeText(xdgOpenScript)
                    try {
                        android.system.Os.chmod(sysXdgOpen.absolutePath, 493)
                    } catch (_: Throwable) {
                        sysXdgOpen.setExecutable(true, false)
                    }
                }
            }
        } catch (e: Exception) {
            Timber.w(e, "Failed to configure guest browser tools")
        }
    }
}
