package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.agent.context.ConservativeTokenEstimator
import io.github.ehsannarmani.agentx.core.agent.context.DefaultContextCompressor
import io.github.ehsannarmani.agentx.core.agent.context.TokenEstimator
import io.github.ehsannarmani.agentx.data.agent.remote.ChatMessageDto
import io.github.ehsannarmani.agentx.data.agent.remote.FunctionCallDto
import io.github.ehsannarmani.agentx.data.agent.remote.LLMClient
import io.github.ehsannarmani.agentx.data.agent.remote.ToolCallDto
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderType
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContextCompressorTest {

    private val llmClient = mockk<LLMClient>(relaxed = true)
    private val compressor = DefaultContextCompressor(llmClient)
    private val tokenEstimator = ConservativeTokenEstimator()

    private val testConfig = ProviderConfig(
        id = "test-provider",
        name = "Test Provider",
        type = ProviderType.CUSTOM_OPENAI,
        baseUrl = "https://api.openai.com/v1",
        apiKey = "sk-test"
    )

    @Test
    fun compactContext_returnsOriginalWhenContextIsBrief() = runBlocking {
        val messages = listOf(
            ChatMessageDto(role = "system", content = "System prompt"),
            ChatMessageDto(role = "user", content = "User prompt"),
            ChatMessageDto(role = "assistant", content = "Assistant response")
        )

        val result = compressor.compactContext(
            messages = messages,
            config = testConfig,
            modelId = "gpt-4o",
            tokenEstimator = tokenEstimator,
            targetTokenBudget = 1000
        )

        assertEquals(0, result.turnsCompactedCount)
        assertEquals(messages.size, result.compactedMessages.size)
    }

    @Test
    fun compactContext_protectsHeadAndTailAndSummarizesMiddle() = runBlocking {
        val messages = mutableListOf<ChatMessageDto>()

        // Head
        messages.add(ChatMessageDto(role = "system", content = "System prompt"))
        messages.add(ChatMessageDto(role = "user", content = "Initial user instruction"))

        // Middle (eligible for compaction)
        for (i in 1..6) {
            messages.add(
                ChatMessageDto(
                    role = "assistant",
                    content = "Checking step $i of the build",
                    toolCalls = listOf(
                        ToolCallDto(
                            id = "call_$i",
                            function = FunctionCallDto(name = "run_command", arguments = "echo step $i")
                        )
                    )
                )
            )
            messages.add(
                ChatMessageDto(
                    role = "tool",
                    content = "step $i output",
                    toolCallId = "call_$i"
                )
            )
        }

        // Tail
        messages.add(ChatMessageDto(role = "user", content = "Now check unit tests"))
        messages.add(ChatMessageDto(role = "assistant", content = "Running unit tests now"))

        val result = compressor.compactContext(
            messages = messages,
            config = testConfig,
            modelId = "gpt-4o",
            tokenEstimator = tokenEstimator,
            targetTokenBudget = 500
        )

        assertTrue(result.turnsCompactedCount > 0)
        assertTrue(result.compactedMessages.size < messages.size)

        // Head must be preserved
        assertEquals("system", result.compactedMessages[0].role)
        assertEquals("user", result.compactedMessages[1].role)

        // Summary message must exist
        val summaryMsg = result.compactedMessages.find { it.content?.contains("[CONVERSATION HISTORY SUMMARY]") == true }
        assertTrue(summaryMsg != null)
        assertTrue(summaryMsg!!.content!!.contains("Commands executed:"))
    }
}
