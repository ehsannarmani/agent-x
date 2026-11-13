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
import com.example.aiagent.core.designsystem.components.status.LoadingIndicator
import com.example.aiagent.core.designsystem.preview.DesignSystemCatalog
import com.example.aiagent.core.designsystem.theme.AppTheme
import com.example.aiagent.core.navigation.AppRoute
import com.example.aiagent.presentation.agent.screens.AgentScreen
import com.example.aiagent.presentation.agent.viewmodel.AgentViewModel
import com.example.aiagent.presentation.main.MainScreen
import com.example.aiagent.presentation.main.MainViewModel
import com.example.aiagent.presentation.onboarding.model.OnboardingEffect
import com.example.aiagent.presentation.onboarding.screens.OnboardingScreen
import com.example.aiagent.presentation.onboarding.viewmodel.OnboardingViewModel
import com.example.aiagent.presentation.terminal.screens.TerminalScreen
import com.example.aiagent.presentation.terminal.viewmodel.TerminalViewModel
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
                                        navController.navigate(AppRoute.Terminal)
                                    },
                                    onOpenAgent = {
                                        navController.navigate(AppRoute.Agent())
                                    }
                                )
                            }

                            composable<AppRoute.Agent> {
                                val agentViewModel: AgentViewModel = koinViewModel()
                                val agentState by agentViewModel.uiState.collectAsStateWithLifecycle()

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
