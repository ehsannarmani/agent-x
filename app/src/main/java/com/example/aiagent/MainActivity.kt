package com.example.aiagent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.aiagent.core.designsystem.preview.DesignSystemCatalog
import com.example.aiagent.core.designsystem.theme.AppTheme
import com.example.aiagent.core.navigation.AppRoute
import com.example.aiagent.presentation.screens.HomeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            AppTheme {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = AppRoute.Home
                ) {
                    composable<AppRoute.Home> {
                        HomeScreen(
                            onNavigateToCatalog = {
                                navController.navigate(AppRoute.DesignCatalog)
                            }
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
