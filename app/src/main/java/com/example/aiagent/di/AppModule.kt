package com.example.aiagent.di

import androidx.room.Room
import com.example.aiagent.core.agent.context.ConservativeTokenEstimator
import com.example.aiagent.core.agent.context.ContextCompressor
import com.example.aiagent.core.agent.context.DefaultContextCompressor
import com.example.aiagent.core.agent.context.DefaultModelCapabilityRegistry
import com.example.aiagent.core.agent.context.ModelCapabilityRegistry
import com.example.aiagent.core.agent.context.TokenEstimator
import com.example.aiagent.core.agent.engine.AgentEngine
import com.example.aiagent.core.agent.engine.DefaultAgentEngine
import com.example.aiagent.core.agent.prompt.DefaultSystemPromptBuilder
import com.example.aiagent.core.agent.prompt.SystemPromptBuilder
import com.example.aiagent.core.agent.tool.DefaultToolApprovalPolicy
import com.example.aiagent.core.agent.tool.DefaultToolRegistry
import com.example.aiagent.core.agent.tool.ListFilesTool
import com.example.aiagent.core.agent.tool.ReadFileTool
import com.example.aiagent.core.agent.tool.RunCommandTool
import com.example.aiagent.core.agent.tool.SearchFilesTool
import com.example.aiagent.core.agent.tool.StopDaemonTool
import com.example.aiagent.core.agent.tool.ToolApprovalPolicy
import com.example.aiagent.core.agent.tool.ToolRegistry
import com.example.aiagent.core.agent.tool.WriteFileTool
import com.example.aiagent.core.linux.daemon.DaemonProcessManager
import com.example.aiagent.core.linux.daemon.DefaultDaemonProcessManager
import com.example.aiagent.data.agent.local.AppDatabase
import com.example.aiagent.data.agent.remote.LLMClient
import com.example.aiagent.data.agent.remote.OkHttpLLMClient
import com.example.aiagent.domain.agent.repository.AgentSessionRepository
import com.example.aiagent.domain.agent.repository.AgentSessionRepositoryImpl
import com.example.aiagent.core.workspace.DefaultStoragePermissionManager
import com.example.aiagent.core.workspace.DefaultWorkspaceSyncManager
import com.example.aiagent.core.workspace.StoragePermissionManager
import com.example.aiagent.core.workspace.WorkspaceSyncManager
import com.example.aiagent.data.workspace.repository.WorkspaceRepositoryImpl
import com.example.aiagent.domain.workspace.repository.WorkspaceRepository
import com.example.aiagent.presentation.agent.viewmodel.AgentViewModel
import com.example.aiagent.presentation.settings.viewmodel.SettingsViewModel
import com.example.aiagent.presentation.workspace.viewmodel.WorkspaceViewModel
import com.example.aiagent.data.provider.impl.CustomOpenAiProvider
import com.example.aiagent.data.provider.local.ModelRepositoryImpl
import com.example.aiagent.data.provider.local.OnboardingRepositoryImpl
import com.example.aiagent.data.provider.local.ProviderRepositoryImpl
import com.example.aiagent.data.provider.local.appDataStore
import com.example.aiagent.data.provider.registry.ProviderRegistryImpl
import com.example.aiagent.data.provider.security.SecureCredentialStorage
import com.example.aiagent.domain.provider.repository.ModelRepository
import com.example.aiagent.domain.provider.repository.OnboardingRepository
import com.example.aiagent.domain.provider.repository.ProviderRegistry
import com.example.aiagent.domain.provider.repository.ProviderRepository
import com.example.aiagent.domain.provider.usecase.DiscoverModelsUseCase
import com.example.aiagent.domain.provider.usecase.GetOnboardingStatusUseCase
import com.example.aiagent.domain.provider.usecase.SaveProviderSetupUseCase
import com.example.aiagent.domain.provider.usecase.ValidateConnectionUseCase
import com.example.aiagent.core.linux.architecture.DefaultLinuxArchitectureDetector
import com.example.aiagent.core.linux.architecture.LinuxArchitectureDetector
import com.example.aiagent.core.linux.bootstrap.DefaultLinuxBootstrapManager
import com.example.aiagent.core.linux.bootstrap.LinuxBootstrapManager
import com.example.aiagent.core.linux.environment.DefaultLinuxEnvironmentManager
import com.example.aiagent.core.linux.environment.LinuxEnvironmentManager
import com.example.aiagent.core.linux.filesystem.DefaultLinuxFilesystemManager
import com.example.aiagent.core.linux.filesystem.LinuxFilesystemManager
import com.example.aiagent.core.linux.manager.DefaultLinuxRuntimeManager
import com.example.aiagent.core.linux.manager.LinuxRuntimeManager
import com.example.aiagent.core.linux.profile.DefaultRuntimeProfileRegistry
import com.example.aiagent.core.linux.profile.RuntimeProfileRegistry
import com.example.aiagent.core.linux.proot.DefaultProotManager
import com.example.aiagent.core.linux.proot.ProotManager
import com.example.aiagent.core.linux.terminal.DefaultTerminalSessionManager
import com.example.aiagent.core.linux.terminal.TerminalSessionManager
import com.example.aiagent.core.linux.terminal.pty.DefaultPtyBridge
import com.example.aiagent.core.linux.terminal.pty.PtyBridge
import com.example.aiagent.presentation.main.MainViewModel
import com.example.aiagent.presentation.onboarding.viewmodel.OnboardingViewModel
import com.example.aiagent.presentation.terminal.viewmodel.TerminalViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import java.util.concurrent.TimeUnit

val appModule = module {
    // Coroutine Dispatchers
    single<CoroutineDispatcher>(named("IO")) { Dispatchers.IO }
    single<CoroutineDispatcher>(named("Default")) { Dispatchers.Default }
    single<CoroutineDispatcher>(named("Main")) { Dispatchers.Main }

    // JSON Serialization
    single {
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            prettyPrint = true
            encodeDefaults = true
        }
    }

    // Networking Foundation
    single {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.HEADERS // Avoid logging sensitive body/credentials
        }

        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    // Local Storage & Security
    single { SecureCredentialStorage(androidContext()) }
    single { androidContext().appDataStore }

    // Provider Implementations
    single {
        CustomOpenAiProvider(
            httpClient = get(),
            json = get(),
            ioDispatcher = get(named("IO"))
        )
    }

    // Provider Registry
    single {
        ProviderRegistryImpl(
            providers = listOf(get<CustomOpenAiProvider>())
        )
    } bind ProviderRegistry::class

    // Repositories
    single {
        ProviderRepositoryImpl(
            dataStore = get(),
            secureCredentialStorage = get()
        )
    } bind ProviderRepository::class

    single {
        ModelRepositoryImpl(
            dataStore = get(),
            json = get()
        )
    } bind ModelRepository::class

    single {
        OnboardingRepositoryImpl(
            dataStore = get()
        )
    } bind OnboardingRepository::class

    // Use Cases
    factory { ValidateConnectionUseCase(get()) }
    factory { DiscoverModelsUseCase(get()) }
    factory { SaveProviderSetupUseCase(get(), get(), get()) }
    factory { GetOnboardingStatusUseCase(get()) }

    // ViewModels
    viewModel {
        OnboardingViewModel(
            validateConnectionUseCase = get(),
            discoverModelsUseCase = get(),
            saveProviderSetupUseCase = get(),
            linuxRuntimeManager = get(),
            storagePermissionManager = get()
        )
    }

    viewModel {
        MainViewModel(
            getOnboardingStatusUseCase = get(),
            providerRepository = get(),
            modelRepository = get(),
            onboardingRepository = get()
        )
    }

    // Storage Permission & Workspace Infrastructure
    single<StoragePermissionManager> { DefaultStoragePermissionManager(androidContext()) }
    single<WorkspaceSyncManager> { DefaultWorkspaceSyncManager() }

    // Linux Runtime Infrastructure
    single<LinuxArchitectureDetector> { DefaultLinuxArchitectureDetector() }
    single<RuntimeProfileRegistry> { DefaultRuntimeProfileRegistry() }
    single<LinuxFilesystemManager> { DefaultLinuxFilesystemManager(androidContext()) }
    single<LinuxEnvironmentManager> { DefaultLinuxEnvironmentManager() }
    single<ProotManager> {
        DefaultProotManager(
            filesystemManager = get(),
            environmentManager = get(),
            storagePermissionManager = get()
        )
    }
    single<PtyBridge> { DefaultPtyBridge() }
    single<TerminalSessionManager> { DefaultTerminalSessionManager(get(), get()) }
    single<LinuxBootstrapManager> { DefaultLinuxBootstrapManager(get(), get(), get(), get()) }
    single<LinuxRuntimeManager> { DefaultLinuxRuntimeManager(get(), get(), get(), get()) }

    viewModel {
        TerminalViewModel(
            runtimeManager = get(),
            workspaceRepository = get(),
            filesystemManager = get(),
            workspaceSyncManager = get()
        )
    }

    // Agent Persistence & Database
    single {
        Room.databaseBuilder(
            androidContext(),
            AppDatabase::class.java,
            "ai_agent_database"
        ).fallbackToDestructiveMigration().build()
    }
    single { get<AppDatabase>().agentDao() }
    single<AgentSessionRepository> {
        AgentSessionRepositoryImpl(
            agentDao = get(),
            json = get()
        )
    }
    single<WorkspaceRepository> {
        WorkspaceRepositoryImpl(
            agentDao = get(),
            storagePermissionManager = get()
        )
    }

    viewModel {
        WorkspaceViewModel(
            workspaceRepository = get(),
            sessionRepository = get(),
            storagePermissionManager = get(),
            providerRepository = get(),
            modelRepository = get()
        )
    }

    // LLM Communication & Streaming
    single<LLMClient> {
        OkHttpLLMClient(
            httpClient = get(),
            json = get(),
            ioDispatcher = get(named("IO"))
        )
    }

    // Context & Capability Management
    single<ModelCapabilityRegistry> { DefaultModelCapabilityRegistry() }
    single<TokenEstimator> { ConservativeTokenEstimator() }
    single<ContextCompressor> { DefaultContextCompressor(llmClient = get()) }

    // Tool System & Linux Integration
    single<DaemonProcessManager> { DefaultDaemonProcessManager() }
    single<ToolApprovalPolicy> { DefaultToolApprovalPolicy(json = get()) }
    single { RunCommandTool(json = get()) }
    single { ReadFileTool(json = get()) }
    single { WriteFileTool(json = get()) }
    single { ListFilesTool(json = get()) }
    single { SearchFilesTool(json = get()) }
    single { StopDaemonTool(json = get()) }
    single<ToolRegistry> {
        DefaultToolRegistry(
            listOf(
                get<RunCommandTool>(),
                get<ReadFileTool>(),
                get<WriteFileTool>(),
                get<ListFilesTool>(),
                get<SearchFilesTool>(),
                get<StopDaemonTool>()
            )
        )
    }

    // Agent System Prompt & Engine
    single<SystemPromptBuilder> { DefaultSystemPromptBuilder() }
    single<AgentEngine> {
        DefaultAgentEngine(
            llmClient = get(),
            toolRegistry = get(),
            toolApprovalPolicy = get(),
            systemPromptBuilder = get(),
            contextCompressor = get(),
            modelCapabilityRegistry = get(),
            tokenEstimator = get(),
            sessionRepository = get(),
            runtimeManager = get(),
            filesystemManager = get(),
            prootManager = get(),
            architectureDetector = get(),
            workspaceSyncManager = get(),
            daemonProcessManager = get()
        )
    }

    viewModel {
        AgentViewModel(
            agentEngine = get(),
            sessionRepository = get(),
            workspaceRepository = get(),
            providerRepository = get(),
            modelRepository = get(),
            json = get()
        )
    }

    viewModel {
        SettingsViewModel(
            providerRepository = get(),
            modelRepository = get(),
            onboardingRepository = get(),
            linuxRuntimeManager = get(),
            storagePermissionManager = get()
        )
    }
}
