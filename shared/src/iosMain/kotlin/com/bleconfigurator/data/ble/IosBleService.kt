package com.bleconfigurator.data.ble

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class IosBleService : BleService {

    private val _isScanning = MutableStateFlow(false)
    override val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanResults = MutableStateFlow<List<BleDevice>>(emptyList())
    override val scanResults: StateFlow<List<BleDevice>> = _scanResults.asStateFlow()

    private val _connections = MutableStateFlow<Map<String, BleConnectionState>>(emptyMap())
    override val connections: StateFlow<Map<String, BleConnectionState>> = _connections.asStateFlow()

    private val _rssiByDevice = MutableStateFlow<Map<String, Int>>(emptyMap())
    override val rssiByDevice: StateFlow<Map<String, Int>> = _rssiByDevice.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    override val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<DeviceMessage>(extraBufferCapacity = 32)
    override val incomingMessages: SharedFlow<DeviceMessage> = _incomingMessages.asSharedFlow()

    override fun startScan() {
        _lastError.value = "BLE no iOS ainda não implementado"
    }

    override fun stopScan() {
        _isScanning.value = false
    }

    override fun connect(device: BleDevice) {
        _lastError.value = "BLE no iOS ainda não implementado"
    }

    override fun disconnect(deviceId: String) {
        _connections.value = _connections.value - deviceId
    }

    override fun disconnectAll() {
        _connections.value = emptyMap()
    }

    override fun clearError() {
        _lastError.value = null
    }

    override suspend fun send(message: String): Boolean = false

    override suspend fun send(deviceId: String, message: String): Boolean = false

    private val _simulateDisconnect = MutableStateFlow(false)
    override val simulateDisconnect: StateFlow<Boolean> = _simulateDisconnect.asStateFlow()

    override fun setSimulateDisconnect(enabled: Boolean) {
        _simulateDisconnect.value = enabled
    }
}
