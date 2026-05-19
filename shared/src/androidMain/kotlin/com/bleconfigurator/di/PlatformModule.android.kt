package com.bleconfigurator.di

import com.bleconfigurator.data.ble.AndroidBleService
import com.bleconfigurator.data.ble.BleService
import com.bleconfigurator.data.storage.AndroidConfigStore
import com.bleconfigurator.data.storage.ConfigStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<BleService> { AndroidBleService(androidContext()) }
    single<ConfigStore> { AndroidConfigStore(androidContext()) }
}
