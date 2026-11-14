package io.github.ehsannarmani.agentx.data.agent.local

import io.github.ehsannarmani.agentx.core.agent.engine.AgentEvent
import java.util.UUID

object AgentEntityMappers {

    fun toEntity(sessionId: String, event: AgentEvent): AgentEventEntity {
        val (eventType, title, detail) = when (event) {
            is AgentEvent.AgentStarted -> Triple("AgentStarted", "Task Started", event.prompt)
            is AgentEvent.ModelRequestStarted -> Triple("ModelRequestStarted", "Thinking...", "Turn #${event.turnIndex} (${event.modelId})")
            is AgentEvent.ModelResponseDelta -> Triple("ModelResponseDelta", "Delta", event.delta)
            is AgentEvent.ToolCallReceived -> Triple("ToolCallReceived", "Tool Call: ${event.toolName}", event.arguments)
            is AgentEvent.ToolApprovalRequired -> Triple("ToolApprovalRequired", "Approval Needed: ${event.toolName}", "${event.commandOrDetail} (${event.reason})")
            is AgentEvent.ToolExecutionStarted -> Triple("ToolExecutionStarted", "Executing ${event.toolName}", "")
            is AgentEvent.ToolOutputChunk -> Triple("ToolOutputChunk", "Tool Output", event.chunk.take(120))
            is AgentEvent.ToolExecutionCompleted -> Triple("ToolExecutionCompleted", "Executed ${event.toolName} (${event.durationMs}ms)", if (event.success) "Success: ${event.output.take(120)}" else "Failed: ${event.output.take(120)}")
            is AgentEvent.ContextCompactionStarted -> Triple("ContextCompactionStarted", "Compacting Context", event.reason)
            is AgentEvent.ContextCompactionCompleted -> Triple("ContextCompactionCompleted", "Context Compacted", "Reduced by ${event.tokenReduction} tokens")
            is AgentEvent.AgentCompleted -> Triple("AgentCompleted", "Task Completed", event.finalResponse.take(150))
            is AgentEvent.AgentInterrupted -> Triple("AgentInterrupted", "Task Interrupted", event.reason)
            is AgentEvent.AgentFailed -> Triple("AgentFailed", "Task Failed", event.errorMessage)
        }

        return AgentEventEntity(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            eventType = eventType,
            title = title,
            detail = detail,
            timestamp = event.timestamp
        )
    }

    fun toAgentEvent(entity: AgentEventEntity): AgentEvent {
        return when (entity.eventType) {
            "AgentStarted" -> AgentEvent.AgentStarted(entity.sessionId, entity.detail, entity.timestamp)
            "ModelRequestStarted" -> AgentEvent.ModelRequestStarted(1, entity.detail, entity.timestamp)
            "ModelResponseDelta" -> AgentEvent.ModelResponseDelta(entity.detail, entity.timestamp)
            "ToolCallReceived" -> AgentEvent.ToolCallReceived("", entity.title.removePrefix("Tool Call: "), entity.detail, entity.timestamp)
            "ToolApprovalRequired" -> AgentEvent.ToolApprovalRequired("", entity.title.removePrefix("Approval Needed: "), entity.detail, "", entity.timestamp)
            "ToolExecutionStarted" -> AgentEvent.ToolExecutionStarted("", entity.title.removePrefix("Executing "), entity.timestamp)
            "ToolOutputChunk" -> AgentEvent.ToolOutputChunk("", entity.detail, timestamp = entity.timestamp)
            "ToolExecutionCompleted" -> AgentEvent.ToolExecutionCompleted("", entity.title, !entity.detail.startsWith("Failed"), entity.detail, timestamp = entity.timestamp)
            "ContextCompactionStarted" -> AgentEvent.ContextCompactionStarted(entity.detail, entity.timestamp)
            "ContextCompactionCompleted" -> AgentEvent.ContextCompactionCompleted(entity.detail, 0, entity.timestamp)
            "AgentCompleted" -> AgentEvent.AgentCompleted(1, entity.detail, entity.timestamp)
            "AgentInterrupted" -> AgentEvent.AgentInterrupted(entity.detail, entity.timestamp)
            "AgentFailed" -> AgentEvent.AgentFailed(entity.detail, entity.timestamp)
            else -> AgentEvent.AgentCompleted(1, entity.detail, entity.timestamp)
        }
    }
}
