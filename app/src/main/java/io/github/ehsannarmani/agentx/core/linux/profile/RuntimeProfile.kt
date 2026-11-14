package io.github.ehsannarmani.agentx.core.linux.profile

import io.github.ehsannarmani.agentx.core.linux.architecture.AndroidAbi
import io.github.ehsannarmani.agentx.core.linux.architecture.LinuxArchitecture
import io.github.ehsannarmani.agentx.core.linux.distribution.CompressionType
import io.github.ehsannarmani.agentx.core.linux.distribution.LinuxDistribution
import io.github.ehsannarmani.agentx.core.linux.distribution.ProotArtifact
import io.github.ehsannarmani.agentx.core.linux.distribution.RootfsArtifact

/**
 * Defines a self-contained runtime profile combining Android ABI, Linux userspace architecture,
 * verified PRoot binary, and Linux distribution rootfs artifact.
 */
data class RuntimeProfile(
    val id: String,
    val name: String,
    val androidAbi: AndroidAbi,
    val linuxArchitecture: LinuxArchitecture,
    val distribution: LinuxDistribution,
    val rootfsArtifact: RootfsArtifact,
    val prootArtifact: ProotArtifact,
    val defaultEnvironment: Map<String, String> = emptyMap(),
    val isImplemented: Boolean = true
) {
    companion object {
        /**
         * Primary supported target for Phase 3: Debian Bookworm on ARM64 (aarch64).
         * Artifacts are versioned and verified with cryptographic SHA-256 checksums.
         */
        val DEBIAN_ARM64 = RuntimeProfile(
            id = "debian-arm64",
            name = "Debian ARM64 (aarch64)",
            androidAbi = AndroidAbi.ARM64_V8A,
            linuxArchitecture = LinuxArchitecture.AARCH64,
            distribution = LinuxDistribution.DEBIAN_BOOKWORM,
            rootfsArtifact = RootfsArtifact(
                downloadUrl = "https://github.com/termux/proot-distro/releases/download/v4.17.3/debian-bookworm-aarch64-pd-v4.17.3.tar.xz",
                sha256Checksum = "3a841a794ae5999b33e33b329582ed0379d4f54ca62c6ce5a8eb9cff5ef8900b",
                fileName = "debian-bookworm-aarch64-pd-v4.17.3.tar.xz",
                version = "v4.17.3",
                sizeBytes = 42912980L,
                compressionType = CompressionType.TAR_XZ,
                stripComponents = 1
            ),
            prootArtifact = ProotArtifact(
                downloadUrl = "https://github.com/ahmed-alnassif/proot/releases/download/v26.10.08-a179d3e/proot-aarch64.zip",
                sha256Checksum = "d621d71fb68bf07accbada37ffc4208cf4a963eed70916ee68f848cbd9555cc3",
                fileName = "proot-aarch64.zip",
                version = "v26.10.08-a179d3e",
                sizeBytes = 3800000L,
                binaryPathInsideArchive = "proot"
            ),
            defaultEnvironment = mapOf(
                "HOME" to "/root",
                "PATH" to "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin",
                "TMPDIR" to "/tmp",
                "LANG" to "C.UTF-8",
                "TERM" to "xterm-256color",
                "SHELL" to "/bin/bash"
            ),
            isImplemented = true
        )
    }
}
