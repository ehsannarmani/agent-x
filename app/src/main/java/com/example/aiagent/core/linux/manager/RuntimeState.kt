package com.example.aiagent.core.linux.manager

import com.example.aiagent.core.linux.architecture.AndroidAbi
import com.example.aiagent.core.linux.bootstrap.BootstrapState
import com.example.aiagent.core.linux.profile.RuntimeProfile

sealed interface RuntimeState {
    data object Uninitialized : RuntimeState
    data class CheckingCompatibility(val abis: List<AndroidAbi>) : RuntimeState
    data class Bootstrapping(val state: BootstrapState) : RuntimeState
    data class Ready(val profile: RuntimeProfile) : RuntimeState
    data class Error(val message: String, val canRetry: Boolean = true) : RuntimeState
    data class UnsupportedDevice(val supportedAbis: List<AndroidAbi>) : RuntimeState
}
