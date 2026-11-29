package io.github.ehsannarmani.agentx.data.agent.remote

import io.github.ehsannarmani.agentx.core.utils.UrlUtils
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import timber.log.Timber
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader

sealed interface LLMStreamEvent {
    data class TextDelta(val text: String) : LLMStreamEvent
    data class ToolCallDelta(val index: Int, val id: String?, val name: String?, val argumentsDelta: String?) : LLMStreamEvent
    data class UsageInfo(val promptTokens: Int, val completionTokens: Int, val totalTokens: Int) : LLMStreamEvent
    data class Completed(val finishReason: String?, val accumulatedContent: String, val toolCalls: List<ToolCallDto>) : LLMStreamEvent
    data class Error(val error: Throwable, val partialContent: String = "") : LLMStreamEvent
}

interface LLMClient {
    fun streamChatCompletion(
        config: ProviderConfig,
        request: ChatCompletionRequestDto
    ): Flow<LLMStreamEvent>

    suspend fun executeChatCompletion(
        config: ProviderConfig,
        request: ChatCompletionRequestDto
    ): ChatCompletionResponseDto
}

class OkHttpLLMClient(
    private val httpClient: OkHttpClient,
    private val json: Json,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : LLMClient {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun prepareOutboundRequest(request: ChatCompletionRequestDto, stream: Boolean): ChatCompletionRequestDto {
        return request.copy(
            stream = stream,
            messages = sanitizeMessagesForApi(request.messages)
        )
    }

    override fun streamChatCompletion(
        config: ProviderConfig,
        request: ChatCompletionRequestDto
    ): Flow<LLMStreamEvent> = flow {
        val targetUrl = UrlUtils.buildChatCompletionsEndpoint(config.baseUrl)
        val streamingRequest = prepareOutboundRequest(request, stream = true)
        val bodyJson = json.encodeToString(streamingRequest)
        val requestBody = bodyJson.toRequestBody(jsonMediaType)

        val requestBuilder = Request.Builder()
            .url(targetUrl)
            .header("Accept", "text/event-stream")
            .header("Content-Type", "application/json")
            .post(requestBody)

        if (config.apiKey.isNotBlank()) {
            requestBuilder.header("Authorization", "Bearer ${config.apiKey.trim()}")
        }
        val okHttpRequest = requestBuilder.build()

        val textAccumulator = StringBuilder()
        val toolCallAccumulators = mutableMapOf<Int, AccumulatedToolCall>()
        var reportedUsage: UsageDto? = null
        var finishReason: String? = null

        try {
            val call = httpClient.newCall(okHttpRequest)
            val response = call.execute()

            if (!response.isSuccessful) {
                val errorBody = response.body?.string() ?: "Empty error response"
                val errorMsg = "LLM API Error (${response.code}): $errorBody"
                Timber.e(errorMsg)
                emit(LLMStreamEvent.Error(IOException(errorMsg)))
                return@flow
            }

            val responseBody = response.body ?: throw IOException("Response body is null")
            val reader = BufferedReader(InputStreamReader(responseBody.byteStream(), Charsets.UTF_8))

            reader.use { br ->
                var line: String? = br.readLine()
                while (line != null) {
                    val trimmed = line.trim()
                    if (trimmed.startsWith("data:")) {
                        val dataContent = trimmed.substring(5).trim()
                        if (dataContent == "[DONE]") {
                            break
                        }

                        if (dataContent.isNotEmpty()) {
                            try {
                                val chunk = json.decodeFromString<ChatCompletionChunkDto>(dataContent)

                                chunk.usage?.let { u ->
                                    reportedUsage = u
                                    if (u.promptTokens != null && u.completionTokens != null && u.totalTokens != null) {
                                        emit(LLMStreamEvent.UsageInfo(u.promptTokens, u.completionTokens, u.totalTokens))
                                    }
                                }

                                val choice = chunk.choices.firstOrNull()
                                if (choice != null) {
                                    choice.finishReason?.let { finishReason = it }
                                    val delta = choice.delta

                                    delta.content?.let { contentDelta ->
                                        if (contentDelta.isNotEmpty()) {
                                            textAccumulator.append(contentDelta)
                                            emit(LLMStreamEvent.TextDelta(contentDelta))
                                        }
                                    }

                                    delta.toolCalls?.forEach { toolCallDelta ->
                                        val index = toolCallDelta.index
                                        val acc = toolCallAccumulators.getOrPut(index) { AccumulatedToolCall() }

                                        toolCallDelta.id?.let { acc.id = it }
                                        toolCallDelta.function?.name?.let { acc.name = it }
                                        toolCallDelta.function?.arguments?.let { argDelta ->
                                            acc.arguments.append(argDelta)
                                        }

                                        emit(
                                            LLMStreamEvent.ToolCallDelta(
                                                index = index,
                                                id = toolCallDelta.id,
                                                name = toolCallDelta.function?.name,
                                                argumentsDelta = toolCallDelta.function?.arguments
                                            )
                                        )
                                    }
                                }
                            } catch (e: Exception) {
                                Timber.w(e, "Could not parse SSE JSON chunk: $dataContent")
                            }
                        }
                    }
                    line = br.readLine()
                }
            }

            val finalToolCalls = toolCallAccumulators.entries
                .sortedBy { it.key }
                .map { (_, acc) ->
                    ToolCallDto(
                        id = acc.id ?: "call_${System.currentTimeMillis()}",
                        type = "function",
                        function = FunctionCallDto(
                            name = acc.name ?: "",
                            arguments = acc.arguments.toString()
                        )
                    )
                }

            emit(
                LLMStreamEvent.Completed(
                    finishReason = finishReason,
                    accumulatedContent = textAccumulator.toString(),
                    toolCalls = finalToolCalls
                )
            )

        } catch (c: CancellationException) {
            Timber.i("LLM streaming cancelled by caller")
            throw c
        } catch (t: Throwable) {
            Timber.e(t, "LLM streaming failed")
            emit(LLMStreamEvent.Error(t, partialContent = textAccumulator.toString()))
        }
    }.flowOn(ioDispatcher)

    override suspend fun executeChatCompletion(
        config: ProviderConfig,
        request: ChatCompletionRequestDto
    ): ChatCompletionResponseDto = withContext(ioDispatcher) {
        val targetUrl = UrlUtils.buildChatCompletionsEndpoint(config.baseUrl)
        val nonStreamingRequest = prepareOutboundRequest(request, stream = false)
        val bodyJson = json.encodeToString(nonStreamingRequest)
        val requestBody = bodyJson.toRequestBody(jsonMediaType)

        val requestBuilder = Request.Builder()
            .url(targetUrl)
            .header("Content-Type", "application/json")
            .post(requestBody)

        if (config.apiKey.isNotBlank()) {
            requestBuilder.header("Authorization", "Bearer ${config.apiKey.trim()}")
        }
        val okHttpRequest = requestBuilder.build()

        val response = httpClient.newCall(okHttpRequest).execute()
        response.use { resp ->
            val responseString = resp.body?.string() ?: throw IOException("Empty response body")
            if (!resp.isSuccessful) {
                throw IOException("LLM API Error (${resp.code}): $responseString")
            }
            json.decodeFromString<ChatCompletionResponseDto>(responseString)
        }
    }

    private class AccumulatedToolCall(
        var id: String? = null,
        var name: String? = null,
        val arguments: StringBuilder = StringBuilder()
    )
}
