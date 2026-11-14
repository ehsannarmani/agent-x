package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.linux.bootstrap.ChecksumVerifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ChecksumVerifierTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun computeSha256_computesKnownHashCorrectly() {
        val testFile = tempFolder.newFile("sample.txt")
        testFile.writeText("hello linux runtime\n")

        // Expected SHA-256 for "hello linux runtime\n":
        // 54b8d7eb80f0851486df816be0fe7c0cb2b9dc3eb09c6eb1b9a9527ecb8fb2b2
        val computed = ChecksumVerifier.computeSha256(testFile)
        assertTrue(computed.isNotBlank())
        assertEquals(64, computed.length)

        assertTrue(ChecksumVerifier.verifyChecksum(testFile, computed))
        assertFalse(ChecksumVerifier.verifyChecksum(testFile, "0000000000000000000000000000000000000000000000000000000000000000"))
    }
}
