package io.github.ehsannarmani.agentx.data.provider.registry

import io.github.ehsannarmani.agentx.domain.provider.model.ProviderType
import io.github.ehsannarmani.agentx.domain.provider.repository.AIProvider
import io.github.ehsannarmani.agentx.domain.provider.repository.ProviderRegistry

class ProviderRegistryImpl(
    private val providers: List<AIProvider>
) : ProviderRegistry {

    override fun getProvider(type: ProviderType): AIProvider {
        return providers.firstOrNull { it.type == type }
            ?: throw IllegalArgumentException("No provider registered for type $type")
    }

    override fun getAllProviders(): List<AIProvider> {
        return providers
    }
}
