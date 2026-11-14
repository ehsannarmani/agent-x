package io.github.ehsannarmani.agentx.core.agent.context

import io.github.ehsannarmani.agentx.data.agent.remote.ChatMessageDto
import io.github.ehsannarmani.agentx.data.agent.remote.LLMClient
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import timber.log.Timber

data class CompactionResult(
    val compactedMessages: List<ChatMessageDto>,
    val originalTokens: Int,
    val compactedTokens: Int,
    val summaryText: String,
    val turnsCompactedCount: Int
)

interface ContextCompressor {
    suspend fun compactContext(
        messages: List<ChatMessageDto>,
        config: ProviderConfig,
        modelId: String,
        tokenEstimator: TokenEstimator,
        targetTokenBudget: Int
    ): CompactionResult
}

class DefaultContextCompressor(
    private val llmClient: LLMClient
) : ContextCompressor {

    override suspend fun compactContext(
        messages: List<ChatMessageDto>,
        config: ProviderConfig,
        modelId: String,
        tokenEstimator: TokenEstimator,
        targetTokenBudget: Int
    ): CompactionResult {
        val originalTokens = tokenEstimator.estimateMessagesTokens(messages)

        // Need at least 6 messages to reasonably compress middle turns
        if (messages.size <= 6) {
            return CompactionResult(
                compactedMessages = messages,
                originalTokens = originalTokens,
                compactedTokens = originalTokens,
                summaryText = "Context too brief for compression",
                turnsCompactedCount = 0
            )
        }

        // 1. Identify Protected Head
        // Always protect the initial user message (and system message if present at idx 0)
        val headEndIndex = if (messages.firstOrNull()?.role == "system") 2 else 1
        val head = messages.take(headEndIndex)

        // 2. Identify Protected Tail (preserve last 4-6 messages without splitting tool pairs)
        var tailStartIndex = (messages.size - 4).coerceAtLeast(headEndIndex)

        // If the tail starts on a "tool" result message, move backwards to include the parent assistant "tool_calls"
        while (tailStartIndex > headEndIndex && messages[tailStartIndex].role == "tool") {
            tailStartIndex--
        }

        val tail = messages.drop(tailStartIndex)
        val middle = messages.subList(headEndIndex, tailStartIndex)

        if (middle.isEmpty()) {
            return CompactionResult(
                compactedMessages = messages,
                originalTokens = originalTokens,
                compactedTokens = originalTokens,
                summaryText = "No middle messages eligible for compaction",
                turnsCompactedCount = 0
            )
        }

        // 3. Generate Structured Summary of Middle Turns
        val summary = generateStructuredSummary(middle)

        val summaryMessage = ChatMessageDto(
            role = "user",
            content = "[CONVERSATION HISTORY SUMMARY]\n$summary\n[END OF SUMMARY - Proceeding with current state]"
        )

        val compactedList = head + listOf(summaryMessage) + tail
        val compactedTokens = tokenEstimator.estimateMessagesTokens(compactedList)

        Timber.i("Context compacted: reduced from $originalTokens to $compactedTokens tokens (removed ${middle.size} turns)")

        return CompactionResult(
            compactedMessages = compactedList,
            originalTokens = originalTokens,
            compactedTokens = compactedTokens,
            summaryText = summary,
            turnsCompactedCount = middle.size
        )
    }

    private fun generateStructuredSummary(middle: List<ChatMessageDto>): String {
        val sb = StringBuilder()
        sb.append("## Earlier Interaction Summary\n\n")

        val commandsExecuted = mutableListOf<String>()
        val filesTouched = mutableSetOf<String>()
        val keyAssistantStatements = mutableListOf<String>()

        for (msg in middle) {
            when (msg.role) {
                "assistant" -> {
                    msg.content?.let { c ->
                        if (c.isNotBlank() && c.length > 20) {
                            keyAssistantStatements.add(c.take(120).replace("\n", " "))
                        }
                    }
                    msg.toolCalls?.forEach { tc ->
                        val fnName = tc.function.name
                        val fnArgs = tc.function.arguments
                        if (fnName == "run_command") {
                            commandsExecuted.add(fnArgs.take(150))
                        } else if (fnName.contains("file")) {
                            filesTouched.add(fnArgs.take(100))
                        }
                    }
                }
                "tool" -> {
                    // Tool results
                    msg.content?.let { res ->
                        if (res.contains("error", ignoreCase = true) || res.contains("failed", ignoreCase = true)) {
                            keyAssistantStatements.add("Tool error noted: ${res.take(100)}")
                        }
                    }
                }
            }
        }

        sb.append("### Key Actions Taken\n")
        if (commandsExecuted.isNotEmpty()) {
            sb.append("- Commands executed:\n")
            commandsExecuted.take(5).forEach { sb.append("  * `$it`\n") }
        }
        if (filesTouched.isNotEmpty()) {
            sb.append("- Files referenced/modified:\n")
            filesTouched.take(6).forEach { sb.append("  * `$it`\n") }
        }

        if (keyAssistantStatements.isNotEmpty()) {
            sb.append("\n### Key Observations & Interim Results\n")
            keyAssistantStatements.take(4).forEach { sb.append("- $it\n") }
        }

        sb.append("\n### State Continuity\n")
        sb.append("Middle steps completed. Active working state and tools remain preserved in the environment.")

        return sb.toString()
    }
}
