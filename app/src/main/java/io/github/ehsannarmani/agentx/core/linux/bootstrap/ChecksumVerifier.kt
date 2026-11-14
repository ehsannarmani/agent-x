package io.github.ehsannarmani.agentx.core.linux.bootstrap

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

object ChecksumVerifier {

    /**
     * Computes the SHA-256 hash of a file via streaming to prevent OutOfMemory errors.
     */
    fun computeSha256(file: File, onProgress: ((bytesRead: Long, totalBytes: Long) -> Unit)? = null): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(65536)
        val totalBytes = file.length()
        var bytesReadTotal = 0L

        FileInputStream(file).use { input ->
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
                bytesReadTotal += read
                onProgress?.invoke(bytesReadTotal, totalBytes)
            }
        }

        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Validates that the file's SHA-256 hash matches the expected checksum (case-insensitive).
     */
    fun verifyChecksum(file: File, expectedSha256: String): Boolean {
        if (!file.exists() || !file.isFile) return false
        val computed = computeSha256(file)
        return computed.equals(expectedSha256.trim(), ignoreCase = true)
    }
}
