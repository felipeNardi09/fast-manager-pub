package com.bleconfigurator.android

import android.app.Application
import com.bleconfigurator.di.initKoin
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger

class BleConfiguratorApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@BleConfiguratorApp)
            androidLogger()
        }
    }
}
