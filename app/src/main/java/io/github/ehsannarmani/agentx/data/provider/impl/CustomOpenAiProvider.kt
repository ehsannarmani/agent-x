package io.github.ehsannarmani.agentx.data.provider.impl

import io.github.ehsannarmani.agentx.core.utils.UrlUtils
import io.github.ehsannarmani.agentx.data.provider.remote.OpenAiModelListResponseDto
import io.github.ehsannarmani.agentx.domain.provider.model.ConnectionValidationResult
import io.github.ehsannarmani.agentx.domain.provider.model.ModelInfo
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderCapabilities
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderType
import io.github.ehsannarmani.agentx.domain.provider.repository.AIProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Concrete AIProvider implementation for custom OpenAI-compatible endpoints.
 */
class CustomOpenAiProvider(
    private val httpClient: OkHttpClient,
    private val json: Json,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AIProvider {

    override val id: String = "custom_openai"
    override val displayName: String = "Custom OpenAI-Compatible"
    override val type: ProviderType = ProviderType.CUSTOM_OPENAI
    override val capabilities: ProviderCapabilities = ProviderCapabilities(
        supportsModelDiscovery = true,
        supportsCustomBaseUrl = true,
        supportsStreaming = true
    )

    override suspend fun validateConnection(config: ProviderConfig): ConnectionValidationResult = withContext(ioDispatcher) {
        if (!UrlUtils.isValidHttpUrl(config.baseUrl)) {
            return@withContext ConnectionValidationResult.Failure("Invalid base URL format. Please provide a valid HTTP or HTTPS address.")
        }
        if (config.apiKey.isBlank()) {
            return@withContext ConnectionValidationResult.Failure("API key cannot be empty.")
        }

        try {
            val models = fetchModelsInternal(config)
            ConnectionValidationResult.Success(
                availableModelsCount = models.size,
                message = if (models.isNotEmpty()) {
                    "Connected successfully. Found ${models.size} models."
                } else {
                    "Connected successfully, but the server returned 0 models."
                }
            )
        } catch (e: Exception) {
            ConnectionValidationResult.Failure(mapExceptionToUserFriendlyMessage(e))
        }
    }

    override suspend fun discoverModels(config: ProviderConfig): List<ModelInfo> = withContext(ioDispatcher) {
        fetchModelsInternal(config)
    }

    private fun fetchModelsInternal(config: ProviderConfig): List<ModelInfo> {
        val targetUrl = UrlUtils.buildModelsEndpoint(config.baseUrl)

        val request = Request.Builder()
            .url(targetUrl)
            .header("Authorization", "Bearer ${config.apiKey.trim()}")
            .header("Accept", "application/json")
            .get()
            .build()

        val response = httpClient.newCall(request).execute()
        response.use { resp ->
            val code = resp.code
            val bodyString = resp.body?.string()

            if (!resp.isSuccessful) {
                when (code) {
                    401 -> throw IOException("Authentication failed: Invalid or unauthorized API key.")
                    403 -> throw IOException("Access denied: You do not have permission to access this endpoint.")
                    404 -> throw IOException("Endpoint not found: The server does not support the /models discovery route.")
                    429 -> throw IOException("Rate limit exceeded: Provider quota or speed limit reached.")
                    in 500..599 -> throw IOException("Provider server error ($code). The remote service encountered an issue.")
                    else -> throw IOException("HTTP error $code from provider endpoint.")
                }
            }

            if (bodyString.isNullOrBlank()) {
                return emptyList()
            }

            val parsedResponse = json.decodeFromString<OpenAiModelListResponseDto>(bodyString)
            return parsedResponse.data
                .filter { it.id.isNotBlank() }
                .map { dto ->
                    ModelInfo(
                        id = dto.id.trim(),
                        displayName = dto.id.trim(),
                        providerId = config.id,
                        owner = dto.ownedBy
                    )
                }
                .sortedBy { it.displayName }
        }
    }

    private fun mapExceptionToUserFriendlyMessage(error: Throwable): String {
        return when (error) {
            is UnknownHostException -> "Server host could not be resolved. Please verify the domain and network connection."
            is SocketTimeoutException -> "Connection timed out. The server took too long to respond."
            is ConnectException -> "Failed to establish a connection. Ensure the server is online and reachable."
            is IOException -> error.message ?: "Network communication failure."
            else -> "Unexpected error while communicating with the provider: ${error.localizedMessage ?: "Unknown"}"
        }
    }
}
