package com.bleconfigurator.presentation.home

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class HomeRouteTarget { BLUETOOTH, MANAGEMENT }

data class HomeMenuItem(
    val label: String,
    val target: HomeRouteTarget
)

data class HomeState(
    val title: String = "Home",
    val message: String = "Welcome to Fast Manager",
    val menuItems: List<HomeMenuItem> = listOf(
        HomeMenuItem(label = "Bluetooth", target = HomeRouteTarget.BLUETOOTH),
        HomeMenuItem(label = "Configuração da torneira", target = HomeRouteTarget.MANAGEMENT)
    )
)

class HomeViewModel : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()
}
