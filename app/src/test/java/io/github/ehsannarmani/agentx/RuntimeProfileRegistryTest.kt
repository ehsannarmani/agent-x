package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.linux.architecture.AndroidAbi
import io.github.ehsannarmani.agentx.core.linux.architecture.LinuxArchitecture
import io.github.ehsannarmani.agentx.core.linux.profile.DefaultRuntimeProfileRegistry
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuntimeProfileRegistryTest {

    private val registry = DefaultRuntimeProfileRegistry()

    @Test
    fun getProfiles_containsDebianArm64Profile() {
        val profiles = registry.getProfiles()
        assertTrue(profiles.isNotEmpty())
        val debian = registry.getProfileById("debian-arm64")
        assertNotNull(debian)
        assertEquals(LinuxArchitecture.AARCH64, debian?.linuxArchitecture)
        assertEquals(AndroidAbi.ARM64_V8A, debian?.androidAbi)
        assertEquals("Debian GNU/Linux", debian?.distribution?.name)
    }

    @Test
    fun resolveCompatibleProfile_resolvesArm64V8a() {
        val profile = registry.resolveCompatibleProfile(listOf(AndroidAbi.ARM64_V8A, AndroidAbi.ARMEABI_V7A))
        assertNotNull(profile)
        assertEquals(RuntimeProfile.DEBIAN_ARM64.id, profile?.id)
    }

    @Test
    fun resolveCompatibleProfile_returnsNullForUnsupportedAbis() {
        val profile = registry.resolveCompatibleProfile(listOf(AndroidAbi.ARMEABI_V7A))
        assertNull(profile)
    }

    @Test
    fun isAbiSupported_returnsTrueOnlyForImplementedAbis() {
        assertTrue(registry.isAbiSupported(AndroidAbi.ARM64_V8A))
        org.junit.Assert.assertFalse(registry.isAbiSupported(AndroidAbi.X86_64))
        org.junit.Assert.assertFalse(registry.isAbiSupported(AndroidAbi.ARMEABI_V7A))
    }
}
