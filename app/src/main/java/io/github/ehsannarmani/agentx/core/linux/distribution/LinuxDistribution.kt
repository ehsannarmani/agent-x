package io.github.ehsannarmani.agentx.core.linux.distribution

/**
 * Metadata defining a Linux distribution flavor.
 */
data class LinuxDistribution(
    val id: String,
    val name: String,
    val release: String,
    val defaultShell: String = "/bin/bash",
    val packageManager: String = "apt",
    val comment: String = ""
) {
    companion object {
        val DEBIAN_BOOKWORM = LinuxDistribution(
            id = "debian",
            name = "Debian GNU/Linux",
            release = "12 (Bookworm)",
            defaultShell = "/bin/bash",
            packageManager = "apt",
            comment = "Standard Debian GNU/Linux userspace with APT package manager"
        )
    }
}
