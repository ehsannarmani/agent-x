package io.github.ehsannarmani.agentx.core.workspace

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import timber.log.Timber
import java.io.File

interface StoragePermissionManager {
    fun hasAllFilesAccess(): Boolean
    fun createAllFilesAccessIntent(): Intent
    fun getSharedStorageRoot(): File
    fun getDefaultProjectsDir(): File
    fun getAppInternalWorkspacesDir(): File
    fun validateDirectoryAccess(directory: File): Boolean
    fun resolveUriToPath(uri: Uri): String? = null
    fun takePersistableUriPermission(uri: Uri) {}
}

class DefaultStoragePermissionManager(
    private val context: Context
) : StoragePermissionManager {

    override fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            val read = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            val write = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            read && write
        }
    }

    override fun createAllFilesAccessIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
            } catch (e: Exception) {
                Timber.w(e, "Falling back to generic MANAGE_ALL_FILES_ACCESS_PERMISSION")
                Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
            }
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            )
        }
    }

    override fun getSharedStorageRoot(): File {
        val externalStorage = Environment.getExternalStorageDirectory()
        return if (externalStorage != null && externalStorage.exists()) {
            externalStorage
        } else {
            File("/storage/emulated/0")
        }
    }

    override fun getDefaultProjectsDir(): File {
        val root = getSharedStorageRoot()
        val projectsDir = File(root, "AI-Agent-Projects")
        if (!projectsDir.exists()) {
            try {
                projectsDir.mkdirs()
            } catch (e: Exception) {
                Timber.w(e, "Failed to create shared projects directory; falling back to app storage")
            }
        }
        return if (projectsDir.exists() && projectsDir.canWrite()) {
            projectsDir
        } else {
            getAppInternalWorkspacesDir()
        }
    }

    override fun getAppInternalWorkspacesDir(): File {
        return File(context.filesDir, "workspaces").apply { mkdirs() }
    }

    override fun validateDirectoryAccess(directory: File): Boolean {
        if (!directory.exists()) return false
        if (!directory.isDirectory) return false
        return directory.canRead() && directory.canWrite()
    }

    override fun takePersistableUriPermission(uri: Uri) {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (e: Exception) {
            Timber.w(e, "Could not take persistable URI permission for $uri")
        }
    }

    override fun resolveUriToPath(uri: Uri): String? {
        takePersistableUriPermission(uri)

        if (uri.scheme.equals("file", ignoreCase = true)) {
            return uri.path
        }

        // Storage Access Framework Tree URI
        if (DocumentsContract.isTreeUri(uri)) {
            val docId = try {
                DocumentsContract.getTreeDocumentId(uri)
            } catch (e: Exception) {
                uri.lastPathSegment
            }

            if (docId != null) {
                if (docId.startsWith("primary:", ignoreCase = true)) {
                    val relPath = docId.substringAfter(":")
                    val root = getSharedStorageRoot()
                    val target = if (relPath.isNotBlank()) File(root, relPath) else root
                    return target.absolutePath
                } else if (docId.contains(":")) {
                    val parts = docId.split(":")
                    val volumeId = parts[0]
                    val relPath = if (parts.size > 1) parts[1] else ""
                    val candidate = File("/storage/$volumeId", relPath)
                    return candidate.absolutePath
                }
            }
        }

        // Document URI
        if (DocumentsContract.isDocumentUri(context, uri)) {
            val docId = try {
                DocumentsContract.getDocumentId(uri)
            } catch (e: Exception) {
                null
            }

            if (docId != null && docId.startsWith("primary:", ignoreCase = true)) {
                val relPath = docId.substringAfter(":")
                val root = getSharedStorageRoot()
                val target = if (relPath.isNotBlank()) File(root, relPath) else root
                return target.absolutePath
            }
        }

        // URI Path fallback
        val uriPath = uri.path
        if (uriPath != null) {
            if (uriPath.contains("/primary:")) {
                val rel = uriPath.substringAfter("/primary:")
                return File(getSharedStorageRoot(), rel).absolutePath
            }
        }

        return null
    }
}
