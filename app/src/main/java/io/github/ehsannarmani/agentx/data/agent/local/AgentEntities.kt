package io.github.ehsannarmani.agentx.data.agent.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "workspaces",
    indices = [Index(value = ["lastOpenedAt"])]
)
data class WorkspaceEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val hostPath: String,
    val guestPath: String = hostPath,
    val createdAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "agent_sessions",
    indices = [
        Index(value = ["updatedAt"]),
        Index(value = ["workspaceId", "updatedAt"])
    ]
)
data class AgentSessionEntity(
    @PrimaryKey
    val id: String,
    val workspaceId: String = "default",
    val title: String,
    val providerId: String,
    val modelId: String,
    val currentWorkingDirectory: String = "/workspace",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val status: String = "IDLE",
    val estimatedTokens: Int = 0
)

@Entity(
    tableName = "agent_messages",
    indices = [Index(value = ["sessionId", "orderIndex"])]
)
data class AgentMessageEntity(
    @PrimaryKey
    val id: String,
    val sessionId: String,
    val role: String,
    val content: String?,
    val toolCallsJson: String? = null,
    val toolCallId: String? = null,
    val name: String? = null,
    val orderIndex: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "agent_events",
    indices = [Index(value = ["sessionId", "timestamp"])]
)
data class AgentEventEntity(
    @PrimaryKey
    val id: String,
    val sessionId: String,
    val eventType: String,
    val title: String,
    val detail: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
