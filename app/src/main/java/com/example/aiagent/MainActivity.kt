package com.example.aiagent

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
import com.example.aiagent.core.designsystem.components.status.LoadingIndicator
import com.example.aiagent.core.designsystem.theme.AppTheme
import com.example.aiagent.core.navigation.AppRoute
import com.example.aiagent.presentation.agent.model.AgentIntent
import com.example.aiagent.presentation.agent.screens.AgentScreen
import com.example.aiagent.presentation.agent.viewmodel.AgentViewModel
import com.example.aiagent.presentation.main.MainViewModel
import com.example.aiagent.presentation.onboarding.model.OnboardingEffect
import com.example.aiagent.presentation.onboarding.screens.OnboardingScreen
import com.example.aiagent.presentation.onboarding.viewmodel.OnboardingViewModel
import com.example.aiagent.presentation.settings.screens.SettingsScreen
import com.example.aiagent.presentation.settings.viewmodel.SettingsViewModel
import com.example.aiagent.presentation.terminal.screens.TerminalScreen
import com.example.aiagent.presentation.terminal.viewmodel.TerminalViewModel
import com.example.aiagent.presentation.workspace.model.WorkspaceEffect
import com.example.aiagent.presentation.workspace.model.WorkspaceIntent
import com.example.aiagent.presentation.workspace.screens.WorkspaceListScreen
import com.example.aiagent.presentation.workspace.viewmodel.WorkspaceViewModel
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
                                        com.example.aiagent.presentation.terminal.model.TerminalIntent.InitSession(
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
                                val configuredModels by settingsViewModel.configuredModels.collectAsStateWithLifecycle()
                                val linuxRuntimeState by settingsViewModel.linuxRuntimeState.collectAsStateWithLifecycle()
                                val hasStoragePermission by settingsViewModel.hasStoragePermission.collectAsStateWithLifecycle()
                                val context = androidx.compose.ui.platform.LocalContext.current

                                androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
                                    settingsViewModel.refreshPermission()
                                    onPauseOrDispose { }
                                }

                                SettingsScreen(
                                    providerConfig = providerConfig,
                                    configuredModels = configuredModels,
                                    linuxRuntimeState = linuxRuntimeState,
                                    hasStoragePermission = hasStoragePermission,
                                    onReconfigureProvider = {
                                        settingsViewModel.resetOnboarding {
                                            navController.navigate(AppRoute.Onboarding) {
                                                popUpTo(0) { inclusive = true }
                                            }
                                        }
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
