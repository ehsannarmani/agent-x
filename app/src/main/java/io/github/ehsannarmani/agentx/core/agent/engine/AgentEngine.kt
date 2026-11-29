package io.github.ehsannarmani.agentx.core.agent.engine

import io.github.ehsannarmani.agentx.core.agent.context.ContextCompressor
import io.github.ehsannarmani.agentx.core.agent.context.ContextUsageSnapshot
import io.github.ehsannarmani.agentx.core.agent.context.ModelCapabilityRegistry
import io.github.ehsannarmani.agentx.core.agent.context.TokenEstimator
import io.github.ehsannarmani.agentx.core.agent.prompt.SystemPromptBuilder
import io.github.ehsannarmani.agentx.core.agent.tool.ToolApprovalPolicy
import io.github.ehsannarmani.agentx.core.agent.tool.ToolExecutionContext
import io.github.ehsannarmani.agentx.core.agent.tool.ToolExecutionResult
import io.github.ehsannarmani.agentx.core.agent.tool.ToolRegistry
import io.github.ehsannarmani.agentx.core.linux.architecture.LinuxArchitectureDetector
import io.github.ehsannarmani.agentx.core.linux.daemon.DaemonProcessManager
import io.github.ehsannarmani.agentx.core.linux.daemon.DefaultDaemonProcessManager
import io.github.ehsannarmani.agentx.core.linux.filesystem.LinuxFilesystemManager
import io.github.ehsannarmani.agentx.core.linux.manager.LinuxRuntimeManager
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import io.github.ehsannarmani.agentx.core.linux.proot.ProotManager
import io.github.ehsannarmani.agentx.core.workspace.DefaultWorkspaceSyncManager
import io.github.ehsannarmani.agentx.core.workspace.WorkspaceSyncManager
import io.github.ehsannarmani.agentx.data.agent.remote.ChatCompletionRequestDto
import io.github.ehsannarmani.agentx.data.agent.remote.ChatMessageDto
import io.github.ehsannarmani.agentx.data.agent.remote.LLMClient
import io.github.ehsannarmani.agentx.data.agent.remote.LLMStreamEvent
import io.github.ehsannarmani.agentx.data.agent.remote.ToolCallDto
import io.github.ehsannarmani.agentx.data.agent.remote.isInvalidEmptyMessage
import io.github.ehsannarmani.agentx.domain.agent.repository.AgentSessionRepository
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

interface AgentEngine {
    val state: StateFlow<AgentState>
    val events: SharedFlow<AgentEvent>
    val activeStreamingText: StateFlow<String>
    val contextUsage: StateFlow<ContextUsageSnapshot?>
    val pendingApproval: StateFlow<PendingApproval?>
    val activeSessionId: StateFlow<String?>

    fun startTask(
        sessionId: String,
        userPrompt: String,
        config: ProviderConfig,
        modelId: String,
        workspace: Workspace? = null
    ): Job

    fun approvePendingAction(toolCallId: String)
    fun rejectPendingAction(toolCallId: String, userReason: String? = null)
    fun stopToolExecution(toolCallId: String) {}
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
    private val activeToolCancels = ConcurrentHashMap<String, () -> Unit>()

    @Volatile
    private var activeRunToken: String? = null

    @Volatile
    private var interruptedByApi: Boolean = false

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

    private val _activeSessionId = MutableStateFlow<String?>(null)
    override val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    private var approvalDeferred: CompletableDeferred<Boolean>? = null

    override fun startTask(
        sessionId: String,
        userPrompt: String,
        config: ProviderConfig,
        modelId: String,
        workspace: Workspace?
    ): Job {
        val runToken = UUID.randomUUID().toString()
        activeRunToken = runToken
        _activeSessionId.value = sessionId
        interruptedByApi = false
        activeToolCancels.values.forEach { runCatching { it() } }
        activeToolCancels.clear()
        activeJob?.cancel()
        _state.value = AgentState.PREPARING_REQUEST
        _activeStreamingText.value = ""
        val job = scope.launch {
            runAgentLoop(sessionId, userPrompt, config, modelId, workspace, runToken)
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

    override fun stopToolExecution(toolCallId: String) {
        activeToolCancels.remove(toolCallId)?.invoke()
    }

    override fun interrupt(reason: String) {
        interruptedByApi = true
        activeToolCancels.values.forEach { runCatching { it() } }
        activeToolCancels.clear()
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
        workspace: Workspace? = null,
        runToken: String = activeRunToken ?: ""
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

        sessionRepository.updateSessionStatus(sessionId, "RUNNING")

        val capabilities = modelCapabilityRegistry.resolveCapabilities(modelId)
        val activeProfile = runtimeManager.getActiveProfile() ?: RuntimeProfile.DEBIAN_ARM64
        val rootfsDir = filesystemManager.getRootfsDir(activeProfile)

        // Initial sync of host source files to guest ext4 workspace
        if (workspace != null) {
            try {
                workspaceSyncManager.syncHostToGuest(workspace, rootfsDir)
            } catch (e: Exception) {
                Timber.w(e, "Initial syncHostToGuest failed for workspace: ${workspace.id}")
            }
        }

        // 1. Load existing session history, heal any incomplete tool_calls from prior interrupts, or seed system prompt
        val rawHistory = sessionRepository.getMessagesForSessionSync(sessionId)
        val (sanitizedHistory, wasRepaired) = sanitizeToolCallHistory(rawHistory)
        val history = sanitizedHistory.toMutableList()
        if (wasRepaired) {
            Timber.w("Repaired incomplete tool calls in session $sessionId history")
            sessionRepository.replaceMessages(sessionId, history)
        }
        val systemPrompt = systemPromptBuilder.buildSystemPrompt(
            profile = activeProfile,
            architectureDetector = architectureDetector,
            workingDirectory = currentWorkDir,
            workspace = workspace
        )
        val systemMessage = ChatMessageDto(role = "system", content = systemPrompt)
        if (history.isEmpty()) {
            history.add(0, systemMessage)
            sessionRepository.appendMessage(sessionId, systemMessage, 0)
        } else if (history.firstOrNull()?.role == "system") {
            history[0] = systemMessage
            sessionRepository.replaceMessages(sessionId, history)
        } else {
            history.add(0, systemMessage)
            sessionRepository.replaceMessages(sessionId, history)
        }

        // Append current user message
        val userMessage = ChatMessageDto(role = "user", content = userPrompt)
        history.add(userMessage)
        sessionRepository.appendMessage(sessionId, userMessage, history.size - 1)

        val toolDefinitions = toolRegistry.getToolDefinitionsDto()
        var turnCount = 0
        var taskCompleted = false
        var consecutiveIneffectiveCompactions = 0
        var compactionCooldownTurns = 0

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

                if (compactionCooldownTurns > 0) {
                    compactionCooldownTurns--
                }

                if (snapshot.requiresCompaction && compactionCooldownTurns == 0) {
                    _state.value = AgentState.COMPACTING_CONTEXT
                    emitEvent(AgentEvent.ContextCompactionStarted("Usage reached ${(snapshot.usedPercentage * 100).toInt()}% of window"))

                    val compactionResult = contextCompressor.compactContext(
                        messages = history,
                        config = config,
                        modelId = modelId,
                        tokenEstimator = tokenEstimator,
                        targetTokenBudget = snapshot.targetBudget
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

                        // Evaluate compaction effectiveness (Anti-Thrashing)
                        val postCompactionTokens = tokenEstimator.estimateTotalRequestTokens(
                            messages = history,
                            tools = toolDefinitions
                        )
                        if (postCompactionTokens >= snapshot.triggerThreshold) {
                            consecutiveIneffectiveCompactions++
                            Timber.w("Compaction did not bring tokens below trigger ($postCompactionTokens >= ${snapshot.triggerThreshold}). Streak: $consecutiveIneffectiveCompactions")
                            if (consecutiveIneffectiveCompactions >= 2) {
                                compactionCooldownTurns = 2
                                Timber.w("Anti-thrashing: Compaction circuit tripped, cooling down for 2 turns")
                            }
                        } else {
                            consecutiveIneffectiveCompactions = 0
                        }
                    } else {
                        // Not enough compressible messages, cool down for 1 turn
                        compactionCooldownTurns = 1
                    }
                }

                // 3. Dispatch Streaming Request to LLM
                // Ensure tool call/result pairing is strictly valid before sending to provider
                val (validMessages, fixedBeforeSend) = sanitizeToolCallHistory(history)
                if (fixedBeforeSend) {
                    history.clear()
                    history.addAll(validMessages)
                    sessionRepository.replaceMessages(sessionId, history)
                }

                _state.value = AgentState.WAITING_FOR_MODEL
                emitEvent(AgentEvent.ModelRequestStarted(turnIndex = turnCount, modelId = modelId))

                val requestDto = ChatCompletionRequestDto(
                    model = modelId,
                    messages = history,
                    tools = toolDefinitions,
                    stream = true
                )

                var assistantText = ""
                var toolCalls = emptyList<ToolCallDto>()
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

                // Append assistant turn to history only when it carries content or tool_calls
                val sanitizedContent = assistantText.ifBlank { null }
                val sanitizedToolCalls = toolCalls.ifEmpty { null }
                if (sanitizedContent != null || sanitizedToolCalls != null) {
                    val assistantMessage = ChatMessageDto(
                        role = "assistant",
                        content = sanitizedContent,
                        toolCalls = sanitizedToolCalls
                    )
                    history.add(assistantMessage)
                    sessionRepository.appendMessage(sessionId, assistantMessage, history.size - 1)
                } else {
                    Timber.w("Skipping empty assistant turn in session $sessionId (no content and no tool_calls)")
                }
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
                                },
                                onRegisterCancelCallback = { cancelCallback ->
                                    activeToolCancels[toolCall.id] = cancelCallback
                                }
                            )
                            try {
                                toolInstance.execute(fnArgs, executionContext)
                            } finally {
                                activeToolCancels.remove(toolCall.id)
                            }
                        } else {
                            ToolExecutionResult.failure("Tool '$fnName' not found in registry.")
                        }

                        if (toolResult.success && fnName == "run_command") {
                            try {
                                val rootObj = Json.parseToJsonElement(fnArgs).jsonObject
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
                                isTruncated = toolResult.isTruncated,
                                linesAdded = toolResult.linesAdded,
                                linesDeleted = toolResult.linesDeleted,
                                diffContent = toolResult.diffContent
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
            withContext(NonCancellable) {
                val (repaired, modified) = sanitizeToolCallHistory(history)
                if (modified) {
                    history.clear()
                    history.addAll(repaired)
                    sessionRepository.replaceMessages(sessionId, history)
                }
                sessionRepository.updateSessionStatus(sessionId, "INTERRUPTED")
            }
            if (runToken == activeRunToken && !interruptedByApi) {
                _state.value = AgentState.INTERRUPTED
                emitEventSync(AgentEvent.AgentInterrupted("Operation cancelled by user"))
            }
        } catch (t: Throwable) {
            Timber.e(t, "Agent loop failed with error")
            withContext(NonCancellable) {
                val (repaired, modified) = sanitizeToolCallHistory(history)
                if (modified) {
                    history.clear()
                    history.addAll(repaired)
                    sessionRepository.replaceMessages(sessionId, history)
                }
                sessionRepository.updateSessionStatus(sessionId, "FAILED")
            }
            if (runToken == activeRunToken) {
                _state.value = AgentState.FAILED
                val errorMsg = t.localizedMessage ?: "Unknown execution error"
                emitEvent(AgentEvent.AgentFailed(errorMsg))
            }
        } finally {
            if (runToken == activeRunToken) {
                _activeSessionId.value = null
            }
            withContext(NonCancellable) {
                if (workspace != null) {
                    try {
                        workspaceSyncManager.syncGuestToHost(workspace, rootfsDir)
                    } catch (e: Exception) {
                        Timber.w(e, "Final syncGuestToHost failed for workspace: ${workspace.id}")
                    }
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

/**
 * Ensures every assistant message with non-empty [ChatMessageDto.toolCalls] is immediately
 * followed by a matching `role = "tool"` message for each `toolCallId`, inserting synthetic
 * interrupted tool responses for any missing calls and removing orphaned tool messages.
 */
internal fun sanitizeToolCallHistory(messages: List<ChatMessageDto>): Pair<List<ChatMessageDto>, Boolean> {
    if (messages.isEmpty()) return messages to false
    val result = mutableListOf<ChatMessageDto>()
    var modified = false
    var i = 0
    while (i < messages.size) {
        val msg = messages[i]
        if (msg.role == "assistant" && !msg.toolCalls.isNullOrEmpty()) {
            result.add(msg)
            val expectedCallIds = msg.toolCalls.map { it.id }.toSet()
            val seenCallIds = mutableSetOf<String>()
            var j = i + 1
            while (j < messages.size && messages[j].role == "tool") {
                val toolMsg = messages[j]
                val tcId = toolMsg.toolCallId
                if (tcId != null && tcId in expectedCallIds && seenCallIds.add(tcId)) {
                    if (toolMsg.content == null) {
                        result.add(toolMsg.copy(content = ""))
                        modified = true
                    } else {
                        result.add(toolMsg)
                    }
                } else {
                    modified = true
                }
                j++
            }
            for (tc in msg.toolCalls) {
                if (tc.id !in seenCallIds) {
                    result.add(
                        ChatMessageDto(
                            role = "tool",
                            content = "Tool execution was interrupted before completing.",
                            toolCallId = tc.id,
                            name = tc.function.name
                        )
                    )
                    modified = true
                }
            }
            i = j
        } else if (msg.role == "tool" || msg.isInvalidEmptyMessage()) {
            modified = true
            i++
        } else {
            result.add(msg)
            i++
        }
    }
    return result to modified
}
