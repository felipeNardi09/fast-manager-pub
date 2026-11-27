package com.bleconfigurator.presentation.management

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bleconfigurator.data.ble.BleConnectionState
import com.bleconfigurator.data.ble.BleService
import com.bleconfigurator.data.ble.DeviceMessage
import com.bleconfigurator.data.storage.ConfigStore
import com.bleconfigurator.platform.platformLogInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.random.Random

@Serializable
data class ManagementState(
    // Campos 1-9 do CONFIG, obrigatórios em conjunto.
    val volumeDisplayed: Int = 300,
    val stepsForward: Int = 600,
    val stepsBackward: Int = 300,
    val selectedSensor: SensorModel = SensorModel.FT_330,
    val valorTap: Int = 200,
    val valorProveta: Int = 200,
    val cupDistance: Int = 100,
    val ledColor: String = "FF0000",
    val clientTimeout: Int = 5,
    val useHallPositioning: Boolean = false,
    // Campos 10-15, opcionais no protocolo. Enviamos sempre, como faz o pague: campo
    // ausente mantém o que estiver na flash da placa, e aí a tela mostraria um valor que
    // não é o que a torneira está usando.
    val integrationMode: IntegrationMode = IntegrationMode.NONE,
    val comMode: ComMode = ComMode.BLE_AND_UART,
    val bleGroup: BleGroup = BleGroup.OFF,
    val liquidMl: Int = 400,
    val rfidHexMode: Boolean = false,
    val foamMs: Int = 2000
)

data class TestManagerState(
    val liquid: Int = 500,
    val foam: Int = 500,
    val foamDecayMinutes: Int = 30,
    val foamMsAfterDecay: Int = 500,
    val intervalSeconds: Int = 5,
    val isRunning: Boolean = false
)

data class DeviceTab(
    val id: String,
    val label: String,
    val isConnected: Boolean
)

class ManagementViewModel(
    private val bleService: BleService,
    private val configStore: ConfigStore
) : ViewModel() {

    private val _statesByDevice = MutableStateFlow(loadPersistedStates())
    private val _messagesByDevice = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    private val _testStatesByDevice = MutableStateFlow<Map<String, TestManagerState>>(emptyMap())
    private val _selectedDeviceId = MutableStateFlow<String?>(null)

    private val testManagerJobs = mutableMapOf<String, Job>()

    val selectedDeviceId: StateFlow<String?> = _selectedDeviceId.asStateFlow()

    val deviceTabs: StateFlow<List<DeviceTab>> = bleService.connections
        .map { connections ->
            connections.values.mapNotNull { state ->
                when (state) {
                    is BleConnectionState.Connected ->
                        DeviceTab(state.device.id, state.device.displayName, true)
                    is BleConnectionState.Connecting ->
                        DeviceTab(state.device.id, state.device.displayName, false)
                    else -> null
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val state: StateFlow<ManagementState> = combine(
        _statesByDevice,
        _selectedDeviceId
    ) { map, id -> map[id] ?: ManagementState() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ManagementState())

    val uartPreview: StateFlow<String> = state
        .map { it.toConfigPayload().toUartString() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ManagementState().toConfigPayload().toUartString()
        )

    val zeroCalibrationPreview: StateFlow<String> = state
        .map { it.toConfigPayload().copy(adjust = 1000).toUartString() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ManagementState().toConfigPayload().copy(adjust = 1000).toUartString()
        )

    val testManagerState: StateFlow<TestManagerState> = combine(
        _testStatesByDevice,
        _selectedDeviceId
    ) { map, id -> map[id] ?: TestManagerState() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, TestManagerState())

    val chatState: StateFlow<ChatUiState> = combine(
        bleService.connections,
        _messagesByDevice,
        _selectedDeviceId
    ) { connections, messagesMap, selectedId ->
        val connState = selectedId?.let { connections[it] }
        val messages = selectedId?.let { messagesMap[it] }.orEmpty()
        ChatUiState(
            isConnected = connState is BleConnectionState.Connected,
            connectionLabel = buildChatLabel(connState),
            messages = messages
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ChatUiState()
    )

    val anyTestRunning: StateFlow<Boolean> = _testStatesByDevice
        .map { it.values.any { state -> state.isRunning } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val selectedDeviceRssi: StateFlow<Int?> = combine(
        bleService.rssiByDevice,
        bleService.connections,
        _selectedDeviceId
    ) { rssiMap, connections, id ->
        if (id == null) return@combine null
        if (connections[id] !is BleConnectionState.Connected) return@combine null
        rssiMap[id]
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch {
            bleService.incomingMessages.collect { msg ->
                platformLogInfo(LOG_TAG, "received from ${msg.deviceId} = ${msg.text}")
                appendMessage(msg.deviceId, ChatMessage.Received(id = newId(), text = msg.text))
                applyGetConfigResponse(msg.deviceId, msg.text)
            }
        }
        viewModelScope.launch {
            bleService.connections.collect { connections ->
                ensureDevicesPresent(connections.keys)
                if (_selectedDeviceId.value !in connections.keys) {
                    val firstConnected = connections.entries
                        .firstOrNull { it.value is BleConnectionState.Connected }
                        ?.key
                    _selectedDeviceId.value = firstConnected ?: connections.keys.firstOrNull()
                }
            }
        }
        viewModelScope.launch {
            _statesByDevice.drop(1).collect { persistStates(it) }
        }
    }

    fun selectDevice(deviceId: String) {
        _selectedDeviceId.value = deviceId
        ensureDevicesPresent(setOf(deviceId))
    }

    fun updateVolumeDisplayed(value: Int) = updateState { it.copy(volumeDisplayed = value) }
    fun updateStepsForward(value: Int) = updateState { it.copy(stepsForward = value) }
    fun updateStepsBackward(value: Int) = updateState { it.copy(stepsBackward = value) }
    fun updateSelectedSensor(sensor: SensorModel) = updateState { it.copy(selectedSensor = sensor) }
    fun updateValorTap(value: Int) = updateState { it.copy(valorTap = value) }
    fun updateValorProveta(value: Int) = updateState { it.copy(valorProveta = value) }
    fun updateCupDistance(value: Int) = updateState { it.copy(cupDistance = value) }
    fun updateLedColor(color: String) = updateState { it.copy(ledColor = color) }
    fun updateClientTimeout(value: Int) = updateState { it.copy(clientTimeout = value) }
    fun updateUseHallPositioning(value: Boolean) = updateState { it.copy(useHallPositioning = value) }
    fun updateIntegrationMode(mode: IntegrationMode) = updateState { it.copy(integrationMode = mode) }
    fun updateComMode(mode: ComMode) = updateState { it.copy(comMode = mode) }
    fun updateBleGroup(group: BleGroup) = updateState { it.copy(bleGroup = group) }
    fun updateLiquidMl(value: Int) = updateState { it.copy(liquidMl = value) }
    fun updateRfidHexMode(value: Boolean) = updateState { it.copy(rfidHexMode = value) }
    fun updateFoamMs(value: Int) = updateState { it.copy(foamMs = value) }

    fun sendZeroCalibration() {
        val deviceId = _selectedDeviceId.value ?: return
        val current = currentState(deviceId)
        val uart = current.toConfigPayload().copy(adjust = 1000).toUartString()
        platformLogInfo(LOG_TAG, "zero_calibration uart = $uart")
        viewModelScope.launch { sendToDevice(deviceId, uart) }
    }

    fun sendConfig() {
        val deviceId = _selectedDeviceId.value ?: return
        val payload = currentState(deviceId).toConfigPayload()
        val uart = payload.toUartString()
        platformLogInfo(LOG_TAG, "payload = $payload")
        platformLogInfo(
            LOG_TAG,
            "json = ${Json.encodeToString(ManagementConfigPayload.serializer(), payload)}"
        )
        platformLogInfo(LOG_TAG, "uart = $uart")
        viewModelScope.launch { sendToDevice(deviceId, uart) }
    }

    fun sendManagerStart() {
        val deviceId = _selectedDeviceId.value ?: return
        platformLogInfo(LOG_TAG, "uart = $MANAGER_START_MESSAGE")
        viewModelScope.launch { sendToDevice(deviceId, MANAGER_START_MESSAGE) }
    }

    fun sendManagerStop() {
        val deviceId = _selectedDeviceId.value ?: return
        platformLogInfo(LOG_TAG, "uart = $MANAGER_STOP_MESSAGE")
        viewModelScope.launch { sendToDevice(deviceId, MANAGER_STOP_MESSAGE) }
    }

    fun sendGetConfig() {
        val deviceId = _selectedDeviceId.value ?: return
        platformLogInfo(LOG_TAG, "uart = $GET_CONFIG_MESSAGE")
        viewModelScope.launch { sendToDevice(deviceId, GET_CONFIG_MESSAGE) }
    }

    fun updateTestManagerLiquid(value: Int) = updateTestState { it.copy(liquid = value) }
    fun updateTestManagerFoam(value: Int) = updateTestState { it.copy(foam = value) }
    fun updateTestManagerFoamDecayMinutes(value: Int) = updateTestState { it.copy(foamDecayMinutes = value) }
    fun updateTestManagerFoamMsAfterDecay(value: Int) = updateTestState { it.copy(foamMsAfterDecay = value) }
    fun updateTestManagerInterval(value: Int) = updateTestState { it.copy(intervalSeconds = value) }

    fun toggleTestManager() {
        val deviceId = _selectedDeviceId.value ?: return
        val running = _testStatesByDevice.value[deviceId]?.isRunning == true
        if (running) stopTestManager(deviceId) else startTestManager(deviceId)
    }

    private fun startTestManager(deviceId: String) {
        if (testManagerJobs[deviceId]?.isActive == true) return
        updateTestState(deviceId) { it.copy(isRunning = true) }
        testManagerJobs[deviceId] = viewModelScope.launch {
            while (isActive) {
                val config = _testStatesByDevice.value[deviceId] ?: TestManagerState()
                val message =
                    "INIT_SERVING:${config.liquid},${config.foam},${config.foamDecayMinutes},${config.foamMsAfterDecay}&"
                platformLogInfo(LOG_TAG, "test_manager[$deviceId] uart = $message")
                sendToDevice(deviceId, message)
                delay(config.intervalSeconds.coerceAtLeast(1) * 1000L)
            }
        }
    }

    private fun stopTestManager(deviceId: String) {
        testManagerJobs.remove(deviceId)?.cancel()
        updateTestState(deviceId) { it.copy(isRunning = false) }
    }

    override fun onCleared() {
        super.onCleared()
        testManagerJobs.values.forEach { it.cancel() }
        testManagerJobs.clear()
    }

    private fun ensureDevicesPresent(ids: Set<String>) {
        if (ids.isEmpty()) return
        _statesByDevice.update { current ->
            val missing = ids.filter { it !in current }
            if (missing.isEmpty()) current else current + missing.associateWith { ManagementState() }
        }
        _testStatesByDevice.update { current ->
            val missing = ids.filter { it !in current }
            if (missing.isEmpty()) current else current + missing.associateWith { TestManagerState() }
        }
    }

    private fun currentState(deviceId: String): ManagementState =
        _statesByDevice.value[deviceId] ?: ManagementState()

    private inline fun updateState(transform: (ManagementState) -> ManagementState) {
        val deviceId = _selectedDeviceId.value ?: return
        updateState(deviceId, transform)
    }

    private inline fun updateState(deviceId: String, transform: (ManagementState) -> ManagementState) {
        _statesByDevice.update { map ->
            map + (deviceId to transform(map[deviceId] ?: ManagementState()))
        }
    }

    /**
     * Preenche os campos com a configuração que o dispositivo devolveu.
     *
     * Chamado para toda mensagem recebida, e não só depois do "Buscar configuração": a
     * placa responde pelo canal ativo e o GET_CONFIG pode ter vindo de outro ponto (o
     * próprio botão, um reenvio, outra ferramenta). Mensagem que não for GET_CONFIG válido
     * não mexe em nada — o parser devolve null e o estado fica como está.
     *
     * Vai para o estado do dispositivo que respondeu, e não para a aba selecionada: com
     * mais de uma torneira conectada, a resposta de uma não pode sobrescrever a outra.
     */
    private fun applyGetConfigResponse(deviceId: String, text: String) {
        val snapshot = parseGetConfigResponse(text) ?: return
        platformLogInfo(LOG_TAG, "get_config recebido de $deviceId, preenchendo campos = $snapshot")
        updateState(deviceId) { it.withConfigSnapshot(snapshot) }
    }

    private inline fun updateTestState(transform: (TestManagerState) -> TestManagerState) {
        val deviceId = _selectedDeviceId.value ?: return
        updateTestState(deviceId, transform)
    }

    private inline fun updateTestState(deviceId: String, transform: (TestManagerState) -> TestManagerState) {
        _testStatesByDevice.update { map ->
            map + (deviceId to transform(map[deviceId] ?: TestManagerState()))
        }
    }

    private fun appendMessage(deviceId: String, message: ChatMessage) {
        _messagesByDevice.update { map ->
            val list = map[deviceId].orEmpty() + message
            map + (deviceId to list)
        }
    }

    private fun updateSentMessageStatus(deviceId: String, messageId: String, status: SendStatus) {
        _messagesByDevice.update { map ->
            val list = map[deviceId].orEmpty().map { msg ->
                if (msg is ChatMessage.Sent && msg.id == messageId) msg.copy(status = status) else msg
            }
            map + (deviceId to list)
        }
    }

    private suspend fun sendToDevice(deviceId: String, text: String) {
        val messageId = newId()
        appendMessage(deviceId, ChatMessage.Sent(id = messageId, text = text, status = SendStatus.PENDING))
        val sent = bleService.send(deviceId, text)
        platformLogInfo(LOG_TAG, "ble_send=$sent device=$deviceId message=$text")
        updateSentMessageStatus(
            deviceId = deviceId,
            messageId = messageId,
            status = if (sent) SendStatus.SUCCESS else SendStatus.FAILED
        )
    }

    private fun buildChatLabel(state: BleConnectionState?): String = when (state) {
        is BleConnectionState.Connected -> "Conectado a ${state.device.displayName}"
        is BleConnectionState.Connecting -> "Conectando a ${state.device.displayName}..."
        is BleConnectionState.Failed -> "Falha: ${state.message}"
        is BleConnectionState.Disconnected -> "Desconectado"
        BleConnectionState.Idle, null -> "Desconectado"
    }

    private fun newId(): String = Random.nextLong().toString()

    private fun loadPersistedStates(): Map<String, ManagementState> {
        val raw = configStore.loadString(CONFIG_STORE_KEY) ?: return emptyMap()
        return runCatching { ManagementStateCodec.decode(raw) }
            .onFailure { platformLogInfo(LOG_TAG, "failed to load persisted states: ${it.message}") }
            .getOrDefault(emptyMap())
    }

    private fun persistStates(map: Map<String, ManagementState>) {
        runCatching {
            configStore.saveString(CONFIG_STORE_KEY, ManagementStateCodec.encode(map))
        }.onFailure { platformLogInfo(LOG_TAG, "failed to persist states: ${it.message}") }
    }

    private companion object {
        const val LOG_TAG = "ManagementConfig"
        const val MANAGER_START_MESSAGE = "MANAGER_START&"
        const val MANAGER_STOP_MESSAGE = "MANAGER_STOP&"
        const val GET_CONFIG_MESSAGE = "GET_CONFIG&"
        const val CONFIG_STORE_KEY = "management_states_by_device"
    }
}
