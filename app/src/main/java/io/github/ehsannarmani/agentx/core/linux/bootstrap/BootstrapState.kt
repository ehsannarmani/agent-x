package io.github.ehsannarmani.agentx.core.linux.bootstrap

import io.github.ehsannarmani.agentx.core.linux.architecture.AndroidAbi
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile

sealed interface BootstrapState {
    data object Idle : BootstrapState

    data class CheckingCompatibility(val profile: RuntimeProfile) : BootstrapState

    data class Downloading(
        val artifactName: String,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val percent: Float,
        val speedBytesPerSec: Long = 0L
    ) : BootstrapState

    data class VerifyingChecksum(val artifactName: String) : BootstrapState

    data class Extracting(val currentEntry: String, val percent: Float) : BootstrapState

    data class ConfiguringFilesystem(val stepDescription: String) : BootstrapState

    data object VerifyingRuntime : BootstrapState

    data class Completed(val profile: RuntimeProfile) : BootstrapState

    data class Failed(
        val message: String,
        val error: Throwable? = null,
        val canRetry: Boolean = true
    ) : BootstrapState

    data class UnsupportedArchitecture(val supportedAbis: List<AndroidAbi>) : BootstrapState
}
