package com.example.aiagent.data.workspace.repository

import com.example.aiagent.core.workspace.StoragePermissionManager
import com.example.aiagent.data.agent.local.AgentDao
import com.example.aiagent.data.agent.local.WorkspaceEntity
import com.example.aiagent.domain.workspace.model.Workspace
import com.example.aiagent.domain.workspace.repository.WorkspaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import java.io.File
import java.util.UUID

class WorkspaceRepositoryImpl(
    private val agentDao: AgentDao,
    private val storagePermissionManager: StoragePermissionManager
) : WorkspaceRepository {

    private val _activeWorkspaceFlow = MutableStateFlow<Workspace?>(null)

    override fun getAllWorkspaces(): Flow<List<Workspace>> {
        return agentDao.getAllWorkspaces().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun getWorkspaceById(id: String): Workspace? {
        return agentDao.getWorkspaceById(id)?.toDomain()
    }

    override suspend fun getActiveWorkspace(): Workspace? {
        val current = _activeWorkspaceFlow.value
        if (current != null && current.existsOnHost) {
            return current
        }
        val recent = agentDao.getMostRecentWorkspace()?.toDomain()
        if (recent != null) {
            _activeWorkspaceFlow.value = recent
            return recent
        }
        return null
    }

    override fun getActiveWorkspaceFlow(): Flow<Workspace?> {
        return _activeWorkspaceFlow.asStateFlow()
    }

    override suspend fun setActiveWorkspace(id: String) {
        val now = System.currentTimeMillis()
        agentDao.updateWorkspaceLastOpened(id, now)
        val ws = agentDao.getWorkspaceById(id)?.toDomain()
        _activeWorkspaceFlow.value = ws
    }

    override suspend fun createWorkspace(
        name: String,
        hostPath: String,
        guestPath: String?
    ): Workspace {
        val dir = File(hostPath).apply { mkdirs() }
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val effectiveGuestPath = if (!guestPath.isNullOrBlank() && guestPath != "/workspace" && guestPath != hostPath) {
            guestPath
        } else {
            "/root/workspaces/$id"
        }
        val entity = WorkspaceEntity(
            id = id,
            name = name.trim().ifEmpty { dir.name },
            hostPath = dir.absolutePath,
            guestPath = effectiveGuestPath,
            createdAt = now,
            lastOpenedAt = now
        )
        agentDao.insertOrUpdateWorkspace(entity)
        val domain = entity.toDomain()
        _activeWorkspaceFlow.value = domain
        return domain
    }

    override suspend fun deleteWorkspace(id: String) {
        agentDao.deleteSessionsForWorkspace(id)
        agentDao.deleteWorkspace(id)
        if (_activeWorkspaceFlow.value?.id == id) {
            _activeWorkspaceFlow.value = agentDao.getMostRecentWorkspace()?.toDomain()
        }
    }

    override suspend fun renameWorkspace(id: String, newName: String) {
        agentDao.renameWorkspace(id, newName)
        if (_activeWorkspaceFlow.value?.id == id) {
            _activeWorkspaceFlow.value = agentDao.getWorkspaceById(id)?.toDomain()
        }
    }

    override suspend fun updateLastOpened(id: String) {
        val now = System.currentTimeMillis()
        agentDao.updateWorkspaceLastOpened(id, now)
        val ws = agentDao.getWorkspaceById(id)?.toDomain()
        if (ws != null) {
            _activeWorkspaceFlow.value = ws
        }
    }

    override suspend fun ensureDefaultWorkspace(): Workspace {
        val existing = agentDao.getMostRecentWorkspace()
        if (existing != null) {
            val domain = existing.toDomain()
            _activeWorkspaceFlow.value = domain
            return domain
        }

        val defaultDir = File(storagePermissionManager.getDefaultProjectsDir(), "Default-Project").apply { mkdirs() }
        val defaultEntity = WorkspaceEntity(
            id = "default",
            name = "Default Project",
            hostPath = defaultDir.absolutePath,
            guestPath = "/root/workspaces/default",
            createdAt = System.currentTimeMillis(),
            lastOpenedAt = System.currentTimeMillis()
        )
        agentDao.insertOrUpdateWorkspace(defaultEntity)
        val domain = defaultEntity.toDomain()
        _activeWorkspaceFlow.value = domain
        return domain
    }

    private fun WorkspaceEntity.toDomain(): Workspace {
        val file = File(hostPath)
        val effectiveGuestPath = if (guestPath.isBlank() || guestPath == "/workspace" || guestPath == hostPath || guestPath.startsWith("/storage/")) {
            "/root/workspaces/$id"
        } else {
            guestPath
        }
        return Workspace(
            id = id,
            name = name,
            hostPath = hostPath,
            guestPath = effectiveGuestPath,
            createdAt = createdAt,
            lastOpenedAt = lastOpenedAt,
            existsOnHost = file.exists() && file.isDirectory
        )
    }
}
