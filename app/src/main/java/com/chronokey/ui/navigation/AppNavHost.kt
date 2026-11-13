package com.chronokey.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.chronokey.ui.HomeViewModel
import com.chronokey.ui.screens.BackupScreen
import com.chronokey.ui.screens.HomeScreen
import com.chronokey.ui.screens.ManualEntryScreen
import com.chronokey.ui.screens.ScanScreen
import com.chronokey.ui.screens.SettingsScreen

object Routes {
    const val HOME = "home"
    const val SCAN = "scan"
    const val MANUAL = "manual"
    const val SETTINGS = "settings"
    const val BACKUP = "backup"
}

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val viewModel: HomeViewModel = viewModel()

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                viewModel = viewModel,
                onScan = { navController.navigate(Routes.SCAN) },
                onManual = { navController.navigate(Routes.MANUAL) },
                onSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }
        composable(Routes.SCAN) {
            ScanScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
        }
        composable(Routes.MANUAL) {
            ManualEntryScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onBackup = { navController.navigate(Routes.BACKUP) }
            )
        }
        composable(Routes.BACKUP) {
            BackupScreen(onBack = { navController.popBackStack() })
        }
    }
}