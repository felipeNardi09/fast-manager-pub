package com.bleconfigurator.di

import com.bleconfigurator.data.ble.BleService
import com.bleconfigurator.data.ble.IosBleService
import com.bleconfigurator.data.storage.ConfigStore
import com.bleconfigurator.data.storage.IosConfigStore
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<BleService> { IosBleService() }
    single<ConfigStore> { IosConfigStore() }
}
