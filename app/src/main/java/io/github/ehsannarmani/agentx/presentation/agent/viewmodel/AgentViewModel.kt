package io.github.ehsannarmani.agentx.presentation.agent.viewmodel

import androidx.lifecycle.viewModelScope
import io.github.ehsannarmani.agentx.core.agent.engine.AgentEngine
import io.github.ehsannarmani.agentx.core.agent.engine.AgentEvent
import io.github.ehsannarmani.agentx.core.agent.engine.AgentState
import io.github.ehsannarmani.agentx.core.utils.DiffUtils
import kotlinx.serialization.json.contentOrNull
import io.github.ehsannarmani.agentx.core.utils.TitleUtils
import io.github.ehsannarmani.agentx.data.agent.remote.ChatCompletionRequestDto
import io.github.ehsannarmani.agentx.data.agent.remote.ChatMessageDto
import io.github.ehsannarmani.agentx.data.agent.remote.LLMClient
import io.github.ehsannarmani.agentx.data.agent.remote.LLMStreamEvent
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import android.content.Context
import io.github.ehsannarmani.agentx.core.service.AgentForegroundService
import timber.log.Timber
import java.util.UUID

class AgentViewModel(
    private val agentEngine: AgentEngine,
    private val sessionRepository: AgentSessionRepository,
    private val workspaceRepository: WorkspaceRepository,
    private val providerRepository: ProviderRepository,
    private val modelRepository: ModelRepository,
    private val json: Json,
    private val llmClient: LLMClient,
    private val context: Context? = null
) : BaseViewModel<AgentUiState, AgentIntent, AgentEffect>(AgentUiState()) {

    private var activeConfig: ProviderConfig? = null
    private var activeWorkspace: Workspace? = null
    private var eventsJob: Job? = null
    private var streamingTextJob: Job? = null
    private var sessionsJob: Job? = null
    private var rawWorkspaceConversations: List<io.github.ehsannarmani.agentx.data.agent.local.AgentSessionEntity> = emptyList()
    private var sessionIdsWithMessages: Set<String> = emptySet()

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
            if (initialSessionId != null) {
                sessionRepository.deleteEmptySessionsExcept(wsId, initialSessionId)
            }

            combine(
                sessionRepository.getSessionsForWorkspace(wsId),
                sessionRepository.getSessionIdsWithMessages()
            ) { sessions, withMessagesList ->
                sessions to withMessagesList.toSet()
            }.collectLatest { (sessions, withMessagesSet) ->
                rawWorkspaceConversations = sessions
                sessionIdsWithMessages = withMessagesSet

                val targetSessionId = initialSessionId ?: currentState.sessionId
                if (targetSessionId != null) {
                    if (currentState.sessionId != targetSessionId) {
                        loadExistingSession(targetSessionId)
                    } else {
                        updateFilteredConversations()
                    }
                } else if (sessions.isNotEmpty()) {
                    val firstToLoad = sessions.firstOrNull { it.id in withMessagesSet } ?: sessions.first()
                    loadExistingSession(firstToLoad.id)
                } else {
                    updateFilteredConversations()
                }
            }
        }
    }

    private fun updateFilteredConversations() {
        val currentId = currentState.sessionId
        val filtered = rawWorkspaceConversations.filter { conv ->
            conv.id == currentId || conv.id in sessionIdsWithMessages
        }
        updateState { copy(workspaceConversations = filtered) }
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
                            val currentModel = if (modelId.isNotBlank()) {
                                modelId
                            } else {
                                modelIds.firstOrNull().orEmpty()
                            }
                            val updatedAvailable = if (currentModel.isNotBlank() && currentModel !in modelIds) {
                                listOf(currentModel) + modelIds
                            } else {
                                modelIds
                            }
                            copy(
                                availableModels = updatedAvailable,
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
                val sameWorkspace = intent.workspaceId == null || intent.workspaceId == currentState.workspaceId
                val sameSession = intent.sessionId == null || intent.sessionId == currentState.sessionId

                if (sameWorkspace && sameSession && currentState.workspaceId.isNotEmpty()) {
                    Timber.d("InitWorkspace: workspace and session already loaded, skipping reload.")
                    return
                }

                loadActiveWorkspace(intent.workspaceId, intent.sessionId)
                if (intent.sessionId != null) {
                    loadExistingSession(intent.sessionId)
                }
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

            is AgentIntent.StopCommand -> {
                agentEngine.stopToolExecution(intent.callId)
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
                if (currentState.timelineItems.isEmpty()) {
                    Timber.d("Current session has no messages (initial state). Skipping new session creation.")
                    return
                }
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
                    val config = activeConfig
                    if (currentSessionId != null) {
                        viewModelScope.launch {
                            val existing = sessionRepository.getSessionById(currentSessionId)
                            if (existing != null) {
                                sessionRepository.updateSessionModel(currentSessionId, newModel)
                            } else if (config != null) {
                                sessionRepository.createSession(
                                    sessionId = currentSessionId,
                                    workspaceId = currentState.workspaceId,
                                    providerId = config.id,
                                    modelId = newModel,
                                    title = currentState.sessionTitle.ifBlank { "New Conversation" },
                                    workingDirectory = currentState.workingDirectory
                                )
                            }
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

        val hasNoUserMessages = currentState.timelineItems.none { it is TimelineItem.UserMessage }
        val isPlaceholderTitle = currentState.sessionTitle.isBlank() ||
                currentState.sessionTitle == "New Conversation" ||
                currentState.sessionTitle == "New Development Session" ||
                currentState.sessionTitle == "Initial Conversation" ||
                currentState.sessionTitle.startsWith("Conversation ")
        val isFirstMessageInSession = hasNoUserMessages || isPlaceholderTitle

        val fallbackTitle = trimmed.take(40)

        val currentSessionId = currentState.sessionId ?: UUID.randomUUID().toString().also { newId ->
            updateState { copy(sessionId = newId, sessionTitle = fallbackTitle) }
            viewModelScope.launch {
                sessionRepository.createSession(
                    sessionId = newId,
                    workspaceId = currentState.workspaceId,
                    providerId = config.id,
                    modelId = currentState.modelId,
                    title = fallbackTitle,
                    workingDirectory = currentState.workingDirectory
                )
            }
        }

        if (isPlaceholderTitle) {
            updateState { copy(sessionTitle = fallbackTitle) }
            viewModelScope.launch {
                sessionRepository.renameSession(currentSessionId, fallbackTitle)
            }
        }

        if (isFirstMessageInSession) {
            generateSessionTitleAsync(
                sessionId = currentSessionId,
                userPrompt = trimmed,
                config = config,
                modelId = currentState.modelId
            )
        }

        viewModelScope.launch {
            val existing = sessionRepository.getSessionById(currentSessionId)
            if (existing == null) {
                sessionRepository.createSession(
                    sessionId = currentSessionId,
                    workspaceId = currentState.workspaceId,
                    providerId = config.id,
                    modelId = currentState.modelId,
                    title = fallbackTitle,
                    workingDirectory = currentState.workingDirectory
                )
            } else if (existing.modelId != currentState.modelId && currentState.modelId.isNotBlank()) {
                sessionRepository.updateSessionModel(currentSessionId, currentState.modelId)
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
        context?.let { ctx ->
            AgentForegroundService.start(
                context = ctx,
                title = currentState.sessionTitle.ifBlank { fallbackTitle },
                initialStatus = "Working on task..."
            )
        }

        agentEngine.startTask(
            sessionId = currentSessionId,
            userPrompt = trimmed,
            config = config,
            modelId = currentState.modelId,
            workspace = activeWorkspace
        )
    }

    private fun generateSessionTitleAsync(
        sessionId: String,
        userPrompt: String,
        config: ProviderConfig,
        modelId: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val effectiveModel = if (modelId.isNotBlank()) {
                    modelId
                } else if (currentState.modelId.isNotBlank()) {
                    currentState.modelId
                } else {
                    modelRepository.getConfiguredModels(config.id).firstOrNull()?.firstOrNull()?.id.orEmpty()
                }
                if (effectiveModel.isBlank()) {
                    Timber.w("No active model found for title generation")
                    return@launch
                }

                Timber.d("Starting smart title generation for session: $sessionId with model: $effectiveModel")
                val promptText = "Generate a concise 2 to 5 word title summarizing this message. Match the language of the message (Persian for Persian, English for English). Reply ONLY with the raw title text, without quotes, formatting, or prefixes like 'Title:'.\n\nMessage:\n$userPrompt"

                val request = ChatCompletionRequestDto(
                    model = effectiveModel,
                    messages = listOf(
                        ChatMessageDto(
                            role = "user",
                            content = promptText
                        )
                    ),
                    stream = true
                )

                val responseBuilder = StringBuilder()
                llmClient.streamChatCompletion(config, request).collect { event ->
                    when (event) {
                        is LLMStreamEvent.TextDelta -> {
                            responseBuilder.append(event.text)
                        }
                        is LLMStreamEvent.Completed -> {
                            if (responseBuilder.isEmpty() && event.accumulatedContent.isNotBlank()) {
                                responseBuilder.append(event.accumulatedContent)
                            }
                        }
                        is LLMStreamEvent.Error -> {
                            Timber.w(event.error, "Stream error during title generation for session $sessionId")
                        }
                        else -> {}
                    }
                }

                val fullResponse = responseBuilder.toString()
                Timber.d("Raw LLM title response for session $sessionId: '$fullResponse'")

                val cleanedTitle = TitleUtils.cleanGeneratedTitle(fullResponse)
                if (!cleanedTitle.isNullOrBlank()) {
                    withContext(Dispatchers.Main) {
                        if (currentState.sessionId == sessionId) {
                            updateState { copy(sessionTitle = cleanedTitle) }
                        }
                    }
                    sessionRepository.renameSession(sessionId, cleanedTitle)
                    Timber.i("Successfully updated smart title to '$cleanedTitle' for session $sessionId")
                } else {
                    Timber.w("Title cleanup rejected or produced empty title from: '$fullResponse'")
                }
            } catch (e: Exception) {
                Timber.e(e, "Auto title generation failed for session $sessionId")
            }
        }
    }

    private fun handleAgentEngineEvent(event: AgentEvent) {
        when (event) {
            is AgentEvent.ModelRequestStarted -> {
                updateState { copy(currentIteration = event.turnIndex, activeToolName = null) }
                context?.let { ctx ->
                    AgentForegroundService.update(ctx, "Waiting for model (${event.modelId})...")
                }
            }

            is AgentEvent.ModelResponseDelta -> {
                // Handled via activeStreamingText StateFlow; reverseLayout anchors at bottom automatically
            }

            is AgentEvent.ToolCallReceived -> {
                addToolCallActivity(event.toolCallId, event.toolName, event.arguments)
            }

            is AgentEvent.ToolApprovalRequired -> {
                updateToolCardState(event.toolCallId, ToolCardState.APPROVAL_REQUIRED)
                context?.let { ctx ->
                    AgentForegroundService.update(ctx, "Awaiting approval for ${event.toolName}...")
                }
            }

            is AgentEvent.ToolExecutionStarted -> {
                updateState { copy(activeToolName = event.toolName) }
                updateToolCardState(event.toolCallId, ToolCardState.RUNNING)
                context?.let { ctx ->
                    val desc = when (event.toolName) {
                        "run_command" -> {
                            val item = currentState.timelineItems.find { (it as? TimelineItem.CommandActivity)?.callId == event.toolCallId } as? TimelineItem.CommandActivity
                            if (!item?.title.isNullOrBlank()) "${item!!.title}..." else "Executing Linux shell command..."
                        }
                        "read_file" -> "Reading project file..."
                        "write_file" -> "Writing code to file..."
                        "list_files" -> "Listing directory files..."
                        "search_files" -> "Searching project files..."
                        "stop_daemon" -> "Stopping background process..."
                        else -> "Executing: ${event.toolName}..."
                    }
                    AgentForegroundService.update(ctx, desc)
                }
            }

            is AgentEvent.ToolOutputChunk -> {
                handleToolOutputChunk(event.toolCallId, event.chunk, event.isStderr)
            }

            is AgentEvent.ToolExecutionCompleted -> {
                updateState { copy(activeToolName = null) }
                completeToolCardActivity(event)
            }

            is AgentEvent.ContextCompactionStarted -> {
                context?.let { ctx ->
                    AgentForegroundService.update(ctx, "Compacting context window...")
                }
            }

            is AgentEvent.ContextCompactionCompleted -> {
                val notice = TimelineItem.CompactionNotice(
                    id = UUID.randomUUID().toString(),
                    reason = event.summary,
                    tokensBefore = 0,
                    tokensAfter = event.tokenReduction
                )
                updateState { copy(timelineItems = timelineItems + notice) }
            }

            is AgentEvent.AgentCompleted -> {
                finalizeCurrentAssistantMessage(event.finalResponse)
                updateState { copy(activeToolName = null) }
                context?.let { ctx ->
                    AgentForegroundService.stop(
                        context = ctx,
                        isSuccess = true,
                        completionMessage = "Task completed: ${currentState.sessionTitle}"
                    )
                }
            }

            is AgentEvent.AgentInterrupted -> {
                finalizeCurrentAssistantMessage()
                finalizeActiveToolsOnStop(ToolCardState.STOPPED)
                val notice = TimelineItem.SystemNotice(
                    id = UUID.randomUUID().toString(),
                    message = event.reason,
                    isError = false
                )
                updateState { copy(timelineItems = timelineItems + notice, activeToolName = null) }
                context?.let { ctx ->
                    AgentForegroundService.stop(
                        context = ctx,
                        isSuccess = false,
                        completionMessage = "Task stopped: ${event.reason}"
                    )
                }
            }

            is AgentEvent.AgentFailed -> {
                finalizeCurrentAssistantMessage()
                finalizeActiveToolsOnStop(ToolCardState.FAILED)
                val notice = TimelineItem.SystemNotice(
                    id = UUID.randomUUID().toString(),
                    message = event.errorMessage,
                    isError = true
                )
                updateState {
                    copy(
                        timelineItems = timelineItems + notice,
                        error = event.errorMessage,
                        activeToolName = null
                    )
                }
                context?.let { ctx ->
                    AgentForegroundService.stop(
                        context = ctx,
                        isSuccess = false,
                        completionMessage = "Task failed: ${event.errorMessage}"
                    )
                }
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
                val aiTitle = jsonObject?.get("title")?.jsonPrimitive?.contentOrNull
                    ?: jsonObject?.get("action_title")?.jsonPrimitive?.contentOrNull
                    ?: jsonObject?.get("summary")?.jsonPrimitive?.contentOrNull
                val cleanTitle = aiTitle?.trim()?.removeSuffix(".")?.ifBlank { null }
                TimelineItem.CommandActivity(
                    id = "call_$callId",
                    callId = callId,
                    command = cmd,
                    title = cleanTitle,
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
                    previewContent = content?.take(2000),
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
                val query = jsonObject?.get("query")?.jsonPrimitive?.content
                TimelineItem.FileActivity(
                    id = "call_$callId",
                    callId = callId,
                    operation = FileOperationType.SEARCH,
                    path = path,
                    details = query?.let { "\"$it\"" }.orEmpty(),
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
        val wasStopped = !event.success && (
            event.exitCode == 130 ||
                event.output.contains("[Command stopped by user]") ||
                event.output.contains("Tool execution was interrupted")
            )
        val resolvedState = when {
            event.success -> ToolCardState.SUCCESS
            wasStopped -> ToolCardState.STOPPED
            else -> ToolCardState.FAILED
        }

        updateState {
            val updated = timelineItems.map { item ->
                when {
                    item is TimelineItem.CommandActivity && item.callId == event.toolCallId -> {
                        item.copy(
                            state = resolvedState,
                            stdout = if (event.output.isNotBlank()) event.output else item.stdout,
                            stderr = "",
                            exitCode = event.exitCode,
                            durationMs = event.durationMs
                        )
                    }
                    item is TimelineItem.FileActivity && item.callId == event.toolCallId -> {
                        val diff = event.diffContent ?: if (item.operation == FileOperationType.WRITE) DiffUtils.extractDiffFromOutput(event.output) else null
                        val (extractedAdded, extractedDeleted) = if (event.linesAdded != null && event.linesDeleted != null) {
                            event.linesAdded to event.linesDeleted
                        } else if (item.operation == FileOperationType.WRITE) {
                            DiffUtils.extractStatsFromOutput(event.output)
                        } else {
                            0 to 0
                        }

                        val keptPreview = if (diff != null) {
                            diff
                        } else if (item.operation == FileOperationType.WRITE && !item.previewContent.isNullOrBlank()) {
                            item.previewContent
                        } else {
                            event.output
                        }

                        val resolvedDetails = if (item.operation == FileOperationType.WRITE) {
                            if (extractedAdded > 0 || extractedDeleted > 0) {
                                "+$extractedAdded -$extractedDeleted"
                            } else {
                                event.output.substringBefore('\n').ifBlank { if (event.success) "File written" else "Failed to write file" }
                            }
                        } else if (!event.success) {
                            event.output.take(160)
                        } else {
                            item.details
                        }
                        item.copy(
                            state = resolvedState,
                            previewContent = keptPreview,
                            durationMs = event.durationMs,
                            details = resolvedDetails,
                            linesAdded = extractedAdded,
                            linesDeleted = extractedDeleted,
                            diffContent = diff
                        )
                    }
                    item is TimelineItem.GenericToolActivity && item.callId == event.toolCallId -> {
                        item.copy(
                            state = resolvedState,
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

    private fun finalizeActiveToolsOnStop(terminalState: ToolCardState) {
        updateState {
            val updated = timelineItems.map { item ->
                val isActive = when (item) {
                    is TimelineItem.CommandActivity -> item.state == ToolCardState.RUNNING || item.state == ToolCardState.APPROVAL_REQUIRED || item.state == ToolCardState.PENDING
                    is TimelineItem.FileActivity -> item.state == ToolCardState.RUNNING || item.state == ToolCardState.APPROVAL_REQUIRED || item.state == ToolCardState.PENDING
                    is TimelineItem.GenericToolActivity -> item.state == ToolCardState.RUNNING || item.state == ToolCardState.APPROVAL_REQUIRED || item.state == ToolCardState.PENDING
                    else -> false
                }
                if (!isActive) item
                else when (item) {
                    is TimelineItem.CommandActivity -> item.copy(state = terminalState)
                    is TimelineItem.FileActivity -> item.copy(state = terminalState)
                    is TimelineItem.GenericToolActivity -> item.copy(state = terminalState, isSuccess = false)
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
                        item.copy(stdout = (item.stdout + chunk).takeLast(50_000))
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
        updateFilteredConversations()
        val config = activeConfig
        if (config != null) {
            viewModelScope.launch {
                sessionRepository.deleteEmptySessionsExcept(currentState.workspaceId, newSessionId)
                sessionRepository.createSession(
                    sessionId = newSessionId,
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
                                    val aiTitle = jsonObject?.get("title")?.jsonPrimitive?.contentOrNull
                                        ?: jsonObject?.get("action_title")?.jsonPrimitive?.contentOrNull
                                        ?: jsonObject?.get("summary")?.jsonPrimitive?.contentOrNull
                                    val cleanTitle = aiTitle?.trim()?.removeSuffix(".")?.ifBlank { null }
                                    TimelineItem.CommandActivity(
                                        id = "call_$callId",
                                        callId = callId,
                                        command = cmd,
                                        title = cleanTitle,
                                        state = ToolCardState.PENDING,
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
                                        state = ToolCardState.PENDING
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
                                        previewContent = content?.take(2000),
                                        state = ToolCardState.PENDING
                                    )
                                }
                                "list_files" -> {
                                    val path = jsonObject?.get("path")?.jsonPrimitive?.content ?: "/"
                                    TimelineItem.FileActivity(
                                        id = "call_$callId",
                                        callId = callId,
                                        operation = FileOperationType.LIST,
                                        path = path,
                                        state = ToolCardState.PENDING
                                    )
                                }
                                "search_files" -> {
                                    val path = jsonObject?.get("path")?.jsonPrimitive?.content ?: "/"
                                    val query = jsonObject?.get("query")?.jsonPrimitive?.content
                                    TimelineItem.FileActivity(
                                        id = "call_$callId",
                                        callId = callId,
                                        operation = FileOperationType.SEARCH,
                                        path = path,
                                        details = query?.let { "\"$it\"" }.orEmpty(),
                                        state = ToolCardState.PENDING
                                    )
                                }
                                else -> {
                                    TimelineItem.GenericToolActivity(
                                        id = "call_$callId",
                                        callId = callId,
                                        toolName = fnName,
                                        arguments = args,
                                        state = ToolCardState.PENDING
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
                        val wasStopped = outputText.contains("Tool execution was interrupted") ||
                            outputText.contains("[Command stopped by user]") ||
                            outputText.contains("Action rejected by user")
                        val isSuccess = !wasStopped &&
                            !outputText.startsWith("Process execution failed:") &&
                            !outputText.startsWith("Command parameter is required") &&
                            !outputText.startsWith("Invalid JSON arguments") &&
                            !outputText.startsWith("Error:")
                        val resolvedState = when {
                            wasStopped -> ToolCardState.STOPPED
                            isSuccess -> ToolCardState.SUCCESS
                            else -> ToolCardState.FAILED
                        }

                        if (existingIndex != -1) {
                            val existing = items[existingIndex]
                            val updatedItem = when (existing) {
                                is TimelineItem.CommandActivity -> existing.copy(
                                    state = resolvedState,
                                    stdout = outputText,
                                    exitCode = when {
                                        wasStopped -> 130
                                        isSuccess -> 0
                                        else -> 1
                                    }
                                )
                                is TimelineItem.FileActivity -> {
                                    val diff = if (existing.operation == FileOperationType.WRITE) DiffUtils.extractDiffFromOutput(outputText) else null
                                    val (extractedAdded, extractedDeleted) = if (existing.operation == FileOperationType.WRITE) {
                                        DiffUtils.extractStatsFromOutput(outputText)
                                    } else {
                                        0 to 0
                                    }
                                    val keptPreview = if (diff != null) {
                                        diff
                                    } else if (existing.operation == FileOperationType.WRITE && !existing.previewContent.isNullOrBlank()) {
                                        existing.previewContent
                                    } else {
                                        outputText
                                    }
                                    val resolvedDetails = if (existing.operation == FileOperationType.WRITE) {
                                        if (extractedAdded > 0 || extractedDeleted > 0) {
                                            "+$extractedAdded -$extractedDeleted"
                                        } else {
                                            outputText.substringBefore('\n').take(150)
                                        }
                                    } else if (!isSuccess || wasStopped) {
                                        outputText.take(150)
                                    } else {
                                        existing.details
                                    }
                                    existing.copy(
                                        state = resolvedState,
                                        previewContent = keptPreview,
                                        details = resolvedDetails,
                                        linesAdded = extractedAdded,
                                        linesDeleted = extractedDeleted,
                                        diffContent = diff
                                    )
                                }
                                is TimelineItem.GenericToolActivity -> existing.copy(
                                    state = resolvedState,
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
                                    state = resolvedState,
                                    isSuccess = isSuccess
                                )
                            )
                        }
                    }
                }
            }

            val isEngineRunningForThisSession = (agentEngine.state.value != io.github.ehsannarmani.agentx.core.agent.engine.AgentState.IDLE) &&
                (agentEngine.activeSessionId.value == sessionId || currentState.sessionId == sessionId)

            if (session.status != "RUNNING" && !isEngineRunningForThisSession) {
                for (idx in items.indices) {
                    val item = items[idx]
                    items[idx] = when {
                        item is TimelineItem.CommandActivity && (item.state == ToolCardState.PENDING || item.state == ToolCardState.RUNNING) ->
                            item.copy(state = ToolCardState.STOPPED)
                        item is TimelineItem.FileActivity && (item.state == ToolCardState.PENDING || item.state == ToolCardState.RUNNING) ->
                            item.copy(state = ToolCardState.STOPPED)
                        item is TimelineItem.GenericToolActivity && (item.state == ToolCardState.PENDING || item.state == ToolCardState.RUNNING) ->
                            item.copy(state = ToolCardState.STOPPED, isSuccess = false)
                        else -> item
                    }
                }
            } else if (isEngineRunningForThisSession) {
                // If the engine is actively executing this session, ensure the last unfinished tool is shown as RUNNING
                val lastUnfinishedIndex = items.indexOfLast {
                    (it is TimelineItem.CommandActivity && it.state == ToolCardState.PENDING) ||
                        (it is TimelineItem.FileActivity && it.state == ToolCardState.PENDING) ||
                        (it is TimelineItem.GenericToolActivity && it.state == ToolCardState.PENDING)
                }
                if (lastUnfinishedIndex != -1) {
                    items[lastUnfinishedIndex] = when (val unfinished = items[lastUnfinishedIndex]) {
                        is TimelineItem.CommandActivity -> unfinished.copy(state = ToolCardState.RUNNING)
                        is TimelineItem.FileActivity -> unfinished.copy(state = ToolCardState.RUNNING)
                        is TimelineItem.GenericToolActivity -> unfinished.copy(state = ToolCardState.RUNNING)
                        else -> unfinished
                    }
                }
            }

            val targetWorkDir = if (session.currentWorkingDirectory == "/workspace" && activeWorkspace != null && activeWorkspace?.guestPath != "/workspace") {
                activeWorkspace!!.guestPath
            } else {
                session.currentWorkingDirectory
            }

            val sessionModel = session.modelId.trim()
            val targetModel = if (sessionModel.isNotBlank()) sessionModel else currentState.modelId
            val updatedAvailableModels = if (targetModel.isNotBlank() && targetModel !in currentState.availableModels) {
                listOf(targetModel) + currentState.availableModels
            } else {
                currentState.availableModels
            }

            updateState {
                copy(
                    sessionId = sessionId,
                    sessionTitle = session.title,
                    workingDirectory = targetWorkDir,
                    modelId = targetModel,
                    availableModels = updatedAvailableModels,
                    timelineItems = items
                )
            }
            updateFilteredConversations()
            sessionRepository.deleteEmptySessionsExcept(currentState.workspaceId, sessionId)

            if (sessionModel.isBlank() && currentState.modelId.isNotBlank()) {
                sessionRepository.updateSessionModel(sessionId, currentState.modelId)
            }
        }
    }
}
