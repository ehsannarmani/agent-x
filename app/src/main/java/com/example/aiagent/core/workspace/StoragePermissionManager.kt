package com.example.aiagent.core.workspace

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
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
}
