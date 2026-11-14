package io.github.ehsannarmani.agentx

import android.content.Context
import io.github.ehsannarmani.agentx.core.workspace.DefaultStoragePermissionManager
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class StoragePermissionManagerTest {

    private val context = mockk<Context>()
    private lateinit var manager: DefaultStoragePermissionManager
    private val testFilesDir = File("build/tmp/test_context_files")

    @Before
    fun setUp() {
        testFilesDir.mkdirs()
        every { context.filesDir } returns testFilesDir
        every { context.packageName } returns "io.github.ehsannarmani.agentx"
        manager = DefaultStoragePermissionManager(context)
    }

    @Test
    fun getAppInternalWorkspacesDir_createsAndReturnsDirectory() {
        val dir = manager.getAppInternalWorkspacesDir()
        assertNotNull(dir)
        assertTrue(dir.exists())
        assertTrue(dir.isDirectory)
    }

    @Test
    fun validateDirectoryAccess_returnsTrueForReadableWritableDir() {
        val testDir = File("build/tmp/test_access_dir").apply { mkdirs() }
        assertTrue(manager.validateDirectoryAccess(testDir))
    }

    @Test
    fun validateDirectoryAccess_returnsFalseForNonExistentPath() {
        val nonExistent = File("build/tmp/does_not_exist_xyz")
        assertFalse(manager.validateDirectoryAccess(nonExistent))
    }
}
