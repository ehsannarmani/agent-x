package com.example.aiagent.domain.agent.repository

import com.example.aiagent.core.agent.engine.AgentEvent
import com.example.aiagent.data.agent.local.AgentDao
import com.example.aiagent.data.agent.local.AgentEntityMappers
import com.example.aiagent.data.agent.local.AgentEventEntity
import com.example.aiagent.data.agent.local.AgentMessageEntity
import com.example.aiagent.data.agent.local.AgentSessionEntity
import com.example.aiagent.data.agent.remote.ChatMessageDto
import com.example.aiagent.data.agent.remote.ToolCallDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

interface AgentSessionRepository {
    fun getAllSessions(): Flow<List<AgentSessionEntity>>
    suspend fun getSessionById(sessionId: String): AgentSessionEntity?
    suspend fun createSession(providerId: String, modelId: String, title: String): AgentSessionEntity
    suspend fun updateSessionStatus(sessionId: String, status: String, estimatedTokens: Int? = null)
    fun getMessagesForSession(sessionId: String): Flow<List<ChatMessageDto>>
    suspend fun getMessagesForSessionSync(sessionId: String): List<ChatMessageDto>
    suspend fun appendMessage(sessionId: String, message: ChatMessageDto, orderIndex: Int)
    suspend fun replaceMessages(sessionId: String, messages: List<ChatMessageDto>)
    fun getEventsForSession(sessionId: String): Flow<List<AgentEvent>>
    suspend fun recordEvent(sessionId: String, event: AgentEvent)
    suspend fun deleteSession(sessionId: String)
}

class AgentSessionRepositoryImpl(
    private val agentDao: AgentDao,
    private val json: Json
) : AgentSessionRepository {

    override fun getAllSessions(): Flow<List<AgentSessionEntity>> {
        return agentDao.getAllSessions()
    }

    override suspend fun getSessionById(sessionId: String): AgentSessionEntity? {
        return agentDao.getSessionById(sessionId)
    }

    override suspend fun createSession(
        providerId: String,
        modelId: String,
        title: String
    ): AgentSessionEntity {
        val newSession = AgentSessionEntity(
            id = UUID.randomUUID().toString(),
            title = title,
            providerId = providerId,
            modelId = modelId,
            status = "IDLE"
        )
        agentDao.insertOrUpdateSession(newSession)
        return newSession
    }

    override suspend fun updateSessionStatus(sessionId: String, status: String, estimatedTokens: Int?) {
        val session = agentDao.getSessionById(sessionId) ?: return
        val updated = session.copy(
            status = status,
            estimatedTokens = estimatedTokens ?: session.estimatedTokens,
            updatedAt = System.currentTimeMillis()
        )
        agentDao.insertOrUpdateSession(updated)
    }

    override fun getMessagesForSession(sessionId: String): Flow<List<ChatMessageDto>> {
        return agentDao.getMessagesForSession(sessionId).map { entities ->
            entities.map { toDto(it) }
        }
    }

    override suspend fun getMessagesForSessionSync(sessionId: String): List<ChatMessageDto> {
        return agentDao.getMessagesForSessionSync(sessionId).map { toDto(it) }
    }

    override suspend fun appendMessage(sessionId: String, message: ChatMessageDto, orderIndex: Int) {
        val entity = toEntity(sessionId, message, orderIndex)
        agentDao.insertMessage(entity)
    }

    override suspend fun replaceMessages(sessionId: String, messages: List<ChatMessageDto>) {
        val entities = messages.mapIndexed { idx, msg -> toEntity(sessionId, msg, idx) }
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
        agentDao.deleteEventsForSession(sessionId)
        agentDao.deleteMessagesForSession(sessionId)
        agentDao.deleteSession(sessionId)
    }

    private fun toDto(entity: AgentMessageEntity): ChatMessageDto {
        val toolCalls = entity.toolCallsJson?.let {
            runCatching { json.decodeFromString<List<ToolCallDto>>(it) }.getOrNull()
        }
        return ChatMessageDto(
            role = entity.role,
            content = entity.content,
            toolCalls = toolCalls,
            toolCallId = entity.toolCallId,
            name = entity.name
        )
    }

    private fun toEntity(sessionId: String, dto: ChatMessageDto, index: Int): AgentMessageEntity {
        val toolCallsJson = dto.toolCalls?.let { json.encodeToString(it) }
        return AgentMessageEntity(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            role = dto.role,
            content = dto.content,
            toolCallsJson = toolCallsJson,
            toolCallId = dto.toolCallId,
            name = dto.name,
            orderIndex = index,
            timestamp = System.currentTimeMillis()
        )
    }
}
