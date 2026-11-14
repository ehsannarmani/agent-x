package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.linux.bootstrap.ArchiveExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ArchiveExtractorSecurityTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun validateAndResolveDestination_rejectsZipSlipTraversalAttempts() {
        val destDir = tempFolder.newFolder("safe_dest")
        val canonicalDest = destDir.canonicalPath

        assertThrows(SecurityException::class.java) {
            ArchiveExtractor.validateAndResolveDestination(
                canonicalDestDirPath = canonicalDest,
                entryName = "../../etc/shadow",
                stripComponents = 0
            )
        }

        assertThrows(SecurityException::class.java) {
            ArchiveExtractor.validateAndResolveDestination(
                canonicalDestDirPath = canonicalDest,
                entryName = "sub/../../../windows/system32/cmd.exe",
                stripComponents = 0
            )
        }
    }

    @Test
    fun validateAndResolveDestination_resolvesSafeRelativePaths() {
        val destDir = tempFolder.newFolder("safe_dest")
        val canonicalDest = destDir.canonicalPath

        val resolved = ArchiveExtractor.validateAndResolveDestination(
            canonicalDestDirPath = canonicalDest,
            entryName = "bin/bash",
            stripComponents = 0
        )

        assertNotNull(resolved)
        assertEquals(File(destDir, "bin/bash").canonicalPath, resolved?.canonicalPath)
    }

    @Test
    fun validateAndResolveDestination_handlesStripComponents() {
        val destDir = tempFolder.newFolder("safe_dest")
        val canonicalDest = destDir.canonicalPath

        val resolved = ArchiveExtractor.validateAndResolveDestination(
            canonicalDestDirPath = canonicalDest,
            entryName = "rootfs/usr/bin/git",
            stripComponents = 1
        )

        assertNotNull(resolved)
        assertEquals(File(destDir, "usr/bin/git").canonicalPath, resolved?.canonicalPath)
    }

    @Test
    fun validateAndResolveDestination_returnsNullIfComponentsExceedEntry() {
        val destDir = tempFolder.newFolder("safe_dest")
        val canonicalDest = destDir.canonicalPath

        val resolved = ArchiveExtractor.validateAndResolveDestination(
            canonicalDestDirPath = canonicalDest,
            entryName = "rootfs",
            stripComponents = 1
        )

        assertNull(resolved)
    }
}
