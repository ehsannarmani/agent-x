package io.github.ehsannarmani.agentx.presentation.agent.viewmodel

import androidx.lifecycle.viewModelScope
import io.github.ehsannarmani.agentx.core.agent.engine.AgentEngine
import io.github.ehsannarmani.agentx.core.agent.engine.AgentEvent
import io.github.ehsannarmani.agentx.core.agent.engine.AgentState
import io.github.ehsannarmani.agentx.data.agent.remote.ChatMessageDto
import io.github.ehsannarmani.agentx.domain.agent.repository.AgentSessionRepository
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import io.github.ehsannarmani.agentx.domain.provider.repository.ModelRepository
import io.github.ehsannarmani.agentx.domain.provider.repository.ProviderRepository
import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace
import io.github.ehsannarmani.agentx.domain.workspace.repository.WorkspaceRepository
import io.github.ehsannarmani.agentx.presentation.agent.model.AgentEffect
import io.github.ehsannarmani.agentx.presentation.agent.model.AgentIntent
import io.github.ehsannarmani.agentx.presentation.agent.model.AgentUiState
import io.github.ehsannarmani.agentx.presentation.agent.model.FileOperationType
import io.github.ehsannarmani.agentx.presentation.agent.model.TimelineItem
import io.github.ehsannarmani.agentx.presentation.agent.model.ToolCardState
import io.github.ehsannarmani.agentx.presentation.common.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import timber.log.Timber
import java.util.UUID

class AgentViewModel(
    private val agentEngine: AgentEngine,
    private val sessionRepository: AgentSessionRepository,
    private val workspaceRepository: WorkspaceRepository,
    private val providerRepository: ProviderRepository,
    private val modelRepository: ModelRepository,
    private val json: Json
) : BaseViewModel<AgentUiState, AgentIntent, AgentEffect>(AgentUiState()) {

    private var activeConfig: ProviderConfig? = null
    private var activeWorkspace: Workspace? = null
    private var eventsJob: Job? = null
    private var streamingTextJob: Job? = null
    private var sessionsJob: Job? = null

    init {
        loadActiveProviderAndModel()
        loadActiveWorkspace()
        observeEngineState()
        observeEngineEvents()
        observeStreamingText()
        observeContextUsage()
        observePendingApproval()
    }

    private fun loadActiveWorkspace(workspaceId: String? = null, initialSessionId: String? = null) {
        viewModelScope.launch {
            val ws = if (!workspaceId.isNullOrBlank()) {
                workspaceRepository.getWorkspaceById(workspaceId)
            } else {
                workspaceRepository.getActiveWorkspace()
            }

            if (ws == null) {
                Timber.w("No workspace found for ID: $workspaceId")
                return@launch
            }

            activeWorkspace = ws
            workspaceRepository.setActiveWorkspace(ws.id)

            updateState {
                copy(
                    workspaceId = ws.id,
                    workspaceName = ws.name,
                    hostWorkspacePath = ws.hostPath,
                    workingDirectory = ws.guestPath
                )
            }

            observeWorkspaceConversations(ws.id, initialSessionId)
        }
    }

    private fun observeWorkspaceConversations(wsId: String, initialSessionId: String?) {
        sessionsJob?.cancel()
        sessionsJob = viewModelScope.launch {
            sessionRepository.getSessionsForWorkspace(wsId).collectLatest { sessions ->
                updateState { copy(workspaceConversations = sessions) }
                if (initialSessionId != null && currentState.sessionId != initialSessionId) {
                    loadExistingSession(initialSessionId)
                } else if (currentState.sessionId == null && sessions.isNotEmpty()) {
                    loadExistingSession(sessions.first().id)
                }
            }
        }
    }

    private fun loadActiveProviderAndModel() {
        viewModelScope.launch {
            providerRepository.getActiveProviderConfig().collectLatest { config ->
                activeConfig = config
                if (config != null) {
                    updateState {
                        copy(providerName = config.name)
                    }
                    modelRepository.getConfiguredModels(config.id).collectLatest { models ->
                        val modelIds = models.map { it.id }
                        updateState {
                            val currentModel = if (modelId in modelIds) modelId else modelIds.firstOrNull() ?: modelId
                            copy(
                                availableModels = modelIds,
                                modelId = currentModel
                            )
                        }
                    }
                }
            }
        }
    }

    private fun observeEngineState() {
        viewModelScope.launch {
            agentEngine.state.collectLatest { engineState ->
                updateState {
                    copy(
                        agentState = engineState,
                        isInputEnabled = engineState == AgentState.IDLE ||
                                engineState == AgentState.COMPLETED ||
                                engineState == AgentState.INTERRUPTED ||
                                engineState == AgentState.FAILED
                    )
                }
            }
        }
    }

    private fun observeContextUsage() {
        viewModelScope.launch {
            agentEngine.contextUsage.collectLatest { snapshot ->
                updateState { copy(contextUsage = snapshot) }
            }
        }
    }

    private fun observePendingApproval() {
        viewModelScope.launch {
            agentEngine.pendingApproval.collectLatest { approval ->
                updateState { copy(activeApproval = approval) }
            }
        }
    }

    private fun observeStreamingText() {
        streamingTextJob = viewModelScope.launch {
            agentEngine.activeStreamingText.collectLatest { streamingText ->
                if (streamingText.isNotEmpty()) {
                    updateActiveAssistantMessage(streamingText, isStreaming = true)
                }
            }
        }
    }

    private fun observeEngineEvents() {
        eventsJob = viewModelScope.launch {
            agentEngine.events.collect { event ->
                handleAgentEngineEvent(event)
            }
        }
    }

    override fun handleIntent(intent: AgentIntent) {
        when (intent) {
            is AgentIntent.InitWorkspace -> {
                loadActiveWorkspace(intent.workspaceId, intent.sessionId)
            }

            is AgentIntent.InputChanged -> {
                updateState { copy(inputPrompt = intent.text) }
            }

            is AgentIntent.SendMessage -> {
                sendUserPrompt(intent.prompt)
            }

            is AgentIntent.StopExecution -> {
                agentEngine.interrupt("Interrupted by user")
            }

            is AgentIntent.ApproveTool -> {
                agentEngine.approvePendingAction(intent.callId)
                updateState { copy(activeApproval = null) }
            }

            is AgentIntent.RejectTool -> {
                agentEngine.rejectPendingAction(intent.callId, intent.reason)
                updateState { copy(activeApproval = null) }
            }

            is AgentIntent.ToggleItemExpanded -> {
                toggleItemExpansion(intent.itemId)
            }

            is AgentIntent.CreateNewSession -> {
                createNewSession()
            }

            is AgentIntent.LoadSession -> {
                loadExistingSession(intent.sessionId)
            }

            is AgentIntent.SwitchSession -> {
                loadExistingSession(intent.sessionId)
            }

            is AgentIntent.RenameCurrentSession -> {
                val curId = currentState.sessionId
                if (curId != null && intent.newTitle.isNotBlank()) {
                    viewModelScope.launch {
                        sessionRepository.renameSession(curId, intent.newTitle.trim())
                        updateState { copy(sessionTitle = intent.newTitle.trim()) }
                    }
                }
            }

            is AgentIntent.DeleteSession -> {
                viewModelScope.launch {
                    sessionRepository.deleteSession(intent.sessionId)
                    if (currentState.sessionId == intent.sessionId) {
                        createNewSession()
                    }
                }
            }

            is AgentIntent.DismissError -> {
                updateState { copy(error = null) }
            }

            is AgentIntent.SetAutoScroll -> {
                updateState { copy(isAutoScrollEnabled = intent.enabled) }
            }

            is AgentIntent.SelectModel -> {
                val newModel = intent.modelId.trim()
                if (newModel.isNotBlank()) {
                    updateState { copy(modelId = newModel) }
                    val currentSessionId = currentState.sessionId
                    if (currentSessionId != null) {
                        viewModelScope.launch {
                            sessionRepository.updateSessionModel(currentSessionId, newModel)
                        }
                    }
                }
            }
        }
    }

    private fun sendUserPrompt(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return

        val config = activeConfig
        if (config == null) {
            updateState { copy(error = "No active provider configured. Please configure a provider in settings.") }
            return
        }

        val currentSessionId = currentState.sessionId ?: UUID.randomUUID().toString().also { newId ->
            updateState { copy(sessionId = newId, sessionTitle = trimmed.take(30)) }
            viewModelScope.launch {
                sessionRepository.createSession(
                    workspaceId = currentState.workspaceId,
                    providerId = config.id,
                    modelId = currentState.modelId,
                    title = trimmed.take(40),
                    workingDirectory = currentState.workingDirectory
                )
            }
        }

        // Add user message to timeline
        val userItem = TimelineItem.UserMessage(
            id = UUID.randomUUID().toString(),
            content = trimmed
        )
        updateState {
            copy(
                timelineItems = timelineItems + userItem,
                inputPrompt = ""
            )
        }
        sendEffect(AgentEffect.ScrollToBottom)

        // Launch Agent Loop
        agentEngine.startTask(
            sessionId = currentSessionId,
            userPrompt = trimmed,
            config = config,
            modelId = currentState.modelId,
            workspace = activeWorkspace
        )
    }

    private fun handleAgentEngineEvent(event: AgentEvent) {
        when (event) {
            is AgentEvent.ModelRequestStarted -> {
                updateState { copy(currentIteration = event.turnIndex) }
            }

            is AgentEvent.ModelResponseDelta -> {
                // Handled via activeStreamingText StateFlow for smooth rendering
                if (currentState.isAutoScrollEnabled) {
                    sendEffect(AgentEffect.ScrollToBottom)
                }
            }

            is AgentEvent.ToolCallReceived -> {
                addToolCallActivity(event.toolCallId, event.toolName, event.arguments)
                sendEffect(AgentEffect.ScrollToBottom)
            }

            is AgentEvent.ToolExecutionStarted -> {
                updateToolCardState(event.toolCallId, ToolCardState.RUNNING)
            }

            is AgentEvent.ToolOutputChunk -> {
                handleToolOutputChunk(event.toolCallId, event.chunk, event.isStderr)
            }

            is AgentEvent.ToolExecutionCompleted -> {
                completeToolCardActivity(event)
                sendEffect(AgentEffect.ScrollToBottom)
            }

            is AgentEvent.ContextCompactionStarted -> {
                // Notice will be finalized on completion
            }

            is AgentEvent.ContextCompactionCompleted -> {
                val notice = TimelineItem.CompactionNotice(
                    id = UUID.randomUUID().toString(),
                    reason = event.summary,
                    tokensBefore = 0,
                    tokensAfter = event.tokenReduction
                )
                updateState { copy(timelineItems = timelineItems + notice) }
                sendEffect(AgentEffect.ScrollToBottom)
            }

            is AgentEvent.AgentCompleted -> {
                finalizeCurrentAssistantMessage(event.finalResponse)
                sendEffect(AgentEffect.ScrollToBottom)
            }

            is AgentEvent.AgentInterrupted -> {
                finalizeCurrentAssistantMessage()
                val notice = TimelineItem.SystemNotice(
                    id = UUID.randomUUID().toString(),
                    message = event.reason,
                    isError = false
                )
                updateState { copy(timelineItems = timelineItems + notice) }
                sendEffect(AgentEffect.ScrollToBottom)
            }

            is AgentEvent.AgentFailed -> {
                finalizeCurrentAssistantMessage()
                val notice = TimelineItem.SystemNotice(
                    id = UUID.randomUUID().toString(),
                    message = event.errorMessage,
                    isError = true
                )
                updateState {
                    copy(
                        timelineItems = timelineItems + notice,
                        error = event.errorMessage
                    )
                }
                sendEffect(AgentEffect.ScrollToBottom)
            }

            else -> Unit
        }
    }

    private fun addToolCallActivity(callId: String, toolName: String, arguments: String) {
        finalizeCurrentAssistantMessage()

        val jsonObject = runCatching { json.parseToJsonElement(arguments).jsonObject }.getOrNull()

        val item: TimelineItem = when (toolName) {
            "run_command" -> {
                val cmd = jsonObject?.get("command")?.jsonPrimitive?.content ?: arguments
                TimelineItem.CommandActivity(
                    id = "call_$callId",
                    callId = callId,
                    command = cmd,
                    state = ToolCardState.RUNNING,
                    isExpanded = true
                )
            }
            "read_file" -> {
                val path = jsonObject?.get("path")?.jsonPrimitive?.content ?: ""
                TimelineItem.FileActivity(
                    id = "call_$callId",
                    callId = callId,
                    operation = FileOperationType.READ,
                    path = path,
                    state = ToolCardState.RUNNING
                )
            }
            "write_file" -> {
                val path = jsonObject?.get("path")?.jsonPrimitive?.content ?: ""
                TimelineItem.FileActivity(
                    id = "call_$callId",
                    callId = callId,
                    operation = FileOperationType.WRITE,
                    path = path,
                    state = ToolCardState.RUNNING
                )
            }
            "list_files" -> {
                val path = jsonObject?.get("path")?.jsonPrimitive?.content ?: "/"
                TimelineItem.FileActivity(
                    id = "call_$callId",
                    callId = callId,
                    operation = FileOperationType.LIST,
                    path = path,
                    state = ToolCardState.RUNNING
                )
            }
            "search_files" -> {
                val path = jsonObject?.get("path")?.jsonPrimitive?.content ?: "/"
                TimelineItem.FileActivity(
                    id = "call_$callId",
                    callId = callId,
                    operation = FileOperationType.SEARCH,
                    path = path,
                    state = ToolCardState.RUNNING
                )
            }
            else -> {
                TimelineItem.GenericToolActivity(
                    id = "call_$callId",
                    callId = callId,
                    toolName = toolName,
                    arguments = arguments,
                    state = ToolCardState.RUNNING
                )
            }
        }

        updateState { copy(timelineItems = timelineItems + item) }
    }

    private fun completeToolCardActivity(event: AgentEvent.ToolExecutionCompleted) {
        updateState {
            val updated = timelineItems.map { item ->
                when {
                    item is TimelineItem.CommandActivity && item.callId == event.toolCallId -> {
                        item.copy(
                            state = if (event.success) ToolCardState.SUCCESS else ToolCardState.FAILED,
                            stdout = if (event.exitCode == 0 || event.success) event.output else "",
                            stderr = if (event.exitCode != 0 && !event.success) event.output else "",
                            exitCode = event.exitCode,
                            durationMs = event.durationMs
                        )
                    }
                    item is TimelineItem.FileActivity && item.callId == event.toolCallId -> {
                        item.copy(
                            state = if (event.success) ToolCardState.SUCCESS else ToolCardState.FAILED,
                            previewContent = event.output,
                            durationMs = event.durationMs,
                            details = if (event.success) "Completed successfully" else "Failed to access path"
                        )
                    }
                    item is TimelineItem.GenericToolActivity && item.callId == event.toolCallId -> {
                        item.copy(
                            state = if (event.success) ToolCardState.SUCCESS else ToolCardState.FAILED,
                            resultText = event.output,
                            isSuccess = event.success,
                            durationMs = event.durationMs
                        )
                    }
                    else -> item
                }
            }
            copy(timelineItems = updated)
        }
    }

    private fun handleToolOutputChunk(callId: String, chunk: String, isStderr: Boolean) {
        updateState {
            val updated = timelineItems.map { item ->
                when {
                    item is TimelineItem.CommandActivity && item.callId == callId -> {
                        if (isStderr) {
                            item.copy(stderr = (item.stderr + chunk).takeLast(25_000))
                        } else {
                            item.copy(stdout = (item.stdout + chunk).takeLast(50_000))
                        }
                    }
                    item is TimelineItem.GenericToolActivity && item.callId == callId -> {
                        val current = item.resultText ?: ""
                        item.copy(resultText = (current + chunk).takeLast(25_000))
                    }
                    else -> item
                }
            }
            copy(timelineItems = updated)
        }
        if (currentState.isAutoScrollEnabled) {
            sendEffect(AgentEffect.ScrollToBottom)
        }
    }

    private fun updateToolCardState(callId: String, newState: ToolCardState) {
        updateState {
            val updated = timelineItems.map { item ->
                when {
                    item is TimelineItem.CommandActivity && item.callId == callId -> item.copy(state = newState)
                    item is TimelineItem.FileActivity && item.callId == callId -> item.copy(state = newState)
                    item is TimelineItem.GenericToolActivity && item.callId == callId -> item.copy(state = newState)
                    else -> item
                }
            }
            copy(timelineItems = updated)
        }
    }

    private fun updateActiveAssistantMessage(text: String, isStreaming: Boolean) {
        updateState {
            val lastItem = timelineItems.lastOrNull()
            if (lastItem is TimelineItem.AssistantMessage && lastItem.isStreaming) {
                val updated = timelineItems.toMutableList()
                updated[updated.lastIndex] = lastItem.copy(content = text, isStreaming = isStreaming)
                copy(timelineItems = updated)
            } else {
                val newItem = TimelineItem.AssistantMessage(
                    id = UUID.randomUUID().toString(),
                    content = text,
                    isStreaming = isStreaming
                )
                copy(timelineItems = timelineItems + newItem)
            }
        }
    }

    private fun finalizeCurrentAssistantMessage(finalText: String? = null) {
        updateState {
            val lastItem = timelineItems.lastOrNull()
            if (lastItem is TimelineItem.AssistantMessage && lastItem.isStreaming) {
                val updated = timelineItems.toMutableList()
                val resolvedText = finalText ?: lastItem.content
                updated[updated.lastIndex] = lastItem.copy(content = resolvedText, isStreaming = false)
                copy(timelineItems = updated)
            } else if (finalText != null && lastItem !is TimelineItem.AssistantMessage) {
                val newItem = TimelineItem.AssistantMessage(
                    id = UUID.randomUUID().toString(),
                    content = finalText,
                    isStreaming = false
                )
                copy(timelineItems = timelineItems + newItem)
            } else {
                this
            }
        }
    }

    private fun toggleItemExpansion(itemId: String) {
        updateState {
            val updated = timelineItems.map { item ->
                when {
                    item is TimelineItem.CommandActivity && item.id == itemId -> item.copy(isExpanded = !item.isExpanded)
                    item is TimelineItem.FileActivity && item.id == itemId -> item.copy(isExpanded = !item.isExpanded)
                    item is TimelineItem.GenericToolActivity && item.id == itemId -> item.copy(isExpanded = !item.isExpanded)
                    else -> item
                }
            }
            copy(timelineItems = updated)
        }
    }

    private fun createNewSession() {
        val newSessionId = UUID.randomUUID().toString()
        updateState {
            copy(
                sessionId = newSessionId,
                sessionTitle = "New Conversation",
                timelineItems = emptyList(),
                currentIteration = 0,
                error = null
            )
        }
        val config = activeConfig
        if (config != null) {
            viewModelScope.launch {
                sessionRepository.createSession(
                    workspaceId = currentState.workspaceId,
                    providerId = config.id,
                    modelId = currentState.modelId,
                    title = "New Conversation",
                    workingDirectory = currentState.workingDirectory
                )
            }
        }
    }

    private fun loadExistingSession(sessionId: String) {
        viewModelScope.launch {
            val session = sessionRepository.getSessionById(sessionId) ?: return@launch
            val messages = sessionRepository.getMessagesForSessionSync(sessionId)

            val items = mutableListOf<TimelineItem>()
            messages.forEach { msg ->
                when (msg.role) {
                    "user" -> {
                        items.add(
                            TimelineItem.UserMessage(
                                id = UUID.randomUUID().toString(),
                                content = msg.content.orEmpty()
                            )
                        )
                    }
                    "assistant" -> {
                        if (!msg.content.isNullOrBlank()) {
                            items.add(
                                TimelineItem.AssistantMessage(
                                    id = UUID.randomUUID().toString(),
                                    content = msg.content,
                                    isStreaming = false
                                )
                            )
                        }

                        // Restore any tool calls from assistant message
                        msg.toolCalls?.forEach { toolCall ->
                            val callId = toolCall.id
                            val fnName = toolCall.function.name
                            val args = toolCall.function.arguments
                            val jsonObject = runCatching { json.parseToJsonElement(args).jsonObject }.getOrNull()

                            val toolItem: TimelineItem = when (fnName) {
                                "run_command" -> {
                                    val cmd = jsonObject?.get("command")?.jsonPrimitive?.content ?: args
                                    TimelineItem.CommandActivity(
                                        id = "call_$callId",
                                        callId = callId,
                                        command = cmd,
                                        state = ToolCardState.RUNNING,
                                        isExpanded = false
                                    )
                                }
                                "read_file" -> {
                                    val path = jsonObject?.get("path")?.jsonPrimitive?.content ?: ""
                                    TimelineItem.FileActivity(
                                        id = "call_$callId",
                                        callId = callId,
                                        operation = FileOperationType.READ,
                                        path = path,
                                        state = ToolCardState.RUNNING
                                    )
                                }
                                "write_file" -> {
                                    val path = jsonObject?.get("path")?.jsonPrimitive?.content ?: ""
                                    val content = jsonObject?.get("content")?.jsonPrimitive?.content
                                    TimelineItem.FileActivity(
                                        id = "call_$callId",
                                        callId = callId,
                                        operation = FileOperationType.WRITE,
                                        path = path,
                                        details = if (content != null) "${content.length} chars" else "",
                                        previewContent = content?.take(500),
                                        state = ToolCardState.RUNNING
                                    )
                                }
                                "list_files" -> {
                                    val path = jsonObject?.get("path")?.jsonPrimitive?.content ?: "/"
                                    TimelineItem.FileActivity(
                                        id = "call_$callId",
                                        callId = callId,
                                        operation = FileOperationType.LIST,
                                        path = path,
                                        state = ToolCardState.RUNNING
                                    )
                                }
                                "search_files" -> {
                                    val path = jsonObject?.get("path")?.jsonPrimitive?.content ?: "/"
                                    TimelineItem.FileActivity(
                                        id = "call_$callId",
                                        callId = callId,
                                        operation = FileOperationType.SEARCH,
                                        path = path,
                                        state = ToolCardState.RUNNING
                                    )
                                }
                                else -> {
                                    TimelineItem.GenericToolActivity(
                                        id = "call_$callId",
                                        callId = callId,
                                        toolName = fnName,
                                        arguments = args,
                                        state = ToolCardState.RUNNING
                                    )
                                }
                            }
                            items.add(toolItem)
                        }
                    }
                    "tool" -> {
                        val targetCallId = msg.toolCallId
                        val existingIndex = if (targetCallId != null) {
                            items.indexOfLast {
                                (it as? TimelineItem.CommandActivity)?.callId == targetCallId ||
                                (it as? TimelineItem.FileActivity)?.callId == targetCallId ||
                                (it as? TimelineItem.GenericToolActivity)?.callId == targetCallId
                            }
                        } else -1

                        val outputText = msg.content.orEmpty()
                        val isSuccess = !outputText.startsWith("Process execution failed:") &&
                                        !outputText.startsWith("Command parameter is required") &&
                                        !outputText.startsWith("Invalid JSON arguments")

                        if (existingIndex != -1) {
                            val existing = items[existingIndex]
                            val updatedItem = when (existing) {
                                is TimelineItem.CommandActivity -> existing.copy(
                                    state = if (isSuccess) ToolCardState.SUCCESS else ToolCardState.FAILED,
                                    stdout = outputText,
                                    exitCode = if (isSuccess) 0 else 1
                                )
                                is TimelineItem.FileActivity -> existing.copy(
                                    state = if (isSuccess) ToolCardState.SUCCESS else ToolCardState.FAILED,
                                    details = outputText.take(150)
                                )
                                is TimelineItem.GenericToolActivity -> existing.copy(
                                    state = if (isSuccess) ToolCardState.SUCCESS else ToolCardState.FAILED,
                                    resultText = outputText,
                                    isSuccess = isSuccess
                                )
                                else -> existing
                            }
                            items[existingIndex] = updatedItem
                        } else {
                            items.add(
                                TimelineItem.GenericToolActivity(
                                    id = UUID.randomUUID().toString(),
                                    callId = targetCallId ?: UUID.randomUUID().toString(),
                                    toolName = msg.name ?: "tool",
                                    arguments = "",
                                    resultText = outputText,
                                    state = if (isSuccess) ToolCardState.SUCCESS else ToolCardState.FAILED,
                                    isSuccess = isSuccess
                                )
                            )
                        }
                    }
                }
            }

            val targetWorkDir = if (session.currentWorkingDirectory == "/workspace" && activeWorkspace != null && activeWorkspace?.guestPath != "/workspace") {
                activeWorkspace!!.guestPath
            } else {
                session.currentWorkingDirectory
            }

            updateState {
                copy(
                    sessionId = sessionId,
                    sessionTitle = session.title,
                    workingDirectory = targetWorkDir,
                    timelineItems = items
                )
            }
        }
    }
}
