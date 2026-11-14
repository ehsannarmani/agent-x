package io.github.ehsannarmani.agentx.core.linux.manager

import io.github.ehsannarmani.agentx.core.linux.architecture.LinuxArchitectureDetector
import io.github.ehsannarmani.agentx.core.linux.bootstrap.BootstrapState
import io.github.ehsannarmani.agentx.core.linux.bootstrap.LinuxBootstrapManager
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfileRegistry
import io.github.ehsannarmani.agentx.core.linux.terminal.TerminalSession
import io.github.ehsannarmani.agentx.core.linux.terminal.TerminalSessionManager
import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

interface LinuxRuntimeManager {
    val runtimeState: StateFlow<RuntimeState>
    val sessionManager: TerminalSessionManager

    fun refreshState()
    suspend fun startInstallation(forceReinstall: Boolean = false)
    fun cancelInstallation()
    fun getActiveProfile(): RuntimeProfile?
    fun launchTerminalSession(
        workspace: Workspace? = null,
        workingDirectory: String? = null
    ): TerminalSession
}

class DefaultLinuxRuntimeManager(
    private val architectureDetector: LinuxArchitectureDetector,
    private val profileRegistry: RuntimeProfileRegistry,
    private val bootstrapManager: LinuxBootstrapManager,
    override val sessionManager: TerminalSessionManager
) : LinuxRuntimeManager {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val _runtimeState = MutableStateFlow<RuntimeState>(RuntimeState.Uninitialized)
    override val runtimeState: StateFlow<RuntimeState> = _runtimeState.asStateFlow()

    init {
        scope.launch {
            bootstrapManager.state.collect { bState ->
                when (bState) {
                    is BootstrapState.Idle -> {
                        refreshState()
                    }
                    is BootstrapState.CheckingCompatibility -> {
                        _runtimeState.value = RuntimeState.Bootstrapping(bState)
                    }
                    is BootstrapState.Downloading,
                    is BootstrapState.VerifyingChecksum,
                    is BootstrapState.Extracting,
                    is BootstrapState.ConfiguringFilesystem,
                    is BootstrapState.VerifyingRuntime -> {
                        _runtimeState.value = RuntimeState.Bootstrapping(bState)
                    }
                    is BootstrapState.Completed -> {
                        _runtimeState.value = RuntimeState.Ready(bState.profile)
                    }
                    is BootstrapState.Failed -> {
                        _runtimeState.value = RuntimeState.Error(bState.message, bState.canRetry)
                    }
                    is BootstrapState.UnsupportedArchitecture -> {
                        _runtimeState.value = RuntimeState.UnsupportedDevice(bState.supportedAbis)
                    }
                }
            }
        }
        refreshState()
    }

    override fun refreshState() {
        val supportedAbis = architectureDetector.getSupportedAbis()
        val profile = profileRegistry.resolveCompatibleProfile(supportedAbis)

        if (profile == null) {
            _runtimeState.value = RuntimeState.UnsupportedDevice(supportedAbis)
            return
        }

        if (bootstrapManager.isEnvironmentReady()) {
            _runtimeState.value = RuntimeState.Ready(profile)
        } else {
            _runtimeState.value = RuntimeState.Uninitialized
        }
    }

    override suspend fun startInstallation(forceReinstall: Boolean) {
        bootstrapManager.startBootstrap(forceReinstall)
    }

    override fun cancelInstallation() {
        bootstrapManager.cancelBootstrap()
        refreshState()
    }

    override fun getActiveProfile(): RuntimeProfile? {
        val supportedAbis = architectureDetector.getSupportedAbis()
        return profileRegistry.resolveCompatibleProfile(supportedAbis)
    }

    override fun launchTerminalSession(
        workspace: Workspace?,
        workingDirectory: String?
    ): TerminalSession {
        val profile = getActiveProfile()
            ?: throw IllegalStateException("Cannot launch terminal: no compatible runtime profile available")
        return sessionManager.startSession(
            profile = profile,
            workspace = workspace,
            workingDirectory = workingDirectory
        )
    }
}
