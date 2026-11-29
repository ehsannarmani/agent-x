package io.github.ehsannarmani.agentx.domain.agent.repository

import io.github.ehsannarmani.agentx.core.agent.engine.AgentEvent
import io.github.ehsannarmani.agentx.data.agent.local.AgentDao
import io.github.ehsannarmani.agentx.data.agent.local.AgentEntityMappers
import io.github.ehsannarmani.agentx.data.agent.local.AgentEventEntity
import io.github.ehsannarmani.agentx.data.agent.local.AgentMessageEntity
import io.github.ehsannarmani.agentx.data.agent.local.AgentSessionEntity
import io.github.ehsannarmani.agentx.data.agent.remote.ChatMessageDto
import io.github.ehsannarmani.agentx.data.agent.remote.ToolCallDto
import io.github.ehsannarmani.agentx.data.agent.remote.isInvalidEmptyMessage
import io.github.ehsannarmani.agentx.data.agent.remote.sanitizeMessagesForApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

interface AgentSessionRepository {
    fun getAllSessions(): Flow<List<AgentSessionEntity>>
    fun getSessionsForWorkspace(workspaceId: String): Flow<List<AgentSessionEntity>>
    suspend fun getSessionById(sessionId: String): AgentSessionEntity?
    suspend fun createSession(
        sessionId: String = UUID.randomUUID().toString(),
        workspaceId: String = "default",
        providerId: String,
        modelId: String,
        title: String,
        workingDirectory: String = "/workspace"
    ): AgentSessionEntity
    suspend fun updateSessionStatus(sessionId: String, status: String, estimatedTokens: Int? = null)
    suspend fun updateSessionWorkingDirectory(sessionId: String, workingDir: String)
    suspend fun updateSessionModel(sessionId: String, modelId: String)
    suspend fun renameSession(sessionId: String, newTitle: String)
    fun getMessagesForSession(sessionId: String): Flow<List<ChatMessageDto>>
    suspend fun getMessagesForSessionSync(sessionId: String): List<ChatMessageDto>
    suspend fun appendMessage(sessionId: String, message: ChatMessageDto, orderIndex: Int)
    suspend fun replaceMessages(sessionId: String, messages: List<ChatMessageDto>)
    fun getEventsForSession(sessionId: String): Flow<List<AgentEvent>>
    suspend fun recordEvent(sessionId: String, event: AgentEvent)
    suspend fun deleteSession(sessionId: String)
    fun getSessionIdsWithMessages(): Flow<List<String>>
    suspend fun deleteEmptySessionsExcept(workspaceId: String, currentSessionId: String)
}

class AgentSessionRepositoryImpl(
    private val agentDao: AgentDao,
    private val json: Json
) : AgentSessionRepository {

    override fun getAllSessions(): Flow<List<AgentSessionEntity>> {
        return agentDao.getAllSessions()
    }

    override fun getSessionsForWorkspace(workspaceId: String): Flow<List<AgentSessionEntity>> {
        return agentDao.getSessionsForWorkspace(workspaceId)
    }

    override suspend fun updateSessionModel(sessionId: String, modelId: String) {
        agentDao.updateSessionModel(sessionId, modelId)
    }

    override suspend fun getSessionById(sessionId: String): AgentSessionEntity? {
        return agentDao.getSessionById(sessionId)
    }

    override suspend fun createSession(
        sessionId: String,
        workspaceId: String,
        providerId: String,
        modelId: String,
        title: String,
        workingDirectory: String
    ): AgentSessionEntity {
        val now = System.currentTimeMillis()
        val newSession = AgentSessionEntity(
            id = sessionId,
            workspaceId = workspaceId,
            title = title,
            providerId = providerId,
            modelId = modelId,
            currentWorkingDirectory = workingDirectory,
            createdAt = now,
            updatedAt = now,
            status = "IDLE"
        )
        agentDao.insertOrUpdateSession(newSession)
        return newSession
    }

    override suspend fun updateSessionStatus(
        sessionId: String,
        status: String,
        estimatedTokens: Int?
    ) {
        val session = agentDao.getSessionById(sessionId) ?: return
        val updated = session.copy(
            status = status,
            estimatedTokens = estimatedTokens ?: session.estimatedTokens,
            updatedAt = System.currentTimeMillis()
        )
        agentDao.insertOrUpdateSession(updated)
    }

    override suspend fun updateSessionWorkingDirectory(sessionId: String, workingDir: String) {
        agentDao.updateSessionWorkingDirectory(sessionId, workingDir)
    }

    override suspend fun renameSession(sessionId: String, newTitle: String) {
        agentDao.updateSessionTitle(sessionId, newTitle)
    }

    override fun getMessagesForSession(sessionId: String): Flow<List<ChatMessageDto>> {
        return agentDao.getMessagesForSession(sessionId).map { entities ->
            entities.map { entity ->
                val toolCalls = entity.toolCallsJson?.let {
                    runCatching { json.decodeFromString<List<ToolCallDto>>(it) }.getOrNull()
                }
                ChatMessageDto(
                    role = entity.role,
                    content = entity.content,
                    toolCalls = toolCalls,
                    toolCallId = entity.toolCallId,
                    name = entity.name
                )
            }
        }
    }

    override suspend fun getMessagesForSessionSync(sessionId: String): List<ChatMessageDto> {
        val entities = agentDao.getMessagesForSessionSync(sessionId)
        return entities.map { entity ->
            val toolCalls = entity.toolCallsJson?.let {
                runCatching { json.decodeFromString<List<ToolCallDto>>(it) }.getOrNull()
            }
            ChatMessageDto(
                role = entity.role,
                content = entity.content,
                toolCalls = toolCalls,
                toolCallId = entity.toolCallId,
                name = entity.name
            )
        }
    }

    override suspend fun appendMessage(
        sessionId: String,
        message: ChatMessageDto,
        orderIndex: Int
    ) {
        if (message.isInvalidEmptyMessage()) return
        val normalizedContent = if (message.role == "tool" && message.content == null) "" else message.content
        val toolCallsJson = message.toolCalls?.let {
            runCatching { json.encodeToString(it) }.getOrNull()
        }
        val entity = AgentMessageEntity(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            role = message.role,
            content = normalizedContent,
            toolCallsJson = toolCallsJson,
            toolCallId = message.toolCallId,
            name = message.name,
            orderIndex = orderIndex,
            timestamp = System.currentTimeMillis()
        )
        agentDao.insertMessage(entity)
    }

    override suspend fun replaceMessages(sessionId: String, messages: List<ChatMessageDto>) {
        val entities = sanitizeMessagesForApi(messages).mapIndexed { index, msg ->
            val toolCallsJson = msg.toolCalls?.let {
                runCatching { json.encodeToString(it) }.getOrNull()
            }
            AgentMessageEntity(
                id = UUID.randomUUID().toString(),
                sessionId = sessionId,
                role = msg.role,
                content = msg.content,
                toolCallsJson = toolCallsJson,
                toolCallId = msg.toolCallId,
                name = msg.name,
                orderIndex = index,
                timestamp = System.currentTimeMillis()
            )
        }
        agentDao.replaceSessionMessages(sessionId, entities)
    }

    override fun getEventsForSession(sessionId: String): Flow<List<AgentEvent>> {
        return agentDao.getEventsForSession(sessionId).map { entities ->
            entities.map { AgentEntityMappers.toAgentEvent(it) }
        }
    }

    override suspend fun recordEvent(sessionId: String, event: AgentEvent) {
        val entity = AgentEntityMappers.toEntity(sessionId, event)
        agentDao.insertEvent(entity)
    }

    override suspend fun deleteSession(sessionId: String) {
        agentDao.deleteMessagesForSession(sessionId)
        agentDao.deleteEventsForSession(sessionId)
        agentDao.deleteSession(sessionId)
    }

    override fun getSessionIdsWithMessages(): Flow<List<String>> {
        return agentDao.getSessionIdsWithMessages()
    }

    override suspend fun deleteEmptySessionsExcept(workspaceId: String, currentSessionId: String) {
        agentDao.deleteEmptySessionsExcept(workspaceId, currentSessionId)
    }
}
