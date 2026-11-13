package com.example.aiagent.core.linux.proot

import com.example.aiagent.core.linux.environment.LinuxEnvironmentManager
import com.example.aiagent.core.linux.filesystem.LinuxFilesystemManager
import com.example.aiagent.core.linux.profile.RuntimeProfile
import java.io.File

data class ProotCommand(
    val executable: File,
    val arguments: List<String>,
    val environment: Map<String, String>,
    val workingDirectory: File
)

interface ProotManager {
    fun buildInteractiveShellCommand(profile: RuntimeProfile): ProotCommand
    fun buildExecuteCommand(profile: RuntimeProfile, commandToRun: String): ProotCommand
}

class DefaultProotManager(
    private val filesystemManager: LinuxFilesystemManager,
    private val environmentManager: LinuxEnvironmentManager
) : ProotManager {

    override fun buildInteractiveShellCommand(profile: RuntimeProfile): ProotCommand {
        val defaultShell = environmentManager.getDefaultShell(profile)
        return buildProotCommand(profile, listOf(defaultShell, "-l"))
    }

    override fun buildExecuteCommand(profile: RuntimeProfile, commandToRun: String): ProotCommand {
        val defaultShell = environmentManager.getDefaultShell(profile)
        return buildProotCommand(profile, listOf(defaultShell, "-c", commandToRun))
    }

    private fun buildProotCommand(
        profile: RuntimeProfile,
        targetCommandAndArgs: List<String>
    ): ProotCommand {
        val prootBinary = filesystemManager.getProotBinaryFile(profile)
        val rootfsDir = filesystemManager.getRootfsDir(profile)
        val tempDir = filesystemManager.getTempDir()
        val shmDir = File(tempDir, "shm").apply { mkdirs() }
        val guestWorkDir = environmentManager.getDefaultWorkingDirectory(profile)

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

        // 6. Append target command and arguments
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
