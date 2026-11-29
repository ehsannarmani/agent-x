package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.agent.context.ConservativeTokenEstimator
import io.github.ehsannarmani.agentx.data.agent.remote.ChatMessageDto
import io.github.ehsannarmani.agentx.data.agent.remote.FunctionCallDto
import io.github.ehsannarmani.agentx.data.agent.remote.FunctionDefinitionDto
import io.github.ehsannarmani.agentx.data.agent.remote.ToolCallDto
import io.github.ehsannarmani.agentx.data.agent.remote.ToolDefinitionDto
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenEstimatorTest {

    private val estimator = ConservativeTokenEstimator()

    @Test
    fun estimateTextTokens_calculatesReasonableEstimates() {
        val emptyTokens = estimator.estimateTextTokens("")
        assertEquals(0, emptyTokens)

        val shortText = "Hello, world!"
        val shortTokens = estimator.estimateTextTokens(shortText)
        assertTrue(shortTokens in 2..6)

        val longText = "a".repeat(400)
        val longTokens = estimator.estimateTextTokens(longText)
        assertTrue(longTokens in 90..130)
    }

    @Test
    fun estimateMessagesTokens_includesOverheadAndContent() {
        val msg = ChatMessageDto(role = "user", content = "List files in directory")
        val tokens = estimator.estimateMessagesTokens(listOf(msg))
        assertTrue(tokens > 4) // Includes role overhead + content tokens
    }

    @Test
    fun estimateMessagesTokens_includesToolCalls() {
        val toolCallMsg = ChatMessageDto(
            role = "assistant",
            content = null,
            toolCalls = listOf(
                ToolCallDto(
                    id = "call_123",
                    function = FunctionCallDto(
                        name = "run_command",
                        arguments = "{\"command\": \"ls -la\"}"
                    )
                )
            )
        )

        val tokens = estimator.estimateMessagesTokens(listOf(toolCallMsg))
        assertTrue(tokens > 8)
    }

    @Test
    fun estimateTotalRequestTokens_aggregatesMessagesAndTools() {
        val messages = listOf(
            ChatMessageDto(role = "system", content = "You are a helpful assistant."),
            ChatMessageDto(role = "user", content = "Run test suite.")
        )

        val tools = listOf(
            ToolDefinitionDto(
                type = "function",
                function = FunctionDefinitionDto(
                    name = "run_command",
                    description = "Execute a command in bash",
                    parameters = JsonObject(emptyMap())
                )
            )
        )

        val total = estimator.estimateTotalRequestTokens(messages, tools)
        assertTrue(total > 15)
    }

    @Test
    fun calibrateWithReportedUsage_adjustsRatio() {
        val sample = "A longer sample text instruction to ensure token count changes visibly when calibrated with actual tokens"
        val beforeTokens = estimator.estimateTextTokens(sample)
        estimator.calibrateWithReportedUsage(estimatedPromptTokens = 50, actualPromptTokens = 150)
        val afterTokens = estimator.estimateTextTokens(sample)
        assertTrue(afterTokens > beforeTokens)
    }
}
