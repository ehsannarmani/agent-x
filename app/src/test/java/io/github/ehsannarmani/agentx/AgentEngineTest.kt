package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.agent.context.ContextCompressor
import io.github.ehsannarmani.agentx.core.agent.context.ConservativeTokenEstimator
import io.github.ehsannarmani.agentx.core.agent.context.DefaultModelCapabilityRegistry
import io.github.ehsannarmani.agentx.core.agent.context.ModelCapabilityRegistry
import io.github.ehsannarmani.agentx.core.agent.context.TokenEstimator
import io.github.ehsannarmani.agentx.core.agent.engine.AgentState
import io.github.ehsannarmani.agentx.core.agent.engine.DefaultAgentEngine
import io.github.ehsannarmani.agentx.core.agent.engine.sanitizeToolCallHistory
import io.github.ehsannarmani.agentx.core.agent.prompt.SystemPromptBuilder
import io.github.ehsannarmani.agentx.core.agent.tool.AgentTool
import io.github.ehsannarmani.agentx.core.agent.tool.DefaultToolApprovalPolicy
import io.github.ehsannarmani.agentx.core.agent.tool.DefaultToolRegistry
import io.github.ehsannarmani.agentx.core.agent.tool.ToolApprovalPolicy
import io.github.ehsannarmani.agentx.core.agent.tool.ToolDefinition
import io.github.ehsannarmani.agentx.core.agent.tool.ToolExecutionContext
import io.github.ehsannarmani.agentx.core.agent.tool.ToolExecutionResult
import io.github.ehsannarmani.agentx.core.agent.tool.ToolRegistry
import io.github.ehsannarmani.agentx.core.linux.architecture.LinuxArchitectureDetector
import io.github.ehsannarmani.agentx.core.linux.filesystem.LinuxFilesystemManager
import io.github.ehsannarmani.agentx.core.linux.manager.LinuxRuntimeManager
import io.github.ehsannarmani.agentx.core.linux.proot.ProotManager
import io.github.ehsannarmani.agentx.data.agent.remote.ChatMessageDto
import io.github.ehsannarmani.agentx.data.agent.remote.FunctionCallDto
import io.github.ehsannarmani.agentx.data.agent.remote.LLMClient
import io.github.ehsannarmani.agentx.data.agent.remote.LLMStreamEvent
import io.github.ehsannarmani.agentx.data.agent.remote.ToolCallDto
import io.github.ehsannarmani.agentx.data.agent.remote.sanitizeMessagesForApi
import io.github.ehsannarmani.agentx.domain.agent.repository.AgentSessionRepository
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderType
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AgentEngineTest {

    private val llmClient = mockk<LLMClient>()
    private val testJson = Json { ignoreUnknownKeys = true }
    private val toolApprovalPolicy = DefaultToolApprovalPolicy(testJson)
    private val systemPromptBuilder = mockk<SystemPromptBuilder>()
    private val contextCompressor = mockk<ContextCompressor>()
    private val modelCapabilityRegistry: ModelCapabilityRegistry = DefaultModelCapabilityRegistry()
    private val tokenEstimator = ConservativeTokenEstimator()
    private val sessionRepository = mockk<AgentSessionRepository>(relaxed = true)
    private val runtimeManager = mockk<LinuxRuntimeManager>(relaxed = true)
    private val filesystemManager = mockk<LinuxFilesystemManager>(relaxed = true)
    private val prootManager = mockk<ProotManager>(relaxed = true)
    private val architectureDetector = mockk<LinuxArchitectureDetector>(relaxed = true)

    private val mockEchoTool = object : AgentTool {
        override val definition = ToolDefinition(
            name = "run_command",
            description = "Runs shell command",
            parametersSchema = JsonObject(emptyMap())
        )

        override suspend fun execute(argumentsJson: String, context: ToolExecutionContext): ToolExecutionResult {
            return ToolExecutionResult.success("echo output")
        }
    }

    private val toolRegistry: ToolRegistry = DefaultToolRegistry(listOf(mockEchoTool))

    private lateinit var agentEngine: DefaultAgentEngine

    private val testConfig = ProviderConfig(
        id = "openai",
        name = "OpenAI",
        type = ProviderType.CUSTOM_OPENAI,
        baseUrl = "https://api.openai.com/v1",
        apiKey = "sk-test"
    )

    @Before
    fun setUp() {
        every { systemPromptBuilder.buildSystemPrompt(any(), any(), any(), any()) } returns "System Instructions"
        coEvery { sessionRepository.getMessagesForSessionSync(any()) } returns emptyList()

        agentEngine = DefaultAgentEngine(
            llmClient = llmClient,
            toolRegistry = toolRegistry,
            toolApprovalPolicy = toolApprovalPolicy,
            systemPromptBuilder = systemPromptBuilder,
            contextCompressor = contextCompressor,
            modelCapabilityRegistry = modelCapabilityRegistry,
            tokenEstimator = tokenEstimator,
            sessionRepository = sessionRepository,
            runtimeManager = runtimeManager,
            filesystemManager = filesystemManager,
            prootManager = prootManager,
            architectureDetector = architectureDetector
        )
    }

    @Test
    fun startTask_completesSuccessfullyWhenNoToolsRequested() = runBlocking {
        every { llmClient.streamChatCompletion(any(), any()) } returns flowOf(
            LLMStreamEvent.TextDelta("I will help you with that. "),
            LLMStreamEvent.TextDelta("Task finished!"),
            LLMStreamEvent.Completed(
                finishReason = "stop",
                accumulatedContent = "I will help you with that. Task finished!",
                toolCalls = emptyList()
            )
        )

        val job = agentEngine.startTask(
            sessionId = "session_1",
            userPrompt = "What is the status?",
            config = testConfig,
            modelId = "gpt-4o"
        )

        job.join()

        assertEquals(AgentState.COMPLETED, agentEngine.state.value)
    }

    @Test
    fun startTask_executesToolCallAndProceedsToNextTurn() = runBlocking {
        var turn = 0
        every { llmClient.streamChatCompletion(any(), any()) } answers {
            turn++
            if (turn == 1) {
                // First turn requests a tool call
                flowOf(
                    LLMStreamEvent.Completed(
                        finishReason = "tool_calls",
                        accumulatedContent = "Running command now",
                        toolCalls = listOf(
                            ToolCallDto(
                                id = "call_abc",
                                function = FunctionCallDto(name = "run_command", arguments = "{\"command\": \"echo hello\"}")
                            )
                        )
                    )
                )
            } else {
                // Second turn concludes
                flowOf(
                    LLMStreamEvent.TextDelta("Done with command execution."),
                    LLMStreamEvent.Completed(
                        finishReason = "stop",
                        accumulatedContent = "Done with command execution.",
                        toolCalls = emptyList()
                    )
                )
            }
        }

        val job = agentEngine.startTask(
            sessionId = "session_2",
            userPrompt = "Run echo hello",
            config = testConfig,
            modelId = "gpt-4o"
        )

        job.join()

        assertEquals(AgentState.COMPLETED, agentEngine.state.value)
        assertEquals(2, turn)
    }

    @Test
    fun startTask_pausesForApprovalOnDangerousCommand() = runBlocking {
        var turn = 0
        every { llmClient.streamChatCompletion(any(), any()) } answers {
            turn++
            if (turn == 1) {
                flowOf(
                    LLMStreamEvent.Completed(
                        finishReason = "tool_calls",
                        accumulatedContent = "Cleaning build directory",
                        toolCalls = listOf(
                            ToolCallDto(
                                id = "call_danger",
                                function = FunctionCallDto(name = "run_command", arguments = "{\"command\": \"rm -rf /root/build\"}")
                            )
                        )
                    )
                )
            } else {
                flowOf(
                    LLMStreamEvent.Completed(
                        finishReason = "stop",
                        accumulatedContent = "Build directory cleaned.",
                        toolCalls = emptyList()
                    )
                )
            }
        }

        val job = agentEngine.startTask(
            sessionId = "session_danger",
            userPrompt = "Clean up build",
            config = testConfig,
            modelId = "gpt-4o"
        )

        // Give the loop a moment to hit the approval gate
        var waiting = false
        for (i in 1..20) {
            if (agentEngine.state.value == AgentState.WAITING_FOR_APPROVAL) {
                waiting = true
                break
            }
            delay(50)
        }

        assertTrue("Expected WAITING_FOR_APPROVAL state", waiting)
        assertNotNull(agentEngine.pendingApproval.value)
        assertEquals("call_danger", agentEngine.pendingApproval.value?.toolCallId)

        // Approve it and verify completion
        agentEngine.approvePendingAction("call_danger")
        job.join()

        assertEquals(AgentState.COMPLETED, agentEngine.state.value)
    }

    @Test
    fun interrupt_cancelsExecutionAndSetsInterruptedState() = runBlocking {
        every { llmClient.streamChatCompletion(any(), any()) } returns flow {
            emit(LLMStreamEvent.TextDelta("Starting work..."))
            awaitCancellation()
        }

        val job = agentEngine.startTask(
            sessionId = "session_interrupt",
            userPrompt = "Do something long",
            config = testConfig,
            modelId = "gpt-4o"
        )

        delay(100)
        agentEngine.interrupt("User cancelled")
        job.join()

        assertEquals(AgentState.INTERRUPTED, agentEngine.state.value)
    }

    @Test
    fun sanitizeToolCallHistory_insertsMissingToolResultsAfterInterrupt() {
        val history = listOf(
            ChatMessageDto(role = "system", content = "System"),
            ChatMessageDto(role = "user", content = "Run ls"),
            ChatMessageDto(
                role = "assistant",
                content = null,
                toolCalls = listOf(
                    ToolCallDto(
                        id = "call_1",
                        function = FunctionCallDto(name = "run_command", arguments = "{\"command\":\"ls\"}")
                    ),
                    ToolCallDto(
                        id = "call_2",
                        function = FunctionCallDto(name = "read_file", arguments = "{\"path\":\"a.txt\"}")
                    )
                )
            ),
            ChatMessageDto(role = "tool", content = "file1", toolCallId = "call_1", name = "run_command"),
            ChatMessageDto(role = "user", content = "Try again")
        )

        val (repaired, modified) = sanitizeToolCallHistory(history)

        assertTrue(modified)
        assertEquals(6, repaired.size)
        assertEquals("tool", repaired[3].role)
        assertEquals("call_1", repaired[3].toolCallId)
        assertEquals("tool", repaired[4].role)
        assertEquals("call_2", repaired[4].toolCallId)
        assertEquals("user", repaired[5].role)
    }

    @Test
    fun stopToolExecution_invokesRegisteredCancelCallback() = runBlocking {
        var cancelInvoked = false
        val slowTool = object : AgentTool {
            override val definition = ToolDefinition(
                name = "run_command",
                description = "Slow command",
                parametersSchema = JsonObject(emptyMap())
            )

            override suspend fun execute(argumentsJson: String, context: ToolExecutionContext): ToolExecutionResult {
                val stopped = CompletableDeferred<Unit>()
                context.onRegisterCancelCallback?.invoke {
                    cancelInvoked = true
                    stopped.complete(Unit)
                }
                stopped.await()
                return ToolExecutionResult(
                    success = false,
                    output = "[Command stopped by user]",
                    exitCode = 130,
                    error = "Command stopped by user"
                )
            }
        }

        val engine = DefaultAgentEngine(
            llmClient = llmClient,
            toolRegistry = DefaultToolRegistry(listOf(slowTool)),
            toolApprovalPolicy = toolApprovalPolicy,
            systemPromptBuilder = systemPromptBuilder,
            contextCompressor = contextCompressor,
            modelCapabilityRegistry = modelCapabilityRegistry,
            tokenEstimator = tokenEstimator,
            sessionRepository = sessionRepository,
            runtimeManager = runtimeManager,
            filesystemManager = filesystemManager,
            prootManager = prootManager,
            architectureDetector = architectureDetector
        )

        var turn = 0
        every { llmClient.streamChatCompletion(any(), any()) } answers {
            turn++
            if (turn == 1) {
                flowOf(
                    LLMStreamEvent.Completed(
                        finishReason = "tool_calls",
                        accumulatedContent = "",
                        toolCalls = listOf(
                            ToolCallDto(
                                id = "call_slow",
                                function = FunctionCallDto(name = "run_command", arguments = "{\"command\": \"sleep 60\"}")
                            )
                        )
                    )
                )
            } else {
                flowOf(
                    LLMStreamEvent.Completed(
                        finishReason = "stop",
                        accumulatedContent = "Stopped.",
                        toolCalls = emptyList()
                    )
                )
            }
        }

        val job = engine.startTask(
            sessionId = "session_stop_cmd",
            userPrompt = "Sleep",
            config = testConfig,
            modelId = "gpt-4o"
        )

        for (i in 1..20) {
            if (engine.state.value == AgentState.EXECUTING_TOOL) break
            delay(50)
        }

        engine.stopToolExecution("call_slow")
        job.join()

        assertTrue(cancelInvoked)
        assertEquals(AgentState.COMPLETED, engine.state.value)
    }

    @Test
    fun sanitizeToolCallHistory_dropsEmptyAssistantMessagesAndNormalizesNullToolContent() {
        val toolCall = ToolCallDto(
            id = "call_1",
            function = FunctionCallDto(name = "run_command", arguments = "{}")
        )
        val input = listOf(
            ChatMessageDto(role = "user", content = "Hi"),
            ChatMessageDto(role = "assistant", content = null, toolCalls = null),
            ChatMessageDto(role = "assistant", content = "   ", toolCalls = emptyList()),
            ChatMessageDto(role = "assistant", content = null, toolCalls = listOf(toolCall)),
            ChatMessageDto(role = "tool", content = null, toolCallId = "call_1", name = "run_command"),
            ChatMessageDto(role = "assistant", content = "Done", toolCalls = null)
        )

        val (sanitized, modified) = sanitizeToolCallHistory(input)

        assertTrue(modified)
        assertEquals(4, sanitized.size)
        assertEquals("user", sanitized[0].role)
        assertEquals("assistant", sanitized[1].role)
        assertEquals(listOf(toolCall), sanitized[1].toolCalls)
        assertEquals("tool", sanitized[2].role)
        assertEquals("", sanitized[2].content)
        assertEquals("Done", sanitized[3].content)
    }

    @Test
    fun sanitizeMessagesForApi_filtersEmptyMessagesAndPreservesToolPairs() {
        val toolCall = ToolCallDto(
            id = "call_1",
            function = FunctionCallDto(name = "run_command", arguments = "{}")
        )
        val input = listOf(
            ChatMessageDto(role = "system", content = "System"),
            ChatMessageDto(role = "user", content = "   "),
            ChatMessageDto(role = "user", content = "Run tool"),
            ChatMessageDto(role = "assistant", content = null, toolCalls = null),
            ChatMessageDto(role = "assistant", content = null, toolCalls = listOf(toolCall)),
            ChatMessageDto(role = "tool", content = null, toolCallId = "call_1", name = "run_command"),
            ChatMessageDto(role = "assistant", content = "   ", toolCalls = emptyList())
        )

        val sanitized = sanitizeMessagesForApi(input)

        assertEquals(4, sanitized.size)
        assertEquals(listOf("system", "user", "assistant", "tool"), sanitized.map { it.role })
        assertFalse(sanitized.any { it.role == "assistant" && it.content.isNullOrBlank() && it.toolCalls.isNullOrEmpty() })
        assertEquals("", sanitized[3].content)
    }

    @Test
    fun startTask_doesNotPersistEmptyAssistantMessage() = runBlocking {
        every { llmClient.streamChatCompletion(any(), any()) } returns flowOf(
            LLMStreamEvent.Completed(
                finishReason = "stop",
                accumulatedContent = "",
                toolCalls = emptyList()
            )
        )

        val job = agentEngine.startTask(
            sessionId = "session_empty_turn",
            userPrompt = "Hello",
            config = testConfig,
            modelId = "gpt-4o"
        )
        job.join()

        assertEquals(AgentState.COMPLETED, agentEngine.state.value)
        coVerify(exactly = 1) {
            sessionRepository.appendMessage(
                sessionId = "session_empty_turn",
                message = match { it.role == "user" && it.content == "Hello" },
                orderIndex = any()
            )
        }
        coVerify(exactly = 0) {
            sessionRepository.appendMessage(
                sessionId = any(),
                message = match { it.role == "assistant" },
                orderIndex = any()
            )
        }
    }
}
