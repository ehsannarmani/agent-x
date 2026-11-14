package io.github.ehsannarmani.agentx.core.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe navigation routes for Compose Navigation 2.8+.
 */
sealed interface AppRoute {
    @Serializable
    data object Onboarding : AppRoute

    @Serializable
    data object Main : AppRoute

    @Serializable
    data object DesignCatalog : AppRoute

    @Serializable
    data class Terminal(
        val workspaceId: String? = null,
        val workingDirectory: String? = null
    ) : AppRoute

    @Serializable
    data class Agent(
        val workspaceId: String? = null,
        val sessionId: String? = null
    ) : AppRoute

    @Serializable
    data object Workspaces : AppRoute

    @Serializable
    data class WorkspaceDetail(
        val workspaceId: String
    ) : AppRoute

    @Serializable
    data object Settings : AppRoute
}
