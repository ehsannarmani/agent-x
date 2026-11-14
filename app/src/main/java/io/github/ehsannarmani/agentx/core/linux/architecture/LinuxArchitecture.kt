package io.github.ehsannarmani.agentx.core.linux.architecture

/**
 * Represents Linux userspace CPU architectures.
 */
enum class LinuxArchitecture(
    val archName: String,
    val dpkgArch: String,
    val description: String
) {
    AARCH64("aarch64", "arm64", "64-bit ARM (AArch64)"),
    ARMHF("armhf", "armhf", "32-bit ARM Hard Float"),
    AMD64("amd64", "amd64", "64-bit x86 (x86_64)"),
    I386("i386", "i386", "32-bit x86");

    companion object {
        fun fromArchName(name: String): LinuxArchitecture? {
            return entries.firstOrNull {
                it.archName.equals(name, ignoreCase = true) ||
                    it.dpkgArch.equals(name, ignoreCase = true)
            }
        }
    }
}
