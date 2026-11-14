package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.agent.context.DefaultModelCapabilityRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelCapabilitiesTest {

    private val registry = DefaultModelCapabilityRegistry()

    @Test
    fun resolveCapabilities_mapsKnownModelFamilies() {
        val gpt4o = registry.resolveCapabilities("gpt-4o")
        assertEquals(128_000, gpt4o.contextWindow)
        assertTrue(gpt4o.supportsTools)
        assertTrue(gpt4o.supportsStreaming)

        val claude = registry.resolveCapabilities("claude-3-5-sonnet-20241022")
        assertEquals(200_000, claude.contextWindow)

        val deepseek = registry.resolveCapabilities("deepseek-chat")
        assertEquals(64_000, deepseek.contextWindow)

        val gemini = registry.resolveCapabilities("gemini-1.5-pro")
        assertEquals(1_000_000, gemini.contextWindow)

        val fallback = registry.resolveCapabilities("custom-unknown-model")
        assertEquals(32_768, fallback.contextWindow)
    }

    @Test
    fun registerOverride_overwritesDefaults() {
        registry.setCustomContextWindow("custom-large-model", 256_000)

        val caps = registry.resolveCapabilities("custom-large-model")
        assertEquals(256_000, caps.contextWindow)
    }
}
