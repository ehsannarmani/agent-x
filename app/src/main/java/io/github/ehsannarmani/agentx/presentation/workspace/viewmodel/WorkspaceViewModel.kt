package io.github.ehsannarmani.agentx.presentation.workspace.viewmodel

import android.net.Uri
import androidx.lifecycle.viewModelScope
import io.github.ehsannarmani.agentx.core.workspace.StoragePermissionManager
import io.github.ehsannarmani.agentx.domain.agent.repository.AgentSessionRepository
import io.github.ehsannarmani.agentx.domain.provider.repository.ModelRepository
import io.github.ehsannarmani.agentx.domain.provider.repository.ProviderRepository
import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace
import io.github.ehsannarmani.agentx.domain.workspace.repository.WorkspaceRepository
import io.github.ehsannarmani.agentx.presentation.common.BaseViewModel
import io.github.ehsannarmani.agentx.presentation.workspace.model.WorkspaceEffect
import io.github.ehsannarmani.agentx.presentation.workspace.model.WorkspaceIntent
import io.github.ehsannarmani.agentx.presentation.workspace.model.WorkspaceItemUiState
import io.github.ehsannarmani.agentx.presentation.workspace.model.WorkspaceUiState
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
        cleanupLegacyDefaultWorkspace()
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

    private fun cleanupLegacyDefaultWorkspace() {
        viewModelScope.launch {
            try {
                val legacyDefault = workspaceRepository.getWorkspaceById("default")
                if (legacyDefault != null && legacyDefault.name == "Default Project") {
                    val sessions = sessionRepository.getSessionsForWorkspace("default").firstOrNull()
                    if (sessions.isNullOrEmpty()) {
                        workspaceRepository.deleteWorkspace("default")
                    }
                }
            } catch (e: Exception) {
                Timber.w(e, "Could not clean up legacy default workspace")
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
                updateState {
                    copy(
                        showCreateDialog = true,
                        selectedDirectoryPath = null,
                        proposedWorkspaceName = ""
                    )
                }
            }

            is WorkspaceIntent.DismissCreateDialog -> {
                updateState {
                    copy(
                        showCreateDialog = false,
                        selectedDirectoryPath = null,
                        proposedWorkspaceName = ""
                    )
                }
            }

            is WorkspaceIntent.SelectDirectoryUri -> {
                try {
                    val uri = Uri.parse(intent.uriString)
                    val resolvedPath = storagePermissionManager.resolveUriToPath(uri)
                    if (resolvedPath != null) {
                        val folder = File(resolvedPath)
                        updateState {
                            copy(
                                selectedDirectoryPath = resolvedPath,
                                proposedWorkspaceName = folder.name.ifBlank { "my-project" },
                                showCreateDialog = true
                            )
                        }
                    } else {
                        sendEffect(WorkspaceEffect.ShowToast("Could not resolve path from selected directory"))
                    }
                } catch (e: Exception) {
                    Timber.e(e, "Error processing selected directory")
                    sendEffect(WorkspaceEffect.ShowToast("Error selecting directory: ${e.message}"))
                }
            }

            is WorkspaceIntent.CreateWorkspace -> {
                createNewWorkspace(intent.name, intent.hostPath)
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

    private fun createNewWorkspace(name: String, hostPath: String?) {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            updateState { copy(error = "Workspace name cannot be empty") }
            return
        }

        viewModelScope.launch {
            try {
                val hostDir = if (!hostPath.isNullOrBlank()) {
                    File(hostPath.trim())
                } else {
                    val sanitizedName = trimmedName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                    File(storagePermissionManager.getDefaultProjectsDir(), sanitizedName)
                }

                if (!hostDir.exists()) {
                    hostDir.mkdirs()
                }

                val newWs = workspaceRepository.createWorkspace(
                    name = trimmedName,
                    hostPath = hostDir.absolutePath,
                    guestPath = hostDir.absolutePath
                )
                workspaceRepository.setActiveWorkspace(newWs.id)
                updateState {
                    copy(
                        showCreateDialog = false,
                        selectedDirectoryPath = null,
                        proposedWorkspaceName = ""
                    )
                }
                val config = providerRepository.getActiveProviderConfig().firstOrNull()
                val providerId = config?.id ?: "custom_openai"
                val models = modelRepository.getConfiguredModels(providerId).firstOrNull()
                val modelId = models?.firstOrNull()?.id ?: "default-model"

                val session = sessionRepository.createSession(
                    workspaceId = newWs.id,
                    providerId = providerId,
                    modelId = modelId,
                    title = "Initial Conversation",
                    workingDirectory = newWs.guestPath
                )
                sendEffect(WorkspaceEffect.NavigateToConversation(newWs.id, session.id))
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
                combine(
                    sessionRepository.getSessionsForWorkspace(workspaceId),
                    sessionRepository.getSessionIdsWithMessages()
                ) { sessions, withMessages ->
                    val set = withMessages.toSet()
                    sessions.filter { it.id in set }
                }.collect { validSessions ->
                    updateState {
                        copy(
                            selectedWorkspaceDetail = ws,
                            conversations = validSessions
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

                val ws = workspaceRepository.getWorkspaceById(workspaceId)
                val workDir = ws?.guestPath ?: "/workspace"

                val session = sessionRepository.createSession(
                    workspaceId = workspaceId,
                    providerId = providerId,
                    modelId = modelId,
                    title = sessionTitle,
                    workingDirectory = workDir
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
