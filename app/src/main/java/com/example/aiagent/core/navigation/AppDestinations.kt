package com.example.aiagent.core.navigation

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
    data object Terminal : AppRoute

    @Serializable
    data class Agent(val sessionId: String? = null) : AppRoute
}
