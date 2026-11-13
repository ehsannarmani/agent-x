package com.example.aiagent.core.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe navigation routes for Compose Navigation 2.8+.
 */
sealed interface AppRoute {
    @Serializable
    data object Home : AppRoute

    @Serializable
    data object DesignCatalog : AppRoute
}
