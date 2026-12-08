package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.game.engine.GameViewModel
import com.example.ui.screens.GameScreen
import com.example.ui.screens.LevelsScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WeaponsScreen

const val ROUTE_MAIN_MENU = "main_menu"
const val ROUTE_LEVELS = "levels"
const val ROUTE_WEAPONS = "weapons"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_GAME = "game"

@Composable
fun UrbanStrikeNavHost(
    viewModel: GameViewModel,
    onExitApp: () -> Unit
) {
    val navController = rememberNavController()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = ROUTE_MAIN_MENU
    ) {
        composable(ROUTE_MAIN_MENU) {
            MainMenuScreen(
                progress = progress,
                settings = settings,
                onPlay = { level ->
                    viewModel.startMission(level)
                    navController.navigate(ROUTE_GAME)
                },
                onOpenLevels = { navController.navigate(ROUTE_LEVELS) },
                onOpenWeapons = { navController.navigate(ROUTE_WEAPONS) },
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                onExit = onExitApp
            )
        }

        composable(ROUTE_LEVELS) {
            LevelsScreen(
                progress = progress,
                onSelectAndPlay = { level ->
                    viewModel.startMission(level)
                    navController.navigate(ROUTE_GAME)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_WEAPONS) {
            WeaponsScreen(
                progress = progress,
                onEquipWeapon = { slot, weapon -> viewModel.equipWeapon(slot, weapon) },
                onUnlockWeapon = { weapon -> viewModel.unlockWeaponWithCredits(weapon) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_SETTINGS) {
            SettingsScreen(
                settings = settings,
                onUpdateSettings = { viewModel.updateSettings(it) },
                onResetProgress = { viewModel.resetProgress() },
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_GAME) {
            GameScreen(
                viewModel = viewModel,
                onExitToMenu = {
                    navController.popBackStack(ROUTE_MAIN_MENU, inclusive = false)
                }
            )
        }
    }
}
