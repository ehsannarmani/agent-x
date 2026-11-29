package io.github.ehsannarmani.agentx.core.agent.context

import io.github.ehsannarmani.agentx.core.agent.engine.sanitizeToolCallHistory
import io.github.ehsannarmani.agentx.data.agent.remote.ChatCompletionRequestDto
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

    companion object {
        private const val SUMMARY_START_MARKER = "[CONVERSATION HISTORY SUMMARY]"
        private const val SUMMARY_END_MARKER = "[END OF SUMMARY - Proceeding with current state]"
        private const val MAX_TOOL_RESULT_PREVIEW_CHARS = 1200
        private const val MAX_TOOL_ARG_PREVIEW_CHARS = 400

        private val SUMMARY_SYSTEM_PROMPT = """
You are a context compaction agent creating a structured memory checkpoint for an ongoing conversation.
Your goal is to compress earlier conversation turns into a dense, comprehensive, and highly factual summary so the assistant can continue the task seamlessly without losing context.

CRITICAL INSTRUCTIONS:
1. Preserve all key facts, file paths, line numbers, error messages, user instructions, preferences, and technical decisions.
2. If a PREVIOUS SUMMARY is provided, UPDATE it iteratively: PRESERVE all existing still-relevant context, ADD newly completed actions, update active state, and move resolved items.
3. NEVER omit user instructions, corrections, or constraints. User preferences and rules must be preserved verbatim.
4. Distinguish between completed actions vs in-progress or blocked tasks.
5. Format your output strictly in markdown using the sections specified. Do not add introductory conversational filler, greetings, or prefixes.
        """.trimIndent()
    }

    override suspend fun compactContext(
        messages: List<ChatMessageDto>,
        config: ProviderConfig,
        modelId: String,
        tokenEstimator: TokenEstimator,
        targetTokenBudget: Int
    ): CompactionResult {
        val originalTokens = tokenEstimator.estimateMessagesTokens(messages)

        // Need at least 5 messages to reasonably compress middle turns
        if (messages.size <= 4) {
            return CompactionResult(
                compactedMessages = messages,
                originalTokens = originalTokens,
                compactedTokens = originalTokens,
                summaryText = "Context too brief for compression",
                turnsCompactedCount = 0
            )
        }

        // 1. Identify Protected Head (System prompt if present + initial user prompt)
        val headEndIndex = if (messages.firstOrNull()?.role == "system") 2 else 1
        val head = messages.take(headEndIndex.coerceAtMost(messages.size))

        // 2. Identify Protected Tail by Token Budget (targetTokenBudget * 0.70f allocated to tail)
        // Ensure tail has enough budget for recent turns
        val tailBudgetTokens = (targetTokenBudget * 0.70f).toInt().coerceAtLeast(100)
        var tailStartIndex = findTailStartIndex(messages, headEndIndex, tailBudgetTokens, tokenEstimator)

        // Align tail start backwards to never split a tool execution group
        tailStartIndex = alignBoundaryBackwards(messages, tailStartIndex, headEndIndex)

        // If tailStartIndex <= headEndIndex, the entire transcript fits within tail budget
        if (tailStartIndex <= headEndIndex) {
            return CompactionResult(
                compactedMessages = messages,
                originalTokens = originalTokens,
                compactedTokens = originalTokens,
                summaryText = "All messages fit within recent tail budget",
                turnsCompactedCount = 0
            )
        }

        val tail = messages.subList(tailStartIndex, messages.size)
        val rawMiddle = messages.subList(headEndIndex, tailStartIndex)

        // 3. Extract any existing prior summary and separate from new middle turns
        val (previousSummary, middleTurns) = extractPreviousSummary(rawMiddle)

        if (middleTurns.isEmpty() && previousSummary == null) {
            return CompactionResult(
                compactedMessages = messages,
                originalTokens = originalTokens,
                compactedTokens = originalTokens,
                summaryText = "No eligible middle messages to compact",
                turnsCompactedCount = 0
            )
        }

        // 4. Prune bulky tool outputs in middle turns before feeding to summarizer
        val prunedMiddle = pruneMiddleToolResults(middleTurns)

        // 5. Generate structured summary (LLM with deterministic fallback)
        val summaryText = generateSummaryWithLLM(
            previousSummary = previousSummary,
            middleTurns = prunedMiddle,
            config = config,
            modelId = modelId
        )

        val summaryMessage = ChatMessageDto(
            role = "user",
            content = "$SUMMARY_START_MARKER\n$summaryText\n$SUMMARY_END_MARKER"
        )

        val rawCompactedList = head + listOf(summaryMessage) + tail
        // Ensure atomic tool call / tool result validity
        val (compactedList, _) = sanitizeToolCallHistory(rawCompactedList)
        val compactedTokens = tokenEstimator.estimateMessagesTokens(compactedList)

        Timber.i("Context successfully compacted: reduced from $originalTokens to $compactedTokens tokens (compacted ${rawMiddle.size} turns)")

        return CompactionResult(
            compactedMessages = compactedList,
            originalTokens = originalTokens,
            compactedTokens = compactedTokens,
            summaryText = summaryText,
            turnsCompactedCount = rawMiddle.size
        )
    }

    private fun findTailStartIndex(
        messages: List<ChatMessageDto>,
        headEndIndex: Int,
        tailBudgetTokens: Int,
        tokenEstimator: TokenEstimator
    ): Int {
        var accumulatedTokens = 0
        var cutIndex = messages.size
        val minTailCount = 2

        // Walk backwards accumulating tokens until budget is reached
        for (i in messages.lastIndex downTo headEndIndex) {
            val msgTokens = tokenEstimator.estimateMessagesTokens(listOf(messages[i]))
            if (accumulatedTokens + msgTokens > tailBudgetTokens && (messages.size - i) >= minTailCount) {
                // Accumulated enough tokens and have at least minTailCount in tail
                break
            }
            accumulatedTokens += msgTokens
            cutIndex = i
        }

        // If the whole conversation fits within tail budget, but we have enough messages to compress,
        // force a cut after the head so compaction still reclaims the middle (matching Hermes fallback_cut)
        if (cutIndex <= headEndIndex && messages.size >= headEndIndex + 4) {
            cutIndex = (messages.size - 4).coerceAtLeast(headEndIndex + 1)
        }

        // Keep at least the last 2 messages in tail if available
        val maxCutIndex = (messages.size - 2).coerceAtLeast(headEndIndex)
        return cutIndex.coerceAtMost(maxCutIndex)
    }

    private fun alignBoundaryBackwards(
        messages: List<ChatMessageDto>,
        tailStartIndex: Int,
        headEndIndex: Int
    ): Int {
        var index = tailStartIndex
        // If the tail starts on a tool result, step back to include the parent assistant message with tool_calls
        while (index > headEndIndex && messages[index].role == "tool") {
            index--
        }
        return index.coerceAtLeast(headEndIndex)
    }

    private fun extractPreviousSummary(
        middle: List<ChatMessageDto>
    ): Pair<String?, List<ChatMessageDto>> {
        var previousSummary: String? = null
        val filteredMiddle = mutableListOf<ChatMessageDto>()

        for (msg in middle) {
            val content = msg.content
            if (content != null && content.contains(SUMMARY_START_MARKER)) {
                val extracted = content
                    .substringAfter(SUMMARY_START_MARKER)
                    .substringBefore(SUMMARY_END_MARKER)
                    .trim()
                if (extracted.isNotBlank()) {
                    previousSummary = if (previousSummary != null) {
                        "$previousSummary\n\n$extracted"
                    } else {
                        extracted
                    }
                }
            } else {
                filteredMiddle.add(msg)
            }
        }
        return previousSummary to filteredMiddle
    }

    private fun pruneMiddleToolResults(turns: List<ChatMessageDto>): List<ChatMessageDto> {
        return turns.map { msg ->
            if (msg.role == "tool" && msg.content != null && msg.content.length > MAX_TOOL_RESULT_PREVIEW_CHARS) {
                val origLen = msg.content.length
                val headPart = msg.content.take(600)
                val tailPart = msg.content.takeLast(300)
                msg.copy(
                    content = "$headPart\n\n... [output pruned: original length $origLen chars] ...\n\n$tailPart"
                )
            } else {
                msg
            }
        }
    }

    private suspend fun generateSummaryWithLLM(
        previousSummary: String?,
        middleTurns: List<ChatMessageDto>,
        config: ProviderConfig,
        modelId: String
    ): String {
        try {
            val serializedTurns = serializeTurnsForSummarizer(middleTurns)
            val prompt = buildSummaryPrompt(previousSummary, serializedTurns)

            val request = ChatCompletionRequestDto(
                model = modelId,
                messages = listOf(
                    ChatMessageDto(
                        role = "system",
                        content = SUMMARY_SYSTEM_PROMPT
                    ),
                    ChatMessageDto(
                        role = "user",
                        content = prompt
                    )
                ),
                temperature = 0.1,
                maxTokens = 2048,
                stream = false
            )

            val response = llmClient.executeChatCompletion(config, request)
            val rawContent = response.choices.firstOrNull()?.message?.content?.trim()

            if (!rawContent.isNullOrBlank()) {
                val cleanedSummary = stripThinkTags(rawContent)
                if (cleanedSummary.isNotBlank()) {
                    return cleanedSummary
                }
            }
        } catch (e: Exception) {
            Timber.w(e, "LLM context summarization failed; falling back to deterministic summary")
        }

        // Fallback: Deterministic structured summary
        return generateDeterministicStructuredSummary(previousSummary, middleTurns)
    }

    private fun stripThinkTags(content: String): String {
        return content.replace(Regex("""<think>[\s\S]*?</think>"""), "").trim()
    }

    private fun buildSummaryPrompt(previousSummary: String?, serializedTurns: String): String {
        return buildString {
            if (!previousSummary.isNullOrBlank()) {
                append("### PREVIOUS SUMMARY TO UPDATE:\n")
                append(previousSummary)
                append("\n\n### NEW CONVERSATION TURNS TO INCORPORATE:\n")
            } else {
                append("### CONVERSATION TURNS TO SUMMARIZE:\n")
            }
            append(serializedTurns)
            append("\n\n")
            append("""
### REQUIRED OUTPUT FORMAT:
Output ONLY the structured markdown summary using these exact sections:

## Goal & Historical Task
[The user's overarching goal and the most recent unresolved task or question awaiting completion]

## Constraints & User Preferences
[User preferences, coding guidelines, constraints, and explicit instructions - preserve verbatim]

## Completed Actions
[Numbered list of concrete actions taken with tools, targets, and outcomes. e.g.:
1. READ config.py - found incorrect comparison operator
2. WRITE config.py - fixed operator to !=
3. RUN ./gradlew assembleDebug - build passed]

## Current Working State
[Active working directory, files created or modified, test status, background processes, environment details]

## Key Decisions & Fixes
[Key technical decisions made, errors encountered, and how each was resolved - include exact error text and user corrections]

## Unresolved Issues & Next Steps
[Any blockers, unresolved errors, or immediate next steps]
            """.trimIndent())
        }
    }

    private fun serializeTurnsForSummarizer(turns: List<ChatMessageDto>): String {
        val sb = StringBuilder()
        for ((idx, msg) in turns.withIndex()) {
            when (msg.role) {
                "user" -> {
                    sb.append("[Turn ${idx + 1}] USER:\n")
                    sb.append(msg.content ?: "")
                    sb.append("\n\n")
                }
                "assistant" -> {
                    sb.append("[Turn ${idx + 1}] ASSISTANT:\n")
                    if (!msg.content.isNullOrBlank()) {
                        sb.append(msg.content)
                        sb.append("\n")
                    }
                    msg.toolCalls?.forEach { tc ->
                        val fnName = tc.function.name
                        val args = tc.function.arguments.take(MAX_TOOL_ARG_PREVIEW_CHARS)
                        sb.append("-> Tool Call: $fnName(args: $args)\n")
                    }
                    sb.append("\n")
                }
                "tool" -> {
                    val toolName = msg.name ?: msg.toolCallId ?: "tool"
                    sb.append("[Turn ${idx + 1}] TOOL RESULT ($toolName):\n")
                    sb.append(msg.content ?: "")
                    sb.append("\n\n")
                }
                else -> {
                    sb.append("[Turn ${idx + 1}] ${msg.role.uppercase()}:\n")
                    sb.append(msg.content ?: "")
                    sb.append("\n\n")
                }
            }
        }
        return sb.toString()
    }

    private fun generateDeterministicStructuredSummary(
        previousSummary: String?,
        middleTurns: List<ChatMessageDto>
    ): String {
        val sb = StringBuilder()

        if (!previousSummary.isNullOrBlank()) {
            sb.append(previousSummary)
            sb.append("\n\n---\n### Incremental Turns Since Previous Summary\n")
        } else {
            sb.append("## Earlier Interaction Summary\n\n")
        }

        val userRequests = mutableListOf<String>()
        val commandsExecuted = mutableListOf<String>()
        val filesTouched = mutableSetOf<String>()
        val keyObservations = mutableListOf<String>()
        val errorsNoted = mutableListOf<String>()

        for (msg in middleTurns) {
            when (msg.role) {
                "user" -> {
                    msg.content?.let { c ->
                        if (c.isNotBlank()) {
                            userRequests.add(c.take(200).replace("\n", " "))
                        }
                    }
                }
                "assistant" -> {
                    msg.content?.let { c ->
                        if (c.isNotBlank() && c.length > 20) {
                            keyObservations.add(c.take(150).replace("\n", " "))
                        }
                    }
                    msg.toolCalls?.forEach { tc ->
                        val fnName = tc.function.name
                        val fnArgs = tc.function.arguments
                        if (fnName == "run_command") {
                            commandsExecuted.add(fnArgs.take(200))
                        } else if (fnName.contains("file")) {
                            filesTouched.add(fnArgs.take(150))
                        }
                    }
                }
                "tool" -> {
                    msg.content?.let { res ->
                        if (res.contains("error", ignoreCase = true) || res.contains("failed", ignoreCase = true)) {
                            errorsNoted.add("Tool error: ${res.take(150).replace("\n", " ")}")
                        }
                    }
                }
            }
        }

        if (userRequests.isNotEmpty()) {
            sb.append("### User Instructions & Prompts\n")
            userRequests.take(6).forEach { sb.append("- $it\n") }
            sb.append("\n")
        }

        if (commandsExecuted.isNotEmpty()) {
            sb.append("### Commands Executed\n")
            sb.append("- Commands executed:\n")
            commandsExecuted.take(10).forEach { sb.append("  * `$it`\n") }
            sb.append("\n")
        }

        if (filesTouched.isNotEmpty()) {
            sb.append("### Files Referenced or Modified\n")
            filesTouched.take(10).forEach { sb.append("- `$it`\n") }
            sb.append("\n")
        }

        if (errorsNoted.isNotEmpty()) {
            sb.append("### Errors Encountered & Handled\n")
            errorsNoted.take(5).forEach { sb.append("- $it\n") }
            sb.append("\n")
        }

        if (keyObservations.isNotEmpty()) {
            sb.append("### Key Assistant Observations\n")
            keyObservations.take(5).forEach { sb.append("- $it\n") }
            sb.append("\n")
        }

        sb.append("### State Continuity\n")
        sb.append("Completed steps recorded. Active environment state and tool context preserved.")

        return sb.toString()
    }
}
