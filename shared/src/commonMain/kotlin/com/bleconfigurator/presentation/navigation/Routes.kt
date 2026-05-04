package com.bleconfigurator.presentation.navigation

import kotlinx.serialization.Serializable

sealed interface Routes {

    @Serializable
    data object Home : Routes

    @Serializable
    data object Bluetooth : Routes

    @Serializable
    data object Management : Routes
}
