package io.github.ehsannarmani.agentx.core.linux.distribution

enum class CompressionType {
    TAR_XZ,
    TAR_GZ,
    TAR,
    ZIP
}

/**
 * Root filesystem artifact metadata for download, verification, and extraction.
 */
data class RootfsArtifact(
    val downloadUrl: String,
    val sha256Checksum: String,
    val fileName: String,
    val version: String,
    val sizeBytes: Long,
    val compressionType: CompressionType,
    val stripComponents: Int = 0
)

/**
 * PRoot binary executable artifact for a specific architecture.
 */
data class ProotArtifact(
    val downloadUrl: String,
    val sha256Checksum: String,
    val fileName: String,
    val version: String,
    val sizeBytes: Long,
    val binaryPathInsideArchive: String = "proot"
)
