package io.github.ehsannarmani.agentx.core.linux.bootstrap

import android.system.Os
import io.github.ehsannarmani.agentx.core.linux.distribution.CompressionType
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.tukaani.xz.XZInputStream
import timber.log.Timber
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.GZIPInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

object ArchiveExtractor {

    private const val BUFFER_SIZE = 65536

    /**
     * Extracts an archive with strict Zip-Slip / path-traversal validation.
     */
    fun extract(
        archiveFile: File,
        destinationDir: File,
        compressionType: CompressionType,
        stripComponents: Int = 0,
        onProgress: ((entryName: String, extractedBytes: Long) -> Unit)? = null
    ) {
        if (!destinationDir.exists()) {
            destinationDir.mkdirs()
        }
        val canonicalDestDirPath = destinationDir.canonicalPath

        when (compressionType) {
            CompressionType.ZIP -> extractZip(archiveFile, canonicalDestDirPath, onProgress)
            CompressionType.TAR,
            CompressionType.TAR_GZ,
            CompressionType.TAR_XZ -> extractTar(archiveFile, canonicalDestDirPath, compressionType, stripComponents, onProgress)
        }
    }

    private fun extractZip(
        archiveFile: File,
        canonicalDestDirPath: String,
        onProgress: ((String, Long) -> Unit)?
    ) {
        var totalBytesExtracted = 0L
        val buffer = ByteArray(BUFFER_SIZE)

        ZipInputStream(BufferedInputStream(FileInputStream(archiveFile))).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                val targetFile = validateAndResolveDestination(canonicalDestDirPath, entry.name, 0)
                if (targetFile != null) {
                    if (entry.isDirectory) {
                        targetFile.mkdirs()
                    } else {
                        targetFile.parentFile?.mkdirs()
                        FileOutputStream(targetFile).use { fos ->
                            var len: Int
                            while (zis.read(buffer).also { len = it } > 0) {
                                fos.write(buffer, 0, len)
                                totalBytesExtracted += len
                            }
                        }
                        setPermissionsIfExecutable(targetFile, entry.name)
                    }
                    onProgress?.invoke(entry.name, totalBytesExtracted)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    private fun extractTar(
        archiveFile: File,
        canonicalDestDirPath: String,
        compressionType: CompressionType,
        stripComponents: Int,
        onProgress: ((String, Long) -> Unit)?
    ) {
        var totalBytesExtracted = 0L
        val buffer = ByteArray(BUFFER_SIZE)

        val rawInput = BufferedInputStream(FileInputStream(archiveFile))
        val decompressedStream: InputStream = when (compressionType) {
            CompressionType.TAR_XZ -> XZInputStream(rawInput)
            CompressionType.TAR_GZ -> GZIPInputStream(rawInput)
            CompressionType.TAR -> rawInput
            else -> rawInput
        }

        TarArchiveInputStream(decompressedStream).use { tis ->
            var entry: TarArchiveEntry? = tis.nextEntry
            while (entry != null) {
                val targetFile = validateAndResolveDestination(canonicalDestDirPath, entry.name, stripComponents)
                if (targetFile != null) {
                    when {
                        entry.isDirectory -> {
                            targetFile.mkdirs()
                        }
                        entry.isSymbolicLink -> {
                            createSymlinkSafely(entry.linkName, targetFile)
                        }
                        entry.isLink -> {
                            // Hard link support if target exists
                            val linkTarget = File(canonicalDestDirPath, entry.linkName)
                            if (linkTarget.exists()) {
                                createHardlinkOrCopy(linkTarget, targetFile)
                            }
                        }
                        else -> {
                            targetFile.parentFile?.mkdirs()
                            FileOutputStream(targetFile).use { fos ->
                                var len: Int
                                while (tis.read(buffer).also { len = it } > 0) {
                                    fos.write(buffer, 0, len)
                                    totalBytesExtracted += len
                                }
                            }
                            setPermissionsIfExecutable(targetFile, entry.name, entry.mode)
                        }
                    }
                    onProgress?.invoke(entry.name, totalBytesExtracted)
                }
                entry = tis.nextEntry
            }
        }
    }

    /**
     * Enforces path traversal prevention: ensures child path does not escape the destination dir.
     */
    fun validateAndResolveDestination(
        canonicalDestDirPath: String,
        entryName: String,
        stripComponents: Int
    ): File? {
        val sanitizedPath = entryName.replace('\\', '/').trimStart('/')
        val pathSegments = sanitizedPath.split('/').filter { it.isNotEmpty() }

        if (pathSegments.size <= stripComponents) {
            return null
        }

        val strippedSegments = if (stripComponents > 0) {
            pathSegments.drop(stripComponents)
        } else {
            pathSegments
        }

        val relativePath = strippedSegments.joinToString(File.separator)
        val targetFile = File(canonicalDestDirPath, relativePath)
        val canonicalTargetPath = targetFile.canonicalPath

        if (!canonicalTargetPath.startsWith(canonicalDestDirPath + File.separator) &&
            canonicalTargetPath != canonicalDestDirPath
        ) {
            throw SecurityException("Path traversal attempt detected in archive entry: $entryName")
        }

        return targetFile
    }

    private fun createSymlinkSafely(linkTarget: String, linkFile: File) {
        linkFile.parentFile?.mkdirs()
        try {
            java.nio.file.Files.deleteIfExists(linkFile.toPath())
        } catch (_: Throwable) {
            linkFile.delete()
        }
        try {
            Os.symlink(linkTarget, linkFile.absolutePath)
        } catch (e: Throwable) {
            Timber.w(e, "Could not create symlink ${linkFile.absolutePath} -> $linkTarget")
        }
    }

    private fun createHardlinkOrCopy(sourceFile: File, targetFile: File) {
        targetFile.parentFile?.mkdirs()
        try {
            java.nio.file.Files.deleteIfExists(targetFile.toPath())
        } catch (_: Throwable) {
            targetFile.delete()
        }
        try {
            Os.link(sourceFile.absolutePath, targetFile.absolutePath)
        } catch (e: Throwable) {
            // Fallback to copy if link fails
            sourceFile.copyTo(targetFile, overwrite = true)
        }
    }

    private fun setPermissionsIfExecutable(file: File, relativePath: String, mode: Int = 0) {
        val path = relativePath.replace('\\', '/')
        val isExecutablePath = path.startsWith("bin/") ||
            path.startsWith("sbin/") ||
            path.startsWith("usr/bin/") ||
            path.startsWith("usr/sbin/") ||
            path.startsWith("usr/local/bin/") ||
            path.startsWith("usr/local/sbin/") ||
            path.contains("/bin/") ||
            path.contains("/sbin/") ||
            path.contains("libexec/") ||
            path.endsWith(".sh") ||
            path.contains("/apt/methods/") ||
            file.name == "proot" ||
            file.name.startsWith("loader")

        if (isExecutablePath || (mode and 0x49) != 0) { // user/group/other execute bit
            try {
                android.system.Os.chmod(file.absolutePath, 493) // 0755: rwxr-xr-x
            } catch (_: Throwable) {
                file.setExecutable(true, false)
                file.setReadable(true, false)
            }
        }
    }
}
