package com.bleconfigurator.data.ble

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface BleService {
    val isScanning: StateFlow<Boolean>
    val scanResults: StateFlow<List<BleDevice>>
    val connectionState: StateFlow<BleConnectionState>
    val incomingMessages: SharedFlow<String>

    fun startScan()
    fun stopScan()
    fun connect(device: BleDevice)
    fun disconnect()
    suspend fun send(message: String): Boolean
}
