package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.workspace.DefaultWorkspaceSyncManager
import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class WorkspaceSyncManagerTest {

    private lateinit var syncManager: DefaultWorkspaceSyncManager
    private val testBaseDir = File("build/tmp/test_sync").apply { mkdirs() }
    private val hostDir = File(testBaseDir, "host_project").apply { mkdirs() }
    private val mockRootfs = File(testBaseDir, "rootfs").apply { mkdirs() }

    private val testWorkspace = Workspace(
        id = "ws_sync_test",
        name = "Sync Test Project",
        hostPath = hostDir.absolutePath,
        guestPath = "/root/workspaces/ws_sync_test"
    )

    @Before
    fun setUp() {
        testBaseDir.deleteRecursively()
        testBaseDir.mkdirs()
        hostDir.mkdirs()
        mockRootfs.mkdirs()
        syncManager = DefaultWorkspaceSyncManager()
    }

    @Test
    fun syncHostToGuest_copiesSourceFilesAndIgnoresNodeModulesAndBuild() {
        // Create source files on host
        File(hostDir, "package.json").writeText("{\"name\": \"my-app\"}")
        val srcDir = File(hostDir, "src").apply { mkdirs() }
        File(srcDir, "App.jsx").writeText("export default function App() {}")

        // Create ignored directories on host
        val nodeModules = File(hostDir, "node_modules/react").apply { mkdirs() }
        File(nodeModules, "index.js").writeText("// react code")
        val buildDir = File(hostDir, "dist").apply { mkdirs() }
        File(buildDir, "bundle.js").writeText("// bundle")
        val gitDir = File(hostDir, ".git/objects").apply { mkdirs() }
        File(gitDir, "gitobj").writeText("gitdata")
        File(hostDir, "test.log").writeText("error log")

        val result = syncManager.syncHostToGuest(testWorkspace, mockRootfs)

        assertTrue(result.isSuccess)
        assertEquals(2, result.filesCopied) // Only package.json and App.jsx

        val guestDir = File(mockRootfs, "root/workspaces/ws_sync_test")
        assertTrue(File(guestDir, "package.json").exists())
        assertTrue(File(guestDir, "src/App.jsx").exists())

        // Ignored items should NOT be copied
        assertFalse(File(guestDir, "node_modules").exists())
        assertFalse(File(guestDir, "dist").exists())
        assertFalse(File(guestDir, ".git").exists())
        assertFalse(File(guestDir, "test.log").exists())
    }

    @Test
    fun syncHostToGuest_respectsGitignorePatterns() {
        File(hostDir, ".gitignore").writeText("""
            # Comments
            *.secret
            temp_cache/
            custom_build/
        """.trimIndent())

        File(hostDir, "index.ts").writeText("console.log('hello');")
        File(hostDir, "keys.secret").writeText("password=123")
        val cache = File(hostDir, "temp_cache").apply { mkdirs() }
        File(cache, "cached.data").writeText("data")

        val result = syncManager.syncHostToGuest(testWorkspace, mockRootfs)

        assertTrue(result.isSuccess)
        val guestDir = File(mockRootfs, "root/workspaces/ws_sync_test")
        assertTrue(File(guestDir, ".gitignore").exists())
        assertTrue(File(guestDir, "index.ts").exists())

        assertFalse(File(guestDir, "keys.secret").exists())
        assertFalse(File(guestDir, "temp_cache").exists())
    }

    @Test
    fun syncGuestToHost_mirrorsGuestFilesExcludingIgnoredItems() {
        val guestDir = File(mockRootfs, "root/workspaces/ws_sync_test").apply { mkdirs() }
        File(guestDir, "vite.config.js").writeText("export default {}")
        val srcDir = File(guestDir, "src").apply { mkdirs() }
        File(srcDir, "main.jsx").writeText("console.log('main')")

        // Heavy dependencies created inside guest
        val nm = File(guestDir, "node_modules/vite").apply { mkdirs() }
        File(nm, "index.mjs").writeText("vite")
        File(guestDir, "debug.log").writeText("debug output")
        File(guestDir, "test.pyc").writeText("bytecode")

        val result = syncManager.syncGuestToHost(testWorkspace, mockRootfs)

        assertTrue(result.isSuccess)
        assertEquals(2, result.filesCopied) // Only vite.config.js and main.jsx

        assertTrue(File(hostDir, "vite.config.js").exists())
        assertTrue(File(hostDir, "src/main.jsx").exists())

        // Ignored items should NOT exist on host
        assertFalse(File(hostDir, "node_modules").exists())
        assertFalse(File(hostDir, "debug.log").exists())
        assertFalse(File(hostDir, "test.pyc").exists())
    }

    @Test
    fun syncGuestToHost_propagatesDeletionsOfNonIgnoredFiles() {
        val guestDir = File(mockRootfs, "root/workspaces/ws_sync_test").apply { mkdirs() }

        // Host initially has file1.txt and file2.txt
        File(hostDir, "file1.txt").writeText("keep me")
        File(hostDir, "file2.txt").writeText("delete me")

        // Guest only has file1.txt (agent deleted file2.txt)
        File(guestDir, "file1.txt").writeText("keep me")

        val result = syncManager.syncGuestToHost(testWorkspace, mockRootfs)

        assertTrue(result.isSuccess)
        assertEquals(1, result.filesDeleted)
        assertTrue(File(hostDir, "file1.txt").exists())
        assertFalse(File(hostDir, "file2.txt").exists())
    }
}
