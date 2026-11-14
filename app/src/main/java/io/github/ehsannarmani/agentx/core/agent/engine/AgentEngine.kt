package io.github.ehsannarmani.agentx.core.agent.engine

import io.github.ehsannarmani.agentx.core.agent.context.ContextCompressor
import io.github.ehsannarmani.agentx.core.agent.context.ContextUsageSnapshot
import io.github.ehsannarmani.agentx.core.agent.context.ModelCapabilityRegistry
import io.github.ehsannarmani.agentx.core.agent.context.TokenEstimator
import io.github.ehsannarmani.agentx.core.agent.prompt.SystemPromptBuilder
import io.github.ehsannarmani.agentx.core.agent.tool.ToolApprovalPolicy
import io.github.ehsannarmani.agentx.core.agent.tool.ToolExecutionContext
import io.github.ehsannarmani.agentx.core.agent.tool.ToolRegistry
import io.github.ehsannarmani.agentx.core.linux.architecture.LinuxArchitectureDetector
import io.github.ehsannarmani.agentx.core.linux.daemon.DaemonProcessManager
import io.github.ehsannarmani.agentx.core.linux.daemon.DefaultDaemonProcessManager
import io.github.ehsannarmani.agentx.core.linux.filesystem.LinuxFilesystemManager
import io.github.ehsannarmani.agentx.core.linux.manager.LinuxRuntimeManager
import io.github.ehsannarmani.agentx.core.linux.proot.ProotManager
import io.github.ehsannarmani.agentx.core.workspace.DefaultWorkspaceSyncManager
import io.github.ehsannarmani.agentx.core.workspace.WorkspaceSyncManager
import io.github.ehsannarmani.agentx.data.agent.remote.ChatCompletionRequestDto
import io.github.ehsannarmani.agentx.data.agent.remote.ChatMessageDto
import io.github.ehsannarmani.agentx.data.agent.remote.LLMClient
import io.github.ehsannarmani.agentx.data.agent.remote.LLMStreamEvent
import io.github.ehsannarmani.agentx.domain.agent.repository.AgentSessionRepository
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber

interface AgentEngine {
    val state: StateFlow<AgentState>
    val events: SharedFlow<AgentEvent>
    val activeStreamingText: StateFlow<String>
    val contextUsage: StateFlow<ContextUsageSnapshot?>
    val pendingApproval: StateFlow<PendingApproval?>

    fun startTask(
        sessionId: String,
        userPrompt: String,
        config: ProviderConfig,
        modelId: String,
        workspace: Workspace? = null
    ): Job

    fun approvePendingAction(toolCallId: String)
    fun rejectPendingAction(toolCallId: String, userReason: String? = null)
    fun interrupt(reason: String = "Interrupted by user")
}

class DefaultAgentEngine(
    private val llmClient: LLMClient,
    private val toolRegistry: ToolRegistry,
    private val toolApprovalPolicy: ToolApprovalPolicy,
    private val systemPromptBuilder: SystemPromptBuilder,
    private val contextCompressor: ContextCompressor,
    private val modelCapabilityRegistry: ModelCapabilityRegistry,
    private val tokenEstimator: TokenEstimator,
    private val sessionRepository: AgentSessionRepository,
    private val runtimeManager: LinuxRuntimeManager,
    private val filesystemManager: LinuxFilesystemManager,
    private val prootManager: ProotManager,
    private val architectureDetector: LinuxArchitectureDetector,
    private val workspaceSyncManager: WorkspaceSyncManager = DefaultWorkspaceSyncManager(),
    private val daemonProcessManager: DaemonProcessManager = DefaultDaemonProcessManager()
) : AgentEngine {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var activeJob: Job? = null

    private val _state = MutableStateFlow(AgentState.IDLE)
    override val state: StateFlow<AgentState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<AgentEvent>(extraBufferCapacity = 64)
    override val events: SharedFlow<AgentEvent> = _events.asSharedFlow()

    private val _activeStreamingText = MutableStateFlow("")
    override val activeStreamingText: StateFlow<String> = _activeStreamingText.asStateFlow()

    private val _contextUsage = MutableStateFlow<ContextUsageSnapshot?>(null)
    override val contextUsage: StateFlow<ContextUsageSnapshot?> = _contextUsage.asStateFlow()

    private val _pendingApproval = MutableStateFlow<PendingApproval?>(null)
    override val pendingApproval: StateFlow<PendingApproval?> = _pendingApproval.asStateFlow()

    private var approvalDeferred: CompletableDeferred<Boolean>? = null

    override fun startTask(
        sessionId: String,
        userPrompt: String,
        config: ProviderConfig,
        modelId: String,
        workspace: Workspace?
    ): Job {
        activeJob?.cancel()
        val job = scope.launch {
            runAgentLoop(sessionId, userPrompt, config, modelId, workspace)
        }
        activeJob = job
        return job
    }

    override fun approvePendingAction(toolCallId: String) {
        val pending = _pendingApproval.value
        if (pending != null && pending.toolCallId == toolCallId) {
            _pendingApproval.value = null
            approvalDeferred?.complete(true)
        }
    }

    override fun rejectPendingAction(toolCallId: String, userReason: String?) {
        val pending = _pendingApproval.value
        if (pending != null && pending.toolCallId == toolCallId) {
            _pendingApproval.value = null
            approvalDeferred?.complete(false)
        }
    }

    override fun interrupt(reason: String) {
        activeJob?.cancel()
        activeJob = null
        _state.value = AgentState.INTERRUPTED
        _activeStreamingText.value = ""
        approvalDeferred?.cancel()
        approvalDeferred = null
        _pendingApproval.value = null
        emitEventSync(AgentEvent.AgentInterrupted(reason))
    }

    private suspend fun runAgentLoop(
        sessionId: String,
        userPrompt: String,
        config: ProviderConfig,
        modelId: String,
        workspace: Workspace? = null
    ) {
        _state.value = AgentState.PREPARING_REQUEST
        _activeStreamingText.value = ""
        emitEvent(AgentEvent.AgentStarted(sessionId, userPrompt))

        val session = sessionRepository.getSessionById(sessionId)
        var currentWorkDir = session?.currentWorkingDirectory
            ?: (workspace?.guestPath ?: "/workspace")
        if (currentWorkDir == "/workspace" && workspace != null && workspace.guestPath != "/workspace") {
            currentWorkDir = workspace.guestPath
        }

        val capabilities = modelCapabilityRegistry.resolveCapabilities(modelId)
        val activeProfile = runtimeManager.getActiveProfile() ?: io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile.DEBIAN_ARM64
        val rootfsDir = filesystemManager.getRootfsDir(activeProfile)

        // Initial sync of host source files to guest ext4 workspace
        if (workspace != null) {
            try {
                workspaceSyncManager.syncHostToGuest(workspace, rootfsDir)
            } catch (e: Exception) {
                Timber.w(e, "Initial syncHostToGuest failed for workspace: ${workspace.id}")
            }
        }

        // 1. Load existing session history or seed with system prompt
        val history = sessionRepository.getMessagesForSessionSync(sessionId).toMutableList()
        if (history.isEmpty() || history.firstOrNull()?.role != "system") {
            val systemPrompt = systemPromptBuilder.buildSystemPrompt(
                profile = activeProfile,
                architectureDetector = architectureDetector,
                workingDirectory = currentWorkDir,
                workspace = workspace
            )
            val systemMessage = ChatMessageDto(role = "system", content = systemPrompt)
            history.add(0, systemMessage)
            sessionRepository.appendMessage(sessionId, systemMessage, 0)
        }

        // Append current user message
        val userMessage = ChatMessageDto(role = "user", content = userPrompt)
        history.add(userMessage)
        sessionRepository.appendMessage(sessionId, userMessage, history.size - 1)

        val toolDefinitions = toolRegistry.getToolDefinitionsDto()
        var turnCount = 0
        var taskCompleted = false

        try {
            while (!taskCompleted) {
                turnCount++

                // 2. Context Pressure & Auto-Compaction Check
                val estimatedTokens = tokenEstimator.estimateTotalRequestTokens(
                    messages = history,
                    tools = toolDefinitions
                )
                val snapshot = ContextUsageSnapshot(
                    estimatedTokens = estimatedTokens,
                    contextWindow = capabilities.contextWindow
                )
                _contextUsage.value = snapshot

                if (snapshot.requiresCompaction) {
                    _state.value = AgentState.COMPACTING_CONTEXT
                    emitEvent(AgentEvent.ContextCompactionStarted("Usage reached ${snapshot.usedPercentage * 100}% of window"))

                    val compactionResult = contextCompressor.compactContext(
                        messages = history,
                        config = config,
                        modelId = modelId,
                        tokenEstimator = tokenEstimator,
                        targetTokenBudget = snapshot.usableBudget
                    )

                    if (compactionResult.turnsCompactedCount > 0) {
                        history.clear()
                        history.addAll(compactionResult.compactedMessages)
                        sessionRepository.replaceMessages(sessionId, history)
                        emitEvent(
                            AgentEvent.ContextCompactionCompleted(
                                summary = compactionResult.summaryText,
                                tokenReduction = compactionResult.originalTokens - compactionResult.compactedTokens
                            )
                        )
                    }
                }

                // 3. Dispatch Streaming Request to LLM
                _state.value = AgentState.WAITING_FOR_MODEL
                emitEvent(AgentEvent.ModelRequestStarted(turnIndex = turnCount, modelId = modelId))

                val requestDto = ChatCompletionRequestDto(
                    model = modelId,
                    messages = history,
                    tools = toolDefinitions,
                    stream = true
                )

                var assistantText = ""
                var toolCalls = emptyList<io.github.ehsannarmani.agentx.data.agent.remote.ToolCallDto>()
                var streamFailed = false
                var streamFailureError: Throwable? = null

                _state.value = AgentState.STREAMING_RESPONSE
                _activeStreamingText.value = ""

                llmClient.streamChatCompletion(config, requestDto).collect { event ->
                    when (event) {
                        is LLMStreamEvent.TextDelta -> {
                            assistantText += event.text
                            _activeStreamingText.value = assistantText
                            emitEvent(AgentEvent.ModelResponseDelta(event.text))
                        }
                        is LLMStreamEvent.ToolCallDelta -> {
                            _state.value = AgentState.TOOL_CALL_PENDING
                        }
                        is LLMStreamEvent.UsageInfo -> {
                            tokenEstimator.calibrateWithReportedUsage(event.promptTokens, event.promptTokens)
                            _contextUsage.value = ContextUsageSnapshot(
                                estimatedTokens = event.totalTokens,
                                contextWindow = capabilities.contextWindow,
                                isReportedUsage = true
                            )
                        }
                        is LLMStreamEvent.Completed -> {
                            assistantText = event.accumulatedContent
                            toolCalls = event.toolCalls
                        }
                        is LLMStreamEvent.Error -> {
                            streamFailed = true
                            streamFailureError = event.error
                        }
                    }
                }

                if (streamFailed) {
                    throw streamFailureError ?: RuntimeException("Unknown stream error")
                }

                // Append assistant turn to history
                val assistantMessage = ChatMessageDto(
                    role = "assistant",
                    content = assistantText.ifEmpty { null },
                    toolCalls = toolCalls.ifEmpty { null }
                )
                history.add(assistantMessage)
                sessionRepository.appendMessage(sessionId, assistantMessage, history.size - 1)
                _activeStreamingText.value = ""

                // 4. Handle Tool Calls or Conclude Task
                if (toolCalls.isNotEmpty()) {
                    for (toolCall in toolCalls) {
                        val fnName = toolCall.function.name
                        val fnArgs = toolCall.function.arguments
                        emitEvent(AgentEvent.ToolCallReceived(toolCall.id, fnName, fnArgs))

                        // A. Check Approval Policy
                        if (toolApprovalPolicy.requiresApproval(fnName, fnArgs)) {
                            _state.value = AgentState.WAITING_FOR_APPROVAL
                            val reason = toolApprovalPolicy.describeApprovalReason(fnName, fnArgs) ?: "User approval required"
                            val pending = PendingApproval(toolCall.id, fnName, fnArgs, reason)
                            _pendingApproval.value = pending
                            emitEvent(AgentEvent.ToolApprovalRequired(toolCall.id, fnName, fnArgs, reason))

                            val deferred = CompletableDeferred<Boolean>()
                            approvalDeferred = deferred
                            val isApproved = deferred.await()
                            approvalDeferred = null
                            _pendingApproval.value = null

                            if (!isApproved) {
                                val deniedResult = "Action rejected by user. Command was not executed."
                                val toolMsg = ChatMessageDto(
                                    role = "tool",
                                    content = deniedResult,
                                    toolCallId = toolCall.id,
                                    name = fnName
                                )
                                history.add(toolMsg)
                                sessionRepository.appendMessage(sessionId, toolMsg, history.size - 1)
                                emitEvent(
                                    AgentEvent.ToolExecutionCompleted(
                                        toolCallId = toolCall.id,
                                        toolName = fnName,
                                        success = false,
                                        output = deniedResult
                                    )
                                )
                                continue
                            }
                        }

                        // B. Execute Tool
                        _state.value = AgentState.EXECUTING_TOOL
                        emitEvent(AgentEvent.ToolExecutionStarted(toolCall.id, fnName))

                        val toolInstance = toolRegistry.getTool(fnName)
                        val toolResult = if (toolInstance != null) {
                            val executionContext = ToolExecutionContext(
                                workingDirectory = currentWorkDir,
                                workspace = workspace,
                                timeoutSeconds = 90,
                                runtimeManager = runtimeManager,
                                filesystemManager = filesystemManager,
                                prootManager = prootManager,
                                daemonProcessManager = daemonProcessManager,
                                onOutputChunk = { chunk, isStderr ->
                                    emitEventSync(
                                        AgentEvent.ToolOutputChunk(
                                            toolCallId = toolCall.id,
                                            chunk = chunk,
                                            isStderr = isStderr
                                        )
                                    )
                                }
                            )
                            toolInstance.execute(fnArgs, executionContext)
                        } else {
                            io.github.ehsannarmani.agentx.core.agent.tool.ToolExecutionResult.failure("Tool '$fnName' not found in registry.")
                        }

                        if (toolResult.success && fnName == "run_command") {
                            try {
                                val rootObj = kotlinx.serialization.json.Json.parseToJsonElement(fnArgs).jsonObject
                                val specifiedDir: String? = rootObj["working_directory"]?.jsonPrimitive?.content
                                if (!specifiedDir.isNullOrBlank() && specifiedDir != currentWorkDir) {
                                    currentWorkDir = specifiedDir
                                    sessionRepository.updateSessionWorkingDirectory(sessionId, currentWorkDir)
                                }
                            } catch (_: Exception) {
                            }
                        }

                        _state.value = AgentState.PROCESSING_TOOL_RESULT
                        emitEvent(
                            AgentEvent.ToolExecutionCompleted(
                                toolCallId = toolCall.id,
                                toolName = fnName,
                                success = toolResult.success,
                                output = toolResult.output,
                                exitCode = toolResult.exitCode,
                                durationMs = toolResult.durationMs,
                                isTruncated = toolResult.isTruncated
                            )
                        )

                        // Sync changes back to host phone storage
                        if (workspace != null) {
                            try {
                                workspaceSyncManager.syncGuestToHost(workspace, rootfsDir)
                            } catch (e: Exception) {
                                Timber.w(e, "Post-tool syncGuestToHost failed for workspace: ${workspace.id}")
                            }
                        }

                        // Save tool response
                        val toolResponseMsg = ChatMessageDto(
                            role = "tool",
                            content = toolResult.output,
                            toolCallId = toolCall.id,
                            name = fnName
                        )
                        history.add(toolResponseMsg)
                        sessionRepository.appendMessage(sessionId, toolResponseMsg, history.size - 1)
                    }
                    // Loop continues with updated history containing tool calls and results!
                } else {
                    // Assistant returned final message without tool calls -> Task Complete!
                    taskCompleted = true
                    _state.value = AgentState.COMPLETED
                    emitEvent(AgentEvent.AgentCompleted(totalTurns = turnCount, finalResponse = assistantText))
                    sessionRepository.updateSessionStatus(sessionId, "COMPLETED", _contextUsage.value?.estimatedTokens)
                }
            }
        } catch (c: CancellationException) {
            Timber.i("Agent execution cancelled")
            _state.value = AgentState.INTERRUPTED
            emitEvent(AgentEvent.AgentInterrupted("Operation cancelled by user"))
            sessionRepository.updateSessionStatus(sessionId, "INTERRUPTED")
        } catch (t: Throwable) {
            Timber.e(t, "Agent loop failed with error")
            _state.value = AgentState.FAILED
            val errorMsg = t.localizedMessage ?: "Unknown execution error"
            emitEvent(AgentEvent.AgentFailed(errorMsg))
            sessionRepository.updateSessionStatus(sessionId, "FAILED")
        } finally {
            if (workspace != null) {
                try {
                    workspaceSyncManager.syncGuestToHost(workspace, rootfsDir)
                } catch (e: Exception) {
                    Timber.w(e, "Final syncGuestToHost failed for workspace: ${workspace.id}")
                }
            }
        }
    }

    private suspend fun emitEvent(event: AgentEvent) {
        _events.emit(event)
    }

    private fun emitEventSync(event: AgentEvent) {
        _events.tryEmit(event)
    }
}
