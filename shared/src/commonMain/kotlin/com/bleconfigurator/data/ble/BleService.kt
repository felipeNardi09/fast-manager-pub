package com.bleconfigurator.data.ble

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface BleService {
    val isScanning: StateFlow<Boolean>
    val scanResults: StateFlow<List<BleDevice>>
    val connections: StateFlow<Map<String, BleConnectionState>>
    val rssiByDevice: StateFlow<Map<String, Int>>
    val lastError: StateFlow<String?>
    val incomingMessages: SharedFlow<DeviceMessage>

    fun startScan()
    fun stopScan()
    fun connect(device: BleDevice)
    fun disconnect(deviceId: String)
    fun disconnectAll()
    fun clearError()
    suspend fun send(message: String): Boolean
    suspend fun send(deviceId: String, message: String): Boolean

    fun setSimulateDisconnect(enabled: Boolean)
    val simulateDisconnect: StateFlow<Boolean>
}
