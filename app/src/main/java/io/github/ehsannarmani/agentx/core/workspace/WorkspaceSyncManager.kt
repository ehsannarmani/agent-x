package io.github.ehsannarmani.agentx.core.workspace

import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace
import timber.log.Timber
import java.io.File
import java.io.IOException

data class SyncResult(
    val filesCopied: Int,
    val filesDeleted: Int,
    val bytesTransferred: Long,
    val errors: List<String> = emptyList()
) {
    val isSuccess: Boolean get() = errors.isEmpty()
}

interface WorkspaceSyncManager {
    fun syncHostToGuest(workspace: Workspace, rootfsDir: File): SyncResult
    fun syncGuestToHost(workspace: Workspace, rootfsDir: File): SyncResult
    fun getGuestWorkspaceDir(workspace: Workspace, rootfsDir: File): File
}

class DefaultWorkspaceSyncManager : WorkspaceSyncManager {

    companion object {
        val DEFAULT_IGNORE_DIRECTORIES = setOf(
            "node_modules",
            ".git",
            ".svn",
            ".hg",
            "build",
            "dist",
            "target",
            "out",
            "bin",
            "obj",
            ".next",
            ".nuxt",
            ".output",
            ".astro",
            ".svelte-kit",
            ".gradle",
            ".idea",
            ".vscode",
            "__pycache__",
            ".pytest_cache",
            ".cache",
            ".npm",
            ".turbo",
            ".parcel-cache",
            ".venv",
            "venv",
            "env",
            "vendor"
        )

        val DEFAULT_IGNORE_EXTENSIONS = setOf(
            "pyc", "pyo", "class", "o", "obj", "so", "a", "dylib", "dll", "exe",
            "tmp", "temp", "log", "swp"
        )

        val DEFAULT_IGNORE_FILE_NAMES = setOf(
            ".DS_Store", "Thumbs.db"
        )
    }

    override fun getGuestWorkspaceDir(workspace: Workspace, rootfsDir: File): File {
        val guestPath = if (workspace.guestPath.isBlank() || workspace.guestPath == "/workspace" || workspace.guestPath == workspace.hostPath) {
            "/root/workspaces/${workspace.id}"
        } else {
            workspace.guestPath
        }
        val relative = guestPath.trimStart('/')
        return File(rootfsDir, relative).apply { mkdirs() }
    }

    override fun syncHostToGuest(workspace: Workspace, rootfsDir: File): SyncResult {
        val hostDir = File(workspace.hostPath)
        if (!hostDir.exists() || !hostDir.isDirectory) {
            Timber.d("syncHostToGuest: Host workspace dir does not exist or is not a directory: ${hostDir.absolutePath}")
            return SyncResult(0, 0, 0)
        }

        val guestDir = getGuestWorkspaceDir(workspace, rootfsDir)
        val gitignoreRules = loadGitignoreRules(hostDir, guestDir)

        var copied = 0
        var bytes = 0L
        val errors = mutableListOf<String>()

        try {
            copyDirectoryContents(
                sourceDir = hostDir,
                targetDir = guestDir,
                baseSourceDir = hostDir,
                gitignoreRules = gitignoreRules,
                onFileCopied = { file, size ->
                    copied++
                    bytes += size
                },
                onError = { err -> errors.add(err) }
            )
        } catch (e: Exception) {
            Timber.w(e, "Error during syncHostToGuest for workspace ${workspace.id}")
            errors.add(e.message ?: "Unknown sync error")
        }

        Timber.d("syncHostToGuest completed: $copied files copied, $bytes bytes, ${errors.size} errors")
        return SyncResult(copied, 0, bytes, errors)
    }

    override fun syncGuestToHost(workspace: Workspace, rootfsDir: File): SyncResult {
        val hostDir = File(workspace.hostPath).apply { mkdirs() }
        val guestDir = getGuestWorkspaceDir(workspace, rootfsDir)

        if (!guestDir.exists() || !guestDir.isDirectory) {
            Timber.d("syncGuestToHost: Guest workspace dir does not exist: ${guestDir.absolutePath}")
            return SyncResult(0, 0, 0)
        }

        val gitignoreRules = loadGitignoreRules(guestDir, hostDir)

        var copied = 0
        var deleted = 0
        var bytes = 0L
        val errors = mutableListOf<String>()

        try {
            // 1. Copy changed/new files from guest to host (excluding ignored items)
            copyDirectoryContents(
                sourceDir = guestDir,
                targetDir = hostDir,
                baseSourceDir = guestDir,
                gitignoreRules = gitignoreRules,
                onFileCopied = { file, size ->
                    copied++
                    bytes += size
                },
                onError = { err -> errors.add(err) }
            )

            // 2. Remove files on host that were deleted in guest (excluding ignored items)
            deleted = removeDeletedFiles(
                hostDir = hostDir,
                guestDir = guestDir,
                baseHostDir = hostDir,
                gitignoreRules = gitignoreRules,
                onError = { err -> errors.add(err) }
            )
        } catch (e: Exception) {
            Timber.w(e, "Error during syncGuestToHost for workspace ${workspace.id}")
            errors.add(e.message ?: "Unknown sync error")
        }

        Timber.d("syncGuestToHost completed: $copied files copied, $deleted deleted, $bytes bytes, ${errors.size} errors")
        return SyncResult(copied, deleted, bytes, errors)
    }

    private fun copyDirectoryContents(
        sourceDir: File,
        targetDir: File,
        baseSourceDir: File,
        gitignoreRules: List<GitIgnoreRule>,
        onFileCopied: (File, Long) -> Unit,
        onError: (String) -> Unit
    ) {
        val entries = sourceDir.listFiles() ?: return
        for (entry in entries) {
            val relativePath = entry.relativeTo(baseSourceDir).path.replace('\\', '/')
            if (shouldIgnore(entry, relativePath, gitignoreRules)) {
                continue
            }

            if (entry.isDirectory) {
                val subTarget = File(targetDir, entry.name)
                copyDirectoryContents(entry, subTarget, baseSourceDir, gitignoreRules, onFileCopied, onError)
            } else if (entry.isFile) {
                val targetFile = File(targetDir, entry.name)
                val needsCopy = !targetFile.exists() ||
                        targetFile.length() != entry.length() ||
                        entry.lastModified() > targetFile.lastModified()

                if (needsCopy) {
                    try {
                        targetFile.parentFile?.mkdirs()
                        entry.copyTo(targetFile, overwrite = true)
                        targetFile.setLastModified(entry.lastModified())
                        onFileCopied(entry, entry.length())
                    } catch (e: IOException) {
                        Timber.w(e, "Failed to copy file: ${entry.absolutePath} -> ${targetFile.absolutePath}")
                        onError("Failed to copy ${entry.name}: ${e.message}")
                    }
                }
            }
        }
    }

    private fun removeDeletedFiles(
        hostDir: File,
        guestDir: File,
        baseHostDir: File,
        gitignoreRules: List<GitIgnoreRule>,
        onError: (String) -> Unit
    ): Int {
        var count = 0
        val entries = hostDir.listFiles() ?: return 0
        for (entry in entries) {
            val relativePath = entry.relativeTo(baseHostDir).path.replace('\\', '/')
            if (shouldIgnore(entry, relativePath, gitignoreRules)) {
                continue
            }

            val guestEquivalent = File(guestDir, relativePath)
            if (entry.isDirectory) {
                count += removeDeletedFiles(entry, guestDir, baseHostDir, gitignoreRules, onError)
                if (entry.listFiles()?.isEmpty() == true && !guestEquivalent.exists()) {
                    entry.delete()
                }
            } else if (entry.isFile) {
                if (!guestEquivalent.exists()) {
                    try {
                        if (entry.delete()) {
                            count++
                        }
                    } catch (e: Exception) {
                        Timber.w(e, "Failed to delete stale host file: ${entry.absolutePath}")
                        onError("Failed to delete stale file ${entry.name}: ${e.message}")
                    }
                }
            }
        }
        return count
    }

    private fun shouldIgnore(file: File, relativePath: String, gitignoreRules: List<GitIgnoreRule>): Boolean {
        val segments = relativePath.split('/')
        for (seg in segments) {
            if (DEFAULT_IGNORE_DIRECTORIES.contains(seg)) {
                return true
            }
        }

        if (DEFAULT_IGNORE_FILE_NAMES.contains(file.name)) {
            return true
        }

        val ext = file.extension.lowercase()
        if (ext.isNotEmpty() && DEFAULT_IGNORE_EXTENSIONS.contains(ext)) {
            return true
        }

        for (rule in gitignoreRules) {
            if (rule.matches(file, relativePath)) {
                return true
            }
        }

        return false
    }

    private fun loadGitignoreRules(primaryDir: File, fallbackDir: File): List<GitIgnoreRule> {
        val gitignoreFile = File(primaryDir, ".gitignore").let {
            if (it.exists() && it.isFile) it else File(fallbackDir, ".gitignore")
        }

        if (!gitignoreFile.exists() || !gitignoreFile.isFile) {
            return emptyList()
        }

        return try {
            gitignoreFile.readLines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .map { parseGitignoreLine(it) }
        } catch (e: Exception) {
            Timber.w(e, "Failed to read .gitignore: ${gitignoreFile.absolutePath}")
            emptyList()
        }
    }

    private fun parseGitignoreLine(line: String): GitIgnoreRule {
        val cleanLine = line.removeSuffix("/")
        val regexPattern = cleanLine
            .replace(".", "\\.")
            .replace("**", ".*")
            .replace("*", "[^/]*")
            .replace("?", ".")

        val isPathSpecific = cleanLine.contains("/")
        val regex = try {
            Regex(if (isPathSpecific) "^/?$regexPattern(/.*)?$" else "(^|/)$regexPattern(/.*)?$")
        } catch (_: Exception) {
            null
        }

        return GitIgnoreRule(
            rawPattern = cleanLine,
            isPathSpecific = isPathSpecific,
            regex = regex
        )
    }

    data class GitIgnoreRule(
        val rawPattern: String,
        val isPathSpecific: Boolean,
        val regex: Regex?
    ) {
        fun matches(file: File, relativePath: String): Boolean {
            if (regex != null) {
                if (regex.containsMatchIn(relativePath)) return true
                if (!isPathSpecific && regex.containsMatchIn(file.name)) return true
            }
            if (isPathSpecific) {
                val clean = rawPattern.trimStart('/')
                if (relativePath == clean || relativePath.startsWith("$clean/")) return true
            } else {
                if (file.name.equals(rawPattern, ignoreCase = true)) return true
            }
            return false
        }
    }
}
