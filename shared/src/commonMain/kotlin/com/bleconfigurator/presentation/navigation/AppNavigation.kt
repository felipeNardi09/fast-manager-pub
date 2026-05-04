package com.bleconfigurator.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.bleconfigurator.presentation.bluetooth.BluetoothScreen
import com.bleconfigurator.presentation.home.HomeRouteTarget
import com.bleconfigurator.presentation.home.HomeScreen
import com.bleconfigurator.presentation.management.ManagementScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.Home
    ) {
        composable<Routes.Home> {
            HomeScreen(
                onNavigate = { target ->
                    when (target) {
                        HomeRouteTarget.BLUETOOTH -> navController.navigate(Routes.Bluetooth)
                        HomeRouteTarget.MANAGEMENT -> navController.navigate(Routes.Management)
                    }
                }
            )
        }
        composable<Routes.Bluetooth> {
            BluetoothScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable<Routes.Management> {
            ManagementScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
