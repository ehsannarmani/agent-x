package io.github.ehsannarmani.agentx.core.linux.filesystem

import android.content.Context
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import java.io.File

interface LinuxFilesystemManager {
    fun getLinuxBaseDir(): File
    fun getDownloadsDir(): File
    fun getRuntimeBinDir(): File
    fun getDistributionsDir(): File
    fun getDistributionDir(profile: RuntimeProfile): File
    fun getRootfsDir(profile: RuntimeProfile): File
    fun getStagingRootfsDir(profile: RuntimeProfile): File
    fun getMetadataDir(profile: RuntimeProfile): File
    fun getLogsDir(profile: RuntimeProfile): File
    fun getTempDir(): File
    fun getProotBinaryFile(profile: RuntimeProfile): File
    fun ensureDirectoriesExist(profile: RuntimeProfile)
    fun isRootfsInstalled(profile: RuntimeProfile): Boolean
    fun cleanStaging(profile: RuntimeProfile)
    fun cleanDistribution(profile: RuntimeProfile)
}

class DefaultLinuxFilesystemManager(
    private val context: Context
) : LinuxFilesystemManager {

    override fun getLinuxBaseDir(): File = File(context.filesDir, "linux")

    override fun getDownloadsDir(): File = File(getLinuxBaseDir(), "downloads")

    override fun getRuntimeBinDir(): File = File(getLinuxBaseDir(), "runtime")

    override fun getDistributionsDir(): File = File(getLinuxBaseDir(), "distributions")

    override fun getDistributionDir(profile: RuntimeProfile): File =
        File(getDistributionsDir(), profile.id)

    override fun getRootfsDir(profile: RuntimeProfile): File =
        File(getDistributionDir(profile), "rootfs")

    override fun getStagingRootfsDir(profile: RuntimeProfile): File =
        File(getDistributionDir(profile), "staging_rootfs")

    override fun getMetadataDir(profile: RuntimeProfile): File =
        File(getDistributionDir(profile), "metadata")

    override fun getLogsDir(profile: RuntimeProfile): File =
        File(getDistributionDir(profile), "logs")

    override fun getTempDir(): File = File(getLinuxBaseDir(), "tmp")

    override fun getProotBinaryFile(profile: RuntimeProfile): File =
        File(getRuntimeBinDir(), "proot")

    override fun ensureDirectoriesExist(profile: RuntimeProfile) {
        getDownloadsDir().mkdirs()
        getRuntimeBinDir().mkdirs()
        getDistributionDir(profile).mkdirs()
        getMetadataDir(profile).mkdirs()
        getLogsDir(profile).mkdirs()
        getTempDir().mkdirs()
    }

    override fun isRootfsInstalled(profile: RuntimeProfile): Boolean {
        val rootfs = getRootfsDir(profile)
        if (!rootfs.exists() || !rootfs.isDirectory) return false
        val binDir = File(rootfs, "bin")
        val usrDir = File(rootfs, "usr")
        val etcDir = File(rootfs, "etc")
        val usrBinDir = File(rootfs, "usr/bin")

        // Basic Linux FHS verification: /etc, /usr, and (/bin or /usr/bin)
        val hasEtc = etcDir.exists() && etcDir.isDirectory
        val hasUsr = usrDir.exists() && usrDir.isDirectory
        val hasBin = binDir.exists() || (usrBinDir.exists() && usrBinDir.isDirectory)

        val prootBinary = getProotBinaryFile(profile)
        val hasProot = prootBinary.exists()
        if (hasProot && !prootBinary.canExecute()) {
            prootBinary.setExecutable(true, false)
        }

        return hasEtc && hasUsr && hasBin && hasProot
    }

    override fun cleanStaging(profile: RuntimeProfile) {
        val staging = getStagingRootfsDir(profile)
        if (staging.exists()) {
            staging.deleteRecursively()
        }
    }

    override fun cleanDistribution(profile: RuntimeProfile) {
        val dist = getDistributionDir(profile)
        if (dist.exists()) {
            dist.deleteRecursively()
        }
    }
}
