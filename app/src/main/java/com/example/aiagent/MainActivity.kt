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
import com.example.aiagent.core.designsystem.preview.DesignSystemCatalog
import com.example.aiagent.core.designsystem.theme.AppTheme
import com.example.aiagent.core.navigation.AppRoute
import com.example.aiagent.presentation.agent.model.AgentIntent
import com.example.aiagent.presentation.agent.screens.AgentScreen
import com.example.aiagent.presentation.agent.viewmodel.AgentViewModel
import com.example.aiagent.presentation.main.MainScreen
import com.example.aiagent.presentation.main.MainViewModel
import com.example.aiagent.presentation.onboarding.model.OnboardingEffect
import com.example.aiagent.presentation.onboarding.screens.OnboardingScreen
import com.example.aiagent.presentation.onboarding.viewmodel.OnboardingViewModel
import com.example.aiagent.presentation.terminal.screens.TerminalScreen
import com.example.aiagent.presentation.terminal.viewmodel.TerminalViewModel
import com.example.aiagent.presentation.workspace.model.WorkspaceEffect
import com.example.aiagent.presentation.workspace.model.WorkspaceIntent
import com.example.aiagent.presentation.workspace.screens.WorkspaceDetailScreen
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

                when (val isCompleted = isOnboardingCompleted) {
                    null -> {
                        // Startup state loading from DataStore
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(AppTheme.colors.background)
                                .systemBarsPadding(),
                            contentAlignment = Alignment.Center
                        ) {
                            LoadingIndicator()
                        }
                    }

                    else -> {
                        val navController = rememberNavController()

                        NavHost(
                            navController = navController,
                            startDestination = if (isCompleted) AppRoute.Main else AppRoute.Onboarding
                        ) {
                            composable<AppRoute.Onboarding> {
                                val onboardingViewModel: OnboardingViewModel = koinViewModel()
                                val state by onboardingViewModel.uiState.collectAsStateWithLifecycle()

                                LaunchedEffect(Unit) {
                                    onboardingViewModel.effect.collect { effect ->
                                        when (effect) {
                                            is OnboardingEffect.NavigateToMain -> {
                                                navController.navigate(AppRoute.Main) {
                                                    popUpTo(AppRoute.Onboarding) { inclusive = true }
                                                }
                                            }
                                            is OnboardingEffect.ShowToast -> {}
                                        }
                                    }
                                }

                                OnboardingScreen(
                                    state = state,
                                    onIntent = onboardingViewModel::handleIntent
                                )
                            }

                            composable<AppRoute.Main> {
                                val activeProviderConfig by mainViewModel.activeProviderConfig.collectAsStateWithLifecycle()
                                val configuredModels by mainViewModel.configuredModels.collectAsStateWithLifecycle()

                                MainScreen(
                                    providerConfig = activeProviderConfig,
                                    configuredModels = configuredModels,
                                    onReconfigureProvider = {
                                        mainViewModel.resetOnboarding()
                                        navController.navigate(AppRoute.Onboarding) {
                                            popUpTo(AppRoute.Main) { inclusive = true }
                                        }
                                    },
                                    onOpenDesignCatalog = {
                                        navController.navigate(AppRoute.DesignCatalog)
                                    },
                                    onOpenTerminal = {
                                        navController.navigate(AppRoute.Terminal())
                                    },
                                    onOpenAgent = {
                                        navController.navigate(AppRoute.Agent())
                                    },
                                    onOpenWorkspaces = {
                                        navController.navigate(AppRoute.Workspaces)
                                    }
                                )
                            }

                            composable<AppRoute.Workspaces> {
                                val workspaceViewModel: WorkspaceViewModel = koinViewModel()
                                val workspaceState by workspaceViewModel.uiState.collectAsStateWithLifecycle()
                                val context = androidx.compose.ui.platform.LocalContext.current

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
                                    onNavigateBack = { navController.popBackStack() },
                                    onOpenWorkspaceDetail = { wsId ->
                                        navController.navigate(AppRoute.WorkspaceDetail(wsId))
                                    },
                                    onOpenTerminal = { wsId, workDir ->
                                        navController.navigate(AppRoute.Terminal(wsId, workDir))
                                    }
                                )
                            }

                            composable<AppRoute.WorkspaceDetail> { backStackEntry ->
                                val route = backStackEntry.toRoute<AppRoute.WorkspaceDetail>()
                                val workspaceViewModel: WorkspaceViewModel = koinViewModel()
                                val workspaceState by workspaceViewModel.uiState.collectAsStateWithLifecycle()
                                val context = androidx.compose.ui.platform.LocalContext.current

                                LaunchedEffect(Unit) {
                                    workspaceViewModel.effect.collect { effect ->
                                        when (effect) {
                                            is WorkspaceEffect.NavigateToConversation -> {
                                                navController.navigate(AppRoute.Agent(effect.workspaceId, effect.sessionId))
                                            }
                                            is WorkspaceEffect.NavigateToTerminal -> {
                                                navController.navigate(AppRoute.Terminal(effect.workspaceId, effect.workingDirectory))
                                            }
                                            is WorkspaceEffect.ShowToast -> {
                                                android.widget.Toast.makeText(context, effect.message, android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                            else -> Unit
                                        }
                                    }
                                }

                                WorkspaceDetailScreen(
                                    workspaceId = route.workspaceId,
                                    state = workspaceState,
                                    onIntent = workspaceViewModel::handleIntent,
                                    onNavigateBack = { navController.popBackStack() },
                                    onOpenConversation = { wsId, sessionId ->
                                        navController.navigate(AppRoute.Agent(wsId, sessionId))
                                    },
                                    onOpenTerminal = { wsId, workDir ->
                                        navController.navigate(AppRoute.Terminal(wsId, workDir))
                                    },
                                    effectFlow = workspaceViewModel.effect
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
                                    effectFlow = agentViewModel.effect
                                )
                            }

                            composable<AppRoute.Terminal> {
                                val terminalViewModel: TerminalViewModel = koinViewModel()
                                val terminalState by terminalViewModel.uiState.collectAsStateWithLifecycle()

                                TerminalScreen(
                                    state = terminalState,
                                    onIntent = terminalViewModel::handleIntent,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable<AppRoute.DesignCatalog> {
                                DesignSystemCatalog()
                            }
                        }
                    }
                }
            }
        }
    }
}
