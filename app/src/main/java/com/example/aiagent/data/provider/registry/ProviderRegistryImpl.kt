package com.example.aiagent.data.provider.registry

import com.example.aiagent.domain.provider.model.ProviderType
import com.example.aiagent.domain.provider.repository.AIProvider
import com.example.aiagent.domain.provider.repository.ProviderRegistry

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
