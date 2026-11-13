package com.example.aiagent.presentation.workspace.viewmodel

import androidx.lifecycle.viewModelScope
import com.example.aiagent.core.workspace.StoragePermissionManager
import com.example.aiagent.domain.agent.repository.AgentSessionRepository
import com.example.aiagent.domain.provider.repository.ModelRepository
import com.example.aiagent.domain.provider.repository.ProviderRepository
import com.example.aiagent.domain.workspace.model.Workspace
import com.example.aiagent.domain.workspace.repository.WorkspaceRepository
import com.example.aiagent.presentation.common.BaseViewModel
import com.example.aiagent.presentation.workspace.model.WorkspaceEffect
import com.example.aiagent.presentation.workspace.model.WorkspaceIntent
import com.example.aiagent.presentation.workspace.model.WorkspaceItemUiState
import com.example.aiagent.presentation.workspace.model.WorkspaceUiState
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File

class WorkspaceViewModel(
    private val workspaceRepository: WorkspaceRepository,
    private val sessionRepository: AgentSessionRepository,
    private val storagePermissionManager: StoragePermissionManager,
    private val providerRepository: ProviderRepository,
    private val modelRepository: ModelRepository
) : BaseViewModel<WorkspaceUiState, WorkspaceIntent, WorkspaceEffect>(WorkspaceUiState()) {

    init {
        checkPermission()
        observeWorkspacesAndSessions()
        observeActiveWorkspace()
        ensureInitialWorkspace()
    }

    private fun checkPermission() {
        val hasPermission = storagePermissionManager.hasAllFilesAccess()
        val defaultShared = storagePermissionManager.getDefaultProjectsDir().absolutePath
        updateState {
            copy(
                hasStoragePermission = hasPermission,
                defaultSharedDir = defaultShared
            )
        }
    }

    private fun ensureInitialWorkspace() {
        viewModelScope.launch {
            try {
                workspaceRepository.ensureDefaultWorkspace()
            } catch (e: Exception) {
                Timber.e(e, "Failed to ensure default workspace")
            }
        }
    }

    private fun observeWorkspacesAndSessions() {
        combine(
            workspaceRepository.getAllWorkspaces(),
            sessionRepository.getAllSessions(),
            workspaceRepository.getActiveWorkspaceFlow()
        ) { workspaces, sessions, activeWs ->
            val sessionCounts = sessions.groupBy { it.workspaceId }
            workspaces.map { ws ->
                WorkspaceItemUiState(
                    id = ws.id,
                    name = ws.name,
                    hostPath = ws.hostPath,
                    guestPath = ws.guestPath,
                    isActive = ws.id == activeWs?.id,
                    conversationCount = sessionCounts[ws.id]?.size ?: 0,
                    lastOpenedAt = ws.lastOpenedAt,
                    existsOnHost = ws.existsOnHost
                )
            }
        }.onEach { items ->
            updateState {
                copy(
                    workspaces = items,
                    isLoading = false
                )
            }
        }.launchIn(viewModelScope)
    }

    private fun observeActiveWorkspace() {
        workspaceRepository.getActiveWorkspaceFlow()
            .onEach { active ->
                updateState { copy(activeWorkspace = active) }
            }
            .launchIn(viewModelScope)
    }

    override fun handleIntent(intent: WorkspaceIntent) {
        when (intent) {
            is WorkspaceIntent.LoadWorkspaces -> {
                checkPermission()
            }

            is WorkspaceIntent.CheckPermission -> {
                checkPermission()
            }

            is WorkspaceIntent.RequestAllFilesPermission -> {
                val intentSettings = storagePermissionManager.createAllFilesAccessIntent()
                sendEffect(WorkspaceEffect.NavigateToPermissionSettings(intentSettings))
            }

            is WorkspaceIntent.SelectWorkspace -> {
                viewModelScope.launch {
                    workspaceRepository.setActiveWorkspace(intent.workspaceId)
                    val ws = workspaceRepository.getWorkspaceById(intent.workspaceId)
                    sendEffect(WorkspaceEffect.ShowToast("Active workspace: ${ws?.name ?: "Selected"}"))
                }
            }

            is WorkspaceIntent.OpenCreateDialog -> {
                updateState { copy(showCreateDialog = true) }
            }

            is WorkspaceIntent.DismissCreateDialog -> {
                updateState { copy(showCreateDialog = false) }
            }

            is WorkspaceIntent.CreateWorkspace -> {
                createNewWorkspace(intent.name, intent.customPath)
            }

            is WorkspaceIntent.OpenRenameDialog -> {
                updateState { copy(showRenameDialog = true, workspaceToActOn = intent.workspace) }
            }

            is WorkspaceIntent.DismissRenameDialog -> {
                updateState { copy(showRenameDialog = false, workspaceToActOn = null) }
            }

            is WorkspaceIntent.RenameWorkspace -> {
                renameWorkspace(intent.id, intent.newName)
            }

            is WorkspaceIntent.OpenDeleteDialog -> {
                updateState { copy(showDeleteDialog = true, workspaceToActOn = intent.workspace) }
            }

            is WorkspaceIntent.DismissDeleteDialog -> {
                updateState { copy(showDeleteDialog = false, workspaceToActOn = null) }
            }

            is WorkspaceIntent.DeleteWorkspace -> {
                deleteWorkspace(intent.id)
            }

            is WorkspaceIntent.LoadWorkspaceDetail -> {
                loadWorkspaceDetail(intent.workspaceId)
            }

            is WorkspaceIntent.CreateConversation -> {
                createConversation(intent.workspaceId, intent.title)
            }

            is WorkspaceIntent.DeleteConversation -> {
                deleteConversation(intent.sessionId)
            }

            is WorkspaceIntent.DismissError -> {
                updateState { copy(error = null) }
            }
        }
    }

    private fun createNewWorkspace(name: String, customPath: String?) {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            updateState { copy(error = "Workspace name cannot be empty") }
            return
        }

        viewModelScope.launch {
            try {
                val hostDir = if (!customPath.isNullOrBlank()) {
                    File(customPath.trim())
                } else {
                    val sanitizedName = trimmedName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                    File(storagePermissionManager.getDefaultProjectsDir(), sanitizedName)
                }

                if (!hostDir.exists()) {
                    hostDir.mkdirs()
                }

                val newWs = workspaceRepository.createWorkspace(
                    name = trimmedName,
                    hostPath = hostDir.absolutePath
                )
                workspaceRepository.setActiveWorkspace(newWs.id)
                updateState { copy(showCreateDialog = false) }
                sendEffect(WorkspaceEffect.ShowToast("Created workspace '${newWs.name}'"))
            } catch (e: Exception) {
                Timber.e(e, "Failed to create workspace")
                updateState { copy(error = "Failed to create workspace: ${e.message}") }
            }
        }
    }

    private fun renameWorkspace(id: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            try {
                workspaceRepository.renameWorkspace(id, trimmed)
                updateState { copy(showRenameDialog = false, workspaceToActOn = null) }
                sendEffect(WorkspaceEffect.ShowToast("Renamed to '$trimmed'"))
            } catch (e: Exception) {
                Timber.e(e, "Failed to rename workspace")
                updateState { copy(error = "Failed to rename: ${e.message}") }
            }
        }
    }

    private fun deleteWorkspace(id: String) {
        viewModelScope.launch {
            try {
                workspaceRepository.deleteWorkspace(id)
                updateState { copy(showDeleteDialog = false, workspaceToActOn = null) }
                sendEffect(WorkspaceEffect.ShowToast("Workspace removed"))
            } catch (e: Exception) {
                Timber.e(e, "Failed to delete workspace")
                updateState { copy(error = "Failed to delete: ${e.message}") }
            }
        }
    }

    private fun loadWorkspaceDetail(workspaceId: String) {
        viewModelScope.launch {
            try {
                val ws = workspaceRepository.getWorkspaceById(workspaceId)
                if (ws != null) {
                    workspaceRepository.setActiveWorkspace(workspaceId)
                }
                sessionRepository.getSessionsForWorkspace(workspaceId).collect { sessions ->
                    updateState {
                        copy(
                            selectedWorkspaceDetail = ws,
                            conversations = sessions
                        )
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to load workspace detail")
                updateState { copy(error = "Failed to load workspace: ${e.message}") }
            }
        }
    }

    private fun createConversation(workspaceId: String, title: String?) {
        viewModelScope.launch {
            try {
                val config = providerRepository.getActiveProviderConfig().firstOrNull()
                val providerId = config?.id ?: "openai"
                val models = modelRepository.getConfiguredModels(providerId).firstOrNull()
                val modelId = models?.firstOrNull()?.id ?: "gpt-4o"
                val sessionTitle = title?.takeIf { it.isNotBlank() } ?: "Conversation ${System.currentTimeMillis() % 1000}"

                val session = sessionRepository.createSession(
                    workspaceId = workspaceId,
                    providerId = providerId,
                    modelId = modelId,
                    title = sessionTitle,
                    workingDirectory = "/workspace"
                )
                sendEffect(WorkspaceEffect.NavigateToConversation(workspaceId, session.id))
            } catch (e: Exception) {
                Timber.e(e, "Failed to create conversation")
                updateState { copy(error = "Failed to create conversation: ${e.message}") }
            }
        }
    }

    private fun deleteConversation(sessionId: String) {
        viewModelScope.launch {
            try {
                sessionRepository.deleteSession(sessionId)
                sendEffect(WorkspaceEffect.ShowToast("Conversation deleted"))
            } catch (e: Exception) {
                Timber.e(e, "Failed to delete conversation")
                updateState { copy(error = "Failed to delete conversation: ${e.message}") }
            }
        }
    }
}
