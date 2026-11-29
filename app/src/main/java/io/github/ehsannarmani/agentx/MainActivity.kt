package io.github.ehsannarmani.agentx

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.ehsannarmani.agentx.core.designsystem.components.status.LoadingIndicator
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.core.navigation.AppRoute
import io.github.ehsannarmani.agentx.presentation.agent.model.AgentIntent
import io.github.ehsannarmani.agentx.presentation.agent.screens.AgentScreen
import io.github.ehsannarmani.agentx.presentation.agent.viewmodel.AgentViewModel
import io.github.ehsannarmani.agentx.presentation.main.MainViewModel
import io.github.ehsannarmani.agentx.presentation.onboarding.model.OnboardingEffect
import io.github.ehsannarmani.agentx.presentation.onboarding.screens.OnboardingScreen
import io.github.ehsannarmani.agentx.presentation.onboarding.viewmodel.OnboardingViewModel
import io.github.ehsannarmani.agentx.presentation.settings.screens.SettingsScreen
import io.github.ehsannarmani.agentx.presentation.settings.viewmodel.SettingsViewModel
import io.github.ehsannarmani.agentx.presentation.terminal.screens.TerminalScreen
import io.github.ehsannarmani.agentx.presentation.terminal.viewmodel.TerminalViewModel
import io.github.ehsannarmani.agentx.presentation.workspace.model.WorkspaceEffect
import io.github.ehsannarmani.agentx.presentation.workspace.model.WorkspaceIntent
import io.github.ehsannarmani.agentx.presentation.workspace.screens.WorkspaceListScreen
import io.github.ehsannarmani.agentx.presentation.workspace.viewmodel.WorkspaceViewModel
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            AppTheme {
                val mainViewModel: MainViewModel = koinViewModel()
                val isOnboardingCompleted by mainViewModel.isOnboardingCompleted.collectAsStateWithLifecycle()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AppTheme.colors.background)
                        .systemBarsPadding()
                ) {
                    when (val isCompleted = isOnboardingCompleted) {
                        null -> {
                            // Startup state loading from DataStore
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                LoadingIndicator()
                            }
                        }

                        else -> {
                            val navController = rememberNavController()

                            NavHost(
                                navController = navController,
                                startDestination = if (isCompleted) AppRoute.Workspaces else AppRoute.Onboarding,
                                modifier = Modifier.fillMaxSize()
                            ) {
                            composable<AppRoute.Onboarding> {
                                val onboardingViewModel: OnboardingViewModel = koinViewModel()
                                val state by onboardingViewModel.uiState.collectAsStateWithLifecycle()
                                val context = androidx.compose.ui.platform.LocalContext.current

                                androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
                                    onboardingViewModel.refreshStoragePermission()
                                    onboardingViewModel.refreshNotificationPermission()
                                    onPauseOrDispose { }
                                }

                                LaunchedEffect(Unit) {
                                    onboardingViewModel.effect.collect { effect ->
                                        when (effect) {
                                            is OnboardingEffect.NavigateToMain -> {
                                                navController.navigate(AppRoute.Workspaces) {
                                                    popUpTo(AppRoute.Onboarding) { inclusive = true }
                                                }
                                            }
                                            is OnboardingEffect.NavigateToPermissionSettings -> {
                                                context.startActivity(effect.intent)
                                            }
                                            is OnboardingEffect.ShowToast -> {
                                                android.widget.Toast.makeText(context, effect.message, android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }

                                OnboardingScreen(
                                    state = state,
                                    onIntent = onboardingViewModel::handleIntent
                                )
                            }

                            composable<AppRoute.Workspaces> {
                                val workspaceViewModel: WorkspaceViewModel = koinViewModel()
                                val workspaceState by workspaceViewModel.uiState.collectAsStateWithLifecycle()
                                val context = androidx.compose.ui.platform.LocalContext.current

                                androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
                                    workspaceViewModel.handleIntent(WorkspaceIntent.CheckPermission)
                                    onPauseOrDispose { }
                                }

                                LaunchedEffect(Unit) {
                                    workspaceViewModel.effect.collect { effect ->
                                        when (effect) {
                                            is WorkspaceEffect.NavigateToPermissionSettings -> {
                                                context.startActivity(effect.intent)
                                            }
                                            is WorkspaceEffect.NavigateToConversation -> {
                                                navController.navigate(AppRoute.Agent(effect.workspaceId, effect.sessionId))
                                            }
                                            is WorkspaceEffect.NavigateToTerminal -> {
                                                navController.navigate(AppRoute.Terminal(effect.workspaceId, effect.workingDirectory))
                                            }
                                            is WorkspaceEffect.ShowToast -> {
                                                android.widget.Toast.makeText(context, effect.message, android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }

                                WorkspaceListScreen(
                                    state = workspaceState,
                                    onIntent = workspaceViewModel::handleIntent,
                                    onOpenWorkspace = { wsId ->
                                        navController.navigate(AppRoute.Agent(workspaceId = wsId))
                                    },
                                    onOpenSettings = {
                                        navController.navigate(AppRoute.Settings)
                                    }
                                )
                            }

                            composable<AppRoute.Agent> { backStackEntry ->
                                val route = backStackEntry.toRoute<AppRoute.Agent>()
                                val agentViewModel: AgentViewModel = koinViewModel()
                                val agentState by agentViewModel.uiState.collectAsStateWithLifecycle()

                                LaunchedEffect(route.workspaceId, route.sessionId) {
                                    agentViewModel.handleIntent(AgentIntent.InitWorkspace(route.workspaceId, route.sessionId))
                                }

                                AgentScreen(
                                    state = agentState,
                                    onIntent = agentViewModel::handleIntent,
                                    onNavigateBack = { navController.popBackStack() },
                                    onOpenTerminal = { wsId, workDir ->
                                        navController.navigate(AppRoute.Terminal(wsId, workDir))
                                    },
                                    effectFlow = agentViewModel.effect
                                )
                            }

                            composable<AppRoute.Terminal> { backStackEntry ->
                                val route = backStackEntry.toRoute<AppRoute.Terminal>()
                                val terminalViewModel: TerminalViewModel = koinViewModel()
                                val terminalState by terminalViewModel.uiState.collectAsStateWithLifecycle()

                                LaunchedEffect(route.workspaceId, route.workingDirectory) {
                                    terminalViewModel.handleIntent(
                                        io.github.ehsannarmani.agentx.presentation.terminal.model.TerminalIntent.InitSession(
                                            workspaceId = route.workspaceId,
                                            workingDirectory = route.workingDirectory
                                        )
                                    )
                                }

                                TerminalScreen(
                                    state = terminalState,
                                    onIntent = terminalViewModel::handleIntent,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable<AppRoute.Settings> {
                                val settingsViewModel: SettingsViewModel = koinViewModel()
                                val providerConfig by settingsViewModel.activeProviderConfig.collectAsStateWithLifecycle()
                                val activeApiKey by settingsViewModel.activeApiKey.collectAsStateWithLifecycle()
                                val configuredModels by settingsViewModel.configuredModels.collectAsStateWithLifecycle()
                                val linuxRuntimeState by settingsViewModel.linuxRuntimeState.collectAsStateWithLifecycle()
                                val hasStoragePermission by settingsViewModel.hasStoragePermission.collectAsStateWithLifecycle()
                                val hasNotificationPermission by settingsViewModel.hasNotificationPermission.collectAsStateWithLifecycle()
                                val context = androidx.compose.ui.platform.LocalContext.current

                                androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
                                    settingsViewModel.refreshPermission()
                                    onPauseOrDispose { }
                                }

                                SettingsScreen(
                                    providerConfig = providerConfig,
                                    currentApiKey = activeApiKey,
                                    configuredModels = configuredModels,
                                    linuxRuntimeState = linuxRuntimeState,
                                    hasStoragePermission = hasStoragePermission,
                                    hasNotificationPermission = hasNotificationPermission,
                                    onUpdateProviderConnection = { url, key, callback ->
                                        settingsViewModel.updateProviderConnection(url, key, callback)
                                    },
                                    onTestConnection = { url, key ->
                                        settingsViewModel.testConnection(url, key)
                                    },
                                    onDiscoverModels = { url, key ->
                                        settingsViewModel.discoverModels(url, key)
                                    },
                                    onAddCustomModel = { modelId, contextWindow, callback ->
                                        settingsViewModel.addCustomModel(modelId, contextWindow, callback)
                                    },
                                    onUpdateModelContextWindow = { modelId, contextWindow ->
                                        settingsViewModel.updateModelContextWindow(modelId, contextWindow)
                                    },
                                    onRemoveModel = { modelId ->
                                        settingsViewModel.removeModel(modelId)
                                    },
                                    onSaveModels = { models, callback ->
                                        settingsViewModel.saveConfiguredModels(models, callback)
                                    },
                                    onReinstallRuntime = {
                                        settingsViewModel.reinstallLinuxRuntime()
                                    },
                                    onOpenStorageSettings = {
                                        val intent = settingsViewModel.getStoragePermissionIntent()
                                        if (intent != null) {
                                            context.startActivity(intent)
                                        }
                                    },
                                    onOpenNotificationSettings = {
                                        val intent = settingsViewModel.getNotificationSettingsIntent()
                                        if (intent != null) {
                                            context.startActivity(intent)
                                        }
                                    },
                                    onUpdateNotificationPermission = { isGranted ->
                                        settingsViewModel.updateNotificationPermission(isGranted)
                                    },
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
}
