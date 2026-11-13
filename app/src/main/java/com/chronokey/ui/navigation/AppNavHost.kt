package com.chronokey.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.chronokey.ui.HomeViewModel
import com.chronokey.ui.screens.BackupScreen
import com.chronokey.ui.screens.HealthScreen
import com.chronokey.ui.screens.HomeScreen
import com.chronokey.ui.screens.HwKeyEntryScreen
import com.chronokey.ui.screens.ManualEntryScreen
import com.chronokey.ui.screens.PasskeyDetailScreen
import com.chronokey.ui.screens.ScanScreen
import com.chronokey.ui.screens.SettingsScreen
import com.chronokey.ui.screens.SshFidoEntryScreen

object Routes {
    const val HOME = "home"
    const val SCAN = "scan"
    const val MANUAL = "manual"
    const val SETTINGS = "settings"
    const val BACKUP = "backup"
    const val HEALTH = "health"
    const val SSH_ENTRY = "ssh_entry"
    const val HW_ENTRY = "hw_entry"
    const val PASSKEY_DETAIL = "passkey/{id}"

    fun passkeyDetail(id: Long) = "passkey/$id"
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
                onSettings = { navController.navigate(Routes.SETTINGS) },
                onPasskeyClick = { id -> navController.navigate(Routes.passkeyDetail(id)) },
                onSshEntry = { navController.navigate(Routes.SSH_ENTRY) },
                onHwEntry = { navController.navigate(Routes.HW_ENTRY) },
                onHealth = { navController.navigate(Routes.HEALTH) }
            )
        }
        composable(Routes.SCAN) {
            ScanScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
        }
        composable(Routes.MANUAL) {
            ManualEntryScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
        }
        composable(Routes.SSH_ENTRY) {
            SshFidoEntryScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
        }
        composable(Routes.HW_ENTRY) {
            HwKeyEntryScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
        }
        composable(Routes.HEALTH) {
            HealthScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onBackup = { navController.navigate(Routes.BACKUP) },
                onHideCodesChanged = { viewModel.setHideCodes(it) }
            )
        }
        composable(Routes.BACKUP) {
            BackupScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.PASSKEY_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            val item = viewModel.findPasskey(id)
            if (item == null) {
                navController.popBackStack()
            } else {
                PasskeyDetailScreen(
                    item = item,
                    onBack = { navController.popBackStack() },
                    onDelete = {
                        viewModel.deletePasskey(item)
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}