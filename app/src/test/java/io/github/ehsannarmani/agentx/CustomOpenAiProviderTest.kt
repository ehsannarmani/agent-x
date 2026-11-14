package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.data.provider.impl.CustomOpenAiProvider
import io.github.ehsannarmani.agentx.domain.provider.model.ConnectionValidationResult
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderType
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CustomOpenAiProviderTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var provider: CustomOpenAiProvider
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Before
    fun setup() {
        mockWebServer = MockWebServer()
        mockWebServer.start()
        provider = CustomOpenAiProvider(
            httpClient = OkHttpClient(),
            json = json
        )
    }

    @After
    fun teardown() {
        mockWebServer.shutdown()
    }

    @Test
    fun validateConnection_succeeds_whenServerReturns200WithModels() = runTest {
        val sampleResponse = """
            {
              "object": "list",
              "data": [
                {
                  "id": "gpt-4o",
                  "object": "model",
                  "created": 1715368132,
                  "owned_by": "system"
                },
                {
                  "id": "claude-3-5-sonnet",
                  "object": "model",
                  "created": 1715368133,
                  "owned_by": "anthropic"
                }
              ]
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(sampleResponse)
        )

        val config = ProviderConfig(
            id = "test_provider",
            name = "Test Provider",
            type = ProviderType.CUSTOM_OPENAI,
            baseUrl = mockWebServer.url("/v1").toString(),
            apiKey = "sk-test-valid-key"
        )

        val result = provider.validateConnection(config)
        assertTrue(result is ConnectionValidationResult.Success)
        assertEquals(2, (result as ConnectionValidationResult.Success).availableModelsCount)

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("/v1/models", recordedRequest.path)
        assertEquals("Bearer sk-test-valid-key", recordedRequest.getHeader("Authorization"))
    }

    @Test
    fun validateConnection_fails_when401Unauthorized() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody("""{"error": {"message": "Incorrect API key provided"}}""")
        )

        val config = ProviderConfig(
            id = "test_provider",
            name = "Test Provider",
            type = ProviderType.CUSTOM_OPENAI,
            baseUrl = mockWebServer.url("/v1").toString(),
            apiKey = "sk-invalid"
        )

        val result = provider.validateConnection(config)
        assertTrue(result is ConnectionValidationResult.Failure)
        assertTrue((result as ConnectionValidationResult.Failure).errorMessage.contains("Authentication failed"))
    }

    @Test
    fun validateConnection_fails_whenUrlIsInvalid() = runTest {
        val config = ProviderConfig(
            id = "test_provider",
            name = "Test Provider",
            type = ProviderType.CUSTOM_OPENAI,
            baseUrl = "not-a-valid-url",
            apiKey = "sk-test"
        )

        val result = provider.validateConnection(config)
        assertTrue(result is ConnectionValidationResult.Failure)
    }

    @Test
    fun discoverModels_parsesAndSortsModelsCorrectly() = runTest {
        val sampleResponse = """
            {
              "data": [
                { "id": "llama-3-8b", "owned_by": "meta" },
                { "id": "claude-3-haiku", "owned_by": "anthropic" },
                { "id": "gpt-4o", "owned_by": "openai" }
              ]
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(sampleResponse)
        )

        val config = ProviderConfig(
            id = "provider_abc",
            name = "Provider ABC",
            type = ProviderType.CUSTOM_OPENAI,
            baseUrl = mockWebServer.url("/v1").toString(),
            apiKey = "sk-test"
        )

        val models = provider.discoverModels(config)
        assertEquals(3, models.size)
        assertEquals("claude-3-haiku", models[0].id)
        assertEquals("gpt-4o", models[1].id)
        assertEquals("llama-3-8b", models[2].id)
        assertEquals("anthropic", models[0].owner)
    }
}
