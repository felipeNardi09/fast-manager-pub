package com.bleconfigurator.data.ble

data class BleDevice(
    val id: String,
    val name: String?,
    val rssi: Int? = null
) {
    val displayName: String get() = name?.takeIf { it.isNotBlank() } ?: id
}
