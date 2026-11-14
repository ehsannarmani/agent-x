package io.github.ehsannarmani.agentx.core.linux.architecture

import android.os.Build

interface LinuxArchitectureDetector {
    /**
     * Returns the ordered list of Android ABIs supported by this device.
     */
    fun getSupportedAbis(): List<AndroidAbi>

    /**
     * Resolves the primary compatible Linux userspace architecture, or null if none are supported.
     */
    fun detectArchitecture(): LinuxArchitecture?

    /**
     * Maps an Android ABI to its corresponding Linux userspace architecture.
     */
    fun mapAbiToArchitecture(abi: AndroidAbi): LinuxArchitecture
}

class DefaultLinuxArchitectureDetector(
    private val supportedAbisProvider: () -> Array<String> = { Build.SUPPORTED_ABIS }
) : LinuxArchitectureDetector {

    override fun getSupportedAbis(): List<AndroidAbi> {
        return supportedAbisProvider()
            .mapNotNull { AndroidAbi.fromAbiName(it) }
    }

    override fun detectArchitecture(): LinuxArchitecture? {
        val abis = getSupportedAbis()
        for (abi in abis) {
            return mapAbiToArchitecture(abi)
        }
        return null
    }

    override fun mapAbiToArchitecture(abi: AndroidAbi): LinuxArchitecture {
        return when (abi) {
            AndroidAbi.ARM64_V8A -> LinuxArchitecture.AARCH64
            AndroidAbi.ARMEABI_V7A -> LinuxArchitecture.ARMHF
            AndroidAbi.X86_64 -> LinuxArchitecture.AMD64
            AndroidAbi.X86 -> LinuxArchitecture.I386
        }
    }
}
