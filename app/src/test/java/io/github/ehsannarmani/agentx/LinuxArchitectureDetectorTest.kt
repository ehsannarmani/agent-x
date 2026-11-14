package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.linux.architecture.AndroidAbi
import io.github.ehsannarmani.agentx.core.linux.architecture.DefaultLinuxArchitectureDetector
import io.github.ehsannarmani.agentx.core.linux.architecture.LinuxArchitecture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinuxArchitectureDetectorTest {

    @Test
    fun mapAbiToArchitecture_mapsCorrectly() {
        val detector = DefaultLinuxArchitectureDetector()

        assertEquals(LinuxArchitecture.AARCH64, detector.mapAbiToArchitecture(AndroidAbi.ARM64_V8A))
        assertEquals(LinuxArchitecture.ARMHF, detector.mapAbiToArchitecture(AndroidAbi.ARMEABI_V7A))
        assertEquals(LinuxArchitecture.AMD64, detector.mapAbiToArchitecture(AndroidAbi.X86_64))
        assertEquals(LinuxArchitecture.I386, detector.mapAbiToArchitecture(AndroidAbi.X86))
    }

    @Test
    fun detectArchitecture_selectsPrimarySupportedAbiInOrder() {
        // Device supporting arm64-v8a as primary, and armeabi-v7a as secondary
        val detector = DefaultLinuxArchitectureDetector(
            supportedAbisProvider = { arrayOf("arm64-v8a", "armeabi-v7a") }
        )

        val detected = detector.detectArchitecture()
        assertEquals(LinuxArchitecture.AARCH64, detected)
    }

    @Test
    fun detectArchitecture_handlesEmptyOrUnknownAbis() {
        val detector = DefaultLinuxArchitectureDetector(
            supportedAbisProvider = { arrayOf("mips64", "mips") }
        )

        assertNull(detector.detectArchitecture())
        assertEquals(emptyList<AndroidAbi>(), detector.getSupportedAbis())
    }
}
