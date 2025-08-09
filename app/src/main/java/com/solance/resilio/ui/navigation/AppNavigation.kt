package com.solance.resilio.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.solance.resilio.ui.screens.AppPickerScreen
import com.solance.resilio.ui.screens.SetTime
import com.solance.resilio.ui.screens.HomeScreen
import com.solance.resilio.ui.screens.SettingsScreen

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object AppPicker : Screen("app_picker")
    object Settings : Screen("settings")
    object Blank : Screen("blank")
}

@Composable
fun AppNavigation(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToAppPicker = { navController.navigate(Screen.AppPicker.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                onNavigateToNext = { navController.navigate(Screen.Blank.route) }
            )
        }
        
        composable(Screen.AppPicker.route) {
            AppPickerScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToHome = { navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Home.route) { inclusive = true }
                }},
                onNavigateToNext = { navController.navigate(Screen.Blank.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
            )
        }
        
        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToHome = { navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Home.route) { inclusive = true }
                }},
                onNavigateToNext = { navController.navigate(Screen.Blank.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
            )
        }
        
        composable(Screen.Blank.route) {
            SetTime(
                onNavigateBack = { navController.navigate(Screen.AppPicker.route) {
                    popUpTo(Screen.Blank.route) { inclusive = true }
                }},
                onNavigateToHome = { navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                }},
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
            )
        }
    }
} 
