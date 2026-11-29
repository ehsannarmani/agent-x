package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.agent.context.DefaultModelCapabilityRegistry
import io.github.ehsannarmani.agentx.core.agent.context.formatContextWindow
import io.github.ehsannarmani.agentx.core.agent.context.parseContextWindow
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

        val geminiFlash = registry.resolveCapabilities("gemini 3.8 flash")
        assertEquals(1_000_000, geminiFlash.contextWindow)

        val fallback = registry.resolveCapabilities("custom-unknown-model")
        assertEquals(32_768, fallback.contextWindow)
    }

    @Test
    fun registerOverride_overwritesDefaults() {
        registry.setCustomContextWindow("custom-large-model", 256_000)

        val caps = registry.resolveCapabilities("custom-large-model")
        assertEquals(256_000, caps.contextWindow)
    }

    @Test
    fun contextWindow_helpersFormatAndParseCorrectly() {
        assertEquals(1_000_000, parseContextWindow("1M"))
        assertEquals(1_000_000, parseContextWindow("1m"))
        assertEquals(2_000_000, parseContextWindow("2M"))
        assertEquals(128_000, parseContextWindow("128k"))
        assertEquals(64_000, parseContextWindow("64K"))
        assertEquals(32_768, parseContextWindow("32768"))
        assertEquals(1_000_000, parseContextWindow("1,000,000"))

        assertEquals("1M", formatContextWindow(1_000_000))
        assertEquals("2M", formatContextWindow(2_000_000))
        assertEquals("128K", formatContextWindow(128_000))
        assertEquals("64K", formatContextWindow(64_000))
    }
}
