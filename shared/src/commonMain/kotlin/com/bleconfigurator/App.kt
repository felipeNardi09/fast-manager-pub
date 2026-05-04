package com.bleconfigurator

import androidx.compose.runtime.Composable
import com.bleconfigurator.presentation.navigation.AppNavigation
import com.bleconfigurator.presentation.theme.AppTheme

@Composable
fun App() {
    AppTheme {
        AppNavigation()
    }
}
