package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.agent.tool.DefaultToolApprovalPolicy
import kotlinx.serialization.json.Json
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolApprovalPolicyTest {

    private val policy = DefaultToolApprovalPolicy(Json { ignoreUnknownKeys = true })

    @Test
    fun requiresApproval_detectsDangerousShellCommands() {
        // High-risk recursive deletion
        assertTrue(policy.requiresApproval("run_command", "{\"command\": \"rm -rf /root/test\"}"))
        assertTrue(policy.requiresApproval("run_command", "{\"command\": \"rm -r -f /var\"}"))

        // Disk formatting and block devices
        assertTrue(policy.requiresApproval("run_command", "{\"command\": \"mkfs.ext4 /dev/loop0\"}"))
        assertTrue(policy.requiresApproval("run_command", "{\"command\": \"dd if=/dev/zero of=/dev/sda\"}"))

        // Fork bombs
        assertTrue(policy.requiresApproval("run_command", "{\"command\": \":(){ :|:& };:\"}"))

        // System redirection
        assertTrue(policy.requiresApproval("run_command", "{\"command\": \"echo evil > /etc/passwd\"}"))
    }

    @Test
    fun requiresApproval_detectsSensitiveFileWrites() {
        assertTrue(policy.requiresApproval("write_file", "{\"path\": \"/etc/shadow\", \"content\": \"test\"}"))
        assertTrue(policy.requiresApproval("write_file", "{\"path\": \"/etc/sudoers\", \"content\": \"root ALL=(ALL)\"}"))
    }

    @Test
    fun requiresApproval_permitsStandardDevelopmentOperations() {
        assertFalse(policy.requiresApproval("run_command", "{\"command\": \"ls -la /root\"}"))
        assertFalse(policy.requiresApproval("run_command", "{\"command\": \"pwd\"}"))
        assertFalse(policy.requiresApproval("run_command", "{\"command\": \"python3 -m unittest\"}"))
        assertFalse(policy.requiresApproval("run_command", "{\"command\": \"cat /root/workspace/main.py\"}"))

        assertFalse(policy.requiresApproval("read_file", "{\"path\": \"/etc/passwd\"}"))
        assertFalse(policy.requiresApproval("write_file", "{\"path\": \"/root/workspace/main.py\", \"content\": \"print(1)\"}"))
        assertFalse(policy.requiresApproval("list_files", "{\"path\": \"/root\"}"))
        assertFalse(policy.requiresApproval("search_files", "{\"path\": \"/root\", \"pattern\": \"test\"}"))
    }

    @Test
    fun describeApprovalReason_providesHelpfulExplanations() {
        val reasonRm = policy.describeApprovalReason("run_command", "{\"command\": \"rm -rf /root\"}")
        assertNotNull(reasonRm)
        assertTrue(reasonRm!!.contains("recursive forced deletion", ignoreCase = true))

        val reasonSafe = policy.describeApprovalReason("run_command", "{\"command\": \"ls -la\"}")
        assertNull(reasonSafe)
    }
}
