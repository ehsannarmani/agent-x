package io.github.ehsannarmani.agentx.core.common

/**
 * Standard Result wrapper for unidirectional data operations.
 */
sealed interface AppResult<out T> {
    data class Success<out T>(val data: T) : AppResult<T>
    data class Error(val exception: Throwable, val message: String? = exception.message) : AppResult<Nothing>
    data object Loading : AppResult<Nothing>
}
