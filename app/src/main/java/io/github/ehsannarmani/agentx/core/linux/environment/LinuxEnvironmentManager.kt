package io.github.ehsannarmani.agentx.core.linux.environment

import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import java.io.File

interface LinuxEnvironmentManager {
    fun getDefaultWorkingDirectory(profile: RuntimeProfile): String
    fun getDefaultShell(profile: RuntimeProfile): String
    fun buildEnvironmentVariables(profile: RuntimeProfile, tempDir: File): Map<String, String>
}

class DefaultLinuxEnvironmentManager : LinuxEnvironmentManager {

    override fun getDefaultWorkingDirectory(profile: RuntimeProfile): String = "/root"

    override fun getDefaultShell(profile: RuntimeProfile): String = profile.distribution.defaultShell

    override fun buildEnvironmentVariables(profile: RuntimeProfile, tempDir: File): Map<String, String> {
        val env = mutableMapOf<String, String>()

        // Standard Linux environment
        env["HOME"] = "/root"
        env["PATH"] = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
        env["TMPDIR"] = "/tmp"
        env["LANG"] = "C.UTF-8"
        env["LC_ALL"] = "C.UTF-8"
        env["TERM"] = "xterm-256color"
        env["SHELL"] = getDefaultShell(profile)
        env["BROWSER"] = "/usr/local/bin/xdg-open"
        env["USER"] = "root"
        env["LOGNAME"] = "root"
        env["PROOT_TMP_DIR"] = tempDir.absolutePath
        env["npm_config_bin_links"] = "false"

        // Append profile-specific environment overrides
        env.putAll(profile.defaultEnvironment)

        return env
    }
}
