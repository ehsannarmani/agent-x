package io.github.ehsannarmani.agentx.data.agent.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
data class ChatCompletionRequestDto(
    @SerialName("model")
    val model: String,
    @SerialName("messages")
    val messages: List<ChatMessageDto>,
    @SerialName("tools")
    val tools: List<ToolDefinitionDto>? = null,
    @SerialName("tool_choice")
    val toolChoice: String? = null,
    @SerialName("temperature")
    val temperature: Double? = 0.2,
    @SerialName("max_tokens")
    val maxTokens: Int? = null,
    @SerialName("stream")
    val stream: Boolean = true
)

@Serializable
data class ChatMessageDto(
    @SerialName("role")
    val role: String, // system, user, assistant, tool
    @SerialName("content")
    val content: String? = null,
    @SerialName("tool_calls")
    val toolCalls: List<ToolCallDto>? = null,
    @SerialName("tool_call_id")
    val toolCallId: String? = null,
    @SerialName("name")
    val name: String? = null
)

@Serializable
data class ToolDefinitionDto(
    @SerialName("type")
    val type: String = "function",
    @SerialName("function")
    val function: FunctionDefinitionDto
)

@Serializable
data class FunctionDefinitionDto(
    @SerialName("name")
    val name: String,
    @SerialName("description")
    val description: String,
    @SerialName("parameters")
    val parameters: JsonObject
)

@Serializable
data class ToolCallDto(
    @SerialName("id")
    val id: String,
    @SerialName("type")
    val type: String = "function",
    @SerialName("function")
    val function: FunctionCallDto
)

@Serializable
data class FunctionCallDto(
    @SerialName("name")
    val name: String,
    @SerialName("arguments")
    val arguments: String // JSON string of arguments
)

@Serializable
data class ChatCompletionChunkDto(
    @SerialName("id")
    val id: String? = null,
    @SerialName("choices")
    val choices: List<ChunkChoiceDto> = emptyList(),
    @SerialName("usage")
    val usage: UsageDto? = null
)

@Serializable
data class ChunkChoiceDto(
    @SerialName("index")
    val index: Int = 0,
    @SerialName("delta")
    val delta: ChunkDeltaDto = ChunkDeltaDto(),
    @SerialName("finish_reason")
    val finishReason: String? = null
)

@Serializable
data class ChunkDeltaDto(
    @SerialName("role")
    val role: String? = null,
    @SerialName("content")
    val content: String? = null,
    @SerialName("tool_calls")
    val toolCalls: List<ChunkToolCallDto>? = null
)

@Serializable
data class ChunkToolCallDto(
    @SerialName("index")
    val index: Int = 0,
    @SerialName("id")
    val id: String? = null,
    @SerialName("type")
    val type: String? = null,
    @SerialName("function")
    val function: ChunkFunctionDto? = null
)

@Serializable
data class ChunkFunctionDto(
    @SerialName("name")
    val name: String? = null,
    @SerialName("arguments")
    val arguments: String? = null
)

@Serializable
data class UsageDto(
    @SerialName("prompt_tokens")
    val promptTokens: Int? = null,
    @SerialName("completion_tokens")
    val completionTokens: Int? = null,
    @SerialName("total_tokens")
    val totalTokens: Int? = null
)

/**
 * Standard non-streaming response fallback.
 */
@Serializable
data class ChatCompletionResponseDto(
    @SerialName("id")
    val id: String? = null,
    @SerialName("choices")
    val choices: List<ResponseChoiceDto> = emptyList(),
    @SerialName("usage")
    val usage: UsageDto? = null
)

@Serializable
data class ResponseChoiceDto(
    @SerialName("index")
    val index: Int = 0,
    @SerialName("message")
    val message: ChatMessageDto,
    @SerialName("finish_reason")
    val finishReason: String? = null
)

/**
 * Returns true if this message lacks required content/tool_calls for OpenAI-compatible APIs.
 */
fun ChatMessageDto.isInvalidEmptyMessage(): Boolean {
    return when (role) {
        "assistant" -> content.isNullOrBlank() && toolCalls.isNullOrEmpty()
        "tool" -> false // Keep paired tool responses; null content is normalized to ""
        else -> content.isNullOrBlank()
    }
}

/**
 * Filters out empty/corrupt messages and ensures paired tool messages have non-null content.
 */
fun sanitizeMessagesForApi(messages: List<ChatMessageDto>): List<ChatMessageDto> {
    return messages.mapNotNull { msg ->
        when {
            msg.isInvalidEmptyMessage() -> null
            msg.role == "tool" && msg.content == null -> msg.copy(content = "")
            else -> msg
        }
    }
}
