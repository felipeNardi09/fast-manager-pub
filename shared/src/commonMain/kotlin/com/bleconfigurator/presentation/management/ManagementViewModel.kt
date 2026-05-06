package com.bleconfigurator.presentation.management

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bleconfigurator.data.ble.BleConnectionState
import com.bleconfigurator.data.ble.BleService
import com.bleconfigurator.platform.platformLogInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlin.random.Random

data class ManagementState(
    val volumeDisplayed: Int = 300,
    val stepsForward: Int = 1800,
    val stepsBackward: Int = 200,
    val selectedSensor: SensorModel = SensorModel.FT_330,
    val valorTap: Int = 200,
    val valorProveta: Int = 200,
    val cupDistance: Int = 100,
    val ledColor: String = "FF0000",
    val clientTimeout: Int = 5,
    val useHallPositioning: Boolean = true
)

class ManagementViewModel(
    private val bleService: BleService
) : ViewModel() {

    private val _state = MutableStateFlow(ManagementState())
    val state: StateFlow<ManagementState> = _state.asStateFlow()

    val uartPreview: StateFlow<String> = _state
        .map { it.toConfigPayload().toUartString() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = _state.value.toConfigPayload().toUartString()
        )

    val zeroCalibrationPreview: StateFlow<String> = _state
        .map { it.toConfigPayload().copy(adjust = 1000).toUartString() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = _state.value.toConfigPayload().copy(adjust = 1000).toUartString()
        )

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())

    val chatState: StateFlow<ChatUiState> = combine(
        bleService.connectionState,
        _messages
    ) { connection, messages ->
        ChatUiState(
            isConnected = connection is BleConnectionState.Connected,
            connectionLabel = connection.toChatLabel(),
            messages = messages
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ChatUiState()
    )

    init {
        viewModelScope.launch {
            bleService.incomingMessages.collect { text ->
                platformLogInfo(LOG_TAG, "received = $text")
                _messages.update { it + ChatMessage.Received(id = newId(), text = text) }
            }
        }
    }

    fun updateVolumeDisplayed(value: Int) = _state.update { it.copy(volumeDisplayed = value) }
    fun updateStepsForward(value: Int) = _state.update { it.copy(stepsForward = value) }
    fun updateStepsBackward(value: Int) = _state.update { it.copy(stepsBackward = value) }
    fun updateSelectedSensor(sensor: SensorModel) = _state.update { it.copy(selectedSensor = sensor) }
    fun updateValorTap(value: Int) = _state.update { it.copy(valorTap = value) }
    fun updateValorProveta(value: Int) = _state.update { it.copy(valorProveta = value) }
    fun updateCupDistance(value: Int) = _state.update { it.copy(cupDistance = value) }
    fun updateLedColor(color: String) = _state.update { it.copy(ledColor = color) }
    fun updateClientTimeout(value: Int) = _state.update { it.copy(clientTimeout = value) }
    fun updateUseHallPositioning(value: Boolean) = _state.update { it.copy(useHallPositioning = value) }

    fun sendZeroCalibration() {
        val uart = _state.value.toConfigPayload().copy(adjust = 1000).toUartString()
        platformLogInfo(LOG_TAG, "zero_calibration uart = $uart")
        viewModelScope.launch {
            sendChatMessage(text = uart, forceSuccess = false)
        }
    }

    fun sendConfig() {
        val payload = _state.value.toConfigPayload()
        val uart = payload.toUartString()

        platformLogInfo(LOG_TAG, "payload = $payload")
        platformLogInfo(
            LOG_TAG,
            "json = ${Json.encodeToString(ManagementConfigPayload.serializer(), payload)}"
        )
        platformLogInfo(LOG_TAG, "uart = $uart")

        viewModelScope.launch {
            sendChatMessage(text = uart, forceSuccess = false)
        }
    }

//    fun sendInitServing() {
//        platformLogInfo(LOG_TAG, "uart = $INIT_SERVING_MESSAGE")
//        viewModelScope.launch {
//            sendChatMessage(text = INIT_SERVING_MESSAGE, forceSuccess = false)
//        }
//    }

    fun sendManagerStart() {
        platformLogInfo(LOG_TAG, "uart = $MANAGER_START_MESSAGE")
        viewModelScope.launch {
            sendChatMessage(text = MANAGER_START_MESSAGE, forceSuccess = false)
        }
    }

    fun sendManagerStop() {
        platformLogInfo(LOG_TAG, "uart = $MANAGER_STOP_MESSAGE")
        viewModelScope.launch {
            sendChatMessage(text = MANAGER_STOP_MESSAGE, forceSuccess = false)
        }
    }

    private suspend fun sendChatMessage(text: String, forceSuccess: Boolean) {
        val messageId = newId()
        _messages.update {
            it + ChatMessage.Sent(id = messageId, text = text, status = SendStatus.PENDING)
        }
        val sent = bleService.send(text)
        platformLogInfo(LOG_TAG, "ble_send=$sent message=$text")
        val finalStatus = when {
            forceSuccess -> SendStatus.SUCCESS
            sent -> SendStatus.SUCCESS
            else -> SendStatus.FAILED
        }
        _messages.update { list ->
            list.map { msg ->
                if (msg is ChatMessage.Sent && msg.id == messageId) msg.copy(status = finalStatus)
                else msg
            }
        }
    }

    private fun BleConnectionState.toChatLabel(): String = when (this) {
        BleConnectionState.Idle -> "Desconectado"
        is BleConnectionState.Connecting -> "Conectando a ${device.displayName}..."
        is BleConnectionState.Connected -> "Conectado a ${device.displayName}"
        is BleConnectionState.Disconnected -> reason?.let { "Desconectado: $it" } ?: "Desconectado"
        is BleConnectionState.Failed -> "Erro: $message"
    }

    private fun newId(): String = Random.nextLong().toString()

    private companion object {
        const val LOG_TAG = "ManagementConfig"
        const val INIT_SERVING_MESSAGE = "INIT_SERVING:200,1500,30,500&"
        const val MANAGER_START_MESSAGE = "MANAGER_START&"
        const val MANAGER_STOP_MESSAGE = "MANAGER_STOP&"
    }
}
