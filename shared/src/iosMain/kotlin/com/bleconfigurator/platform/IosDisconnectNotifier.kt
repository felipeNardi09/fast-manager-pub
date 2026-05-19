package com.bleconfigurator.platform

class IosDisconnectNotifier : DisconnectNotifier {
    override fun notifyDisconnected(deviceId: String, deviceName: String?) {
        // No-op until iOS BLE is implemented.
    }
}
