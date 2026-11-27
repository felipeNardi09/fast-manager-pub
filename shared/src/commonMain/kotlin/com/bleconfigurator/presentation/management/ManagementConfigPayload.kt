package com.bleconfigurator.presentation.management

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Payload do CONFIG, serializado exatamente como o firmware espera:
 * CONFIG:{volume_shown},{steps_forward},{steps_backward},{tick},{adjust},{cup_dist},{led_color},
 * {client_timeout},{use_hall_positioning},{integration},{com_mode},{ble_group},{liquid_ml},
 * {rfid_hex},{foam_ms}&
 */
@Serializable
data class ManagementConfigPayload(
    // Obrigatórios (1-9)
    @SerialName("volume_shown") val volumeShown: Int,
    @SerialName("steps_forward") val stepsForward: Int,
    @SerialName("steps_backward") val stepsBackward: Int,
    @SerialName("tick") val tick: Int,
    @SerialName("adjust") val adjust: Int,
    @SerialName("cup_dist") val cupDist: Int,
    @SerialName("led_color") val ledColor: String,
    @SerialName("client_timeout") val clientTimeout: Int,
    @SerialName("use_hall_positioning") val useHallPositioning: Int,
    // Opcionais (10-15) — enviados sempre, para não depender do que já está na flash
    @SerialName("integration") val integration: Int,
    @SerialName("com_mode") val comMode: Int,
    @SerialName("ble_group") val bleGroup: String,
    @SerialName("liquid_ml") val liquidMl: Int,
    @SerialName("rfid_hex") val rfidHex: Int,
    @SerialName("foam_ms") val foamMs: Int
)

fun ManagementState.toConfigPayload(): ManagementConfigPayload = ManagementConfigPayload(
    volumeShown = volumeDisplayed.toU16(),
    stepsForward = stepsForward.toU16(),
    stepsBackward = stepsBackward.toU16(),
    tick = selectedSensor.tickValue,
    adjust = (if (valorProveta > 0) (valorTap.toDouble() / valorProveta.toDouble() * 1000).toInt() else 1000).toU16(),
    cupDist = cupDistance.toU16(),
    ledColor = ledColor.normalizeRrggbb(),
    clientTimeout = clientTimeout.toU16(),
    useHallPositioning = if (useHallPositioning) 1 else 0,
    integration = integrationMode.protocolValue,
    comMode = comMode.protocolValue,
    bleGroup = bleGroup.protocolValue,
    liquidMl = liquidMl.toU16(),
    rfidHex = if (rfidHexMode) 1 else 0,
    foamMs = foamMs.toU16()
)

/**
 * Trava os numéricos na faixa que a placa guarda de fato (u16).
 *
 * Não é cosmético: o RX da placa tem 80 bytes e o CONFIG de 15 campos já ocupa 79 no pior
 * caso. Um campo com mais de cinco dígitos — `adjust` é o mais fácil de estourar, porque é
 * derivado de tap/proveta — passaria do buffer e a mensagem inteira seria perdida. O
 * firmware faz o mesmo corte ao ler, então nada de útil se perde aqui.
 */
private fun Int.toU16(): Int = coerceIn(0, 65535)

fun ManagementConfigPayload.toUartString(): String {
    val fields = listOf(
        volumeShown,
        stepsForward,
        stepsBackward,
        tick,
        adjust,
        cupDist,
        ledColor,
        clientTimeout,
        useHallPositioning,
        integration,
        comMode,
        bleGroup,
        liquidMl,
        rfidHex,
        foamMs
    )
    return "CONFIG:" + fields.joinToString(",") + "&"
}

private fun String.normalizeRrggbb(): String {
    val cleaned = trim().removePrefix("#").uppercase()
    val isValidHex = cleaned.length == 6 && cleaned.all { it in '0'..'9' || it in 'A'..'F' }
    return if (isValidHex) cleaned else "000000"
}
