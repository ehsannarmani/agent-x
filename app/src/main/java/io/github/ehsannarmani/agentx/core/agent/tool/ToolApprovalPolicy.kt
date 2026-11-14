package io.github.ehsannarmani.agentx.core.agent.tool

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

interface ToolApprovalPolicy {
    fun requiresApproval(toolName: String, argumentsJson: String): Boolean
    fun describeApprovalReason(toolName: String, argumentsJson: String): String?
}

class DefaultToolApprovalPolicy(
    private val json: Json
) : ToolApprovalPolicy {

    private val dangerousPatterns = listOf(
        Regex("""\brm\s+.*(-[a-zA-Z]*[rR][a-zA-Z]*\s+-[a-zA-Z]*[fF][a-zA-Z]*|-[a-zA-Z]*[rR][fF][a-zA-Z]*|-[a-zA-Z]*[fF][rR][a-zA-Z]*)"""),
        Regex("""\b(mkfs|fdisk|parted|dd\s+if=)"""),
        Regex("""\bchmod\s+-[rR]\s+([07]{3,4})\s+/"""),
        Regex("""\b(shutdown|reboot|poweroff|init\s+0)\b"""),
        Regex("""\bapt\s+(purge|autoremove)\s+"""),
        Regex("""(cat|echo|printf|tee)\s+.*>\s*/etc/(passwd|shadow|sudoers)"""),
        Regex(""":\(\)\s*\{\s*:\|:&\s*\};:""")
    )

    override fun requiresApproval(toolName: String, argumentsJson: String): Boolean {
        if (toolName != "run_command" && toolName != "write_file") {
            return false
        }

        return try {
            val rootObj = json.parseToJsonElement(argumentsJson).jsonObject
            if (toolName == "run_command") {
                val command = rootObj["command"]?.jsonPrimitive?.content ?: ""
                dangerousPatterns.any { it.containsMatchIn(command) }
            } else if (toolName == "write_file") {
                val path = rootObj["path"]?.jsonPrimitive?.content ?: ""
                val normalized = path.replace('\\', '/')
                normalized.startsWith("/etc/") || normalized.startsWith("/boot/") || normalized.startsWith("/bin/")
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    override fun describeApprovalReason(toolName: String, argumentsJson: String): String? {
        if (!requiresApproval(toolName, argumentsJson)) return null

        return try {
            val rootObj = json.parseToJsonElement(argumentsJson).jsonObject
            if (toolName == "run_command") {
                val command = rootObj["command"]?.jsonPrimitive?.content ?: ""
                when {
                    command.contains("rm") && (command.contains("-r") || command.contains("-R")) ->
                        "Dangerous shell operation: recursive forced deletion ('$command')"
                    command.contains("mkfs") || command.contains("dd ") ->
                        "Destructive block device or formatting operation: '$command'"
                    command.contains("> /etc/") || command.contains(">/etc/") ->
                        "Dangerous redirection into critical system credentials: '$command'"
                    else ->
                        "Potentially destructive system command detected: '$command'"
                }
            } else if (toolName == "write_file") {
                val path = rootObj["path"]?.jsonPrimitive?.content ?: ""
                "Direct write to critical system directory: '$path'"
            } else {
                "High-impact operation requires user confirmation."
            }
        } catch (_: Exception) {
            "High-impact operation requires user confirmation."
        }
    }
}
