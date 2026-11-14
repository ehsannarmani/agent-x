package com.example.aiagent.domain.workspace.model

data class Workspace(
    val id: String,
    val name: String,
    val hostPath: String,
    val guestPath: String = "/root/workspaces/$id",
    val createdAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = System.currentTimeMillis(),
    val existsOnHost: Boolean = true
)
