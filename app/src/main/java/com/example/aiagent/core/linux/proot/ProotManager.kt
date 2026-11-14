package com.example.aiagent.core.linux.proot

import com.example.aiagent.core.linux.environment.LinuxEnvironmentManager
import com.example.aiagent.core.linux.filesystem.LinuxFilesystemManager
import com.example.aiagent.core.linux.profile.RuntimeProfile
import com.example.aiagent.core.workspace.StoragePermissionManager
import com.example.aiagent.domain.workspace.model.Workspace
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
        workingDirectory: String? = null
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
            workingDirectory = workingDirectory
        )
    }

    override fun buildExecuteCommand(
        profile: RuntimeProfile,
        commandToRun: String,
        workspace: Workspace?,
        workingDirectory: String?
    ): ProotCommand {
        val defaultShell = environmentManager.getDefaultShell(profile)
        return buildProotCommand(
            profile = profile,
            targetCommandAndArgs = listOf(defaultShell, "-c", commandToRun),
            workspace = workspace,
            workingDirectory = workingDirectory
        )
    }

    private fun buildProotCommand(
        profile: RuntimeProfile,
        targetCommandAndArgs: List<String>,
        workspace: Workspace? = null,
        workingDirectory: String? = null
    ): ProotCommand {
        val prootBinary = filesystemManager.getProotBinaryFile(profile)
        val rootfsDir = filesystemManager.getRootfsDir(profile)
        val tempDir = filesystemManager.getTempDir()
        val shmDir = File(tempDir, "shm").apply { mkdirs() }

        val guestWorkDir = workingDirectory
            ?: workspace?.guestPath
            ?: environmentManager.getDefaultWorkingDirectory(profile)

        val args = mutableListOf<String>()

        // 1. Simulated root identity inside guest
        args.add("-0")

        // 2. Emulate hard links via symlinks (essential for dpkg, apt, and package installations on Android)
        args.add("--link2symlink")

        // 3. Set root directory
        args.add("-r")
        args.add(rootfsDir.absolutePath)

        // 4. Set working directory
        args.add("-w")
        args.add(guestWorkDir)

        // 5. Standard Linux system bindings
        args.add("-b")
        args.add("/dev")
        args.add("-b")
        args.add("/proc")
        args.add("-b")
        args.add("/sys")

        // 6. Shared memory and temporary storage bindings
        args.add("-b")
        args.add("${shmDir.absolutePath}:/dev/shm")

        // 7. Dynamic Shared Storage Bind Mounts (/storage/shared, /sdcard, and host shared path)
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

        // 8. Active Workspace Bind Mount
        if (workspace != null) {
            val hostWorkspaceDir = File(workspace.hostPath).apply { mkdirs() }
            File(rootfsDir, workspace.guestPath.removePrefix("/")).mkdirs()
            args.add("-b")
            args.add("${hostWorkspaceDir.absolutePath}:${workspace.guestPath}")

            if (workspace.guestPath != "/workspace") {
                File(rootfsDir, "workspace").mkdirs()
                args.add("-b")
                args.add("${hostWorkspaceDir.absolutePath}:/workspace")
            }
            Timber.d("Mounted workspace: ${hostWorkspaceDir.absolutePath} -> ${workspace.guestPath}")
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
}
