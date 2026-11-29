package io.github.ehsannarmani.agentx.core.agent.tool

import io.github.ehsannarmani.agentx.core.linux.daemon.DaemonProcessManager
import io.github.ehsannarmani.agentx.core.linux.filesystem.LinuxFilesystemManager
import io.github.ehsannarmani.agentx.core.linux.manager.LinuxRuntimeManager
import io.github.ehsannarmani.agentx.core.linux.proot.ProotManager
import io.github.ehsannarmani.agentx.data.agent.remote.FunctionDefinitionDto
import io.github.ehsannarmani.agentx.data.agent.remote.ToolDefinitionDto
import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace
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
    val runtimeManager: LinuxRuntimeManager,
    val filesystemManager: LinuxFilesystemManager,
    val prootManager: ProotManager,
    val workspace: Workspace? = null,
    val onOutputChunk: ((chunk: String, isStderr: Boolean) -> Unit)? = null,
    val daemonProcessManager: DaemonProcessManager? = null,
    val onRegisterCancelCallback: ((() -> Unit) -> Unit)? = null
)

data class ToolExecutionResult(
    val success: Boolean,
    val output: String,
    val exitCode: Int? = null,
    val error: String? = null,
    val durationMs: Long = 0,
    val isTruncated: Boolean = false,
    val linesAdded: Int? = null,
    val linesDeleted: Int? = null,
    val diffContent: String? = null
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
