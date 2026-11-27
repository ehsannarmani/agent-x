package io.github.ehsannarmani.agentx.presentation.agent.model

import io.github.ehsannarmani.agentx.core.agent.context.ContextUsageSnapshot
import io.github.ehsannarmani.agentx.core.agent.engine.AgentState
import io.github.ehsannarmani.agentx.core.agent.engine.PendingApproval
import io.github.ehsannarmani.agentx.core.agent.tool.ToolExecutionResult
import io.github.ehsannarmani.agentx.data.agent.local.AgentSessionEntity

enum class ToolCardState {
    PENDING,
    RUNNING,
    SUCCESS,
    FAILED,
    STOPPED,
    APPROVAL_REQUIRED
}

enum class FileOperationType {
    READ,
    WRITE,
    LIST,
    SEARCH
}

sealed interface TimelineItem {
    val id: String

    data class UserMessage(
        override val id: String,
        val content: String,
        val timestamp: Long = System.currentTimeMillis()
    ) : TimelineItem

    data class AssistantMessage(
        override val id: String,
        val content: String,
        val isStreaming: Boolean = false,
        val timestamp: Long = System.currentTimeMillis()
    ) : TimelineItem

    data class CommandActivity(
        override val id: String,
        val callId: String,
        val command: String,
        val title: String? = null,
        val state: ToolCardState = ToolCardState.RUNNING,
        val exitCode: Int? = null,
        val stdout: String = "",
        val stderr: String = "",
        val durationMs: Long? = null,
        val isExpanded: Boolean = false
    ) : TimelineItem

    data class FileActivity(
        override val id: String,
        val callId: String,
        val operation: FileOperationType,
        val path: String,
        val state: ToolCardState = ToolCardState.RUNNING,
        val details: String = "",
        val previewContent: String? = null,
        val durationMs: Long? = null,
        val linesAdded: Int = 0,
        val linesDeleted: Int = 0,
        val diffContent: String? = null,
        val isExpanded: Boolean = false
    ) : TimelineItem

    data class GenericToolActivity(
        override val id: String,
        val callId: String,
        val toolName: String,
        val arguments: String,
        val state: ToolCardState = ToolCardState.RUNNING,
        val resultText: String? = null,
        val isSuccess: Boolean = true,
        val durationMs: Long? = null,
        val isExpanded: Boolean = false
    ) : TimelineItem

    data class CompactionNotice(
        override val id: String,
        val reason: String,
        val tokensBefore: Int,
        val tokensAfter: Int,
        val timestamp: Long = System.currentTimeMillis()
    ) : TimelineItem

    data class SystemNotice(
        override val id: String,
        val message: String,
        val isError: Boolean = false,
        val timestamp: Long = System.currentTimeMillis()
    ) : TimelineItem
}

data class AgentUiState(
    val sessionId: String? = null,
    val sessionTitle: String = "New Conversation",
    val workspaceId: String = "default",
    val workspaceName: String = "Active Project",
    val workingDirectory: String = "/workspace",
    val hostWorkspacePath: String = "",
    val workspaceConversations: List<AgentSessionEntity> = emptyList(),
    val providerName: String = "Configured Provider",
    val modelId: String = "gpt-4o",
    val availableModels: List<String> = emptyList(),
    val agentState: AgentState = AgentState.IDLE,
    val activeToolName: String? = null,
    val currentIteration: Int = 0,
    val maxIterations: Int? = null,
    val timelineItems: List<TimelineItem> = emptyList(),
    val inputPrompt: String = "",
    val isInputEnabled: Boolean = true,
    val contextUsage: ContextUsageSnapshot? = null,
    val activeApproval: PendingApproval? = null,
    val error: String? = null,
    val isAutoScrollEnabled: Boolean = true
) {
    val isRunning: Boolean
        get() = agentState != AgentState.IDLE &&
                agentState != AgentState.COMPLETED &&
                agentState != AgentState.INTERRUPTED &&
                agentState != AgentState.FAILED
}

sealed interface AgentIntent {
    data class InitWorkspace(val workspaceId: String? = null, val sessionId: String? = null) : AgentIntent
    data class InputChanged(val text: String) : AgentIntent
    data class SendMessage(val prompt: String) : AgentIntent
    data object StopExecution : AgentIntent
    data class StopCommand(val callId: String) : AgentIntent
    data class ApproveTool(val callId: String) : AgentIntent
    data class RejectTool(val callId: String, val reason: String? = null) : AgentIntent
    data class ToggleItemExpanded(val itemId: String) : AgentIntent
    data object CreateNewSession : AgentIntent
    data class LoadSession(val sessionId: String) : AgentIntent
    data class SwitchSession(val sessionId: String) : AgentIntent
    data class RenameCurrentSession(val newTitle: String) : AgentIntent
    data class DeleteSession(val sessionId: String) : AgentIntent
    data object DismissError : AgentIntent
    data class SetAutoScroll(val enabled: Boolean) : AgentIntent
    data class SelectModel(val modelId: String) : AgentIntent
}

sealed interface AgentEffect {
    data object ScrollToBottom : AgentEffect
    data class ShowToast(val message: String) : AgentEffect
}
