package com.bleconfigurator.di

import com.bleconfigurator.data.ble.AndroidBleService
import com.bleconfigurator.data.ble.BleService
import com.bleconfigurator.data.storage.AndroidConfigStore
import com.bleconfigurator.data.storage.ConfigStore
import com.bleconfigurator.platform.AndroidDisconnectNotifier
import com.bleconfigurator.platform.DisconnectNotifier
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<DisconnectNotifier> { AndroidDisconnectNotifier(androidContext()) }
    single<BleService> { AndroidBleService(androidContext(), get()) }
    single<ConfigStore> { AndroidConfigStore(androidContext()) }
}
