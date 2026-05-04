package com.bleconfigurator.di

import com.bleconfigurator.presentation.bluetooth.BluetoothViewModel
import com.bleconfigurator.presentation.home.HomeViewModel
import com.bleconfigurator.presentation.management.ManagementViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val sharedModule = module {
    viewModelOf(::HomeViewModel)
    viewModelOf(::ManagementViewModel)
    viewModelOf(::BluetoothViewModel)
}
