package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.linux.environment.DefaultLinuxEnvironmentManager
import io.github.ehsannarmani.agentx.core.linux.filesystem.LinuxFilesystemManager
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import io.github.ehsannarmani.agentx.core.linux.proot.DefaultProotManager
import io.github.ehsannarmani.agentx.core.workspace.StoragePermissionManager
import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class ProotWorkspaceMountTest {

    private val filesystemManager = mockk<LinuxFilesystemManager>()
    private val environmentManager = DefaultLinuxEnvironmentManager()
    private val storagePermissionManager = mockk<StoragePermissionManager>()
    private lateinit var prootManager: DefaultProotManager

    private val mockBase = File("build/tmp/test_linux").apply { mkdirs() }
    private val mockRootfs = File(mockBase, "distributions/debian-arm64/rootfs").apply { mkdirs() }
    private val mockProot = File(mockBase, "runtime/proot").apply { parentFile?.mkdirs(); if (!exists()) createNewFile() }
    private val mockTemp = File(mockBase, "tmp").apply { mkdirs() }
    private val mockSharedRoot = File("build/tmp/test_shared").apply { mkdirs() }
    private val mockHostWorkspace = File(mockSharedRoot, "Projects/myapp").apply { mkdirs() }

    @Before
    fun setUp() {
        every { filesystemManager.getRootfsDir(any()) } returns mockRootfs
        every { filesystemManager.getProotBinaryFile(any()) } returns mockProot
        every { filesystemManager.getTempDir() } returns mockTemp
        every { filesystemManager.getRuntimeBinDir() } returns File(mockBase, "runtime")
        every { storagePermissionManager.getSharedStorageRoot() } returns mockSharedRoot
        every { storagePermissionManager.hasAllFilesAccess() } returns true

        prootManager = DefaultProotManager(
            filesystemManager = filesystemManager,
            environmentManager = environmentManager,
            storagePermissionManager = storagePermissionManager
        )
    }

    @Test
    fun buildProotCommand_bindsWorkspaceAndSharedStorageDirectly() {
        val workspace = Workspace(
            id = "ws_test",
            name = "My App",
            hostPath = mockHostWorkspace.absolutePath,
            guestPath = "/workspace"
        )

        val cmd = prootManager.buildInteractiveShellCommand(
            profile = RuntimeProfile.DEBIAN_ARM64,
            workspace = workspace
        )

        val args = cmd.arguments

        // Check essential flags
        assertTrue(args.contains("--sysvipc"))
        assertTrue(args.contains("--kill-on-exit"))

        // Check ext4 workspace alias bind mount
        val ext4Dir = File(mockRootfs, "root/workspaces/ws_test")
        val expectedWsBind = "${ext4Dir.absolutePath}:/workspace"
        val bIndex = args.indexOf(expectedWsBind)
        assertTrue("Missing workspace bind mount $expectedWsBind", bIndex != -1 && args[bIndex - 1] == "-b")

        // Check shared storage bind mount
        val expectedSharedBind = "${mockSharedRoot.absolutePath}:/storage/shared"
        val sIndex = args.indexOf(expectedSharedBind)
        assertTrue("Missing shared storage bind mount $expectedSharedBind", sIndex != -1 && args[sIndex - 1] == "-b")

        // Check working directory set to guestPath
        val wIndex = args.indexOf("-w")
        assertTrue("-w flag missing", wIndex != -1)
        assertEquals("/workspace", args[wIndex + 1])
    }

    @Test
    fun buildProotCommand_bindsWorkspaceToHostPathAndWorkspaceAlias() {
        val workspace = Workspace(
            id = "ws_test_host_path",
            name = "My App",
            hostPath = mockHostWorkspace.absolutePath,
            guestPath = mockHostWorkspace.absolutePath
        )

        val cmd = prootManager.buildInteractiveShellCommand(
            profile = RuntimeProfile.DEBIAN_ARM64,
            workspace = workspace
        )

        val args = cmd.arguments

        // Check exact host path bind mount in Linux
        val expectedHostBind = "${mockHostWorkspace.absolutePath}:${mockHostWorkspace.absolutePath}"
        val hIndex = args.indexOf(expectedHostBind)
        assertTrue("Missing exact host path bind $expectedHostBind", hIndex != -1 && args[hIndex - 1] == "-b")

        // Check alias /workspace bind mount
        val expectedAliasBind = "${mockHostWorkspace.absolutePath}:/workspace"
        val aIndex = args.indexOf(expectedAliasBind)
        assertTrue("Missing workspace alias bind $expectedAliasBind", aIndex != -1 && args[aIndex - 1] == "-b")

        // Check working directory set to host path
        val wIndex = args.indexOf("-w")
        assertTrue("-w flag missing", wIndex != -1)
        assertEquals(mockHostWorkspace.absolutePath, args[wIndex + 1])
    }

    @Test
    fun buildExecuteCommand_usesExplicitWorkingDirectoryInsideWorkspace() {
        val workspace = Workspace(
            id = "ws_test",
            name = "My App",
            hostPath = mockHostWorkspace.absolutePath,
            guestPath = "/workspace"
        )

        val cmd = prootManager.buildExecuteCommand(
            profile = RuntimeProfile.DEBIAN_ARM64,
            commandToRun = "npm run build",
            workspace = workspace,
            workingDirectory = "/workspace/client"
        )

        val args = cmd.arguments

        // Check custom working directory
        val wIndex = args.indexOf("-w")
        assertTrue("-w flag missing", wIndex != -1)
        assertEquals("/workspace/client", args[wIndex + 1])

        // Check command
        val cIndex = args.indexOf("-c")
        assertTrue("-c flag missing", cIndex != -1)
        assertEquals("npm run build", args[cIndex + 1])
    }

    @Test
    fun buildCommand_withoutWorkspace_defaultsToRoot() {
        val cmd = prootManager.buildInteractiveShellCommand(
            profile = RuntimeProfile.DEBIAN_ARM64,
            workspace = null
        )

        val args = cmd.arguments
        val wIndex = args.indexOf("-w")
        assertTrue("-w flag missing", wIndex != -1)
        assertEquals("/root", args[wIndex + 1])
    }

    @Test
    fun buildProotCommand_nativeExt4WorkspaceMountsInternalExt4Dir() {
        val workspace = Workspace(
            id = "ws_ext4",
            name = "My Ext4 App",
            hostPath = mockHostWorkspace.absolutePath,
            guestPath = "/root/workspaces/ws_ext4"
        )

        val cmd = prootManager.buildInteractiveShellCommand(
            profile = RuntimeProfile.DEBIAN_ARM64,
            workspace = workspace
        )

        val args = cmd.arguments
        assertTrue(args.contains("--sysvipc"))
        assertTrue(args.contains("--kill-on-exit"))

        val expectedExt4Dir = File(mockRootfs, "root/workspaces/ws_ext4").absolutePath
        val expectedAliasBind = "$expectedExt4Dir:/workspace"
        assertTrue("Missing ext4 /workspace bind $expectedAliasBind", args.contains(expectedAliasBind))

        val wIndex = args.indexOf("-w")
        assertEquals("/root/workspaces/ws_ext4", args[wIndex + 1])
    }
}
