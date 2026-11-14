package com.example.aiagent.core.agent.tool

import com.example.aiagent.core.linux.filesystem.LinuxFilesystemManager
import com.example.aiagent.core.linux.manager.LinuxRuntimeManager
import com.example.aiagent.core.linux.proot.ProotManager
import com.example.aiagent.data.agent.remote.FunctionDefinitionDto
import com.example.aiagent.data.agent.remote.ToolDefinitionDto
import com.example.aiagent.domain.workspace.model.Workspace
import kotlinx.serialization.json.JsonObject

data class ToolDefinition(
    val name: String,
    val description: String,
    val parametersSchema: JsonObject,
    val requiresApproval: Boolean = false
) {
    fun toDto(): ToolDefinitionDto {
        return ToolDefinitionDto(
            type = "function",
            function = FunctionDefinitionDto(
                name = name,
                description = description,
                parameters = parametersSchema
            )
        )
    }
}

data class ToolExecutionContext(
    val workingDirectory: String = "/workspace",
    val timeoutSeconds: Int = 60,
    val runtimeManager: LinuxRuntimeManager,
    val filesystemManager: LinuxFilesystemManager,
    val prootManager: ProotManager,
    val workspace: Workspace? = null,
    val onOutputChunk: ((chunk: String, isStderr: Boolean) -> Unit)? = null,
    val daemonProcessManager: com.example.aiagent.core.linux.daemon.DaemonProcessManager? = null
)

data class ToolExecutionResult(
    val success: Boolean,
    val output: String,
    val exitCode: Int? = null,
    val error: String? = null,
    val durationMs: Long = 0,
    val isTruncated: Boolean = false
) {
    companion object {
        fun success(output: String, durationMs: Long = 0, exitCode: Int = 0): ToolExecutionResult {
            return ToolExecutionResult(
                success = true,
                output = output,
                exitCode = exitCode,
                durationMs = durationMs
            )
        }

        fun failure(errorMessage: String, durationMs: Long = 0, exitCode: Int? = 1): ToolExecutionResult {
            return ToolExecutionResult(
                success = false,
                output = "Error: $errorMessage",
                exitCode = exitCode,
                error = errorMessage,
                durationMs = durationMs
            )
        }
    }
}

interface AgentTool {
    val definition: ToolDefinition
    suspend fun execute(argumentsJson: String, context: ToolExecutionContext): ToolExecutionResult
}

interface ToolRegistry {
    fun register(tool: AgentTool)
    fun getTool(name: String): AgentTool?
    fun getAllTools(): List<AgentTool>
    fun getToolDefinitionsDto(): List<ToolDefinitionDto>
}

class DefaultToolRegistry(
    initialTools: List<AgentTool> = emptyList()
) : ToolRegistry {

    private val toolsMap = mutableMapOf<String, AgentTool>()

    init {
        initialTools.forEach { register(it) }
    }

    override fun register(tool: AgentTool) {
        toolsMap[tool.definition.name] = tool
    }

    override fun getTool(name: String): AgentTool? {
        return toolsMap[name]
    }

    override fun getAllTools(): List<AgentTool> {
        return toolsMap.values.toList()
    }

    override fun getToolDefinitionsDto(): List<ToolDefinitionDto> {
        return toolsMap.values.map { it.definition.toDto() }
    }
}
