package io.github.ehsannarmani.agentx.core.agent.context

import io.github.ehsannarmani.agentx.data.agent.remote.ChatMessageDto
import io.github.ehsannarmani.agentx.data.agent.remote.ToolDefinitionDto
import kotlin.math.ceil

data class ContextUsageSnapshot(
    val estimatedTokens: Int,
    val contextWindow: Int,
    val reservedOutputTokens: Int = 4096,
    val usableBudget: Int = (contextWindow - reservedOutputTokens).coerceAtLeast(1024),
    val usedPercentage: Float = (estimatedTokens.toFloat() / contextWindow.toFloat()).coerceIn(0f, 1f),
    val triggerThreshold: Int = (usableBudget * 0.75f).toInt(),
    val targetBudget: Int = (usableBudget * 0.30f).toInt(),
    val requiresCompaction: Boolean = estimatedTokens >= triggerThreshold,
    val isReportedUsage: Boolean = false
)

interface TokenEstimator {
    fun estimateTextTokens(text: String): Int
    fun estimateMessagesTokens(messages: List<ChatMessageDto>): Int
    fun estimateToolsTokens(tools: List<ToolDefinitionDto>?): Int
    fun estimateTotalRequestTokens(
        messages: List<ChatMessageDto>,
        tools: List<ToolDefinitionDto>? = null,
        systemPromptTokens: Int = 0
    ): Int
    fun calibrateWithReportedUsage(estimatedPromptTokens: Int, actualPromptTokens: Int)
}

class ConservativeTokenEstimator : TokenEstimator {

    // Conservative ratio: ~3.5 chars per token for code/English + 1.25 multiplier for non-ASCII
    @Volatile
    private var calibrationFactor: Float = 1.0f

    override fun estimateTextTokens(text: String): Int {
        if (text.isEmpty()) return 0
        var nonAsciiCount = 0
        for (i in text.indices) {
            if (text[i].code > 127) nonAsciiCount++
        }
        val asciiCount = text.length - nonAsciiCount
        val rawTokens = (asciiCount / 3.7f) + (nonAsciiCount / 1.5f)
        return ceil(rawTokens * calibrationFactor).toInt().coerceAtLeast(1)
    }

    override fun estimateMessagesTokens(messages: List<ChatMessageDto>): Int {
        var total = 0
        for (msg in messages) {
            total += 4 // Message overhead: role, delimiters
            msg.content?.let { total += estimateTextTokens(it) }
            msg.name?.let { total += estimateTextTokens(it) }
            msg.toolCallId?.let { total += estimateTextTokens(it) }
            msg.toolCalls?.forEach { tc ->
                total += 10 // Tool call framing
                total += estimateTextTokens(tc.function.name)
                total += estimateTextTokens(tc.function.arguments)
            }
        }
        return total
    }

    override fun estimateToolsTokens(tools: List<ToolDefinitionDto>?): Int {
        if (tools.isNullOrEmpty()) return 0
        var total = 10 // Tools wrapper overhead
        for (tool in tools) {
            total += 15 // Tool header framing
            total += estimateTextTokens(tool.function.name)
            total += estimateTextTokens(tool.function.description)
            total += estimateTextTokens(tool.function.parameters.toString())
        }
        return total
    }

    override fun estimateTotalRequestTokens(
        messages: List<ChatMessageDto>,
        tools: List<ToolDefinitionDto>?,
        systemPromptTokens: Int
    ): Int {
        return systemPromptTokens + estimateMessagesTokens(messages) + estimateToolsTokens(tools) + 3 // Priming tokens
    }

    override fun calibrateWithReportedUsage(estimatedPromptTokens: Int, actualPromptTokens: Int) {
        if (estimatedPromptTokens >= 20 && actualPromptTokens >= 20) {
            val ratio = actualPromptTokens.toFloat() / estimatedPromptTokens.toFloat()
            // Softly adapt factor towards the ratio
            calibrationFactor = (calibrationFactor * 0.7f + ratio * 0.3f).coerceIn(0.7f, 1.6f)
        }
    }
}
