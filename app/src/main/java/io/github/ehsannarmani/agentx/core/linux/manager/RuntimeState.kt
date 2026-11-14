package io.github.ehsannarmani.agentx.core.linux.manager

import io.github.ehsannarmani.agentx.core.linux.architecture.AndroidAbi
import io.github.ehsannarmani.agentx.core.linux.bootstrap.BootstrapState
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile

sealed interface RuntimeState {
    data object Uninitialized : RuntimeState
    data class CheckingCompatibility(val abis: List<AndroidAbi>) : RuntimeState
    data class Bootstrapping(val state: BootstrapState) : RuntimeState
    data class Ready(val profile: RuntimeProfile) : RuntimeState
    data class Error(val message: String, val canRetry: Boolean = true) : RuntimeState
    data class UnsupportedDevice(val supportedAbis: List<AndroidAbi>) : RuntimeState
}
