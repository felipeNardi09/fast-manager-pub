package com.bleconfigurator.di

import com.bleconfigurator.data.ble.BleService
import com.bleconfigurator.data.ble.IosBleService
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<BleService> { IosBleService() }
}
