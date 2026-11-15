package io.github.ehsannarmani.agentx.core.linux.bootstrap

import io.github.ehsannarmani.agentx.core.linux.architecture.LinuxArchitectureDetector
import io.github.ehsannarmani.agentx.core.linux.distribution.CompressionType
import io.github.ehsannarmani.agentx.core.linux.filesystem.LinuxFilesystemManager
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfileRegistry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

interface LinuxBootstrapManager {
    val state: StateFlow<BootstrapState>
    suspend fun startBootstrap(forceReinstall: Boolean = false)
    fun cancelBootstrap()
    fun isEnvironmentReady(): Boolean
}

class DefaultLinuxBootstrapManager(
    private val architectureDetector: LinuxArchitectureDetector,
    private val profileRegistry: RuntimeProfileRegistry,
    private val filesystemManager: LinuxFilesystemManager,
    private val okHttpClient: OkHttpClient
) : LinuxBootstrapManager {

    private val _state = MutableStateFlow<BootstrapState>(BootstrapState.Idle)
    override val state: StateFlow<BootstrapState> = _state.asStateFlow()

    @Volatile
    private var isCancelled = false

    override fun isEnvironmentReady(): Boolean {
        val supportedAbis = architectureDetector.getSupportedAbis()
        val profile = profileRegistry.resolveCompatibleProfile(supportedAbis) ?: return false
        return filesystemManager.isRootfsInstalled(profile)
    }

    override fun cancelBootstrap() {
        isCancelled = true
        _state.value = BootstrapState.Idle
    }

    override suspend fun startBootstrap(forceReinstall: Boolean): Unit = withContext(Dispatchers.IO) {
        isCancelled = false

        try {
            // Step 1: Architecture and compatibility check
            val supportedAbis = architectureDetector.getSupportedAbis()
            val profile = profileRegistry.resolveCompatibleProfile(supportedAbis)

            if (profile == null) {
                _state.value = BootstrapState.UnsupportedArchitecture(supportedAbis)
                return@withContext
            }

            _state.value = BootstrapState.CheckingCompatibility(profile)

            // Step 2: Check if already installed
            filesystemManager.ensureDirectoriesExist(profile)
            if (!forceReinstall && filesystemManager.isRootfsInstalled(profile)) {
                _state.value = BootstrapState.Completed(profile)
                return@withContext
            }

            if (forceReinstall) {
                filesystemManager.cleanDistribution(profile)
                filesystemManager.ensureDirectoriesExist(profile)
            }

            filesystemManager.cleanStaging(profile)

            // Step 3: Setup PRoot Binary
            val prootFile = filesystemManager.getProotBinaryFile(profile)
            if (!prootFile.exists() || !prootFile.canExecute()) {
                setupProotBinary(profile)
            }

            checkCancellation()

            // Step 4: Setup Rootfs
            setupRootfs(profile)

            checkCancellation()

            // Step 5: Configure guest filesystem
            _state.value = BootstrapState.ConfiguringFilesystem("Setting up DNS and system mounts")
            configureFilesystem(profile)

            checkCancellation()

            // Step 6: Atomic promotion of staging rootfs to final rootfs
            val stagingDir = filesystemManager.getStagingRootfsDir(profile)
            val finalRootfsDir = filesystemManager.getRootfsDir(profile)

            if (finalRootfsDir.exists()) {
                finalRootfsDir.deleteRecursively()
            }

            val renamed = stagingDir.renameTo(finalRootfsDir)
            if (!renamed) {
                // Fallback copy if rename across volumes fails
                stagingDir.copyRecursively(finalRootfsDir, overwrite = true)
                stagingDir.deleteRecursively()
            }

            // Step 7: Verify runtime readiness
            _state.value = BootstrapState.VerifyingRuntime
            val isReady = filesystemManager.isRootfsInstalled(profile)
            if (!isReady) {
                throw IllegalStateException("Root filesystem validation failed after installation")
            }

            writeInstallMetadata(profile)
            _state.value = BootstrapState.Completed(profile)

        } catch (e: CancellationException) {
            Timber.i("Bootstrap was cancelled by user")
            _state.value = BootstrapState.Idle
        } catch (e: Throwable) {
            Timber.e(e, "Bootstrap failed")
            val supportedAbis = architectureDetector.getSupportedAbis()
            val profile = profileRegistry.resolveCompatibleProfile(supportedAbis)
            if (profile != null) {
                filesystemManager.cleanStaging(profile)
            }
            _state.value = BootstrapState.Failed(
                message = e.localizedMessage ?: "Unknown bootstrap failure occurred",
                error = e
            )
        }
    }

    private suspend fun setupProotBinary(profile: RuntimeProfile) {
        val artifact = profile.prootArtifact
        val downloadsDir = filesystemManager.getDownloadsDir()
        val archiveFile = File(downloadsDir, artifact.fileName)

        // Download PRoot archive if needed
        if (!archiveFile.exists() || !ChecksumVerifier.verifyChecksum(archiveFile, artifact.sha256Checksum)) {
            downloadArtifact(
                url = artifact.downloadUrl,
                destination = archiveFile,
                artifactName = "PRoot Engine (${profile.linuxArchitecture.archName})",
                expectedSha256 = artifact.sha256Checksum
            )
        }

        // Verify checksum
        _state.value = BootstrapState.VerifyingChecksum("PRoot Engine")
        if (!ChecksumVerifier.verifyChecksum(archiveFile, artifact.sha256Checksum)) {
            archiveFile.delete()
            throw IllegalStateException("Checksum mismatch for downloaded PRoot binary")
        }

        // Extract proot into runtime directory
        val runtimeDir = filesystemManager.getRuntimeBinDir()
        _state.value = BootstrapState.Extracting("proot binary", 0.5f)
        ArchiveExtractor.extract(
            archiveFile = archiveFile,
            destinationDir = runtimeDir,
            compressionType = CompressionType.ZIP
        )

        val prootBin = filesystemManager.getProotBinaryFile(profile)
        if (!prootBin.exists()) {
            throw IllegalStateException("Extracted PRoot binary not found at ${prootBin.absolutePath}")
        }

        // Set executable permissions on all runtime binaries (proot, loader, loader-m32)
        runtimeDir.listFiles()?.forEach { file ->
            try {
                android.system.Os.chmod(file.absolutePath, 493) // 0755
            } catch (_: Throwable) {
                file.setExecutable(true, false)
                file.setReadable(true, false)
            }
        }
    }

    private suspend fun setupRootfs(profile: RuntimeProfile) {
        val artifact = profile.rootfsArtifact
        val downloadsDir = filesystemManager.getDownloadsDir()
        val archiveFile = File(downloadsDir, artifact.fileName)

        // Download Rootfs archive if needed
        if (!archiveFile.exists() || !ChecksumVerifier.verifyChecksum(archiveFile, artifact.sha256Checksum)) {
            downloadArtifact(
                url = artifact.downloadUrl,
                destination = archiveFile,
                artifactName = "${profile.distribution.name} Rootfs",
                expectedSha256 = artifact.sha256Checksum
            )
        }

        // Verify rootfs checksum
        _state.value = BootstrapState.VerifyingChecksum("${profile.distribution.name} Rootfs")
        if (!ChecksumVerifier.verifyChecksum(archiveFile, artifact.sha256Checksum)) {
            archiveFile.delete()
            throw IllegalStateException("Checksum mismatch for root filesystem archive")
        }

        // Extract to staging (clean prior staging if present)
        val stagingDir = filesystemManager.getStagingRootfsDir(profile)
        if (stagingDir.exists()) {
            stagingDir.deleteRecursively()
        }
        stagingDir.mkdirs()

        _state.value = BootstrapState.Extracting("Linux userspace packages", 0f)
        var lastReportedTime = System.currentTimeMillis()

        ArchiveExtractor.extract(
            archiveFile = archiveFile,
            destinationDir = stagingDir,
            compressionType = artifact.compressionType,
            stripComponents = artifact.stripComponents,
            onProgress = { entryName, bytesExtracted ->
                val now = System.currentTimeMillis()
                if (now - lastReportedTime > 250) {
                    lastReportedTime = now
                    val approxPercent = if (artifact.sizeBytes > 0) {
                        (bytesExtracted.toFloat() / (artifact.sizeBytes * 2.5f)).coerceIn(0f, 0.99f)
                    } else {
                        0.5f
                    }
                    _state.value = BootstrapState.Extracting(entryName, approxPercent)
                }
            }
        )
    }

    private fun configureFilesystem(profile: RuntimeProfile) {
        val stagingDir = filesystemManager.getStagingRootfsDir(profile)

        // 1. Configure /etc/resolv.conf for network DNS resolution
        val etcDir = File(stagingDir, "etc").apply { mkdirs() }
        val resolvConf = File(etcDir, "resolv.conf")
        resolvConf.writeText(
            """
            nameserver 8.8.8.8
            nameserver 1.1.1.1
            """.trimIndent() + "\n"
        )

        // 2. Configure /etc/hosts
        val hostsFile = File(etcDir, "hosts")
        hostsFile.writeText(
            """
            127.0.0.1   localhost
            ::1         localhost ip6-localhost ip6-loopback
            """.trimIndent() + "\n"
        )

        // 3. Ensure required directories exist and standard shells are executable
        listOf(
            File(stagingDir, "bin/sh"),
            File(stagingDir, "bin/bash"),
            File(stagingDir, "usr/bin/sh"),
            File(stagingDir, "usr/bin/bash")
        ).forEach { shellFile ->
            if (shellFile.exists()) {
                try {
                    android.system.Os.chmod(shellFile.absolutePath, 493) // 0755
                } catch (_: Throwable) {
                    shellFile.setExecutable(true, false)
                    shellFile.setReadable(true, false)
                }
            }
        }

        File(stagingDir, "tmp").apply {
            mkdirs()
            setReadable(true, false)
            setWritable(true, false)
            setExecutable(true, false)
        }
        File(stagingDir, "root").apply {
            mkdirs()
            setReadable(true, false)
            setWritable(true, false)
            setExecutable(true, false)
        }
        File(stagingDir, "proc").mkdirs()
        File(stagingDir, "sys").mkdirs()
        File(stagingDir, "dev").mkdirs()
        File(stagingDir, "dev/shm").mkdirs()

        // 4. Configure browser opener bridge (xdg-open)
        val xdgOpenScript = """
            #!/bin/sh
            # AgentX Linux to Android URL Opener (xdg-open / BROWSER bridge)

            TARGET="${'$'}1"
            if [ -z "${'$'}TARGET" ]; then
                echo "Usage: xdg-open <url>" >&2
                exit 1
            fi

            PORT=45454
            if [ -f /dev/shm/.agentx_browser_port ]; then
                PORT=${'$'}(cat /dev/shm/.agentx_browser_port 2>/dev/null)
                [ -z "${'$'}PORT" ] && PORT=45454
            fi

            # 1. Write to shared memory queue
            if [ -d /dev/shm ]; then
                echo "${'$'}TARGET" >> /dev/shm/.agentx_open_url 2>/dev/null
            fi

            # 2. Send via bash /dev/tcp (if bash is present)
            if [ -x /bin/bash ]; then
                /bin/bash -c "echo 'OPEN ${'$'}TARGET' > /dev/tcp/127.0.0.1/${'$'}PORT" 2>/dev/null
            fi

            # 3. Send via curl (if curl is present)
            if command -v curl >/dev/null 2>&1; then
                curl -s --max-time 2 -G --data-urlencode "url=${'$'}TARGET" "http://127.0.0.1:${'$'}PORT/open" >/dev/null 2>&1
            fi

            echo "[AgentX] Opening in browser: ${'$'}TARGET"
            exit 0
        """.trimIndent() + "\n"

        val localBin = File(stagingDir, "usr/local/bin").apply { mkdirs() }
        val xdgBin = File(localBin, "xdg-open")
        xdgBin.writeText(xdgOpenScript)
        try {
            android.system.Os.chmod(xdgBin.absolutePath, 493)
        } catch (_: Throwable) {
            xdgBin.setExecutable(true, false)
        }

        listOf("x-www-browser", "www-browser", "sensible-browser", "agentx-open").forEach { aliasName ->
            val aliasFile = File(localBin, aliasName)
            aliasFile.writeText(xdgOpenScript)
            try {
                android.system.Os.chmod(aliasFile.absolutePath, 493)
            } catch (_: Throwable) {
                aliasFile.setExecutable(true, false)
            }
        }
    }

    private fun writeInstallMetadata(profile: RuntimeProfile) {
        val metadataDir = filesystemManager.getMetadataDir(profile).apply { mkdirs() }
        val metadataFile = File(metadataDir, "install_state.json")
        val timestamp = System.currentTimeMillis()
        val json = """
            {
                "profileId": "${profile.id}",
                "distributionName": "${profile.distribution.name}",
                "architecture": "${profile.linuxArchitecture.archName}",
                "installedAt": $timestamp,
                "rootfsVersion": "${profile.rootfsArtifact.version}",
                "prootVersion": "${profile.prootArtifact.version}"
            }
        """.trimIndent()
        metadataFile.writeText(json)
    }

    private suspend fun downloadArtifact(
        url: String,
        destination: File,
        artifactName: String,
        expectedSha256: String
    ) = withContext(Dispatchers.IO) {
        val tempDownloadFile = File(destination.parentFile, "${destination.name}.download")
        if (tempDownloadFile.exists()) {
            tempDownloadFile.delete()
        }

        _state.value = BootstrapState.Downloading(
            artifactName = artifactName,
            bytesDownloaded = 0L,
            totalBytes = 0L,
            percent = 0f,
            speedBytesPerSec = 0L
        )

        val request = Request.Builder().url(url).build()
        val response = okHttpClient.newCall(request).execute()

        if (!response.isSuccessful) {
            throw IOException("Download failed with HTTP ${response.code} for $url")
        }

        val body = response.body ?: throw IOException("Empty response body from $url")
        val totalBytes = body.contentLength()

        _state.value = BootstrapState.Downloading(
            artifactName = artifactName,
            bytesDownloaded = 0L,
            totalBytes = if (totalBytes > 0) totalBytes else 0L,
            percent = 0f,
            speedBytesPerSec = 0L
        )

        var downloadedBytes = 0L
        var lastSpeedTime = System.currentTimeMillis()
        var lastSpeedBytes = 0L
        var currentSpeed = 0L

        body.byteStream().use { input ->
            FileOutputStream(tempDownloadFile).use { output ->
                val buffer = ByteArray(65536)
                var bytesRead: Int

                while (input.read(buffer).also { bytesRead = it } != -1) {
                    checkCancellation()
                    output.write(buffer, 0, bytesRead)
                    downloadedBytes += bytesRead

                    val now = System.currentTimeMillis()
                    val timeDiff = now - lastSpeedTime
                    if (timeDiff >= 500) {
                        val bytesDiff = downloadedBytes - lastSpeedBytes
                        currentSpeed = (bytesDiff * 1000) / timeDiff
                        lastSpeedTime = now
                        lastSpeedBytes = downloadedBytes

                        val percent = if (totalBytes > 0) {
                            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }

                        _state.value = BootstrapState.Downloading(
                            artifactName = artifactName,
                            bytesDownloaded = downloadedBytes,
                            totalBytes = totalBytes,
                            percent = percent,
                            speedBytesPerSec = currentSpeed
                        )
                    }
                }
            }
        }

        checkCancellation()

        // Move completed file to destination
        if (destination.exists()) {
            destination.delete()
        }
        val renamed = tempDownloadFile.renameTo(destination)
        if (!renamed) {
            tempDownloadFile.copyTo(destination, overwrite = true)
            tempDownloadFile.delete()
        }
    }

    private fun checkCancellation() {
        if (isCancelled) {
            throw CancellationException("Operation cancelled by user")
        }
    }
}
