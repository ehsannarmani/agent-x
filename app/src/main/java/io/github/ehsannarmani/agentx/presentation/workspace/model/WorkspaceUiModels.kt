package io.github.ehsannarmani.agentx.presentation.workspace.model

import android.content.Intent
import io.github.ehsannarmani.agentx.data.agent.local.AgentSessionEntity
import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace

data class WorkspaceItemUiState(
    val id: String,
    val name: String,
    val hostPath: String,
    val guestPath: String = "/workspace",
    val isActive: Boolean = false,
    val conversationCount: Int = 0,
    val lastOpenedAt: Long = 0L,
    val existsOnHost: Boolean = true
)

data class WorkspaceUiState(
    val isLoading: Boolean = false,
    val hasStoragePermission: Boolean = false,
    val defaultSharedDir: String = "",
    val selectedDirectoryPath: String? = null,
    val proposedWorkspaceName: String = "",
    val workspaces: List<WorkspaceItemUiState> = emptyList(),
    val activeWorkspace: Workspace? = null,
    val selectedWorkspaceDetail: Workspace? = null,
    val conversations: List<AgentSessionEntity> = emptyList(),
    val showCreateDialog: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val showRenameDialog: Boolean = false,
    val workspaceToActOn: Workspace? = null,
    val error: String? = null
)

sealed interface WorkspaceIntent {
    data object LoadWorkspaces : WorkspaceIntent
    data object CheckPermission : WorkspaceIntent
    data object RequestAllFilesPermission : WorkspaceIntent
    data class SelectWorkspace(val workspaceId: String) : WorkspaceIntent
    data object OpenCreateDialog : WorkspaceIntent
    data object DismissCreateDialog : WorkspaceIntent
    data class SelectDirectoryUri(val uriString: String) : WorkspaceIntent
    data class CreateWorkspace(val name: String, val hostPath: String? = null) : WorkspaceIntent
    data class OpenRenameDialog(val workspace: Workspace) : WorkspaceIntent
    data object DismissRenameDialog : WorkspaceIntent
    data class RenameWorkspace(val id: String, val newName: String) : WorkspaceIntent
    data class OpenDeleteDialog(val workspace: Workspace) : WorkspaceIntent
    data object DismissDeleteDialog : WorkspaceIntent
    data class DeleteWorkspace(val id: String) : WorkspaceIntent
    data class LoadWorkspaceDetail(val workspaceId: String) : WorkspaceIntent
    data class CreateConversation(val workspaceId: String, val title: String? = null) : WorkspaceIntent
    data class DeleteConversation(val sessionId: String) : WorkspaceIntent
    data object DismissError : WorkspaceIntent
}

sealed interface WorkspaceEffect {
    data class NavigateToPermissionSettings(val intent: Intent) : WorkspaceEffect
    data class NavigateToConversation(val workspaceId: String, val sessionId: String) : WorkspaceEffect
    data class NavigateToTerminal(val workspaceId: String, val workingDirectory: String = "/workspace") : WorkspaceEffect
    data class ShowToast(val message: String) : WorkspaceEffect
}
