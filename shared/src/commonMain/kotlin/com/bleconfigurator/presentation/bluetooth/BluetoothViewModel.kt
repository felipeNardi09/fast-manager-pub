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
    val connectionStatusLabel: String = "Desconectado",
    val connectedDeviceId: String? = null,
    val isBusy: Boolean = false,
    val errorMessage: String? = null
)

class BluetoothViewModel(
    private val bleService: BleService
) : ViewModel() {

    private val _permissionError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<BluetoothUiState> = combine(
        bleService.isScanning,
        bleService.scanResults,
        bleService.connectionState,
        _permissionError
    ) { scanning, results, connection, permissionError ->
        BluetoothUiState(
            devices = results.filter { !it.name.isNullOrBlank() },
            isScanning = scanning,
            scanButtonLabel = if (scanning) "PARAR BUSCA" else "INICIAR BUSCA",
            connectionStatusLabel = connection.toLabel(),
            connectedDeviceId = (connection as? BleConnectionState.Connected)?.device?.id,
            isBusy = connection is BleConnectionState.Connecting,
            errorMessage = permissionError
                ?: (connection as? BleConnectionState.Failed)?.message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = BluetoothUiState()
    )

    fun onStartScan() {
        _permissionError.value = null
        bleService.startScan()
    }

    fun onStopScan() {
        bleService.stopScan()
    }

    fun onPermissionDenied() {
        _permissionError.value =
            "Permissão Bluetooth negada. Conceda em Ajustes > Apps > Fast Manager."
    }

    fun onConnect(device: BleDevice) {
        bleService.connect(device)
    }

    fun onDisconnect() {
        bleService.disconnect()
    }

    override fun onCleared() {
        if (bleService.isScanning.value) bleService.stopScan()
        super.onCleared()
    }

    private fun BleConnectionState.toLabel(): String = when (this) {
        BleConnectionState.Idle -> "Desconectado"
        is BleConnectionState.Connecting -> "Conectando a ${device.displayName}..."
        is BleConnectionState.Connected -> "Conectado a ${device.displayName}"
        is BleConnectionState.Disconnected -> reason?.let { "Desconectado: $it" } ?: "Desconectado"
        is BleConnectionState.Failed -> "Erro: $message"
    }
}
