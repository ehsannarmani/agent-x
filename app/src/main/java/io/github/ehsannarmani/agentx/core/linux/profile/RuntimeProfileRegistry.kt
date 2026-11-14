package io.github.ehsannarmani.agentx.core.linux.profile

import io.github.ehsannarmani.agentx.core.linux.architecture.AndroidAbi

interface RuntimeProfileRegistry {
    /**
     * Returns all registered runtime profiles.
     */
    fun getProfiles(): List<RuntimeProfile>

    /**
     * Resolves a runtime profile by unique identifier.
     */
    fun getProfileById(id: String): RuntimeProfile?

    /**
     * Finds the highest-priority compatible profile matching the device's supported ABIs.
     * Only profiles marked as `isImplemented = true` will be selected.
     */
    fun resolveCompatibleProfile(supportedAbis: List<AndroidAbi>): RuntimeProfile?

    /**
     * Checks if a given ABI has an implemented runtime profile.
     */
    fun isAbiSupported(abi: AndroidAbi): Boolean
}

class DefaultRuntimeProfileRegistry(
    private val profiles: List<RuntimeProfile> = listOf(RuntimeProfile.DEBIAN_ARM64)
) : RuntimeProfileRegistry {

    override fun getProfiles(): List<RuntimeProfile> = profiles

    override fun getProfileById(id: String): RuntimeProfile? {
        return profiles.firstOrNull { it.id == id }
    }

    override fun resolveCompatibleProfile(supportedAbis: List<AndroidAbi>): RuntimeProfile? {
        // Iterate through device supported ABIs in priority order
        for (abi in supportedAbis) {
            val matchingProfile = profiles.firstOrNull { it.androidAbi == abi && it.isImplemented }
            if (matchingProfile != null) {
                return matchingProfile
            }
        }
        return null
    }

    override fun isAbiSupported(abi: AndroidAbi): Boolean {
        return profiles.any { it.androidAbi == abi && it.isImplemented }
    }
}
