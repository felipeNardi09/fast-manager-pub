package com.bleconfigurator.data.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import com.bleconfigurator.platform.DisconnectNotifier
import com.bleconfigurator.platform.platformLogInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

class AndroidBleService(
    private val context: Context,
    private val disconnectNotifier: DisconnectNotifier
) : BleService {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val _isScanning = MutableStateFlow(false)
    override val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanResults = MutableStateFlow<List<BleDevice>>(emptyList())
    override val scanResults: StateFlow<List<BleDevice>> = _scanResults.asStateFlow()

    private val _connections = MutableStateFlow<Map<String, BleConnectionState>>(emptyMap())
    override val connections: StateFlow<Map<String, BleConnectionState>> = _connections.asStateFlow()

    private val _rssiByDevice = MutableStateFlow<Map<String, Int>>(emptyMap())
    override val rssiByDevice: StateFlow<Map<String, Int>> = _rssiByDevice.asStateFlow()

    private val _simulateDisconnect = MutableStateFlow(false)
    override val simulateDisconnect: StateFlow<Boolean> = _simulateDisconnect.asStateFlow()

    override fun setSimulateDisconnect(enabled: Boolean) {
        _simulateDisconnect.value = enabled
    }

    private val _lastError = MutableStateFlow<String?>(null)
    override val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<DeviceMessage>(extraBufferCapacity = 32)
    override val incomingMessages: SharedFlow<DeviceMessage> = _incomingMessages.asSharedFlow()

    private val active = mutableMapOf<String, ActiveConnection>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private class ActiveConnection(val device: BleDevice) {
        var gatt: BluetoothGatt? = null
        var rxCharacteristic: BluetoothGattCharacteristic? = null
        var txCharacteristic: BluetoothGattCharacteristic? = null
        var negotiatedMtu: Int = DEFAULT_MTU
        @Volatile var userInitiatedDisconnect: Boolean = false
        var reconnectJob: Job? = null
        var rssiPollJob: Job? = null
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val name = runCatching { device.name }.getOrNull() ?: result.scanRecord?.deviceName
            val entry = BleDevice(id = device.address, name = name, rssi = result.rssi)
            _scanResults.update { existing ->
                val without = existing.filterNot { it.id == entry.id }
                (without + entry).sortedByDescending { it.rssi ?: Int.MIN_VALUE }
            }
        }

        override fun onScanFailed(errorCode: Int) {
            _isScanning.value = false
            _lastError.value = "Scan failed (code $errorCode)"
        }
    }

    @SuppressLint("MissingPermission")
    override fun startScan() {
        val scanner = adapter?.bluetoothLeScanner ?: run {
            _lastError.value = "Bluetooth indisponível"
            return
        }
        if (_isScanning.value) return
        _scanResults.value = emptyList()
        try {
            scanner.startScan(scanCallback)
            _isScanning.value = true
            _lastError.value = null
            log("scan started")
        } catch (e: SecurityException) {
            _lastError.value = "Permissão Bluetooth negada: ${e.message}"
        }
    }

    @SuppressLint("MissingPermission")
    override fun stopScan() {
        if (!_isScanning.value) return
        try {
            adapter?.bluetoothLeScanner?.stopScan(scanCallback)
        } catch (_: SecurityException) {
        }
        _isScanning.value = false
        log("scan stopped")
    }

    @SuppressLint("MissingPermission")
    override fun connect(device: BleDevice) {
        val adapter = this.adapter ?: run {
            _lastError.value = "Bluetooth indisponível"
            return
        }

        val existing = active[device.id]
        if (existing != null) {
            val state = _connections.value[device.id]
            if (state is BleConnectionState.Connected || state is BleConnectionState.Connecting) {
                log("connect ignored: ${device.id} already ${state::class.simpleName}")
                return
            }
            tearDown(existing, notify = false)
        }

        val remote: BluetoothDevice = try {
            adapter.getRemoteDevice(device.id)
        } catch (e: IllegalArgumentException) {
            updateState(device.id, BleConnectionState.Failed("Endereço inválido: ${device.id}"))
            return
        }

        val conn = ActiveConnection(device)
        active[device.id] = conn
        updateState(device.id, BleConnectionState.Connecting(device))
        try {
            conn.gatt = remote.connectGatt(context, false, gattCallbackFor(conn))
        } catch (e: SecurityException) {
            active.remove(device.id)
            updateState(device.id, BleConnectionState.Failed("Permissão Bluetooth negada: ${e.message}"))
        }
    }

    override fun disconnect(deviceId: String) {
        val conn = active[deviceId] ?: run {
            removeState(deviceId)
            return
        }
        conn.userInitiatedDisconnect = true
        conn.reconnectJob?.cancel()
        conn.reconnectJob = null
        tearDown(conn, notify = true)
        active.remove(deviceId)
    }

    override fun disconnectAll() {
        active.keys.toList().forEach { disconnect(it) }
    }

    override fun clearError() {
        _lastError.value = null
    }

    @SuppressLint("MissingPermission")
    private fun tearDown(conn: ActiveConnection, notify: Boolean) {
        conn.rssiPollJob?.cancel()
        conn.rssiPollJob = null
        _rssiByDevice.update { it - conn.device.id }
        val current = conn.gatt
        conn.gatt = null
        conn.rxCharacteristic = null
        conn.txCharacteristic = null
        conn.negotiatedMtu = DEFAULT_MTU
        if (current != null) {
            try {
                current.disconnect()
                current.close()
            } catch (_: SecurityException) {
            }
        }
        if (notify) {
            updateState(conn.device.id, BleConnectionState.Disconnected())
        }
    }

    override suspend fun send(message: String): Boolean {
        val targets = active.values
            .filter { _connections.value[it.device.id] is BleConnectionState.Connected }
        if (targets.isEmpty()) return false
        var anySuccess = false
        for (conn in targets) {
            if (writeTo(conn, message)) anySuccess = true
        }
        return anySuccess
    }

    override suspend fun send(deviceId: String, message: String): Boolean {
        val conn = active[deviceId] ?: return false
        if (_connections.value[deviceId] !is BleConnectionState.Connected) return false
        return writeTo(conn, message)
    }

    @SuppressLint("MissingPermission")
    private suspend fun writeTo(conn: ActiveConnection, message: String): Boolean {
        val activeGatt = conn.gatt ?: return false
        val rx = conn.rxCharacteristic ?: return false
        val bytes = message.encodeToByteArray()
        val maxChunk = (conn.negotiatedMtu - ATT_HEADER).coerceAtLeast(MIN_CHUNK)
        log("send to=${conn.device.id} total=${bytes.size}B mtu=${conn.negotiatedMtu} chunk=$maxChunk")
        return try {
            rx.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            var offset = 0
            while (offset < bytes.size) {
                val end = (offset + maxChunk).coerceAtMost(bytes.size)
                val chunk = bytes.copyOfRange(offset, end)
                rx.value = chunk
                val ok = activeGatt.writeCharacteristic(rx)
                log("write ${conn.device.id} [$offset..$end) ${chunk.size}B → $ok")
                if (!ok) return false
                offset = end
                if (offset < bytes.size) delay(WRITE_GAP_MS)
            }
            true
        } catch (e: SecurityException) {
            log("send failed: ${e.message}")
            false
        }
    }

    private fun gattCallbackFor(conn: ActiveConnection): BluetoothGattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    if (g !== conn.gatt) {
                        try { g.close() } catch (_: SecurityException) {}
                        return
                    }
                    log("gatt connected to ${conn.device.id}, discovering services")
                    try {
                        g.discoverServices()
                    } catch (_: SecurityException) {
                    }
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    log("gatt disconnected ${conn.device.id} (status=$status)")
                    val isCurrent = g === conn.gatt
                    try { g.close() } catch (_: SecurityException) {}
                    if (!isCurrent) return
                    val wasConnected = _connections.value[conn.device.id] is BleConnectionState.Connected
                    conn.rxCharacteristic = null
                    conn.txCharacteristic = null
                    conn.gatt = null
                    conn.rssiPollJob?.cancel()
                    conn.rssiPollJob = null
                    _rssiByDevice.update { it - conn.device.id }
                    when {
                        conn.userInitiatedDisconnect -> {
                            updateState(conn.device.id, BleConnectionState.Disconnected())
                        }
                        wasConnected -> {
                            disconnectNotifier.notifyDisconnected(conn.device.id, conn.device.name)
                            scheduleReconnect(conn)
                        }
                        else -> {
                            updateState(
                                conn.device.id,
                                if (status == BluetoothGatt.GATT_SUCCESS) {
                                    BleConnectionState.Disconnected()
                                } else {
                                    BleConnectionState.Failed("Conexão perdida (status $status)")
                                }
                            )
                            active.remove(conn.device.id)
                        }
                    }
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            if (g !== conn.gatt) return
            if (status != BluetoothGatt.GATT_SUCCESS) {
                updateState(conn.device.id, BleConnectionState.Failed("Falha ao descobrir serviços"))
                return
            }
            val service = g.getService(NUS_SERVICE_UUID)
            if (service == null) {
                updateState(
                    conn.device.id,
                    BleConnectionState.Failed("Serviço UART não encontrado neste dispositivo")
                )
                return
            }
            conn.rxCharacteristic = service.getCharacteristic(NUS_RX_CHAR_UUID)
            conn.txCharacteristic = service.getCharacteristic(NUS_TX_CHAR_UUID)

            val mtuRequested = try {
                g.requestMtu(REQUESTED_MTU)
            } catch (_: SecurityException) {
                false
            }
            if (!mtuRequested) {
                log("requestMtu failed; using default MTU")
                finalizeConnection(conn, g)
            }
        }

        @SuppressLint("MissingPermission")
        override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) {
            if (g !== conn.gatt) return
            conn.negotiatedMtu = if (status == BluetoothGatt.GATT_SUCCESS) mtu else DEFAULT_MTU
            log("mtu negotiated for ${conn.device.id}: ${conn.negotiatedMtu} (status=$status)")
            finalizeConnection(conn, g)
        }

        override fun onCharacteristicChanged(g: BluetoothGatt, ch: BluetoothGattCharacteristic) {
            val bytes = ch.value ?: return
            log("notify ${conn.device.id} ${ch.uuid} ${bytes.size} bytes: ${String(bytes)}")
            if (ch.uuid == NUS_TX_CHAR_UUID) {
                _incomingMessages.tryEmit(DeviceMessage(conn.device.id, String(bytes)))
            }
        }

        override fun onReadRemoteRssi(g: BluetoothGatt, rssi: Int, status: Int) {
            if (g !== conn.gatt) return
            if (status != BluetoothGatt.GATT_SUCCESS) return
            _rssiByDevice.update { it + (conn.device.id to rssi) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun finalizeConnection(conn: ActiveConnection, g: BluetoothGatt) {
        val tx = conn.txCharacteristic
        if (tx != null) {
            try {
                g.setCharacteristicNotification(tx, true)
                val cccd = tx.getDescriptor(CCCD_UUID)
                if (cccd != null) {
                    cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    g.writeDescriptor(cccd)
                }
            } catch (_: SecurityException) {
            }
        }
        updateState(conn.device.id, BleConnectionState.Connected(conn.device))
        startRssiPolling(conn)
        maybeScheduleSimulatedDisconnect(conn)
    }

    @SuppressLint("MissingPermission")
    private fun maybeScheduleSimulatedDisconnect(conn: ActiveConnection) {
        if (!_simulateDisconnect.value) return
        scope.launch {
            delay(SIMULATED_DISCONNECT_DELAY_MS)
            if (active[conn.device.id] !== conn) return@launch
            if (_connections.value[conn.device.id] !is BleConnectionState.Connected) return@launch
            if (conn.userInitiatedDisconnect) return@launch
            log("simulating unexpected disconnect for ${conn.device.id}")
            try {
                conn.gatt?.disconnect()
            } catch (_: SecurityException) {
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startRssiPolling(conn: ActiveConnection) {
        conn.rssiPollJob?.cancel()
        conn.rssiPollJob = scope.launch {
            while (isActive) {
                val gatt = conn.gatt ?: break
                if (_connections.value[conn.device.id] !is BleConnectionState.Connected) break
                try {
                    gatt.readRemoteRssi()
                } catch (_: SecurityException) {
                    break
                }
                delay(RSSI_POLL_INTERVAL_MS)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun scheduleReconnect(conn: ActiveConnection) {
        updateState(conn.device.id, BleConnectionState.Connecting(conn.device))
        conn.reconnectJob?.cancel()
        conn.reconnectJob = scope.launch {
            var attempt = 0
            while (isActive && !conn.userInitiatedDisconnect && conn.gatt == null) {
                attempt++
                val backoff = (RECONNECT_BASE_DELAY_MS * attempt)
                    .coerceAtMost(RECONNECT_MAX_DELAY_MS)
                log("auto-reconnect attempt $attempt to ${conn.device.id} in ${backoff}ms")
                delay(backoff)
                if (conn.userInitiatedDisconnect || !isActive) return@launch
                val adapter = adapter ?: continue
                val remote = try {
                    adapter.getRemoteDevice(conn.device.id)
                } catch (e: IllegalArgumentException) {
                    log("auto-reconnect aborted: invalid address ${conn.device.id}")
                    updateState(
                        conn.device.id,
                        BleConnectionState.Failed("Endereço inválido: ${conn.device.id}")
                    )
                    active.remove(conn.device.id)
                    return@launch
                }
                try {
                    conn.gatt = remote.connectGatt(context, true, gattCallbackFor(conn))
                    return@launch
                } catch (e: SecurityException) {
                    log("auto-reconnect failed: ${e.message}")
                }
            }
        }
    }

    private fun updateState(deviceId: String, state: BleConnectionState) {
        _connections.update { it + (deviceId to state) }
    }

    private fun removeState(deviceId: String) {
        _connections.update { it - deviceId }
    }

    private fun log(message: String) {
        platformLogInfo(LOG_TAG, message)
    }

    private companion object {
        const val LOG_TAG = "BleService"
        const val DEFAULT_MTU = 23
        const val REQUESTED_MTU = 517
        const val ATT_HEADER = 3
        const val MIN_CHUNK = 20
        const val WRITE_GAP_MS = 15L
        const val RECONNECT_BASE_DELAY_MS = 1000L
        const val RECONNECT_MAX_DELAY_MS = 8000L
        const val RSSI_POLL_INTERVAL_MS = 2000L
        const val SIMULATED_DISCONNECT_DELAY_MS = 5_000L
        val NUS_SERVICE_UUID: UUID = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
        val NUS_RX_CHAR_UUID: UUID = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E")
        val NUS_TX_CHAR_UUID: UUID = UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E")
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805F9B34FB")
    }
}
