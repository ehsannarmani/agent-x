package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.linux.environment.DefaultLinuxEnvironmentManager
import io.github.ehsannarmani.agentx.core.linux.filesystem.LinuxFilesystemManager
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import io.github.ehsannarmani.agentx.core.linux.proot.DefaultProotManager
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProotManagerTest {

    private val filesystemManager = mockk<LinuxFilesystemManager>()
    private val environmentManager = DefaultLinuxEnvironmentManager()
    private val prootManager = DefaultProotManager(filesystemManager, environmentManager)

    @Test
    fun buildInteractiveShellCommand_constructsStandardProotArguments() {
        val mockBase = File("/data/user/0/io.github.ehsannarmani.agentx/files/linux")
        val mockRootfs = File(mockBase, "distributions/debian-arm64/rootfs")
        val mockProot = File(mockBase, "runtime/proot")
        val mockTemp = File(mockBase, "tmp")

        every { filesystemManager.getRootfsDir(any()) } returns mockRootfs
        every { filesystemManager.getProotBinaryFile(any()) } returns mockProot
        every { filesystemManager.getTempDir() } returns mockTemp
        every { filesystemManager.getRuntimeBinDir() } returns File(mockBase, "runtime")

        val cmd = prootManager.buildInteractiveShellCommand(RuntimeProfile.DEBIAN_ARM64)

        assertEquals(mockProot, cmd.executable)
        assertEquals(mockRootfs, cmd.workingDirectory)

        val args = cmd.arguments
        // Must contain fake root, hardlink emulation, sysvipc, and kill-on-exit
        assertTrue("-0 flag missing", args.contains("-0"))
        assertTrue("--link2symlink flag missing", args.contains("--link2symlink"))
        assertTrue("--sysvipc flag missing", args.contains("--sysvipc"))
        assertTrue("--kill-on-exit flag missing", args.contains("--kill-on-exit"))

        // Must bind guest rootfs
        val rIndex = args.indexOf("-r")
        assertTrue("-r flag missing", rIndex != -1 && args[rIndex + 1] == mockRootfs.absolutePath)

        // Must set guest working dir
        val wIndex = args.indexOf("-w")
        assertTrue("-w flag missing", wIndex != -1 && args[wIndex + 1] == "/root")

        // Must bind essential host directories
        assertTrue("Missing /dev bind", args.contains("/dev"))
        assertTrue("Missing /proc bind", args.contains("/proc"))
        assertTrue("Missing /sys bind", args.contains("/sys"))

        // Must invoke bash interactive login
        assertTrue(args.contains("/bin/bash"))
        assertTrue(args.contains("-l"))

        // Verify environment variables
        assertEquals("/root", cmd.environment["HOME"])
        assertEquals("C.UTF-8", cmd.environment["LANG"])
        assertEquals("xterm-256color", cmd.environment["TERM"])
        assertEquals("/bin/bash", cmd.environment["SHELL"])
        assertEquals("false", cmd.environment["npm_config_bin_links"])
    }

    @Test
    fun buildExecuteCommand_appendsCommandWithDashC() {
        val mockBase = File("/data/user/0/io.github.ehsannarmani.agentx/files/linux")
        val mockRootfs = File(mockBase, "distributions/debian-arm64/rootfs")
        val mockProot = File(mockBase, "runtime/proot")
        val mockTemp = File(mockBase, "tmp")

        every { filesystemManager.getRootfsDir(any()) } returns mockRootfs
        every { filesystemManager.getProotBinaryFile(any()) } returns mockProot
        every { filesystemManager.getTempDir() } returns mockTemp
        every { filesystemManager.getRuntimeBinDir() } returns File(mockBase, "runtime")

        val cmd = prootManager.buildExecuteCommand(RuntimeProfile.DEBIAN_ARM64, "uname -m && apt update")

        val args = cmd.arguments
        val cIndex = args.indexOf("-c")
        assertTrue("-c flag missing", cIndex != -1)
        assertEquals("uname -m && apt update", args[cIndex + 1])
        assertTrue("Non-daemon execution must contain --kill-on-exit", args.contains("--kill-on-exit"))
    }

    @Test
    fun buildExecuteCommand_withDaemon_omitsKillOnExit() {
        val mockBase = File("/data/user/0/io.github.ehsannarmani.agentx/files/linux")
        val mockRootfs = File(mockBase, "distributions/debian-arm64/rootfs")
        val mockProot = File(mockBase, "runtime/proot")
        val mockTemp = File(mockBase, "tmp")

        every { filesystemManager.getRootfsDir(any()) } returns mockRootfs
        every { filesystemManager.getProotBinaryFile(any()) } returns mockProot
        every { filesystemManager.getTempDir() } returns mockTemp
        every { filesystemManager.getRuntimeBinDir() } returns File(mockBase, "runtime")

        val cmd = prootManager.buildExecuteCommand(
            profile = RuntimeProfile.DEBIAN_ARM64,
            commandToRun = "npm run dev",
            isDaemon = true
        )

        val args = cmd.arguments
        org.junit.Assert.assertFalse("Daemon execution must omit --kill-on-exit", args.contains("--kill-on-exit"))
        assertTrue("Daemon execution must retain --sysvipc", args.contains("--sysvipc"))
    }
}
