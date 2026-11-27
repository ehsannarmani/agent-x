package io.github.ehsannarmani.agentx.core.agent.engine

import io.github.ehsannarmani.agentx.data.agent.remote.ToolCallDto

enum class AgentState {
    IDLE,
    PREPARING_REQUEST,
    WAITING_FOR_MODEL,
    STREAMING_RESPONSE,
    TOOL_CALL_PENDING,
    WAITING_FOR_APPROVAL,
    EXECUTING_TOOL,
    PROCESSING_TOOL_RESULT,
    COMPACTING_CONTEXT,
    COMPLETED,
    INTERRUPTED,
    FAILED
}

sealed interface AgentEvent {
    val timestamp: Long

    data class AgentStarted(
        val sessionId: String,
        val prompt: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : AgentEvent

    data class ModelRequestStarted(
        val turnIndex: Int,
        val modelId: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : AgentEvent

    data class ModelResponseDelta(
        val delta: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : AgentEvent

    data class ToolCallReceived(
        val toolCallId: String,
        val toolName: String,
        val arguments: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : AgentEvent

    data class ToolApprovalRequired(
        val toolCallId: String,
        val toolName: String,
        val commandOrDetail: String,
        val reason: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : AgentEvent

    data class ToolExecutionStarted(
        val toolCallId: String,
        val toolName: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : AgentEvent

    data class ToolOutputChunk(
        val toolCallId: String,
        val chunk: String,
        val isStderr: Boolean = false,
        override val timestamp: Long = System.currentTimeMillis()
    ) : AgentEvent

    data class ToolExecutionCompleted(
        val toolCallId: String,
        val toolName: String,
        val success: Boolean,
        val output: String,
        val exitCode: Int? = null,
        val durationMs: Long = 0,
        val isTruncated: Boolean = false,
        val linesAdded: Int? = null,
        val linesDeleted: Int? = null,
        val diffContent: String? = null,
        override val timestamp: Long = System.currentTimeMillis()
    ) : AgentEvent

    data class ContextCompactionStarted(
        val reason: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : AgentEvent

    data class ContextCompactionCompleted(
        val summary: String,
        val tokenReduction: Int,
        override val timestamp: Long = System.currentTimeMillis()
    ) : AgentEvent

    data class AgentCompleted(
        val totalTurns: Int,
        val finalResponse: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : AgentEvent

    data class AgentInterrupted(
        val reason: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : AgentEvent

    data class AgentFailed(
        val errorMessage: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : AgentEvent
}

data class PendingApproval(
    val toolCallId: String,
    val toolName: String,
    val argumentsJson: String,
    val reason: String
)
