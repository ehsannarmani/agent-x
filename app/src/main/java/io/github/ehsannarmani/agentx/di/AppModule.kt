package io.github.ehsannarmani.agentx.di

import androidx.room.Room
import io.github.ehsannarmani.agentx.core.agent.context.ConservativeTokenEstimator
import io.github.ehsannarmani.agentx.core.agent.context.ContextCompressor
import io.github.ehsannarmani.agentx.core.agent.context.DefaultContextCompressor
import io.github.ehsannarmani.agentx.core.agent.context.DefaultModelCapabilityRegistry
import io.github.ehsannarmani.agentx.core.agent.context.ModelCapabilityRegistry
import io.github.ehsannarmani.agentx.core.agent.context.TokenEstimator
import io.github.ehsannarmani.agentx.core.agent.engine.AgentEngine
import io.github.ehsannarmani.agentx.core.agent.engine.DefaultAgentEngine
import io.github.ehsannarmani.agentx.core.agent.prompt.DefaultSystemPromptBuilder
import io.github.ehsannarmani.agentx.core.agent.prompt.SystemPromptBuilder
import io.github.ehsannarmani.agentx.core.agent.tool.DefaultToolApprovalPolicy
import io.github.ehsannarmani.agentx.core.agent.tool.DefaultToolRegistry
import io.github.ehsannarmani.agentx.core.agent.tool.ListFilesTool
import io.github.ehsannarmani.agentx.core.agent.tool.OpenFileTool
import io.github.ehsannarmani.agentx.core.agent.tool.OpenUrlTool
import io.github.ehsannarmani.agentx.core.agent.tool.ReadFileTool
import io.github.ehsannarmani.agentx.core.agent.tool.RunCommandTool
import io.github.ehsannarmani.agentx.core.agent.tool.SearchFilesTool
import io.github.ehsannarmani.agentx.core.agent.tool.StopDaemonTool
import io.github.ehsannarmani.agentx.core.agent.tool.ToolApprovalPolicy
import io.github.ehsannarmani.agentx.core.agent.tool.ToolRegistry
import io.github.ehsannarmani.agentx.core.agent.tool.WriteFileTool
import io.github.ehsannarmani.agentx.core.linux.daemon.DaemonProcessManager
import io.github.ehsannarmani.agentx.core.linux.daemon.DefaultDaemonProcessManager
import io.github.ehsannarmani.agentx.core.notification.AgentNotificationManager
import io.github.ehsannarmani.agentx.data.agent.local.AppDatabase
import io.github.ehsannarmani.agentx.data.agent.remote.LLMClient
import io.github.ehsannarmani.agentx.data.agent.remote.OkHttpLLMClient
import io.github.ehsannarmani.agentx.domain.agent.repository.AgentSessionRepository
import io.github.ehsannarmani.agentx.domain.agent.repository.AgentSessionRepositoryImpl
import io.github.ehsannarmani.agentx.core.workspace.DefaultStoragePermissionManager
import io.github.ehsannarmani.agentx.core.workspace.DefaultWorkspaceSyncManager
import io.github.ehsannarmani.agentx.core.workspace.StoragePermissionManager
import io.github.ehsannarmani.agentx.core.workspace.WorkspaceSyncManager
import io.github.ehsannarmani.agentx.data.workspace.repository.WorkspaceRepositoryImpl
import io.github.ehsannarmani.agentx.domain.workspace.repository.WorkspaceRepository
import io.github.ehsannarmani.agentx.presentation.agent.viewmodel.AgentViewModel
import io.github.ehsannarmani.agentx.presentation.settings.viewmodel.SettingsViewModel
import io.github.ehsannarmani.agentx.presentation.workspace.viewmodel.WorkspaceViewModel
import io.github.ehsannarmani.agentx.data.provider.impl.CustomOpenAiProvider
import io.github.ehsannarmani.agentx.data.provider.local.ModelRepositoryImpl
import io.github.ehsannarmani.agentx.data.provider.local.OnboardingRepositoryImpl
import io.github.ehsannarmani.agentx.data.provider.local.ProviderRepositoryImpl
import io.github.ehsannarmani.agentx.data.provider.local.appDataStore
import io.github.ehsannarmani.agentx.data.provider.registry.ProviderRegistryImpl
import io.github.ehsannarmani.agentx.data.provider.security.SecureCredentialStorage
import io.github.ehsannarmani.agentx.domain.provider.repository.ModelRepository
import io.github.ehsannarmani.agentx.domain.provider.repository.OnboardingRepository
import io.github.ehsannarmani.agentx.domain.provider.repository.ProviderRegistry
import io.github.ehsannarmani.agentx.domain.provider.repository.ProviderRepository
import io.github.ehsannarmani.agentx.domain.provider.usecase.DiscoverModelsUseCase
import io.github.ehsannarmani.agentx.domain.provider.usecase.GetOnboardingStatusUseCase
import io.github.ehsannarmani.agentx.domain.provider.usecase.SaveProviderSetupUseCase
import io.github.ehsannarmani.agentx.domain.provider.usecase.ValidateConnectionUseCase
import io.github.ehsannarmani.agentx.core.linux.architecture.DefaultLinuxArchitectureDetector
import io.github.ehsannarmani.agentx.core.linux.architecture.LinuxArchitectureDetector
import io.github.ehsannarmani.agentx.core.linux.bootstrap.DefaultLinuxBootstrapManager
import io.github.ehsannarmani.agentx.core.linux.bootstrap.LinuxBootstrapManager
import io.github.ehsannarmani.agentx.core.linux.environment.DefaultLinuxEnvironmentManager
import io.github.ehsannarmani.agentx.core.linux.environment.LinuxEnvironmentManager
import io.github.ehsannarmani.agentx.core.linux.filesystem.DefaultLinuxFilesystemManager
import io.github.ehsannarmani.agentx.core.linux.filesystem.LinuxFilesystemManager
import io.github.ehsannarmani.agentx.core.linux.manager.DefaultLinuxRuntimeManager
import io.github.ehsannarmani.agentx.core.linux.manager.LinuxRuntimeManager
import io.github.ehsannarmani.agentx.core.linux.profile.DefaultRuntimeProfileRegistry
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfileRegistry
import io.github.ehsannarmani.agentx.core.linux.proot.DefaultProotManager
import io.github.ehsannarmani.agentx.core.linux.proot.ProotManager
import io.github.ehsannarmani.agentx.core.linux.terminal.DefaultTerminalSessionManager
import io.github.ehsannarmani.agentx.core.linux.terminal.TerminalSessionManager
import io.github.ehsannarmani.agentx.core.linux.terminal.pty.DefaultPtyBridge
import io.github.ehsannarmani.agentx.core.linux.terminal.pty.PtyBridge
import io.github.ehsannarmani.agentx.presentation.main.MainViewModel
import io.github.ehsannarmani.agentx.presentation.onboarding.viewmodel.OnboardingViewModel
import io.github.ehsannarmani.agentx.presentation.terminal.viewmodel.TerminalViewModel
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
            explicitNulls = false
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
    single { AgentNotificationManager(androidContext()) }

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
            storagePermissionManager = get(),
            notificationManager = get()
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
    single<ModelCapabilityRegistry> { DefaultModelCapabilityRegistry(modelRepository = get(), providerRepository = get()) }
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
    single { OpenFileTool(context = androidContext(), json = get()) }
    single { OpenUrlTool(context = androidContext(), json = get()) }
    single<ToolRegistry> {
        DefaultToolRegistry(
            listOf(
                get<RunCommandTool>(),
                get<ReadFileTool>(),
                get<WriteFileTool>(),
                get<ListFilesTool>(),
                get<SearchFilesTool>(),
                get<StopDaemonTool>(),
                get<OpenFileTool>(),
                get<OpenUrlTool>()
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
            json = get(),
            llmClient = get(),
            context = androidContext()
        )
    }

    viewModel {
        SettingsViewModel(
            providerRepository = get(),
            modelRepository = get(),
            onboardingRepository = get(),
            linuxRuntimeManager = get(),
            storagePermissionManager = get(),
            validateConnectionUseCase = get(),
            discoverModelsUseCase = get(),
            notificationManager = get(),
            modelCapabilityRegistry = get()
        )
    }
}
