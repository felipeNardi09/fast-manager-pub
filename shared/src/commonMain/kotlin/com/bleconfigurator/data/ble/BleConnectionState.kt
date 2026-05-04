package com.bleconfigurator.data.ble

sealed interface BleConnectionState {
    data object Idle : BleConnectionState
    data class Connecting(val device: BleDevice) : BleConnectionState
    data class Connected(val device: BleDevice) : BleConnectionState
    data class Disconnected(val reason: String? = null) : BleConnectionState
    data class Failed(val message: String) : BleConnectionState
}
