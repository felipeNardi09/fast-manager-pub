package com.bleconfigurator.presentation.management

/**
 * Os nove campos que o GET_CONFIG devolve.
 *
 * Tipo próprio, e não [ManagementConfigPayload], porque a resposta traz **só** os nove
 * obrigatórios — os seis opcionais (integração, com_mode, ble_group, liquid_ml, rfid_hex,
 * foam_ms) o firmware não ecoa. Reaproveitar o payload de envio obrigaria a inventar
 * valores para eles, e a tela acabaria sobrescrevendo o que o técnico escolheu com um
 * default qualquer.
 */
data class GetConfigSnapshot(
    val volumeShown: Int,
    val stepsForward: Int,
    val stepsBackward: Int,
    val tick: Int,
    val adjust: Int,
    val cupDist: Int,
    val ledColor: String,
    val clientTimeout: Int,
    val useHallPositioning: Int
)

/**
 * Lê a resposta do GET_CONFIG.
 *
 * O firmware devolve os nove campos obrigatórios do CONFIG, na mesma ordem e codificação
 * (fast-stm32, `create_get_config_msg`):
 *
 *     GET_CONFIG:volume_shown,steps_fwd,steps_bwd,tick,adjust_x1000,cup_dist,led_hex6,client_timeout,use_hall&
 *
 * Devolve null para qualquer coisa que não seja exatamente isso — outra mensagem do
 * dispositivo, resposta truncada ou campo ilegível. Quem chama mantém o estado atual:
 * é melhor a tela não mudar do que preencher a calibração com lixo.
 */
fun parseGetConfigResponse(raw: String): GetConfigSnapshot? {
    val body = raw.trim().trimEnd('&').trim()
    if (!body.startsWith(GET_CONFIG_PREFIX)) return null

    val fields = body.removePrefix(GET_CONFIG_PREFIX).split(",").map { it.trim() }
    if (fields.size < GET_CONFIG_FIELD_COUNT) return null

    val ledColor = fields[6].uppercase()
    val isValidHex = ledColor.length == 6 && ledColor.all { it in '0'..'9' || it in 'A'..'F' }
    if (!isValidHex) return null

    return GetConfigSnapshot(
        volumeShown = fields[0].toIntOrNull() ?: return null,
        stepsForward = fields[1].toIntOrNull() ?: return null,
        stepsBackward = fields[2].toIntOrNull() ?: return null,
        tick = fields[3].toIntOrNull() ?: return null,
        adjust = fields[4].toIntOrNull() ?: return null,
        cupDist = fields[5].toIntOrNull() ?: return null,
        ledColor = ledColor,
        clientTimeout = fields[7].toIntOrNull() ?: return null,
        useHallPositioning = fields[8].toIntOrNull() ?: return null
    )
}

/**
 * Traz para os campos da tela a configuração lida do dispositivo.
 *
 * Mexe apenas nos nove campos que a resposta carrega; integração, com_mode, ble_group,
 * liquid_ml, rfid_hex e foam_ms ficam como estão, porque o GET_CONFIG não fala deles.
 *
 * Duas conversões não são diretas:
 *
 * - **tick -> sensor**: o dispositivo guarda o tick, não o modelo. Tick que não
 *   corresponde a nenhum [SensorModel] conhecido preserva o sensor já selecionado, em
 *   vez de zerar a escolha do técnico.
 * - **adjust -> tap/proveta**: `adjust = tap / proveta * 1000` não tem inverso único —
 *   infinitos pares dão a mesma razão. Fixar a proveta em 1000 e pôr o adjust na tap
 *   reproduz o valor exato do dispositivo e faz o "enviar config" seguinte devolver os
 *   mesmos nove campos. São os números do dispositivo, não a medição de bancada que o
 *   técnico tinha digitado antes.
 */
fun ManagementState.withConfigSnapshot(snapshot: GetConfigSnapshot): ManagementState = copy(
    volumeDisplayed = snapshot.volumeShown,
    stepsForward = snapshot.stepsForward,
    stepsBackward = snapshot.stepsBackward,
    selectedSensor = SensorModel.fromTick(snapshot.tick) ?: selectedSensor,
    valorTap = snapshot.adjust,
    valorProveta = 1000,
    cupDistance = snapshot.cupDist,
    ledColor = snapshot.ledColor,
    clientTimeout = snapshot.clientTimeout,
    useHallPositioning = snapshot.useHallPositioning == 1
)

private const val GET_CONFIG_PREFIX = "GET_CONFIG:"
private const val GET_CONFIG_FIELD_COUNT = 9
