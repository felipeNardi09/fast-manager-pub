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
    val statusLabel: String = "Nenhum dispositivo conectado",
    val errorMessage: String? = null,
    val nameFilter: String = "",
    val totalDeviceCount: Int = 0
)

class BluetoothViewModel(
    private val bleService: BleService
) : ViewModel() {

    private val _permissionError = MutableStateFlow<String?>(null)
    private val _nameFilter = MutableStateFlow("")

    val uiState: StateFlow<BluetoothUiState> = combine(
        bleService.isScanning,
        bleService.scanResults,
        bleService.connections,
        bleService.lastError,
        _permissionError,
        _nameFilter
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val scanning = values[0] as Boolean
        @Suppress("UNCHECKED_CAST")
        val scanResults = values[1] as List<BleDevice>
        @Suppress("UNCHECKED_CAST")
        val connections = values[2] as Map<String, BleConnectionState>
        val serviceError = values[3] as String?
        val permissionError = values[4] as String?
        val filter = (values[5] as String).trim()
        val connectedCount = connections.count { it.value is BleConnectionState.Connected }
        val connectingCount = connections.count { it.value is BleConnectionState.Connecting }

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
        val visible = knownById.values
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
        val merged = if (filter.isEmpty()) visible else visible.filter { matchesFilter(it, filter) }

        BluetoothUiState(
            devices = merged,
            isScanning = scanning,
            scanButtonLabel = if (scanning) "PARAR BUSCA" else "INICIAR BUSCA",
            connections = connections,
            connectedCount = connectedCount,
            statusLabel = buildStatusLabel(connectedCount, connectingCount),
            errorMessage = permissionError ?: serviceError,
            nameFilter = filter,
            totalDeviceCount = visible.size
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

    fun onNameFilterChange(value: String) {
        _nameFilter.value = value
    }

    val simulateDisconnect: StateFlow<Boolean> = bleService.simulateDisconnect

    fun onToggleSimulateDisconnect(enabled: Boolean) {
        bleService.setSimulateDisconnect(enabled)
    }

    override fun onCleared() {
        if (bleService.isScanning.value) bleService.stopScan()
        super.onCleared()
    }

    private fun matchesFilter(device: BleDevice, query: String): Boolean {
        val q = query.lowercase()
        return device.displayName.lowercase().contains(q) ||
            device.id.lowercase().contains(q)
    }

    private fun buildStatusLabel(connected: Int, connecting: Int): String {
        return when {
            connected == 0 && connecting == 0 -> "Nenhum dispositivo conectado"
            connecting > 0 -> "$connected conectado(s) · $connecting conectando..."
            else -> "$connected conectado(s)"
        }
    }
}
