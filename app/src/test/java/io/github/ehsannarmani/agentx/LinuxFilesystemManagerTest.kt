package io.github.ehsannarmani.agentx

import android.content.Context
import io.github.ehsannarmani.agentx.core.linux.filesystem.DefaultLinuxFilesystemManager
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LinuxFilesystemManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val context = mockk<Context>()

    @Test
    fun getLinuxBaseDir_createsStandardHierarchy() {
        val filesDir = tempFolder.newFolder("files")
        every { context.filesDir } returns filesDir

        val fsManager = DefaultLinuxFilesystemManager(context)
        val profile = RuntimeProfile.DEBIAN_ARM64

        assertEquals(File(filesDir, "linux"), fsManager.getLinuxBaseDir())
        assertEquals(File(filesDir, "linux/downloads"), fsManager.getDownloadsDir())
        assertEquals(File(filesDir, "linux/runtime"), fsManager.getRuntimeBinDir())
        assertEquals(File(filesDir, "linux/distributions/debian-arm64/rootfs"), fsManager.getRootfsDir(profile))
        assertEquals(File(filesDir, "linux/distributions/debian-arm64/metadata"), fsManager.getMetadataDir(profile))
    }

    @Test
    fun isRootfsInstalled_returnsTrueOnlyWhenAllFhsDirectoriesAndProotExist() {
        val filesDir = tempFolder.newFolder("files")
        every { context.filesDir } returns filesDir

        val fsManager = DefaultLinuxFilesystemManager(context)
        val profile = RuntimeProfile.DEBIAN_ARM64

        assertFalse(fsManager.isRootfsInstalled(profile))

        val rootfs = fsManager.getRootfsDir(profile).apply { mkdirs() }
        File(rootfs, "bin").mkdirs()
        File(rootfs, "etc").mkdirs()
        File(rootfs, "usr").mkdirs()

        // Proot binary missing
        assertFalse(fsManager.isRootfsInstalled(profile))

        val prootBin = fsManager.getProotBinaryFile(profile)
        prootBin.parentFile?.mkdirs()
        prootBin.writeText("#!/bin/sh\n")
        prootBin.setExecutable(true)

        assertTrue(fsManager.isRootfsInstalled(profile))
    }
}
