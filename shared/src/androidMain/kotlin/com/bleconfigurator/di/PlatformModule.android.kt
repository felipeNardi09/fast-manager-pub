package com.bleconfigurator.di

import com.bleconfigurator.data.ble.AndroidBleService
import com.bleconfigurator.data.ble.BleService
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<BleService> { AndroidBleService(androidContext()) }
}
