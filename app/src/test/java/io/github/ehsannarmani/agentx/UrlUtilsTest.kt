package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.utils.UrlUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlUtilsTest {

    @Test
    fun isValidHttpUrl_acceptsValidProtocols() {
        assertTrue(UrlUtils.isValidHttpUrl("http://localhost:11434"))
        assertTrue(UrlUtils.isValidHttpUrl("https://api.openai.com/v1"))
        assertTrue(UrlUtils.isValidHttpUrl("https://openrouter.ai/api/v1/"))
        assertTrue(UrlUtils.isValidHttpUrl("http://192.168.1.100:8000/v1"))

        assertFalse(UrlUtils.isValidHttpUrl("ftp://files.example.com"))
        assertFalse(UrlUtils.isValidHttpUrl("api.openai.com/v1"))
        assertFalse(UrlUtils.isValidHttpUrl(""))
        assertFalse(UrlUtils.isValidHttpUrl("https://"))
    }

    @Test
    fun normalizeBaseUrl_removesTrailingSlashesAndModelsSuffix() {
        assertEquals("https://api.openai.com/v1", UrlUtils.normalizeBaseUrl("https://api.openai.com/v1/"))
        assertEquals("https://api.openai.com/v1", UrlUtils.normalizeBaseUrl("https://api.openai.com/v1///"))
        assertEquals("https://api.openai.com/v1", UrlUtils.normalizeBaseUrl("https://api.openai.com/v1/models"))
        assertEquals("https://api.openai.com/v1", UrlUtils.normalizeBaseUrl("https://api.openai.com/v1/models/"))
        assertEquals("http://localhost:11434", UrlUtils.normalizeBaseUrl("http://localhost:11434/"))
    }

    @Test
    fun buildModelsEndpoint_neverDuplicatesSuffix() {
        assertEquals("https://api.openai.com/v1/models", UrlUtils.buildModelsEndpoint("https://api.openai.com/v1"))
        assertEquals("https://api.openai.com/v1/models", UrlUtils.buildModelsEndpoint("https://api.openai.com/v1/"))
        assertEquals("https://api.openai.com/v1/models", UrlUtils.buildModelsEndpoint("https://api.openai.com/v1/models"))
        assertEquals("https://api.openai.com/v1/models", UrlUtils.buildModelsEndpoint("https://api.openai.com/v1/models/"))
    }
}
