package io.github.ehsannarmani.agentx.domain.workspace.repository

import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace
import kotlinx.coroutines.flow.Flow

interface WorkspaceRepository {
    fun getAllWorkspaces(): Flow<List<Workspace>>
    suspend fun getWorkspaceById(id: String): Workspace?
    suspend fun getActiveWorkspace(): Workspace?
    fun getActiveWorkspaceFlow(): Flow<Workspace?>
    suspend fun setActiveWorkspace(id: String)
    suspend fun createWorkspace(name: String, hostPath: String, guestPath: String? = null): Workspace
    suspend fun deleteWorkspace(id: String)
    suspend fun renameWorkspace(id: String, newName: String)
    suspend fun updateLastOpened(id: String)
    suspend fun ensureDefaultWorkspace(): Workspace
}
