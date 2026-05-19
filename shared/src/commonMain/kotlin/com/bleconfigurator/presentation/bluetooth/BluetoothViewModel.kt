package com.bleconfigurator.presentation.bluetooth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bleconfigurator.data.ble.BleConnectionState
import com.bleconfigurator.data.ble.BleDevice
import com.bleconfigurator.data.ble.BleService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class BluetoothUiState(
    val devices: List<BleDevice> = emptyList(),
    val isScanning: Boolean = false,
    val scanButtonLabel: String = "INICIAR BUSCA",
    val connections: Map<String, BleConnectionState> = emptyMap(),
    val connectedCount: Int = 0,
    val maxConnections: Int = BleService.MAX_CONNECTIONS,
    val statusLabel: String = "Nenhum dispositivo conectado",
    val isLimitReached: Boolean = false,
    val errorMessage: String? = null
)

class BluetoothViewModel(
    private val bleService: BleService
) : ViewModel() {

    private val _permissionError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<BluetoothUiState> = combine(
        bleService.isScanning,
        bleService.scanResults,
        bleService.connections,
        bleService.lastError,
        _permissionError
    ) { scanning, scanResults, connections, serviceError, permissionError ->
        val connectedCount = connections.count { it.value is BleConnectionState.Connected }
        val connectingCount = connections.count { it.value is BleConnectionState.Connecting }
        val activeCount = connectedCount + connectingCount
        val limitReached = activeCount >= BleService.MAX_CONNECTIONS

        val knownById = scanResults.associateBy { it.id }.toMutableMap()
        connections.forEach { (id, state) ->
            if (id !in knownById) {
                val device = when (state) {
                    is BleConnectionState.Connected -> state.device
                    is BleConnectionState.Connecting -> state.device
                    else -> BleDevice(id = id, name = null)
                }
                knownById[id] = device
            }
        }
        val merged = knownById.values
            .sortedWith(
                compareByDescending<BleDevice> { connections[it.id] is BleConnectionState.Connected }
                    .thenByDescending { connections[it.id] is BleConnectionState.Connecting }
                    .thenByDescending { it.rssi ?: Int.MIN_VALUE }
            )
            .filter { device ->
                val state = connections[device.id]
                !device.name.isNullOrBlank() ||
                    state is BleConnectionState.Connected ||
                    state is BleConnectionState.Connecting
            }

        BluetoothUiState(
            devices = merged,
            isScanning = scanning,
            scanButtonLabel = if (scanning) "PARAR BUSCA" else "INICIAR BUSCA",
            connections = connections,
            connectedCount = connectedCount,
            maxConnections = BleService.MAX_CONNECTIONS,
            statusLabel = buildStatusLabel(connectedCount, connectingCount),
            isLimitReached = limitReached,
            errorMessage = permissionError ?: serviceError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = BluetoothUiState()
    )

    fun onStartScan() {
        _permissionError.value = null
        bleService.clearError()
        bleService.startScan()
    }

    fun onStopScan() {
        bleService.stopScan()
    }

    fun onPermissionDenied() {
        _permissionError.value =
            "Permissão Bluetooth negada. Conceda em Ajustes > Apps > Fast Manager."
    }

    fun onDeviceClick(device: BleDevice) {
        when (bleService.connections.value[device.id]) {
            is BleConnectionState.Connected,
            is BleConnectionState.Connecting -> bleService.disconnect(device.id)
            else -> {
                bleService.clearError()
                bleService.connect(device)
            }
        }
    }

    fun onDisconnect(deviceId: String) {
        bleService.disconnect(deviceId)
    }

    fun onDisconnectAll() {
        bleService.disconnectAll()
    }

    fun onDismissError() {
        _permissionError.value = null
        bleService.clearError()
    }

    override fun onCleared() {
        if (bleService.isScanning.value) bleService.stopScan()
        super.onCleared()
    }

    private fun buildStatusLabel(connected: Int, connecting: Int): String {
        val max = BleService.MAX_CONNECTIONS
        return when {
            connected == 0 && connecting == 0 -> "Nenhum dispositivo conectado (0/$max)"
            connecting > 0 -> "$connected/$max conectado(s) · $connecting conectando..."
            else -> "$connected/$max conectado(s)"
        }
    }
}
