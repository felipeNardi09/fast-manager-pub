package com.bleconfigurator.presentation.management

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ManagementConfigPayload(
    @SerialName("volume_shown") val volumeShown: Int,
    @SerialName("steps_forward") val stepsForward: Int,
    @SerialName("steps_backward") val stepsBackward: Int,
    @SerialName("tick") val tick: Int,
    @SerialName("adjust") val adjust: Int,
    @SerialName("cup_dist") val cupDist: Int,
    @SerialName("led_color") val ledColor: String,
    @SerialName("client_timeout") val clientTimeout: Int,
    @SerialName("use_hall_positioning") val useHallPositioning: Int
)

fun ManagementState.toConfigPayload(): ManagementConfigPayload = ManagementConfigPayload(
    volumeShown = volumeDisplayed,
    stepsForward = stepsForward,
    stepsBackward = stepsBackward,
    tick = selectedSensor.tickValue,
    adjust = if (valorProveta > 0) (valorTap.toDouble() / valorProveta.toDouble() * 1000).toInt() else 1000,
    cupDist = cupDistance,
    ledColor = ledColor.normalizeRrggbb(),
    clientTimeout = clientTimeout,
    useHallPositioning = if (useHallPositioning) 1 else 0
)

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
        useHallPositioning
    )
    return "CONFIG:" + fields.joinToString(",") + "&"
}

private fun String.normalizeRrggbb(): String {
    val cleaned = trim().removePrefix("#").uppercase()
    val isValidHex = cleaned.length == 6 && cleaned.all { it in '0'..'9' || it in 'A'..'F' }
    return if (isValidHex) cleaned else "000000"
}
