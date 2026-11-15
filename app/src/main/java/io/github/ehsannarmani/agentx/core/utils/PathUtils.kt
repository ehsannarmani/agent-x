package io.github.ehsannarmani.agentx.core.utils

object PathUtils {
    /**
     * Formats an Android absolute path (e.g. /storage/emulated/0/Downloads/Project or /storage/0/...)
     * for friendly UI display, stripping device storage prefixes like /storage/emulated/0 or /storage/0.
     * Example: "/storage/emulated/0/Downloads/Agent" -> "/Downloads/Agent"
     */
    fun formatDisplayPath(rawPath: String?): String {
        if (rawPath.isNullOrBlank()) return ""
        var path = rawPath.trim()

        val knownPrefixes = listOf(
            "/storage/emulated/0",
            "/storage/emulated/legacy",
            "/storage/0",
            "/sdcard"
        )
        for (prefix in knownPrefixes) {
            if (path.startsWith(prefix, ignoreCase = true)) {
                path = path.substring(prefix.length)
                break
            }
        }

        // Secondary / SD Card storage: /storage/XXXX-XXXX/...
        val secondaryStorageRegex = Regex("^/storage/[A-Za-z0-9_-]+", RegexOption.IGNORE_CASE)
        val match = secondaryStorageRegex.find(path)
        if (match != null && !path.startsWith("/storage/emulated", ignoreCase = true)) {
            path = path.substring(match.range.last + 1)
        }

        if (!path.startsWith("/")) {
            path = "/$path"
        }

        return if (path == "/") "/" else path.removeSuffix("/")
    }

    /**
     * Resolves the user-facing display path for the active workspace and working directory.
     * Translates guest mount paths (like /workspace or /root/workspaces/...) back into the
     * host workspace path chosen by the user, and formats it cleanly for display.
     */
    fun formatUserDisplayDirectory(
        hostWorkspacePath: String?,
        workingDirectory: String?,
        guestWorkspacePath: String? = null
    ): String {
        val host = hostWorkspacePath?.trim().orEmpty()
        val workDir = workingDirectory?.trim().orEmpty()
        val guest = guestWorkspacePath?.trim().orEmpty()

        if (host.isNotBlank()) {
            val relativeSubpath = when {
                guest.isNotBlank() && workDir.startsWith(guest) -> workDir.removePrefix(guest)
                workDir.startsWith("/workspace") -> workDir.removePrefix("/workspace")
                else -> ""
            }.trimStart('/')

            val fullHostPath = if (relativeSubpath.isNotBlank()) {
                "${host.trimEnd('/')}/$relativeSubpath"
            } else {
                host
            }
            return formatDisplayPath(fullHostPath)
        }

        return formatDisplayPath(workDir)
    }
}
