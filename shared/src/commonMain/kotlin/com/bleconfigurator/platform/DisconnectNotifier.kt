package com.bleconfigurator.platform

interface DisconnectNotifier {
    fun notifyDisconnected(deviceId: String, deviceName: String?)
}
