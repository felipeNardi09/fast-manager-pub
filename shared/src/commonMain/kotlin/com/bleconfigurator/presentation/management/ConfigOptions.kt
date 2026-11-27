package com.bleconfigurator.presentation.management

/** Campo 10 do CONFIG (`integration`, Modo Evento). Só o valor 2 liga o `integration_zig`. */
enum class IntegrationMode(val label: String, val description: String, val protocolValue: Int) {
    NONE("Nenhuma", "Sem integração de evento", 0),
    SMARTPOS("SmartPos", "Evento via SmartPos", 1),
    ZIGPOS("ZigPos", "Evento via ZigPos (integration_zig)", 2)
}

/** Campo 11 do CONFIG (`com_mode`). O firmware aceita apenas 0..3; fora disso, descarta. */
enum class ComMode(val label: String, val description: String, val protocolValue: Int) {
    UART_ONLY("Só UART", "Somente UART (mT10x/mTx)", 0),
    BLE_ONLY("Só BLE", "Somente Bluetooth periférico (SmartPos/POS)", 1),
    BLE_AND_UART("BLE + UART", "Bluetooth e UART simultâneos", 2),
    BLE_HUB("Hub BLE", "BLE central persistente para o hub Linux", 3)
}

/**
 * Campo 12 do CONFIG (`ble_group`). O firmware aceita `0` (desligado) ou um caractere de
 * 'A' a 'O', concatenado ao prefixo "Samsung S" para formar o nome do peer.
 */
enum class BleGroup(val protocolValue: String) {
    OFF("0"),
    A("A"), B("B"), C("C"), D("D"), E("E"), F("F"), G("G"), H("H"),
    I("I"), J("J"), K("K"), L("L"), M("M"), N("N"), O("O");

    val label: String get() = if (this == OFF) "Desligado" else protocolValue
}
