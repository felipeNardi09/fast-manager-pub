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

class AndroidBleService(private val context: Context) : BleService {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val _isScanning = MutableStateFlow(false)
    override val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanResults = MutableStateFlow<List<BleDevice>>(emptyList())
    override val scanResults: StateFlow<List<BleDevice>> = _scanResults.asStateFlow()

    private val _connectionState = MutableStateFlow<BleConnectionState>(BleConnectionState.Idle)
    override val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<String>(extraBufferCapacity = 32)
    override val incomingMessages: SharedFlow<String> = _incomingMessages.asSharedFlow()

    private var gatt: BluetoothGatt? = null
    private var rxCharacteristic: BluetoothGattCharacteristic? = null
    private var txCharacteristic: BluetoothGattCharacteristic? = null
    private var connectingDevice: BleDevice? = null
    private var negotiatedMtu: Int = DEFAULT_MTU

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    @Volatile private var userInitiatedDisconnect = false
    private var reconnectJob: Job? = null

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
            _connectionState.value = BleConnectionState.Failed("Scan failed (code $errorCode)")
        }
    }

    @SuppressLint("MissingPermission")
    override fun startScan() {
        val scanner = adapter?.bluetoothLeScanner ?: run {
            _connectionState.value = BleConnectionState.Failed("Bluetooth indisponível")
            return
        }
        if (_isScanning.value) return
        _scanResults.value = emptyList()
        try {
            scanner.startScan(scanCallback)
            _isScanning.value = true
            log("scan started")
        } catch (e: SecurityException) {
            _connectionState.value =
                BleConnectionState.Failed("Permissão Bluetooth negada: ${e.message}")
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
            _connectionState.value = BleConnectionState.Failed("Bluetooth indisponível")
            return
        }
        stopScan()
        userInitiatedDisconnect = false
        reconnectJob?.cancel()
        reconnectJob = null
        disconnectInternal(notify = false)

        val remote: BluetoothDevice = try {
            adapter.getRemoteDevice(device.id)
        } catch (e: IllegalArgumentException) {
            _connectionState.value = BleConnectionState.Failed("Endereço inválido: ${device.id}")
            return
        }
        connectingDevice = device
        _connectionState.value = BleConnectionState.Connecting(device)
        try {
            gatt = remote.connectGatt(context, false, gattCallback)
        } catch (e: SecurityException) {
            _connectionState.value =
                BleConnectionState.Failed("Permissão Bluetooth negada: ${e.message}")
        }
    }

    override fun disconnect() {
        userInitiatedDisconnect = true
        reconnectJob?.cancel()
        reconnectJob = null
        disconnectInternal(notify = true)
    }

    @SuppressLint("MissingPermission")
    private fun disconnectInternal(notify: Boolean) {
        val current = gatt
        gatt = null
        rxCharacteristic = null
        txCharacteristic = null
        negotiatedMtu = DEFAULT_MTU
        if (current != null) {
            try {
                current.disconnect()
                current.close()
            } catch (_: SecurityException) {
            }
        }
        if (notify) {
            _connectionState.value = BleConnectionState.Disconnected()
        }
    }

    @SuppressLint("MissingPermission")
    override suspend fun send(message: String): Boolean {
        val activeGatt = gatt ?: return false
        val rx = rxCharacteristic ?: return false
        val bytes = message.encodeToByteArray()
        val maxChunk = (negotiatedMtu - ATT_HEADER).coerceAtLeast(MIN_CHUNK)
        log("send total=${bytes.size}B mtu=$negotiatedMtu chunk=$maxChunk")
        return try {
            rx.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            var offset = 0
            while (offset < bytes.size) {
                val end = (offset + maxChunk).coerceAtMost(bytes.size)
                val chunk = bytes.copyOfRange(offset, end)
                rx.value = chunk
                val ok = activeGatt.writeCharacteristic(rx)
                log("write [$offset..$end) ${chunk.size}B → $ok")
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

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    if (g !== gatt) {
                        try { g.close() } catch (_: SecurityException) {}
                        return
                    }
                    log("gatt connected, discovering services")
                    try {
                        g.discoverServices()
                    } catch (_: SecurityException) {
                    }
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    log("gatt disconnected (status=$status)")
                    val isCurrent = g === gatt
                    try { g.close() } catch (_: SecurityException) {}
                    if (!isCurrent) return
                    val wasConnected = _connectionState.value is BleConnectionState.Connected
                    rxCharacteristic = null
                    txCharacteristic = null
                    gatt = null
                    when {
                        userInitiatedDisconnect -> {
                            _connectionState.value = BleConnectionState.Disconnected()
                        }
                        wasConnected -> scheduleReconnect()
                        else -> {
                            _connectionState.value = if (status == BluetoothGatt.GATT_SUCCESS) {
                                BleConnectionState.Disconnected()
                            } else {
                                BleConnectionState.Failed("Conexão perdida (status $status)")
                            }
                        }
                    }
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            if (g !== gatt) return
            if (status != BluetoothGatt.GATT_SUCCESS) {
                _connectionState.value = BleConnectionState.Failed("Falha ao descobrir serviços")
                return
            }
            val service = g.getService(NUS_SERVICE_UUID)
            if (service == null) {
                _connectionState.value =
                    BleConnectionState.Failed("Serviço UART não encontrado neste dispositivo")
                return
            }
            rxCharacteristic = service.getCharacteristic(NUS_RX_CHAR_UUID)
            txCharacteristic = service.getCharacteristic(NUS_TX_CHAR_UUID)

            val mtuRequested = try {
                g.requestMtu(REQUESTED_MTU)
            } catch (_: SecurityException) {
                false
            }
            if (!mtuRequested) {
                log("requestMtu failed; using default MTU")
                finalizeConnection(g)
            }
        }

        @SuppressLint("MissingPermission")
        override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) {
            if (g !== gatt) return
            negotiatedMtu = if (status == BluetoothGatt.GATT_SUCCESS) mtu else DEFAULT_MTU
            log("mtu negotiated: $negotiatedMtu (status=$status)")
            finalizeConnection(g)
        }

        @SuppressLint("MissingPermission")
        private fun finalizeConnection(g: BluetoothGatt) {
            val tx = txCharacteristic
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
            connectingDevice?.let { _connectionState.value = BleConnectionState.Connected(it) }
        }

        override fun onCharacteristicChanged(g: BluetoothGatt, ch: BluetoothGattCharacteristic) {
            val bytes = ch.value ?: return
            log("notify ${ch.uuid} ${bytes.size} bytes: ${String(bytes)}")
            if (ch.uuid == NUS_TX_CHAR_UUID) {
                _incomingMessages.tryEmit(String(bytes))
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun scheduleReconnect() {
        val device = connectingDevice ?: run {
            _connectionState.value = BleConnectionState.Disconnected()
            return
        }
        _connectionState.value = BleConnectionState.Connecting(device)
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            var attempt = 0
            while (isActive && !userInitiatedDisconnect && gatt == null) {
                attempt++
                val backoff = (RECONNECT_BASE_DELAY_MS * attempt)
                    .coerceAtMost(RECONNECT_MAX_DELAY_MS)
                log("auto-reconnect attempt $attempt to ${device.id} in ${backoff}ms")
                delay(backoff)
                if (userInitiatedDisconnect || !isActive) return@launch
                val adapter = adapter ?: continue
                val remote = try {
                    adapter.getRemoteDevice(device.id)
                } catch (e: IllegalArgumentException) {
                    log("auto-reconnect aborted: invalid address ${device.id}")
                    _connectionState.value =
                        BleConnectionState.Failed("Endereço inválido: ${device.id}")
                    return@launch
                }
                try {
                    gatt = remote.connectGatt(context, true, gattCallback)
                    return@launch
                } catch (e: SecurityException) {
                    log("auto-reconnect failed: ${e.message}")
                }
            }
        }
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
        val NUS_SERVICE_UUID: UUID = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
        val NUS_RX_CHAR_UUID: UUID = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E")
        val NUS_TX_CHAR_UUID: UUID = UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E")
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805F9B34FB")
    }
}
