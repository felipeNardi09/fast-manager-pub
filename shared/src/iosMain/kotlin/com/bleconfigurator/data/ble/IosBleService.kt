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

    private val _connectionState = MutableStateFlow<BleConnectionState>(BleConnectionState.Idle)
    override val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<String>(extraBufferCapacity = 32)
    override val incomingMessages: SharedFlow<String> = _incomingMessages.asSharedFlow()

    override fun startScan() {
        _connectionState.value =
            BleConnectionState.Failed("BLE no iOS ainda não implementado")
    }

    override fun stopScan() {
        _isScanning.value = false
    }

    override fun connect(device: BleDevice) {
        _connectionState.value =
            BleConnectionState.Failed("BLE no iOS ainda não implementado")
    }

    override fun disconnect() {
        _connectionState.value = BleConnectionState.Disconnected()
    }

    override suspend fun send(message: String): Boolean = false
}
